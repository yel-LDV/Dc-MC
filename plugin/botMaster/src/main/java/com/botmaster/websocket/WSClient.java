package com.botmaster.websocket;

import com.botmaster.api.events.DiscordMessageEvent;
import com.botmaster.api.events.LinkEvent;
import com.botmaster.common.Protocol;
import static com.botmaster.common.Protocol.*;
import com.botmaster.linking.LinkManager;
import com.google.gson.*;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.java_websocket.client.WebSocketClient;
import org.java_websocket.handshake.ServerHandshake;

import java.lang.reflect.Type;
import java.net.URI;
import java.util.Optional;
import java.util.concurrent.*;
import java.util.logging.Level;

public class WSClient {

    private final JavaPlugin plugin;
    private final LinkManager linkManager;
    private final String host;
    private final int port;
    private final String secretToken;
    private final Gson gson;
    private final int maxReconnectDelay;
    private final int sendQueueCapacity;

    private WebSocketClient client;
    private boolean connected = false;
    private boolean shuttingDown = false;
    private int reconnectAttempt = 0;
    private ScheduledExecutorService reconnectExecutor;
    private ScheduledExecutorService heartbeatExecutor;
    private BlockingQueue<String> sendQueue;
    private volatile boolean sending = false;

    public WSClient(JavaPlugin plugin, LinkManager linkManager, String host, int port, String secretToken,
                    int maxReconnectDelay, int sendQueueCapacity) {
        this.plugin = plugin;
        this.linkManager = linkManager;
        this.host = host;
        this.port = port;
        this.secretToken = secretToken;
        this.maxReconnectDelay = maxReconnectDelay > 0 ? maxReconnectDelay : 60;
        this.sendQueueCapacity = sendQueueCapacity > 0 ? sendQueueCapacity : 1000;
        this.sendQueue = new LinkedBlockingQueue<>(this.sendQueueCapacity);

        GsonBuilder builder = new GsonBuilder();
        builder.registerTypeAdapter(ServerMessage.class, new ServerMessageAdapter());
        builder.registerTypeAdapter(ClientMessage.class, new ClientMessageAdapter());
        this.gson = builder.create();
    }

    public void connect() {
        if (shuttingDown) return;

        try {
            URI uri = new URI("ws://" + host + ":" + port);
            client = new WebSocketClient(uri) {
                @Override
                public void onOpen(ServerHandshake handshake) {
                    connected = true;
                    reconnectAttempt = 0;
                    plugin.getLogger().info("Connected to bot server at " + host + ":" + port);
                    authenticate();
                    startSending();
                }

                @Override
                public void onMessage(String message) {
                    handleMessage(message);
                }

                @Override
                public void onClose(int code, String reason, boolean remote) {
                    connected = false;
                    sending = false;
                    plugin.getLogger().warning("Disconnected from bot server: " + reason + " (code: " + code + ")");
                    if (!shuttingDown) {
                        scheduleReconnect();
                    }
                }

                @Override
                public void onError(Exception ex) {
                    plugin.getLogger().log(Level.WARNING, "WebSocket error", ex);
                }
            };

            client.setConnectionLostTimeout(30);
            client.connect();
        } catch (Exception e) {
            plugin.getLogger().log(Level.SEVERE, "Failed to connect to bot server", e);
            if (!shuttingDown) {
                scheduleReconnect();
            }
        }
    }

    public void disconnect() {
        shuttingDown = true;
        if (reconnectExecutor != null) {
            reconnectExecutor.shutdownNow();
        }
        if (heartbeatExecutor != null) {
            heartbeatExecutor.shutdownNow();
        }
        sending = false;
        if (client != null) {
            client.close();
        }
    }

    public void reconnect() {
        disconnect();
        shuttingDown = false;
        connect();
    }

    public boolean isConnected() {
        return connected && client != null && client.isOpen();
    }

    public void sendMessage(ServerMessage<?> message) {
        String json = gson.toJson(message);
        sendQueue.offer(json);
    }

    public void sendRaw(String json) {
        sendQueue.offer(json);
    }

    private void authenticate() {
        AuthData authData = new AuthData(secretToken);
        ServerMessage<AuthData> authMessage = new ServerMessage<>(TYPE_AUTH, authData);
        String json = gson.toJson(authMessage);
        client.send(json);
    }

    private void startSending() {
        sending = true;
        Bukkit.getScheduler().runTaskTimerAsynchronously(plugin, () -> {
            if (!sending || !isConnected()) return;
            String message = sendQueue.poll();
            if (message != null) {
                try {
                    client.send(message);
                } catch (Exception e) {
                    plugin.getLogger().log(Level.WARNING, "Failed to send message", e);
                    sendQueue.offer(message);
                }
            }
        }, 1L, 1L);
    }

    private void scheduleReconnect() {
        if (reconnectExecutor == null || reconnectExecutor.isShutdown()) {
            reconnectExecutor = Executors.newSingleThreadScheduledExecutor();
        }

        int delay = Math.min(maxReconnectDelay, 1 << reconnectAttempt);
        reconnectAttempt++;
        plugin.getLogger().info("Reconnecting in " + delay + " seconds... (attempt " + reconnectAttempt + ")");

        reconnectExecutor.schedule(() -> {
            if (!shuttingDown) {
                connect();
            }
        }, delay, TimeUnit.SECONDS);
    }

    @SuppressWarnings("unchecked")
    private void handleMessage(String json) {
        try {
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();
            String type = root.has("type") ? root.get("type").getAsString() : "";

            switch (type) {
                case TYPE_DISCORD_MESSAGE:
                    handleDiscordMessage(root.get("data"));
                    break;
                case TYPE_LINK_SUCCESS:
                    handleLinkSuccess(root.get("data"));
                    break;
                case TYPE_EXECUTE_SOUND:
                    handleExecuteSound(root.get("data"));
                    break;
                case TYPE_EXECUTE_PARTICLES:
                    handleExecuteParticles(root.get("data"));
                    break;
                case TYPE_VOICE_CHANNEL_MOVE:
                    handleVoiceChannelMove(root.get("data"));
                    break;
                case TYPE_EXECUTE_COMMAND:
                    handleExecuteCommand(root.get("data"));
                    break;
                case TYPE_HEARTBEAT_ACK:
                    break;
                default:
                    plugin.getLogger().warning("Unknown message type: " + type);
            }
        } catch (Exception e) {
            plugin.getLogger().log(Level.WARNING, "Failed to handle message: " + json, e);
        }
    }

    private void handleDiscordMessage(JsonElement dataElement) {
        if (dataElement == null || !dataElement.isJsonObject()) return;
        JsonObject data = dataElement.getAsJsonObject();

        String channelId = getAsString(data, "channel_id");
        String content = getAsString(data, "content");
        String username = getAsString(data, "username");
        String avatarUrl = getAsString(data, "avatar_url");

        DiscordMessageEvent event = new DiscordMessageEvent(channelId, content, username, avatarUrl);
        Bukkit.getScheduler().runTask(plugin, () -> Bukkit.getPluginManager().callEvent(event));
    }

    private void handleLinkSuccess(JsonElement dataElement) {
        if (dataElement == null || !dataElement.isJsonObject()) return;
        JsonObject data = dataElement.getAsJsonObject();

        String token = getAsString(data, "token");
        String discordId = getAsString(data, "discord_id");

        Optional<LinkManager.PendingLink> pending = linkManager.verifyToken(token);
        if (pending.isPresent()) {
            LinkManager.PendingLink link = pending.get();
            boolean success = linkManager.linkPlayer(link.getPlayerUuid(), discordId);
            if (success) {
                plugin.getLogger().info("Player " + link.getUsername() + " linked to Discord " + discordId);
                LinkEvent event = new LinkEvent(LinkEvent.Type.LINK,
                        link.getPlayerUuid().toString(), discordId);
                Bukkit.getScheduler().runTask(plugin, () -> Bukkit.getPluginManager().callEvent(event));
            }
        }
    }

    private void handleExecuteSound(JsonElement dataElement) {
        if (dataElement == null || !dataElement.isJsonObject()) return;
        JsonObject data = dataElement.getAsJsonObject();

        String uuid = getAsString(data, "uuid");
        String soundName = getAsString(data, "sound");
        float volume = getAsFloat(data, "volume", 1.0f);
        float pitch = getAsFloat(data, "pitch", 1.0f);

        if (uuid == null || soundName == null) return;

        Player player = Bukkit.getPlayer(java.util.UUID.fromString(uuid));
        if (player != null && player.isOnline()) {
            String resolvedSound = com.botmaster.compatibility.SoundAdapter.getSound(soundName);
            player.playSound(player.getLocation(), resolvedSound, volume, pitch);
        }
    }

    private void handleExecuteParticles(JsonElement dataElement) {
        if (dataElement == null || !dataElement.isJsonObject()) return;
        JsonObject data = dataElement.getAsJsonObject();

        String uuid = getAsString(data, "uuid");
        String particle = getAsString(data, "particle");
        int count = getAsInt(data, "count", 10);
        double offsetX = getAsDouble(data, "offset_x", 0.5);
        double offsetY = getAsDouble(data, "offset_y", 0.5);
        double offsetZ = getAsDouble(data, "offset_z", 0.5);
        double speed = getAsDouble(data, "speed", 0.1);

        if (uuid == null || particle == null) return;

        Player player = Bukkit.getPlayer(java.util.UUID.fromString(uuid));
        if (player != null && player.isOnline()) {
            com.botmaster.compatibility.ParticleAdapter.spawnParticle(
                    player, player.getLocation(), particle, count,
                    offsetX, offsetY, offsetZ, speed);
        }
    }

    private void handleVoiceChannelMove(JsonElement dataElement) {
        if (dataElement == null || !dataElement.isJsonObject()) return;
        JsonObject data = dataElement.getAsJsonObject();

        String uuid = getAsString(data, "uuid");
        if (uuid == null) return;

        Player player = Bukkit.getPlayer(java.util.UUID.fromString(uuid));
        if (player != null && player.isOnline()) {
            double x = getAsDouble(data, "x", player.getLocation().getX());
            double y = getAsDouble(data, "y", player.getLocation().getY());
            double z = getAsDouble(data, "z", player.getLocation().getZ());
            float yaw = getAsFloat(data, "yaw", player.getLocation().getYaw());
            float pitch = getAsFloat(data, "pitch", player.getLocation().getPitch());

            Location target = new Location(player.getWorld(), x, y, z, yaw, pitch);
            Bukkit.getScheduler().runTask(plugin, () -> player.teleport(target));
        }
    }

    private void handleExecuteCommand(JsonElement dataElement) {
        if (dataElement == null || !dataElement.isJsonObject()) return;
        JsonObject data = dataElement.getAsJsonObject();

        String command = getAsString(data, "command");
        if (command != null) {
            final String cmd = command.startsWith("/") ? command.substring(1) : command;
            Bukkit.getScheduler().runTask(plugin, () ->
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd));
        }
    }

    private String getAsString(JsonObject obj, String key) {
        JsonElement element = obj.get(key);
        return element != null && !element.isJsonNull() ? element.getAsString() : null;
    }

    private float getAsFloat(JsonObject obj, String key, float defaultValue) {
        JsonElement element = obj.get(key);
        return element != null && !element.isJsonNull() ? element.getAsFloat() : defaultValue;
    }

    private int getAsInt(JsonObject obj, String key, int defaultValue) {
        JsonElement element = obj.get(key);
        return element != null && !element.isJsonNull() ? element.getAsInt() : defaultValue;
    }

    private double getAsDouble(JsonObject obj, String key, double defaultValue) {
        JsonElement element = obj.get(key);
        return element != null && !element.isJsonNull() ? element.getAsDouble() : defaultValue;
    }

    private static class ServerMessageAdapter implements JsonSerializer<ServerMessage<?>>, JsonDeserializer<ServerMessage<?>> {
        @Override
        public JsonElement serialize(ServerMessage<?> src, Type typeOfSrc, JsonSerializationContext context) {
            JsonObject obj = new JsonObject();
            obj.addProperty("type", src.getType());
            if (src.getData() != null) {
                obj.add("data", context.serialize(src.getData()));
            }
            return obj;
        }

        @Override
        public ServerMessage<?> deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context) {
            JsonObject obj = json.getAsJsonObject();
            String type = obj.get("type").getAsString();
            JsonElement data = obj.get("data");
            ServerMessage<Object> message = new ServerMessage<>();
            message.setType(type);
            message.setData(data != null ? context.deserialize(data, Object.class) : null);
            return message;
        }
    }

    private static class ClientMessageAdapter implements JsonSerializer<ClientMessage<?>>, JsonDeserializer<ClientMessage<?>> {
        @Override
        public JsonElement serialize(ClientMessage<?> src, Type typeOfSrc, JsonSerializationContext context) {
            JsonObject obj = new JsonObject();
            obj.addProperty("type", src.getType());
            if (src.getData() != null) {
                obj.add("data", context.serialize(src.getData()));
            }
            return obj;
        }

        @Override
        public ClientMessage<?> deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context) {
            JsonObject obj = json.getAsJsonObject();
            String type = obj.get("type").getAsString();
            JsonElement data = obj.get("data");
            ClientMessage<Object> message = new ClientMessage<>();
            message.setType(type);
            message.setData(data != null ? context.deserialize(data, Object.class) : null);
            return message;
        }
    }
}
