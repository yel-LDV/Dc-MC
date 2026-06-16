package com.botmaster.common;

public final class Protocol {

    // Server -> Client (Plugin -> Bot)
    public static final String TYPE_PLAYER_CHAT = "PlayerChat";
    public static final String TYPE_PLAYER_JOIN = "PlayerJoin";
    public static final String TYPE_PLAYER_LEAVE = "PlayerLeave";
    public static final String TYPE_PLAYER_POSITION = "PlayerPosition";
    public static final String TYPE_LINK_REQUEST = "LinkRequest";
    public static final String TYPE_CONSOLE_RESULT = "ConsoleResult";
    public static final String TYPE_HEARTBEAT = "Heartbeat";
    public static final String TYPE_LINK_UNLINK = "LinkUnlink";
    public static final String TYPE_AUTH = "Auth";

    // Client -> Server (Bot -> Plugin)
    public static final String TYPE_DISCORD_MESSAGE = "DiscordMessage";
    public static final String TYPE_EXECUTE_SOUND = "ExecuteSound";
    public static final String TYPE_EXECUTE_PARTICLES = "ExecuteParticles";
    public static final String TYPE_LINK_SUCCESS = "LinkSuccess";
    public static final String TYPE_VOICE_CHANNEL_MOVE = "VoiceChannelMove";
    public static final String TYPE_EXECUTE_COMMAND = "ExecuteCommand";
    public static final String TYPE_HEARTBEAT_ACK = "HeartbeatAck";

    private Protocol() {
    }

    public static class ServerMessage<T> {
        private String type;
        private T data;

        public ServerMessage() {
        }

        public ServerMessage(String type, T data) {
            this.type = type;
            this.data = data;
        }

        public String getType() {
            return type;
        }

        public void setType(String type) {
            this.type = type;
        }

        public T getData() {
            return data;
        }

        public void setData(T data) {
            this.data = data;
        }
    }

    public static class ClientMessage<T> {
        private String type;
        private T data;

        public ClientMessage() {
        }

        public ClientMessage(String type, T data) {
            this.type = type;
            this.data = data;
        }

        public String getType() {
            return type;
        }

        public void setType(String type) {
            this.type = type;
        }

        public T getData() {
            return data;
        }

        public void setData(T data) {
            this.data = data;
        }
    }

    public static class AuthData {
        private String token;

        public AuthData() {
        }

        public AuthData(String token) {
            this.token = token;
        }

        public String getToken() {
            return token;
        }

        public void setToken(String token) {
            this.token = token;
        }
    }

    public static class PlayerChatData {
        private String username;
        private String uuid;
        private String message;
        private String serverName;
        private String prefix;

        public PlayerChatData() {
        }

        public PlayerChatData(String username, String uuid, String message, String serverName, String prefix) {
            this.username = username;
            this.uuid = uuid;
            this.message = message;
            this.serverName = serverName;
            this.prefix = prefix;
        }

        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }
        public String getUuid() { return uuid; }
        public void setUuid(String uuid) { this.uuid = uuid; }
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
        public String getServerName() { return serverName; }
        public void setServerName(String serverName) { this.serverName = serverName; }
        public String getPrefix() { return prefix; }
        public void setPrefix(String prefix) { this.prefix = prefix; }
    }

    public static class PlayerJoinData {
        private String username;
        private String uuid;
        private String serverName;

        public PlayerJoinData() {
        }

        public PlayerJoinData(String username, String uuid, String serverName) {
            this.username = username;
            this.uuid = uuid;
            this.serverName = serverName;
        }

        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }
        public String getUuid() { return uuid; }
        public void setUuid(String uuid) { this.uuid = uuid; }
        public String getServerName() { return serverName; }
        public void setServerName(String serverName) { this.serverName = serverName; }
    }

    public static class PlayerLeaveData {
        private String username;
        private String uuid;

        public PlayerLeaveData() {
        }

        public PlayerLeaveData(String username, String uuid) {
            this.username = username;
            this.uuid = uuid;
        }

        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }
        public String getUuid() { return uuid; }
        public void setUuid(String uuid) { this.uuid = uuid; }
    }

    public static class PlayerPositionData {
        private String uuid;
        private double x;
        private double y;
        private double z;
        private float yaw;
        private float pitch;
        private String world;

        public PlayerPositionData() {
        }

        public PlayerPositionData(String uuid, double x, double y, double z, float yaw, float pitch, String world) {
            this.uuid = uuid;
            this.x = x;
            this.y = y;
            this.z = z;
            this.yaw = yaw;
            this.pitch = pitch;
            this.world = world;
        }

        public String getUuid() { return uuid; }
        public void setUuid(String uuid) { this.uuid = uuid; }
        public double getX() { return x; }
        public void setX(double x) { this.x = x; }
        public double getY() { return y; }
        public void setY(double y) { this.y = y; }
        public double getZ() { return z; }
        public void setZ(double z) { this.z = z; }
        public float getYaw() { return yaw; }
        public void setYaw(float yaw) { this.yaw = yaw; }
        public float getPitch() { return pitch; }
        public void setPitch(float pitch) { this.pitch = pitch; }
        public String getWorld() { return world; }
        public void setWorld(String world) { this.world = world; }
    }

    public static class LinkRequestData {
        private String token;
        private String uuid;
        private String username;

        public LinkRequestData() {
        }

        public LinkRequestData(String token, String uuid, String username) {
            this.token = token;
            this.uuid = uuid;
            this.username = username;
        }

        public String getToken() { return token; }
        public void setToken(String token) { this.token = token; }
        public String getUuid() { return uuid; }
        public void setUuid(String uuid) { this.uuid = uuid; }
        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }
    }

    public static class LinkUnlinkData {
        private String uuid;
        private String discordId;

        public LinkUnlinkData() {
        }

        public LinkUnlinkData(String uuid, String discordId) {
            this.uuid = uuid;
            this.discordId = discordId;
        }

        public String getUuid() { return uuid; }
        public void setUuid(String uuid) { this.uuid = uuid; }
        public String getDiscordId() { return discordId; }
        public void setDiscordId(String discordId) { this.discordId = discordId; }
    }

    public static class ExecuteSoundData {
        private String uuid;
        private String sound;
        private float volume;
        private float pitch;

        public ExecuteSoundData() {
        }

        public ExecuteSoundData(String uuid, String sound, float volume, float pitch) {
            this.uuid = uuid;
            this.sound = sound;
            this.volume = volume;
            this.pitch = pitch;
        }

        public String getUuid() { return uuid; }
        public void setUuid(String uuid) { this.uuid = uuid; }
        public String getSound() { return sound; }
        public void setSound(String sound) { this.sound = sound; }
        public float getVolume() { return volume; }
        public void setVolume(float volume) { this.volume = volume; }
        public float getPitch() { return pitch; }
        public void setPitch(float pitch) { this.pitch = pitch; }
    }

    public static class ExecuteParticlesData {
        private String uuid;
        private String particle;
        private int count;
        private double offsetX;
        private double offsetY;
        private double offsetZ;
        private double speed;

        public ExecuteParticlesData() {
        }

        public ExecuteParticlesData(String uuid, String particle, int count, double offsetX, double offsetY, double offsetZ, double speed) {
            this.uuid = uuid;
            this.particle = particle;
            this.count = count;
            this.offsetX = offsetX;
            this.offsetY = offsetY;
            this.offsetZ = offsetZ;
            this.speed = speed;
        }

        public String getUuid() { return uuid; }
        public void setUuid(String uuid) { this.uuid = uuid; }
        public String getParticle() { return particle; }
        public void setParticle(String particle) { this.particle = particle; }
        public int getCount() { return count; }
        public void setCount(int count) { this.count = count; }
        public double getOffsetX() { return offsetX; }
        public void setOffsetX(double offsetX) { this.offsetX = offsetX; }
        public double getOffsetY() { return offsetY; }
        public void setOffsetY(double offsetY) { this.offsetY = offsetY; }
        public double getOffsetZ() { return offsetZ; }
        public void setOffsetZ(double offsetZ) { this.offsetZ = offsetZ; }
        public double getSpeed() { return speed; }
        public void setSpeed(double speed) { this.speed = speed; }
    }

    public static class ExecuteCommandData {
        private String command;

        public ExecuteCommandData() {
        }

        public ExecuteCommandData(String command) {
            this.command = command;
        }

        public String getCommand() { return command; }
        public void setCommand(String command) { this.command = command; }
    }

    public static class HeartbeatData {
        private long timestamp;

        public HeartbeatData() {
        }

        public HeartbeatData(long timestamp) {
            this.timestamp = timestamp;
        }

        public long getTimestamp() { return timestamp; }
        public void setTimestamp(long timestamp) { this.timestamp = timestamp; }
    }
}
