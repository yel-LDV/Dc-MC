use std::sync::Arc;
use serenity::all::*;

use crate::AppState;
use crate::discord::messaging;
use crate::linking::LinkingError;

pub async fn register_commands(http: &Http) -> anyhow::Result<()> {
    let commands = vec![
        CreateCommand::new("vincular")
            .description("Link your Minecraft account to your Discord account")
            .description_localized("es-ES", "Vincula tu cuenta de Minecraft a tu cuenta de Discord")
            .add_option(
                CreateCommandOption::new(
                    CommandOptionType::String,
                    "token",
                    "The 20-character linking token from Minecraft",
                )
                .name_localized("es-ES", "token")
                .description_localized("es-ES", "El token de 20 caracteres de Minecraft")
                .required(true)
                .max_length(20)
                .min_length(20),
            ),
        CreateCommand::new("desvincular")
            .description("Unlink your Minecraft account from your Discord account")
            .description_localized("es-ES", "Desvincula tu cuenta de Minecraft de tu cuenta de Discord"),
        CreateCommand::new("perfil")
            .description("Show your linked Minecraft profile")
            .description_localized("es-ES", "Muestra tu perfil de Minecraft vinculado"),
        CreateCommand::new("list")
            .description("List online players from all connected Minecraft servers")
            .description_localized("es-ES", "Lista los jugadores en línea de todos los servidores de Minecraft"),
    ];

    for cmd in commands {
        Command::create_global_command(http, cmd).await?;
    }

    tracing::info!("Registered {} global slash commands", 4);
    Ok(())
}

pub async fn handle_command(
    state: Arc<AppState>,
    interaction: CommandInteraction,
    ctx: &serenity::client::Context,
) -> anyhow::Result<()> {
    let http = &ctx.http;

    match interaction.data.name.as_str() {
        "vincular" => cmd_vincular(state, interaction, http).await,
        "desvincular" => cmd_desvincular(state, interaction, http).await,
        "perfil" => cmd_perfil(state, interaction, http).await,
        "list" => cmd_list(state, interaction, ctx).await,
        _ => {
            messaging::send_ephemeral_reply(&interaction, http, "Unknown command").await?;
            Ok(())
        }
    }
}

async fn cmd_vincular(
    state: Arc<AppState>,
    interaction: CommandInteraction,
    http: &Http,
) -> anyhow::Result<()> {
    let token = interaction.data.options().iter()
        .find(|opt| opt.name == "token")
        .and_then(|opt| {
            if let ResolvedValue::String(s) = &opt.value {
                Some(*s)
            } else {
                None
            }
        })
        .unwrap_or("");

    if !crate::linking::token::validate_format(token) {
        let msg = {
            let i18n = state.i18n.read().unwrap();
            i18n.t("invalid_token_format")
        };
        messaging::send_ephemeral_reply(&interaction, http, &msg).await?;
        return Ok(());
    }

    let discord_id = interaction.user.id.to_string();
    let link_result = {
        let link_manager = state.link_manager.read().unwrap();
        link_manager.verify_and_link(token, &discord_id)
    };

    match link_result {
        Ok(crate::linking::LinkResult::Linked { minecraft_username, .. }) => {
            let msg = {
                let i18n = state.i18n.read().unwrap();
                i18n.t_with_args("linking_success", &[("username", &minecraft_username)])
            };

            messaging::send_ephemeral_embed(&interaction, http, "✅", &msg, messaging::SUCCESS).await?;

            let link_msg = crate::websocket::protocol::ClientMessage::LinkSuccess {
                uuid: String::new(),
                discord_id: discord_id.clone(),
            };
            crate::websocket::server::broadcast(&state, &link_msg).await;
        }
        Ok(crate::linking::LinkResult::AlreadyLinked) => {
            let msg = {
                let i18n = state.i18n.read().unwrap();
                i18n.t("linking_already_linked")
            };
            messaging::send_ephemeral_embed(&interaction, http, "❌", &msg, messaging::ERROR).await?;
        }
        Err(LinkingError::TokenNotFound) => {
            let msg = {
                let i18n = state.i18n.read().unwrap();
                i18n.t("linking_not_found")
            };
            messaging::send_ephemeral_embed(&interaction, http, "❌", &msg, messaging::ERROR).await?;
        }
        Err(LinkingError::TokenExpired) => {
            let msg = {
                let i18n = state.i18n.read().unwrap();
                i18n.t("linking_token_expired")
            };
            messaging::send_ephemeral_embed(&interaction, http, "❌", &msg, messaging::WARNING).await?;
        }
        Err(LinkingError::AlreadyLinked) => {
            let msg = {
                let i18n = state.i18n.read().unwrap();
                i18n.t("linking_already_linked")
            };
            messaging::send_ephemeral_embed(&interaction, http, "❌", &msg, messaging::ERROR).await?;
        }
        Err(LinkingError::Database(e)) => {
            tracing::error!("Database error during linking: {}", e);
            messaging::send_ephemeral_reply(&interaction, http, "Internal error. Please try again.").await?;
        }
    }

    Ok(())
}

async fn cmd_desvincular(
    state: Arc<AppState>,
    interaction: CommandInteraction,
    http: &Http,
) -> anyhow::Result<()> {
    let discord_id = interaction.user.id.to_string();
    let has_link = {
        let link_manager = state.link_manager.read().unwrap();
        link_manager.get_link_by_discord(&discord_id).is_some()
    };

    if has_link {
        {
            let link_manager = state.link_manager.read().unwrap();
            link_manager.unlink(&discord_id).ok();
        }
        let msg = {
            let i18n = state.i18n.read().unwrap();
            i18n.t("unlinking_success")
        };
        messaging::send_ephemeral_embed(&interaction, http, "✅", &msg, messaging::SUCCESS).await?;
    } else {
        let msg = {
            let i18n = state.i18n.read().unwrap();
            i18n.t("linking_not_found")
        };
        messaging::send_ephemeral_embed(&interaction, http, "❌", &msg, messaging::ERROR).await?;
    }

    Ok(())
}

async fn cmd_perfil(
    state: Arc<AppState>,
    interaction: CommandInteraction,
    http: &Http,
) -> anyhow::Result<()> {
    let discord_id = interaction.user.id.to_string();
    let link = {
        let link_manager = state.link_manager.read().unwrap();
        link_manager.get_link_by_discord(&discord_id)
    };

    if let Some(link) = link {
        let (mc, did, date, username) = {
            let i18n = state.i18n.read().unwrap();
            let mc = i18n.t_with_args("profile_minecraft", &[("username", &link.minecraft_username)]);
            let did = i18n.t_with_args("profile_discord", &[("id", &link.discord_id)]);
            let date = i18n.t_with_args("profile_linked_at", &[("date", &link.linked_at.format("%Y-%m-%d %H:%M:%S UTC").to_string())]);
            (mc, did, date, link.minecraft_username.clone())
        };

        let desc = format!("{}\n{}\n{}", mc, did, date);
        messaging::send_ephemeral_embed(&interaction, http, &username, &desc, messaging::INFO).await?;
    } else {
        let msg = {
            let i18n = state.i18n.read().unwrap();
            i18n.t("linking_not_found")
        };
        messaging::send_ephemeral_embed(&interaction, http, "❌", &msg, messaging::ERROR).await?;
    }

    Ok(())
}

async fn cmd_list(
    state: Arc<AppState>,
    interaction: CommandInteraction,
    ctx: &serenity::client::Context,
) -> anyhow::Result<()> {
    let (title, empty) = {
        let i18n = state.i18n.read().unwrap();
        let title = i18n.t("list_title");
        let empty = i18n.t("list_empty");
        (title, empty)
    };

    let online_players = {
        let players = state.voice_manager.read().unwrap();
        players.get_all_players()
    };

    if online_players.is_empty() {
        let embed = CreateEmbed::new()
            .title(&title)
            .description(&empty)
            .color(messaging::INFO);
        let builder = CreateInteractionResponse::Message(
            CreateInteractionResponseMessage::new().embed(embed).ephemeral(true),
        );
        interaction.create_response(&ctx.http, builder).await?;
        return Ok(());
    }

    let mut description = String::new();
    for player in &online_players {
        description.push_str(&format!("• {}\n", player));
    }

    let embed = CreateEmbed::new()
        .title(&title)
        .description(&description)
        .color(messaging::SUCCESS);

    let builder = CreateInteractionResponse::Message(
        CreateInteractionResponseMessage::new().embed(embed).ephemeral(true),
    );
    interaction.create_response(&ctx.http, builder).await?;

    Ok(())
}
