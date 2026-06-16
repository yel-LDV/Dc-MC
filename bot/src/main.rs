pub mod config;
pub mod i18n;
pub mod console;
pub mod discord;
pub mod websocket;
pub mod voice;
pub mod database;
pub mod linking;

pub use console::app::{LogEntry, LogLevel};

use std::sync::{Arc, RwLock, atomic::{AtomicBool, Ordering}};
use std::collections::VecDeque;
use config::Config;
use database::Database;
use linking::LinkManager;
use voice::manager::VoiceManager;
use websocket::server::{self as ws_server, Connections};
use serenity::http::Http;

pub struct AppState {
    pub config: RwLock<Config>,
    pub db: Arc<Database>,
    pub link_manager: RwLock<LinkManager>,
    pub voice_manager: RwLock<VoiceManager>,
    pub ws_connections: Connections,
    pub discord_http: RwLock<Option<Arc<Http>>>,
    pub logs: RwLock<VecDeque<LogEntry>>,
    pub shutdown: AtomicBool,
    pub i18n: RwLock<i18n::I18n>,
}

#[tokio::main]
async fn main() -> anyhow::Result<()> {
    let filter = tracing_subscriber::EnvFilter::try_from_default_env()
        .unwrap_or_else(|_| tracing_subscriber::EnvFilter::new("info"));

    tracing_subscriber::fmt()
        .with_env_filter(filter)
        .with_target(true)
        .init();

    std::fs::create_dir_all("data")?;

    let config = Config::load()?;
    let lang = config.language.clone();

    let i18n = i18n::I18n::new(&lang);
    let db = Arc::new(Database::new("data/botmaster.db").await?);
    db.migrate().await?;

    let link_manager = LinkManager::new(db.clone(), config.token_expiry_seconds);
    let voice_manager = VoiceManager::new(config.voice_default_range);

    let logs_buffer_size = config.console.logs_buffer_size;
    let state = Arc::new(AppState {
        config: RwLock::new(config),
        db,
        link_manager: RwLock::new(link_manager),
        voice_manager: RwLock::new(voice_manager),
        ws_connections: Arc::new(RwLock::new(std::collections::HashMap::new())),
        discord_http: RwLock::new(None),
        logs: RwLock::new(VecDeque::with_capacity(logs_buffer_size)),
        shutdown: AtomicBool::new(false),
        i18n: RwLock::new(i18n),
    });

    tokio::spawn({
        let state = state.clone();
        async move {
            if let Err(e) = ws_server::start(state).await {
                tracing::error!("WebSocket server error: {}", e);
            }
        }
    });

    tokio::spawn({
        let state = state.clone();
        async move {
            let delay = state.config.read().unwrap().timing.discord_startup_delay_secs;
            tokio::time::sleep(std::time::Duration::from_secs(delay)).await;
            if let Err(e) = discord::client::start(state).await {
                tracing::error!("Discord client error: {}", e);
            }
        }
    });

    tokio::spawn({
        let state = state.clone();
        async move {
            loop {
                let interval = state.config.read().unwrap().timing.cleanup_interval_secs;
                tokio::time::sleep(std::time::Duration::from_secs(interval)).await;
                if state.shutdown.load(Ordering::SeqCst) {
                    break;
                }
                state.link_manager.read().unwrap().cleanup_expired();
            }
        }
    });

    tracing::info!("botMaster v{} starting...", env!("CARGO_PKG_VERSION"));
    let result = console::app::run_tui(state.clone());

    state.shutdown.store(true, Ordering::SeqCst);
    tracing::info!("Shutdown complete.");
    result
}
