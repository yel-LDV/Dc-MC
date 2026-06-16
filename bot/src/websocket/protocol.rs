use serde::{Deserialize, Serialize};

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(tag = "type", content = "data")]
pub enum ServerMessage {
    PlayerChat { uuid: String, username: String, message: String, server: String },
    PlayerJoin { uuid: String, username: String, server: String },
    PlayerLeave { uuid: String, username: String, server: String },
    PlayerPosition { uuid: String, x: f64, y: f64, z: f64, world: String },
    LinkRequest { uuid: String, username: String },
    ConsoleResult { command: String, result: String },
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(tag = "type", content = "data")]
pub enum ClientMessage {
    DiscordMessage { channel: String, content: String, username: String, avatar_url: String },
    ExecuteSound { sound: String, target_uuid: String, volume: f32, pitch: f32 },
    ExecuteParticles { particle: String, x: f64, y: f64, z: f64, count: i32 },
    LinkSuccess { uuid: String, discord_id: String },
    VoiceChannelMove { uuid: String, channel_id: String },
    ExecuteCommand { command: String },
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct AuthData {
    #[serde(rename = "type")]
    pub msg_type: String,
    pub server_id: String,
    pub secret: String,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
#[serde(untagged)]
pub enum WsMessage {
    Auth(AuthData),
    Server(ServerMessage),
    Client(ClientMessage),
}
