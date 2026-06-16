pub mod token;

use crate::database::Database;
use crate::database::models::PlayerLink;
use crate::database::links;
use std::collections::HashMap;
use std::sync::RwLock;
use std::sync::Arc;
use std::time::Instant;

#[derive(Debug, Clone)]
pub struct PendingLink {
    pub token: String,
    pub minecraft_uuid: String,
    pub minecraft_username: String,
    pub created_at: Instant,
    pub used: bool,
}

#[derive(Debug)]
pub enum LinkResult {
    Linked { discord_id: String, minecraft_username: String },
    AlreadyLinked,
}

#[derive(Debug, thiserror::Error)]
pub enum LinkingError {
    #[error("Token not found")]
    TokenNotFound,
    #[error("Token expired")]
    TokenExpired,
    #[error("Already linked")]
    AlreadyLinked,
    #[error("Database error: {0}")]
    Database(String),
}

pub struct LinkManager {
    db: Arc<Database>,
    pending_tokens: RwLock<HashMap<String, PendingLink>>,
    token_expiry: std::time::Duration,
}

impl LinkManager {
    pub fn new(db: Arc<Database>, token_expiry_secs: u64) -> Self {
        Self {
            db,
            pending_tokens: RwLock::new(HashMap::new()),
            token_expiry: std::time::Duration::from_secs(token_expiry_secs),
        }
    }

    pub fn create_token(&self, uuid: &str, username: &str) -> String {
        let t = token::generate();
        let pending = PendingLink {
            token: t.clone(),
            minecraft_uuid: uuid.to_string(),
            minecraft_username: username.to_string(),
            created_at: Instant::now(),
            used: false,
        };
        self.pending_tokens.write().unwrap().insert(t.clone(), pending);
        t
    }

    pub fn verify_and_link(&self, token_str: &str, discord_id: &str) -> Result<LinkResult, LinkingError> {
        let pending_data;
        let token_str_owned;

        {
            let mut tokens = self.pending_tokens.write().unwrap();
            let pending = tokens.get_mut(token_str).ok_or(LinkingError::TokenNotFound)?;

            if pending.created_at.elapsed() > self.token_expiry {
                tokens.remove(token_str);
                return Err(LinkingError::TokenExpired);
            }

            if pending.used {
                tokens.remove(token_str);
                return Err(LinkingError::TokenNotFound);
            }

            pending.used = true;
            pending_data = (
                pending.minecraft_uuid.clone(),
                pending.minecraft_username.clone(),
            );
            token_str_owned = token_str.to_string();
        }

        let rt = tokio::runtime::Handle::current();

        let pool = self.db.pool().clone();
        let discord_id_owned = discord_id.to_string();
        let pending_uuid = pending_data.0.clone();
        let pending_username = pending_data.1.clone();

        let existing = rt.block_on(links::get_link_by_discord(&pool, &discord_id_owned));
        if existing.is_some() {
            return Err(LinkingError::AlreadyLinked);
        }

        let mc_existing = rt.block_on(links::get_link_by_minecraft(&pool, &pending_uuid));
        if mc_existing.is_some() {
            return Err(LinkingError::AlreadyLinked);
        }

        let link = PlayerLink {
            discord_id: discord_id_owned.clone(),
            minecraft_uuid: pending_uuid.clone(),
            minecraft_username: pending_username.clone(),
            linked_at: chrono::Utc::now(),
        };

        rt.block_on(links::create_link(&pool, &link))
            .map_err(|e| LinkingError::Database(e.to_string()))?;

        {
            let mut tokens = self.pending_tokens.write().unwrap();
            tokens.remove(&token_str_owned);
        }

        Ok(LinkResult::Linked {
            discord_id: discord_id_owned,
            minecraft_username: pending_username,
        })
    }

    pub fn unlink(&self, discord_id: &str) -> Result<(), LinkingError> {
        let rt = tokio::runtime::Handle::current();
        let pool = self.db.pool().clone();
        let discord_id_owned = discord_id.to_string();
        rt.block_on(links::delete_link(&pool, &discord_id_owned))
            .map_err(|e| LinkingError::Database(e.to_string()))
    }

    pub fn get_link_by_discord(&self, discord_id: &str) -> Option<PlayerLink> {
        let rt = tokio::runtime::Handle::current();
        let pool = self.db.pool().clone();
        let discord_id_owned = discord_id.to_string();
        rt.block_on(links::get_link_by_discord(&pool, &discord_id_owned))
    }

    pub fn get_link_by_minecraft(&self, uuid: &str) -> Option<PlayerLink> {
        let rt = tokio::runtime::Handle::current();
        let pool = self.db.pool().clone();
        let uuid_owned = uuid.to_string();
        rt.block_on(links::get_link_by_minecraft(&pool, &uuid_owned))
    }

    pub fn cleanup_expired(&self) {
        let mut tokens = self.pending_tokens.write().unwrap();
        tokens.retain(|_, v| v.created_at.elapsed() < self.token_expiry && !v.used);
    }
}
