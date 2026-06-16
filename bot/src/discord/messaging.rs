use serenity::all::*;

use serenity::http::Http;

pub const SUCCESS: u32 = 0x00ff00;
pub const ERROR: u32 = 0xff0000;
pub const INFO: u32 = 0x0000ff;
pub const WARNING: u32 = 0xffff00;

pub async fn send_embed(
    http: &Http,
    channel_id: u64,
    title: &str,
    description: &str,
    color: u32,
    fields: &[(&str, &str, bool)],
) -> anyhow::Result<Message> {
    let mut embed = CreateEmbed::new()
        .title(title)
        .description(description)
        .color(color);

    for (name, value, inline) in fields {
        embed = embed.field(*name, *value, *inline);
    }

    let builder = CreateMessage::new().embed(embed);
    let msg = ChannelId::new(channel_id).send_message(http, builder).await?;
    Ok(msg)
}

pub async fn send_simple_message(
    http: &Http,
    channel_id: u64,
    content: &str,
) -> anyhow::Result<Message> {
    let builder = CreateMessage::new().content(content);
    let msg = ChannelId::new(channel_id).send_message(http, builder).await?;
    Ok(msg)
}

pub async fn send_ephemeral_reply(
    interaction: &CommandInteraction,
    http: &Http,
    content: &str,
) -> anyhow::Result<()> {
    let builder = CreateInteractionResponse::Message(
        CreateInteractionResponseMessage::new().content(content).ephemeral(true),
    );
    interaction.create_response(http, builder).await?;
    Ok(())
}

pub async fn send_ephemeral_embed(
    interaction: &CommandInteraction,
    http: &Http,
    title: &str,
    description: &str,
    color: u32,
) -> anyhow::Result<()> {
    let embed = CreateEmbed::new()
        .title(title)
        .description(description)
        .color(color);

    let builder = CreateInteractionResponse::Message(
        CreateInteractionResponseMessage::new()
            .embed(embed)
            .ephemeral(true),
    );
    interaction.create_response(http, builder).await?;
    Ok(())
}

pub fn format_mc_codes(text: &str) -> String {
    let mut result = String::with_capacity(text.len());
    let chars: Vec<char> = text.chars().collect();
    let mut i = 0;
    while i < chars.len() {
        if chars[i] == '§' && i + 1 < chars.len() {
            match chars[i + 1] {
                '0' | '1' | '2' | '3' | '4' | '5' | '6' | '7'
                | '8' | '9' | 'a' | 'b' | 'c' | 'd' | 'e' | 'f'
                | 'k' | 'l' | 'm' | 'n' | 'o' | 'r' => {
                    i += 2;
                    continue;
                }
                _ => {
                    result.push(chars[i]);
                    i += 1;
                }
            }
        } else {
            result.push(chars[i]);
            i += 1;
        }
    }
    result
}
