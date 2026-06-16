package com.botmaster.websocket;

import com.botmaster.common.Protocol.ServerMessage;

/**
 * Protocol message types and helper methods for WebSocket communication.
 * Re-exports common protocol types and adds plugin-specific wrappers.
 */
public final class Protocol {

    // Server -> Client message types (Plugin -> Bot)
    public static final String TYPE_PLAYER_CHAT = com.botmaster.common.Protocol.TYPE_PLAYER_CHAT;
    public static final String TYPE_PLAYER_JOIN = com.botmaster.common.Protocol.TYPE_PLAYER_JOIN;
    public static final String TYPE_PLAYER_LEAVE = com.botmaster.common.Protocol.TYPE_PLAYER_LEAVE;
    public static final String TYPE_PLAYER_POSITION = com.botmaster.common.Protocol.TYPE_PLAYER_POSITION;
    public static final String TYPE_LINK_REQUEST = com.botmaster.common.Protocol.TYPE_LINK_REQUEST;
    public static final String TYPE_CONSOLE_RESULT = com.botmaster.common.Protocol.TYPE_CONSOLE_RESULT;
    public static final String TYPE_HEARTBEAT = com.botmaster.common.Protocol.TYPE_HEARTBEAT;
    public static final String TYPE_LINK_UNLINK = com.botmaster.common.Protocol.TYPE_LINK_UNLINK;
    public static final String TYPE_AUTH = com.botmaster.common.Protocol.TYPE_AUTH;

    // Client -> Server message types (Bot -> Plugin)
    public static final String TYPE_DISCORD_MESSAGE = com.botmaster.common.Protocol.TYPE_DISCORD_MESSAGE;
    public static final String TYPE_EXECUTE_SOUND = com.botmaster.common.Protocol.TYPE_EXECUTE_SOUND;
    public static final String TYPE_EXECUTE_PARTICLES = com.botmaster.common.Protocol.TYPE_EXECUTE_PARTICLES;
    public static final String TYPE_LINK_SUCCESS = com.botmaster.common.Protocol.TYPE_LINK_SUCCESS;
    public static final String TYPE_VOICE_CHANNEL_MOVE = com.botmaster.common.Protocol.TYPE_VOICE_CHANNEL_MOVE;
    public static final String TYPE_EXECUTE_COMMAND = com.botmaster.common.Protocol.TYPE_EXECUTE_COMMAND;
    public static final String TYPE_HEARTBEAT_ACK = com.botmaster.common.Protocol.TYPE_HEARTBEAT_ACK;

    private Protocol() {
    }

    public static ServerMessage<?> createMessage(String type, Object data) {
        return new ServerMessage<>(type, data);
    }
}
