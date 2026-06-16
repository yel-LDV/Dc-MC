package com.botmaster.linking;

import com.botmaster.common.models.PlayerLink;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.*;
import java.lang.reflect.Type;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.logging.Level;

public class LinkManager {

    private static final long DEFAULT_LINK_TIMEOUT_MS = 60_000;
    private static final String CHARACTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
    private static final int TOKEN_LENGTH = 20;
    private static final String LINKS_FILE_NAME = "links.json";

    private final JavaPlugin plugin;
    private final long linkTimeoutMs;
    private final Map<String, PendingLink> pendingLinks = new ConcurrentHashMap<>();
    private final Map<String, PlayerLink> uuidLinks = new ConcurrentHashMap<>();
    private final Map<String, String> discordToUuid = new ConcurrentHashMap<>();
    private final Gson gson = new Gson();

    public LinkManager(JavaPlugin plugin, long linkTimeoutMs) {
        this.plugin = plugin;
        this.linkTimeoutMs = linkTimeoutMs > 0 ? linkTimeoutMs : DEFAULT_LINK_TIMEOUT_MS;
        loadLinks();
    }

    public String generateToken() {
        StringBuilder sb = new StringBuilder(TOKEN_LENGTH);
        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (int i = 0; i < TOKEN_LENGTH; i++) {
            sb.append(CHARACTERS.charAt(random.nextInt(CHARACTERS.length())));
        }
        return sb.toString();
    }

    public void createPendingLink(String token, UUID playerUuid, String username) {
        pendingLinks.put(token, new PendingLink(playerUuid, username, System.currentTimeMillis()));
    }

    public Optional<PendingLink> verifyToken(String token) {
        PendingLink pending = pendingLinks.remove(token);
        if (pending == null) {
            return Optional.empty();
        }
        if (System.currentTimeMillis() - pending.getTimestamp() > linkTimeoutMs) {
            return Optional.empty();
        }
        return Optional.of(pending);
    }

    public void removeExpiredTokens() {
        long now = System.currentTimeMillis();
        pendingLinks.entrySet().removeIf(entry ->
                now - entry.getValue().getTimestamp() > linkTimeoutMs);
    }

    public boolean linkPlayer(UUID minecraftUuid, String discordId) {
        String uuidStr = minecraftUuid.toString();
        if (uuidLinks.containsKey(uuidStr)) {
            return false;
        }
        if (discordToUuid.containsKey(discordId)) {
            return false;
        }

        PlayerLink link = new PlayerLink(
                uuidStr,
                plugin.getServer().getOfflinePlayer(minecraftUuid).getName(),
                discordId,
                Instant.now().toString()
        );

        uuidLinks.put(uuidStr, link);
        discordToUuid.put(discordId, uuidStr);
        saveLinks();
        return true;
    }

    public boolean unlinkPlayer(UUID minecraftUuid) {
        String uuidStr = minecraftUuid.toString();
        PlayerLink link = uuidLinks.remove(uuidStr);
        if (link != null) {
            discordToUuid.remove(link.getDiscordId());
            saveLinks();
            return true;
        }
        return false;
    }

    public boolean unlinkPlayerByDiscord(String discordId) {
        String uuidStr = discordToUuid.remove(discordId);
        if (uuidStr != null) {
            uuidLinks.remove(uuidStr);
            saveLinks();
            return true;
        }
        return false;
    }

    public Optional<PlayerLink> getLink(UUID minecraftUuid) {
        return Optional.ofNullable(uuidLinks.get(minecraftUuid.toString()));
    }

    public Optional<PlayerLink> getLinkByUuid(String minecraftUuid) {
        return Optional.ofNullable(uuidLinks.get(minecraftUuid));
    }

    public Optional<String> getDiscordId(String minecraftUuid) {
        PlayerLink link = uuidLinks.get(minecraftUuid);
        if (link != null) {
            return Optional.of(link.getDiscordId());
        }
        return Optional.empty();
    }

    public Optional<PlayerLink> getLinkByDiscord(String discordId) {
        String uuidStr = discordToUuid.get(discordId);
        if (uuidStr != null) {
            return Optional.ofNullable(uuidLinks.get(uuidStr));
        }
        return Optional.empty();
    }

    public Optional<String> getMinecraftUuid(String discordId) {
        return Optional.ofNullable(discordToUuid.get(discordId));
    }

    public boolean isLinked(String minecraftUuid) {
        return uuidLinks.containsKey(minecraftUuid);
    }

    public Collection<PlayerLink> getAllLinks() {
        return Collections.unmodifiableCollection(uuidLinks.values());
    }

    public void saveLinks() {
        File file = new File(plugin.getDataFolder(), LINKS_FILE_NAME);
        try {
            if (!file.getParentFile().exists()) {
                file.getParentFile().mkdirs();
            }
            try (Writer writer = new FileWriter(file)) {
                gson.toJson(uuidLinks.values(), writer);
            }
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Failed to save links.json", e);
        }
    }

    public void loadLinks() {
        File file = new File(plugin.getDataFolder(), LINKS_FILE_NAME);
        if (!file.exists()) {
            return;
        }
        try (Reader reader = new FileReader(file)) {
            Type listType = new TypeToken<List<PlayerLink>>() {
            }.getType();
            List<PlayerLink> links = gson.fromJson(reader, listType);
            if (links != null) {
                uuidLinks.clear();
                discordToUuid.clear();
                for (PlayerLink link : links) {
                    uuidLinks.put(link.getMinecraftUuid(), link);
                    discordToUuid.put(link.getDiscordId(), link.getMinecraftUuid());
                }
            }
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Failed to load links.json", e);
        }
    }

    public static class PendingLink {
        private final UUID playerUuid;
        private final String username;
        private final long timestamp;

        public PendingLink(UUID playerUuid, String username, long timestamp) {
            this.playerUuid = playerUuid;
            this.username = username;
            this.timestamp = timestamp;
        }

        public UUID getPlayerUuid() {
            return playerUuid;
        }

        public String getUsername() {
            return username;
        }

        public long getTimestamp() {
            return timestamp;
        }
    }
}
