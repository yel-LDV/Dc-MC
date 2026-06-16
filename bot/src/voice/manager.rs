use std::collections::HashMap;
use crate::voice::proximity::PlayerPosition;
use serenity::all::*;
use serenity::http::Http;
use serenity::builder::CreateChannel;

pub struct VoiceManager {
    pub default_range: f64,
    pub players: HashMap<String, PlayerPosition>,
    pub player_channels: HashMap<String, String>,
    pub active_channel_ids: Vec<String>,
}

impl VoiceManager {
    pub fn new(default_range: f64) -> Self {
        Self {
            default_range,
            players: HashMap::new(),
            player_channels: HashMap::new(),
            active_channel_ids: Vec::new(),
        }
    }

    pub fn update_position(&mut self, uuid: String, x: f64, y: f64, z: f64) {
        self.players.insert(uuid.clone(), PlayerPosition { uuid, x, y, z });
    }

    pub fn remove_player(&mut self, uuid: &str) {
        self.players.remove(uuid);
        self.player_channels.remove(uuid);
    }

    pub fn get_all_players(&self) -> Vec<String> {
        self.players.keys().cloned().collect()
    }

    pub fn get_player_channel(&self, uuid: &str) -> Option<&str> {
        self.player_channels.get(uuid).map(|s| s.as_str())
    }

    pub fn set_player_channel(&mut self, uuid: &str, channel_id: &str) {
        self.player_channels.insert(uuid.to_string(), channel_id.to_string());
    }

    pub fn connected_servers(&self) -> Vec<String> {
        let mut seen = Vec::new();
        self.players.keys().for_each(|u| {
            let s = format!("server:{}", &u[..8]);
            if !seen.contains(&s) {
                seen.push(s);
            }
        });
        seen
    }

    pub async fn create_voice_channel(
        http: &Http,
        guild_id: u64,
        category_id: Option<u64>,
        name: &str,
    ) -> anyhow::Result<ChannelId> {
        let mut builder = CreateChannel::new(name).kind(ChannelType::Voice);
        if let Some(cat) = category_id {
            builder = builder.category(ChannelId::new(cat));
        }
        let channel = GuildId::new(guild_id).create_channel(http, builder).await?;
        Ok(channel.id)
    }

    pub async fn delete_voice_channel(http: &Http, channel_id: u64) -> anyhow::Result<()> {
        ChannelId::new(channel_id).delete(http).await?;
        Ok(())
    }

    pub async fn move_member(
        http: &Http,
        guild_id: u64,
        user_id: u64,
        channel_id: u64,
    ) -> anyhow::Result<()> {
        GuildId::new(guild_id)
            .move_member(http, UserId::new(user_id), ChannelId::new(channel_id))
            .await?;
        Ok(())
    }
}
