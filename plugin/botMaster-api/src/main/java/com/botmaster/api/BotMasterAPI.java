package com.botmaster.api;

import org.bukkit.entity.Player;

import java.util.Optional;

public abstract class BotMasterAPI {

    private static BotMasterAPI instance;

    public static BotMasterAPI get() {
        return instance;
    }

    public static void set(BotMasterAPI api) {
        instance = api;
    }

    public abstract boolean isLinked(String minecraftUuid);

    public abstract Optional<String> getDiscordId(String minecraftUuid);

    public abstract Optional<String> getMinecraftUuid(String discordId);

    public abstract void sendMessageToDiscord(String channelId, String message);

    public abstract void sendSoundToPlayer(Player player, String sound, float volume, float pitch);

    public abstract void sendParticles(Player player, String particle, int count);

    public abstract boolean isPlayerInVoice(Player player);
}
