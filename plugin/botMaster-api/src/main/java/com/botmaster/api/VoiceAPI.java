package com.botmaster.api;

import org.bukkit.entity.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class VoiceAPI {

    private static final Map<UUID, Boolean> proximityEnabled = new ConcurrentHashMap<>();
    private static final Map<UUID, Double> voiceRanges = new ConcurrentHashMap<>();
    private static final double DEFAULT_RANGE = 16.0;

    public static void setProximityEnabled(Player player, boolean enabled) {
        proximityEnabled.put(player.getUniqueId(), enabled);
    }

    public static boolean isProximityEnabled(Player player) {
        return proximityEnabled.getOrDefault(player.getUniqueId(), false);
    }

    public static double getVoiceRange(Player player) {
        return voiceRanges.getOrDefault(player.getUniqueId(), DEFAULT_RANGE);
    }

    public static void setVoiceRange(Player player, double range) {
        voiceRanges.put(player.getUniqueId(), Math.max(1.0, Math.min(range, 100.0)));
    }
}
