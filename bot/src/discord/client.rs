use std::sync::Arc;
use serenity::all::*;
use serenity::async_trait;

use crate::AppState;
use crate::discord::commands;

pub struct DiscordHandler {
    pub state: Arc<AppState>,
}

#[async_trait]
impl EventHandler for DiscordHandler {
    async fn ready(&self, ctx: Context, ready: Ready) {
        tracing::info!("Connected to Discord as {}", ready.user.name);

        *self.state.discord_http.write().unwrap() = Some(ctx.http.clone());

        if let Err(e) = commands::register_commands(&ctx.http).await {
            tracing::error!("Failed to register commands: {}", e);
        }
    }

    async fn interaction_create(&self, ctx: Context, interaction: Interaction) {
        if let Interaction::Command(command) = interaction {
            if let Err(e) = commands::handle_command(self.state.clone(), command, &ctx).await {
                tracing::error!("Error handling command: {}", e);
            }
        }
    }
}

pub async fn start(state: Arc<AppState>) -> anyhow::Result<()> {
    let token = state.config.read().unwrap().discord_token.clone();
    if token.is_empty() {
        tracing::warn!("Discord token is empty, skipping Discord client");
        tokio::time::sleep(std::time::Duration::from_secs(3600)).await;
        return Ok(());
    }

    let intents = GatewayIntents::non_privileged()
        | GatewayIntents::MESSAGE_CONTENT
        | GatewayIntents::GUILD_VOICE_STATES
        | GatewayIntents::GUILD_MESSAGES;

    let mut client = Client::builder(token, intents)
        .event_handler(DiscordHandler {
            state: state.clone(),
        })
        .await
        .expect("Error creating Discord client");

    *state.discord_http.write().unwrap() = Some(client.http.clone());

    if let Err(e) = client.start().await {
        tracing::error!("Discord client error: {}", e);
    }

    Ok(())
}
