use std::collections::HashMap;
use std::sync::Arc;
use std::sync::RwLock;
use tokio::net::TcpListener;
use tokio_tungstenite::{accept_async, tungstenite::Message};
use futures_util::{SinkExt, StreamExt};

use crate::AppState;
use crate::websocket::protocol::*;
use crate::websocket::handler;

pub type Connections = Arc<RwLock<HashMap<String, WsConnection>>>;

pub struct WsConnection {
    pub server_id: String,
    pub sender: tokio::sync::mpsc::UnboundedSender<Message>,
}

impl WsConnection {
    pub fn send(&self, msg: &ClientMessage) -> Result<(), anyhow::Error> {
        let ws_msg = WsMessage::Client(msg.clone());
        let text = serde_json::to_string(&ws_msg)?;
        self.sender.send(Message::Text(text))?;
        Ok(())
    }

    pub fn send_raw(&self, text: &str) -> Result<(), anyhow::Error> {
        self.sender.send(Message::Text(text.to_string()))?;
        Ok(())
    }
}

pub async fn broadcast(state: &AppState, msg: &ClientMessage) {
    let text = serde_json::to_string(&WsMessage::Client(msg.clone())).unwrap_or_default();
    let conns = state.ws_connections.read().unwrap();
    for conn in conns.values() {
        let _ = conn.send_raw(&text);
    }
}

pub async fn broadcast_to_server(state: &AppState, server_id: &str, msg: &ClientMessage) {
    let text = serde_json::to_string(&WsMessage::Client(msg.clone())).unwrap_or_default();
    let conns = state.ws_connections.read().unwrap();
    if let Some(conn) = conns.get(server_id) {
        let _ = conn.send_raw(&text);
    }
}

pub async fn start(state: Arc<AppState>) -> Result<(), anyhow::Error> {
    let port = state.config.read().unwrap().websocket_port;
    let addr = format!("0.0.0.0:{}", port);
    let listener = TcpListener::bind(&addr).await?;
    tracing::info!("WebSocket server listening on {}", addr);

    loop {
        let (stream, peer) = listener.accept().await?;
        let state = state.clone();

        tokio::spawn(async move {
            if let Err(e) = handle_connection(stream, state).await {
                tracing::error!("Connection error from {}: {}", peer, e);
            }
        });
    }
}

async fn handle_connection(
    stream: tokio::net::TcpStream,
    state: Arc<AppState>,
) -> Result<(), anyhow::Error> {
    let ws_stream = accept_async(stream).await?;
    let (mut write, mut read) = ws_stream.split();

    let auth_timeout = state.config.read().unwrap().websocket.auth_timeout_secs;
    let auth_msg = tokio::time::timeout(
        std::time::Duration::from_secs(auth_timeout),
        read.next(),
    ).await;

    let auth_text = match auth_msg {
        Ok(Some(Ok(Message::Text(t)))) => t,
        Ok(Some(Ok(Message::Binary(_)))) => {
            tracing::warn!("Expected text message for auth");
            return Ok(());
        }
        _ => {
            tracing::warn!("Auth timeout or connection closed");
            return Ok(());
        }
    };

    let auth: AuthData = match serde_json::from_str(&auth_text) {
        Ok(a) => a,
        Err(e) => {
            tracing::warn!("Invalid auth message: {}", e);
            let _ = write.send(Message::Text(r#"{"error":"invalid_auth"}"#.into())).await;
            return Ok(());
        }
    };

    let secret = state.config.read().unwrap().shared_secret.clone();
    if auth.msg_type != "auth" || auth.secret != secret {
        tracing::warn!("Authentication failed - bad secret or type");
        let _ = write.send(Message::Text(r#"{"error":"auth_failed"}"#.into())).await;
        return Ok(());
    }

    let server_id = auth.server_id.clone();
    let (tx, mut rx) = tokio::sync::mpsc::unbounded_channel::<Message>();

    {
        let mut conns = state.ws_connections.write().unwrap();
        conns.insert(server_id.clone(), WsConnection {
            server_id: server_id.clone(),
            sender: tx,
        });
        tracing::info!("Server '{}' connected ({} total)", server_id, conns.len());
    }

    let write_handle = tokio::spawn(async move {
        while let Some(msg) = rx.recv().await {
            if write.send(msg).await.is_err() {
                break;
            }
        }
    });

    while let Some(msg_result) = read.next().await {
        match msg_result {
            Ok(Message::Text(text)) => {
                if let Ok(ws_msg) = serde_json::from_str::<WsMessage>(&text) {
                    match ws_msg {
                        WsMessage::Server(server_msg) => {
                            handler::handle_incoming(state.clone(), server_msg, &server_id).await;
                        }
                        WsMessage::Client(_) => {
                            tracing::warn!("Received ClientMessage from server, ignoring");
                        }
                        WsMessage::Auth(_) => {
                            tracing::warn!("Unexpected re-auth, ignoring");
                        }
                    }
                }
            }
            Ok(Message::Close(_)) => break,
            Ok(Message::Binary(_)) => {}
            Err(e) => {
                tracing::error!("WebSocket error on '{}': {}", server_id, e);
                break;
            }
            _ => {}
        }
    }

    write_handle.abort();
    {
        let mut conns = state.ws_connections.write().unwrap();
        conns.remove(&server_id);
        tracing::info!("Server '{}' disconnected ({} remaining)", server_id, conns.len());
    }

    Ok(())
}
