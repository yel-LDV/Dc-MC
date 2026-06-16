use serde::{Deserialize, Serialize};
use std::path::Path;

#[derive(Debug, Deserialize, Serialize, Clone)]
pub struct Config {
    pub discord_token: String,
    pub websocket_port: u16,
    pub voice_default_range: f64,
    pub token_expiry_seconds: u64,
    pub language: String,
    pub shared_secret: String,
    pub guild_id: Option<u64>,
    pub chat_channel_id: Option<u64>,
    pub linking_channel_id: Option<u64>,
    pub voice_category_id: Option<u64>,
    pub console: ConsoleConfig,
    pub websocket: WebSocketConfig,
    pub timing: TimingConfig,
}

#[derive(Debug, Deserialize, Serialize, Clone)]
pub struct ConsoleConfig {
    pub log_level: String,
    pub log_file: String,
    pub logs_buffer_size: usize,
    pub ui_poll_interval_ms: u64,
}

#[derive(Debug, Deserialize, Serialize, Clone)]
pub struct WebSocketConfig {
    pub auth_timeout_secs: u64,
}

#[derive(Debug, Deserialize, Serialize, Clone)]
pub struct TimingConfig {
    pub discord_startup_delay_secs: u64,
    pub cleanup_interval_secs: u64,
}

impl Default for Config {
    fn default() -> Self {
        Self {
            discord_token: String::new(),
            websocket_port: 9000,
            voice_default_range: 30.0,
            token_expiry_seconds: 300,
            language: "en".to_string(),
            shared_secret: "change_me".to_string(),
            guild_id: None,
            chat_channel_id: None,
            linking_channel_id: None,
            voice_category_id: None,
            console: ConsoleConfig {
                log_level: "info".to_string(),
                log_file: "data/botmaster.log".to_string(),
                logs_buffer_size: 1000,
                ui_poll_interval_ms: 100,
            },
            websocket: WebSocketConfig {
                auth_timeout_secs: 10,
            },
            timing: TimingConfig {
                discord_startup_delay_secs: 1,
                cleanup_interval_secs: 30,
            },
        }
    }
}

impl Config {
    pub fn load() -> anyhow::Result<Self> {
        let path = Path::new("data/config.json");
        if !path.exists() {
            let default = Config::default();
            default.save()?;
            tracing::info!("Created default config at data/config.json");
            return Ok(default);
        }
        let content = std::fs::read_to_string(path)?;
        let config: Config = serde_json::from_str(&content)?;
        Ok(config)
    }

    pub fn save(&self) -> anyhow::Result<()> {
        let dir = Path::new("data");
        if !dir.exists() {
            std::fs::create_dir_all(dir)?;
        }
        let content = serde_json::to_string_pretty(self)?;
        std::fs::write("data/config.json", content)?;
        Ok(())
    }
}
