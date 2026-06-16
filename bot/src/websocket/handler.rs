use std::sync::Arc;
use crate::AppState;
use crate::websocket::protocol::*;
use crate::discord::messaging;
use chrono::Utc;

fn sanitize_minecraft_username(username: &str) -> String {
    username
        .replace('\\', "\\\\")
        .replace('"', "\\\"")
        .replace('{', "\\{")
        .replace('}', "\\}")
}

pub async fn handle_incoming(state: Arc<AppState>, msg: ServerMessage, server_id: &str) {
    match msg {
        ServerMessage::PlayerChat { uuid, username, message, server } => {
            handle_player_chat(state, uuid, username, message, server).await;
        }
        ServerMessage::PlayerJoin { uuid, username, server } => {
            handle_player_join(state, uuid, username, server).await;
        }
        ServerMessage::PlayerLeave { uuid, username, server } => {
            handle_player_leave(state, uuid, username, server).await;
        }
        ServerMessage::PlayerPosition { uuid, x, y, z, world } => {
            handle_player_position(state, uuid, x, y, z, world).await;
        }
        ServerMessage::LinkRequest { uuid, username } => {
            handle_link_request(state, uuid, username, server_id).await;
        }
        ServerMessage::ConsoleResult { command, result } => {
            handle_console_result(state, command, result).await;
        }
    }
}

async fn handle_player_chat(state: Arc<AppState>, _uuid: String, username: String, message: String, server: String) {
    let (formatted, channel_id, http_arc) = {
        let i18n = state.i18n.read().unwrap();
        let config = state.config.read().unwrap();
        let formatted = i18n.t_with_args("discord_message_format", &[
            ("username", &username),
            ("message", &message),
        ]);
        let channel_id = config.chat_channel_id;
        let http_arc = state.discord_http.read().unwrap().clone();
        (formatted, channel_id, http_arc)
    };

    tracing::info!("[Chat][{}] <{}> {}", server, username, message);

    if let Some(cid) = channel_id {
        if let Some(http) = http_arc {
            let _ = messaging::send_simple_message(&http, cid, &formatted).await;
        }
    }
}

async fn handle_player_join(state: Arc<AppState>, _uuid: String, username: String, server: String) {
    let (msg, channel_id, http_arc) = {
        let i18n = state.i18n.read().unwrap();
        let config = state.config.read().unwrap();
        let msg = i18n.t_with_args("player_online", &[("username", &username), ("server", &server)]);
        let channel_id = config.chat_channel_id;
        let http_arc = state.discord_http.read().unwrap().clone();
        (msg, channel_id, http_arc)
    };

    tracing::info!("{}", msg);

    if let Some(cid) = channel_id {
        if let Some(http) = http_arc {
            let _ = messaging::send_embed(&http, cid, &username, &msg, messaging::SUCCESS, &[]).await;
        }
    }
}

async fn handle_player_leave(state: Arc<AppState>, _uuid: String, username: String, server: String) {
    let (msg, channel_id, http_arc) = {
        let i18n = state.i18n.read().unwrap();
        let config = state.config.read().unwrap();
        let msg = i18n.t_with_args("player_offline", &[("username", &username), ("server", &server)]);
        let channel_id = config.chat_channel_id;
        let http_arc = state.discord_http.read().unwrap().clone();
        (msg, channel_id, http_arc)
    };

    tracing::info!("{}", msg);

    if let Some(cid) = channel_id {
        if let Some(http) = http_arc {
            let _ = messaging::send_embed(&http, cid, &username, &msg, messaging::WARNING, &[]).await;
        }
    }

    state.voice_manager.write().unwrap().remove_player(&_uuid);
}

async fn handle_player_position(state: Arc<AppState>, uuid: String, x: f64, y: f64, z: f64, _world: String) {
    state.voice_manager.write().unwrap().update_position(uuid, x, y, z);
}

async fn handle_link_request(state: Arc<AppState>, uuid: String, username: String, server_id: &str) {
    let (token, msg) = {
        let link_manager = state.link_manager.read().unwrap();
        let token = link_manager.create_token(&uuid, &username);
        let i18n = state.i18n.read().unwrap();
        let msg = i18n.t_with_args("linking_start", &[("token", &token)]);
        (token, msg)
    };

    tracing::info!("Link token generated for {}: {}", username, token);

    let conns = state.ws_connections.read().unwrap();
    if let Some(conn) = conns.get(server_id) {
        let safe_username = sanitize_minecraft_username(&username);
        let cmd = ClientMessage::ExecuteCommand {
            command: format!("tellraw {} {{\"text\":\"{}\"}}", safe_username, msg),
        };
        let _ = conn.send(&cmd);
    }
}

async fn handle_console_result(state: Arc<AppState>, command: String, result: String) {
    let entry = crate::LogEntry {
        timestamp: Utc::now(),
        level: crate::LogLevel::Info,
        message: format!("[Console] {} => {}", command, result),
        target: "console".to_string(),
    };
    let max_logs = state.config.read().unwrap().console.logs_buffer_size;
    let mut logs = state.logs.write().unwrap();
    logs.push_back(entry);
    while logs.len() > max_logs {
        logs.pop_front();
    }
    tracing::info!("Console command '{}' result: {}", command, result);
}
