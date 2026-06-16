package com.botmaster;

import com.botmaster.api.BotMasterAPI;
import com.botmaster.commands.BotMasterCommand;
import com.botmaster.compatibility.VersionAdapter;
import com.botmaster.linking.LinkManager;
import com.botmaster.listeners.ChatListener;
import com.botmaster.listeners.PlayerListener;
import com.botmaster.listeners.VoiceListener;
import com.botmaster.websocket.WSClient;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.*;
import java.util.Optional;
import java.util.logging.Level;

public class BotMasterPlugin extends JavaPlugin {

    private static BotMasterPlugin instance;

    private Gson gson;
    private JsonObject config;
    private File configFile;

    private LinkManager linkManager;
    private WSClient wsClient;
    private PlayerListener playerListener;
    private ChatListener chatListener;
    private VoiceListener voiceListener;
    private BotMasterCommand botMasterCommand;

    private int heartbeatTaskId = -1;
    private int cleanupTaskId = -1;

    @Override
    public void onEnable() {
        instance = this;

        this.gson = new GsonBuilder().setPrettyPrinting().create();

        logServerVersion();

        loadConfig();

        long linkTimeoutMs = getConfigLong("link_timeout_ms", 60000);
        this.linkManager = new LinkManager(this, linkTimeoutMs);

        connectWebSocket();

        registerCommands();

        registerListeners();

        startPeriodicTasks();

        setupAPI();

        getLogger().info("botMaster v" + getDescription().getVersion() + " enabled!");
    }

    @Override
    public void onDisable() {
        if (heartbeatTaskId != -1) {
            Bukkit.getScheduler().cancelTask(heartbeatTaskId);
        }
        if (cleanupTaskId != -1) {
            Bukkit.getScheduler().cancelTask(cleanupTaskId);
        }

        if (wsClient != null) {
            wsClient.disconnect();
        }

        if (linkManager != null) {
            linkManager.saveLinks();
        }

        getLogger().info("botMaster disabled.");
    }

    public static BotMasterPlugin getInstance() {
        return instance;
    }

    public JsonObject getConfigJson() {
        return config;
    }

    public LinkManager getLinkManager() {
        return linkManager;
    }

    public WSClient getWsClient() {
        return wsClient;
    }

    public PlayerListener getPlayerListener() {
        return playerListener;
    }

    private void logServerVersion() {
        String bukkitVersion = Bukkit.getBukkitVersion();
        getLogger().info("Server version: " + bukkitVersion);
        getLogger().info("Detected version: " + VersionAdapter.getVersion());
    }

    private void loadConfig() {
        configFile = new File(getDataFolder(), "config.json");

        if (!configFile.exists()) {
            saveDefaultConfig();
        }

        try (Reader reader = new FileReader(configFile)) {
            config = JsonParser.parseReader(reader).getAsJsonObject();
        } catch (Exception e) {
            getLogger().log(Level.WARNING, "Failed to load config.json, using defaults", e);
            config = createDefaultConfig();
        }
    }

    @Override
    public void saveDefaultConfig() {
        if (!getDataFolder().exists()) {
            getDataFolder().mkdirs();
        }
        try (Writer writer = new FileWriter(configFile)) {
            gson.toJson(createDefaultConfig(), writer);
        } catch (IOException e) {
            getLogger().log(Level.SEVERE, "Failed to save default config.json", e);
        }
    }

    private JsonObject createDefaultConfig() {
        JsonObject cfg = new JsonObject();
        cfg.addProperty("bot-host", "localhost");
        cfg.addProperty("bot-port", 8080);
        cfg.addProperty("secret-token", "change-me-to-a-random-secret");
        cfg.addProperty("server-name", "Minecraft Server");
        cfg.addProperty("chat-bridge", true);
        cfg.addProperty("cancel-chat", false);
        cfg.addProperty("heartbeat_interval_ticks", 600);
        cfg.addProperty("heartbeat_delay_ticks", 100);
        cfg.addProperty("cleanup_interval_ticks", 1200);
        cfg.addProperty("cleanup_delay_ticks", 200);
        return cfg;
    }

    public void saveConfigJson(JsonObject newConfig) {
        this.config = newConfig;
        try (Writer writer = new FileWriter(configFile)) {
            gson.toJson(config, writer);
        } catch (IOException e) {
            getLogger().log(Level.SEVERE, "Failed to save config.json", e);
        }
    }

    private void connectWebSocket() {
        String host = getConfigString("bot-host", "localhost");
        int port = getConfigInt("bot-port", 8080);
        String token = getConfigString("secret-token", "change-me-to-a-random-secret");
        int maxReconnectDelay = getConfigInt("max_reconnect_delay_secs", 60);
        int sendQueueCapacity = getConfigInt("send_queue_capacity", 1000);

        wsClient = new WSClient(this, linkManager, host, port, token, maxReconnectDelay, sendQueueCapacity);
        wsClient.connect();
    }

    private void registerCommands() {
        botMasterCommand = new BotMasterCommand(this, linkManager, wsClient);
        getCommand("botmaster").setExecutor(botMasterCommand);
        getCommand("botmaster").setTabCompleter(botMasterCommand);
    }

    private void registerListeners() {
        playerListener = new PlayerListener(this, wsClient);
        getServer().getPluginManager().registerEvents(playerListener, this);

        boolean cancelChat = getConfigBoolean("cancel-chat", false);
        chatListener = new ChatListener(this, wsClient, cancelChat);
        getServer().getPluginManager().registerEvents(chatListener, this);

        voiceListener = new VoiceListener(this, wsClient);
        getServer().getPluginManager().registerEvents(voiceListener, this);
        voiceListener.registerVoiceCommand();
    }

    private void startPeriodicTasks() {
        long heartbeatDelay = getConfigLong("heartbeat_delay_ticks", 100);
        long heartbeatInterval = getConfigLong("heartbeat_interval_ticks", 600);
        long cleanupDelay = getConfigLong("cleanup_delay_ticks", 200);
        long cleanupInterval = getConfigLong("cleanup_interval_ticks", 1200);

        heartbeatTaskId = Bukkit.getScheduler().scheduleSyncRepeatingTask(this, () -> {
            if (wsClient != null) {
                com.botmaster.common.Protocol.ServerMessage<com.botmaster.common.Protocol.HeartbeatData> heartbeat =
                        new com.botmaster.common.Protocol.ServerMessage<>(
                                com.botmaster.common.Protocol.TYPE_HEARTBEAT,
                                new com.botmaster.common.Protocol.HeartbeatData(System.currentTimeMillis()));
                wsClient.sendMessage(heartbeat);
            }
        }, heartbeatDelay, heartbeatInterval);

        cleanupTaskId = Bukkit.getScheduler().scheduleSyncRepeatingTask(this, () -> {
            if (linkManager != null) {
                linkManager.removeExpiredTokens();
            }
        }, cleanupDelay, cleanupInterval);
    }

    private void setupAPI() {
        BotMasterAPI api = new BotMasterAPI() {
            @Override
            public boolean isLinked(String minecraftUuid) {
                return linkManager.isLinked(minecraftUuid);
            }

            @Override
            public Optional<String> getDiscordId(String minecraftUuid) {
                return linkManager.getDiscordId(minecraftUuid);
            }

            @Override
            public Optional<String> getMinecraftUuid(String discordId) {
                return linkManager.getMinecraftUuid(discordId);
            }

            @Override
            public void sendMessageToDiscord(String channelId, String message) {
                com.botmaster.common.Protocol.PlayerChatData chatData =
                        new com.botmaster.common.Protocol.PlayerChatData(
                                "Server", "00000000-0000-0000-0000-000000000000",
                                message, getConfigString("server-name", "Server"), "[API]"
                        );
                wsClient.sendMessage(new com.botmaster.common.Protocol.ServerMessage<>(
                        com.botmaster.common.Protocol.TYPE_PLAYER_CHAT, chatData));
            }

            @Override
            public void sendSoundToPlayer(Player player, String sound, float volume, float pitch) {
                String resolvedSound = com.botmaster.compatibility.SoundAdapter.getSound(sound);
                player.playSound(player.getLocation(), resolvedSound, volume, pitch);
            }

            @Override
            public void sendParticles(Player player, String particle, int count) {
                com.botmaster.compatibility.ParticleAdapter.spawnParticle(player, particle, count);
            }

            @Override
            public boolean isPlayerInVoice(Player player) {
                return com.botmaster.api.VoiceAPI.isProximityEnabled(player);
            }
        };

        BotMasterAPI.set(api);
    }

    public String getConfigString(String key, String defaultValue) {
        if (config != null && config.has(key)) {
            return config.get(key).getAsString();
        }
        return defaultValue;
    }

    public int getConfigInt(String key, int defaultValue) {
        if (config != null && config.has(key)) {
            return config.get(key).getAsInt();
        }
        return defaultValue;
    }

    public boolean getConfigBoolean(String key, boolean defaultValue) {
        if (config != null && config.has(key)) {
            return config.get(key).getAsBoolean();
        }
        return defaultValue;
    }

    public long getConfigLong(String key, long defaultValue) {
        if (config != null && config.has(key)) {
            return config.get(key).getAsLong();
        }
        return defaultValue;
    }
}
