use std::sync::Arc;
use std::sync::atomic::Ordering;
use clap::Parser;
use crate::AppState;

#[derive(Parser, Debug)]
#[command(name = "botmaster")]
pub enum ConsoleCommand {
    Say {
        message: String,
    },
    Servers,
    Players,
    Ban {
        target: String,
        reason: String,
    },
    Unban {
        target: String,
    },
    Bans,
    Voice {
        #[command(subcommand)]
        action: VoiceAction,
    },
    Reload,
    Stop {
        #[arg(long)]
        force: bool,
    },
}

#[derive(Parser, Debug)]
pub enum VoiceAction {
    Status,
    Cleanup,
}

pub struct CommandExecutor {
    pub state: Arc<AppState>,
}

impl CommandExecutor {
    pub fn new(state: Arc<AppState>) -> Self {
        Self { state }
    }

    pub fn execute(&self, input: &str) -> Result<String, String> {
        let trimmed = input.trim();
        if trimmed.is_empty() {
            return Ok(String::new());
        }

        let args: Vec<&str> = trimmed.split_whitespace().collect();
        if args.is_empty() {
            return Ok(String::new());
        }

        match args[0] {
            "say" => {
                if args.len() < 2 {
                    return Err("Usage: say <message>".to_string());
                }
                let message = args[1..].join(" ");
                self.exec_say(&message)
            }
            "servers" => self.exec_servers(),
            "players" => self.exec_players(),
            "ban" => {
                if args.len() < 3 {
                    return Err("Usage: ban <target> <reason>".to_string());
                }
                self.exec_ban(args[1], &args[2..].join(" "))
            }
            "unban" => {
                if args.len() < 2 {
                    return Err("Usage: unban <target>".to_string());
                }
                self.exec_unban(args[1])
            }
            "bans" => self.exec_bans(),
            "voice" => {
                if args.len() < 2 {
                    return Err("Usage: voice <status|cleanup>".to_string());
                }
                match args[1] {
                    "status" => self.exec_voice_status(),
                    "cleanup" => self.exec_voice_cleanup(),
                    _ => Err("Unknown voice action. Use: status, cleanup".to_string()),
                }
            }
            "reload" => self.exec_reload(),
            "stop" => {
                let force = args.len() > 1 && args[1] == "--force";
                self.exec_stop(force)
            }
            _ => {
                let i18n = self.state.i18n.read().unwrap();
                let msg = i18n.t("command_not_found");
                Err(msg)
            }
        }
    }

    pub fn get_suggestions(input: &str) -> Vec<String> {
        let commands = vec![
            "say", "servers", "players", "ban", "unban",
            "bans", "voice", "voice status", "voice cleanup",
            "reload", "stop", "stop --force",
        ];

        if input.is_empty() {
            return commands.into_iter().map(String::from).collect();
        }

        commands
            .into_iter()
            .filter(|c| c.starts_with(input))
            .map(String::from)
            .collect()
    }

    fn exec_say(&self, message: &str) -> Result<String, String> {
        let msg = crate::websocket::protocol::ClientMessage::ExecuteCommand {
            command: format!("say [Bot] {}", message),
        };
        let rt = tokio::runtime::Handle::current();
        rt.block_on(crate::websocket::server::broadcast(&self.state, &msg));
        Ok(format!("Broadcasted: {}", message))
    }

    fn exec_servers(&self) -> Result<String, String> {
        let conns = self.state.ws_connections.read().unwrap();
        if conns.is_empty() {
            return Ok("No servers connected.".to_string());
        }
        let mut result = String::from("Connected servers:\n");
        for sid in conns.keys() {
            result.push_str(&format!("  - {}\n", sid));
        }
        Ok(result)
    }

    fn exec_players(&self) -> Result<String, String> {
        let players = {
            let vm = self.state.voice_manager.read().unwrap();
            vm.get_all_players()
        };

        if players.is_empty() {
            return Ok("No players online.".to_string());
        }
        let mut result = format!("Online players ({}):\n", players.len());
        for p in &players {
            result.push_str(&format!("  - {}\n", p));
        }
        Ok(result)
    }

    fn exec_ban(&self, target: &str, reason: &str) -> Result<String, String> {
        let db = &self.state.db;
        let rt = tokio::runtime::Handle::current();
        let ban = crate::database::models::BanEntry {
            id: 0,
            target_id: target.to_string(),
            reason: reason.to_string(),
            banned_by: "console".to_string(),
            banned_at: chrono::Utc::now(),
        };
        rt.block_on(crate::database::bans::create_ban(db.pool(), &ban))
            .map_err(|e| format!("Ban error: {}", e))?;

        let i18n = self.state.i18n.read().unwrap();
        let msg = i18n.t("ban_success");
        Ok(msg)
    }

    fn exec_unban(&self, target: &str) -> Result<String, String> {
        let db = &self.state.db;
        let rt = tokio::runtime::Handle::current();
        rt.block_on(crate::database::bans::delete_ban(db.pool(), target))
            .map_err(|e| format!("Unban error: {}", e))?;

        let i18n = self.state.i18n.read().unwrap();
        let msg = i18n.t("unban_success");
        Ok(msg)
    }

    fn exec_bans(&self) -> Result<String, String> {
        let db = &self.state.db;
        let rt = tokio::runtime::Handle::current();
        let bans = rt.block_on(crate::database::bans::get_all_bans(db.pool()));

        if bans.is_empty() {
            return Ok("No bans.".to_string());
        }

        let mut result = format!("Bans ({}):\n", bans.len());
        for b in &bans {
            result.push_str(&format!(
                "  #{} | {} | {} | {}\n",
                b.id, b.target_id, b.reason, b.banned_at.format("%Y-%m-%d")
            ));
        }
        Ok(result)
    }

    fn exec_voice_status(&self) -> Result<String, String> {
        let vm = self.state.voice_manager.read().unwrap();
        let players = vm.get_all_players().len();
        let channels = vm.active_channel_ids.len();
        Ok(format!("Voice: {} players, {} active channels", players, channels))
    }

    fn exec_voice_cleanup(&self) -> Result<String, String> {
        let mut vm = self.state.voice_manager.write().unwrap();
        vm.active_channel_ids.clear();
        vm.player_channels.clear();
        Ok("Voice channels cleaned up.".to_string())
    }

    fn exec_reload(&self) -> Result<String, String> {
        match crate::config::Config::load() {
            Ok(config) => {
                *self.state.config.write().unwrap() = config;
                let i18n = self.state.i18n.read().unwrap();
                let msg = i18n.t("reload_success");
                tracing::info!("Configuration reloaded");
                Ok(msg)
            }
            Err(e) => Err(format!("Reload error: {}", e)),
        }
    }

    fn exec_stop(&self, force: bool) -> Result<String, String> {
        if !force {
            let i18n = self.state.i18n.read().unwrap();
            let msg = i18n.t("stop_confirmation");
            return Ok(msg);
        }
        self.state.shutdown.store(true, Ordering::SeqCst);
        let i18n = self.state.i18n.read().unwrap();
        let msg = i18n.t("stop_shutdown");
        Ok(msg)
    }
}
