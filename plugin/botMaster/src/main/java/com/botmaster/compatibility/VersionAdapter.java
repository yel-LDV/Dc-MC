package com.botmaster.compatibility;

import org.bukkit.Bukkit;

public final class VersionAdapter {

    public enum ServerVersion {
        v1_8, v1_9, v1_10, v1_11, v1_12, v1_13, v1_14, v1_15, v1_16,
        v1_17, v1_18, v1_19, v1_20, v1_21, UNKNOWN
    }

    private static ServerVersion cachedVersion = null;

    private VersionAdapter() {
    }

    public static ServerVersion getVersion() {
        if (cachedVersion != null) {
            return cachedVersion;
        }

        String version = Bukkit.getBukkitVersion();
        if (version == null) {
            cachedVersion = ServerVersion.UNKNOWN;
            return cachedVersion;
        }

        String major = version.split("-")[0];
        String[] parts = major.split("\\.");

        int majorVer;
        int minorVer;
        try {
            majorVer = Integer.parseInt(parts[0]);
            minorVer = parts.length > 1 ? Integer.parseInt(parts[1]) : 0;
        } catch (NumberFormatException e) {
            cachedVersion = ServerVersion.UNKNOWN;
            return cachedVersion;
        }

        if (majorVer == 1) {
            switch (minorVer) {
                case 8:
                    cachedVersion = ServerVersion.v1_8;
                    break;
                case 9:
                    cachedVersion = ServerVersion.v1_9;
                    break;
                case 10:
                    cachedVersion = ServerVersion.v1_10;
                    break;
                case 11:
                    cachedVersion = ServerVersion.v1_11;
                    break;
                case 12:
                    cachedVersion = ServerVersion.v1_12;
                    break;
                case 13:
                    cachedVersion = ServerVersion.v1_13;
                    break;
                case 14:
                    cachedVersion = ServerVersion.v1_14;
                    break;
                case 15:
                    cachedVersion = ServerVersion.v1_15;
                    break;
                case 16:
                    cachedVersion = ServerVersion.v1_16;
                    break;
                case 17:
                    cachedVersion = ServerVersion.v1_17;
                    break;
                case 18:
                    cachedVersion = ServerVersion.v1_18;
                    break;
                case 19:
                    cachedVersion = ServerVersion.v1_19;
                    break;
                case 20:
                    cachedVersion = ServerVersion.v1_20;
                    break;
                case 21:
                    cachedVersion = ServerVersion.v1_21;
                    break;
                default:
                    cachedVersion = minorVer > 21 ? ServerVersion.v1_21 : ServerVersion.UNKNOWN;
            }
        } else {
            cachedVersion = ServerVersion.UNKNOWN;
        }

        return cachedVersion;
    }

    public static boolean isAtLeast(ServerVersion version) {
        return getVersion().ordinal() >= version.ordinal();
    }

    public static boolean isOlderThan(ServerVersion version) {
        return getVersion().ordinal() < version.ordinal();
    }

    public static boolean isLegacy() {
        return isOlderThan(ServerVersion.v1_13);
    }
}
