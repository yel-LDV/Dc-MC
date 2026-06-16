use chrono::{DateTime, Utc};
use serde::{Deserialize, Serialize};

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct PlayerLink {
    pub discord_id: String,
    pub minecraft_uuid: String,
    pub minecraft_username: String,
    pub linked_at: DateTime<Utc>,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct BanEntry {
    pub id: i64,
    pub target_id: String,
    pub reason: String,
    pub banned_by: String,
    pub banned_at: DateTime<Utc>,
}
