package com.botmaster.compatibility;

import com.botmaster.compatibility.VersionAdapter.ServerVersion;
import com.comphenix.protocol.PacketType;
import com.comphenix.protocol.ProtocolLibrary;
import com.comphenix.protocol.ProtocolManager;
import com.comphenix.protocol.events.PacketContainer;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.lang.reflect.Constructor;
import java.util.HashMap;
import java.util.Map;

public final class ParticleAdapter {

    private static final Map<String, Map<ServerVersion, String>> PARTICLE_MAP = new HashMap<>();

    static {
        addMapping("flame", ServerVersion.v1_8, "FLAME");
        addMapping("flame", ServerVersion.v1_13, "FLAME");

        addMapping("heart", ServerVersion.v1_8, "HEART");
        addMapping("heart", ServerVersion.v1_13, "HEART");

        addMapping("smoke", ServerVersion.v1_8, "SMOKE_NORMAL");
        addMapping("smoke", ServerVersion.v1_13, "SMOKE");

        addMapping("explosion", ServerVersion.v1_8, "EXPLOSION_NORMAL");
        addMapping("explosion", ServerVersion.v1_13, "EXPLOSION");

        addMapping("spell", ServerVersion.v1_8, "SPELL");
        addMapping("spell", ServerVersion.v1_13, "EFFECT");

        addMapping("note", ServerVersion.v1_8, "NOTE");
        addMapping("note", ServerVersion.v1_13, "NOTE");

        addMapping("portal", ServerVersion.v1_8, "PORTAL");
        addMapping("portal", ServerVersion.v1_13, "PORTAL");

        addMapping("enchantment", ServerVersion.v1_8, "ENCHANTMENT_TABLE");
        addMapping("enchantment", ServerVersion.v1_13, "ENCHANT");

        addMapping("crit", ServerVersion.v1_8, "CRIT");
        addMapping("crit", ServerVersion.v1_13, "CRIT");

        addMapping("magic_crit", ServerVersion.v1_8, "CRIT_MAGIC");
        addMapping("magic_crit", ServerVersion.v1_13, "ENCHANTED_HIT");

        addMapping("mob_spell", ServerVersion.v1_8, "SPELL_MOB");
        addMapping("mob_spell", ServerVersion.v1_13, "ENTITY_EFFECT");

        addMapping("mob_spell_ambient", ServerVersion.v1_8, "SPELL_MOB_AMBIENT");
        addMapping("mob_spell_ambient", ServerVersion.v1_13, "AMBIENT_ENTITY_EFFECT");

        addMapping("cloud", ServerVersion.v1_8, "CLOUD");
        addMapping("cloud", ServerVersion.v1_13, "CLOUD");

        addMapping("redstone", ServerVersion.v1_8, "REDSTONE");
        addMapping("redstone", ServerVersion.v1_13, "DUST");

        addMapping("snowball", ServerVersion.v1_8, "SNOWBALL");
        addMapping("snowball", ServerVersion.v1_13, "ITEM_SNOWBALL");

        addMapping("splash", ServerVersion.v1_8, "WATER_SPLASH");
        addMapping("splash", ServerVersion.v1_13, "SPLASH");

        addMapping("bubble", ServerVersion.v1_8, "WATER_BUBBLE");
        addMapping("bubble", ServerVersion.v1_13, "BUBBLE");

        addMapping("ender_signal", ServerVersion.v1_8, "ENDER_SIGNAL");
        addMapping("ender_signal", ServerVersion.v1_13, "DRAGON_BREATH");

        addMapping("large_smoke", ServerVersion.v1_8, "SMOKE_LARGE");
        addMapping("large_smoke", ServerVersion.v1_13, "LARGE_SMOKE");

        addMapping("drip_water", ServerVersion.v1_8, "DRIP_WATER");
        addMapping("drip_water", ServerVersion.v1_13, "DRIPPING_WATER");

        addMapping("drip_lava", ServerVersion.v1_8, "DRIP_LAVA");
        addMapping("drip_lava", ServerVersion.v1_13, "DRIPPING_LAVA");

        addMapping("suspended", ServerVersion.v1_8, "SUSPENDED");
        addMapping("suspended", ServerVersion.v1_13, "UNDERWATER");

        addMapping("town_aura", ServerVersion.v1_8, "TOWN_AURA");
        addMapping("town_aura", ServerVersion.v1_13, "MYCELIUM");

        addMapping("happy_villager", ServerVersion.v1_8, "VILLAGER_HAPPY");
        addMapping("happy_villager", ServerVersion.v1_13, "HAPPY_VILLAGER");

        addMapping("angry_villager", ServerVersion.v1_8, "VILLAGER_ANGRY");
        addMapping("angry_villager", ServerVersion.v1_13, "ANGRY_VILLAGER");

        addMapping("witch", ServerVersion.v1_8, "SPELL_WITCH");
        addMapping("witch", ServerVersion.v1_13, "WITCH");

        addMapping("fireworks_spark", ServerVersion.v1_8, "FIREWORKS_SPARK");
        addMapping("fireworks_spark", ServerVersion.v1_13, "FIREWORK");

        addMapping("slime", ServerVersion.v1_8, "SLIME");
        addMapping("slime", ServerVersion.v1_13, "ITEM_SLIME");

        addMapping("snow_shovel", ServerVersion.v1_8, "SNOW_SHOVEL");
        addMapping("snow_shovel", ServerVersion.v1_13, "POOF");

        addMapping("water_drop", ServerVersion.v1_8, "WATER_DROP");
        addMapping("water_drop", ServerVersion.v1_13, "RAIN");
    }

    private static void addMapping(String modernName, ServerVersion version, String versionName) {
        PARTICLE_MAP.computeIfAbsent(modernName, k -> new HashMap<>()).put(version, versionName);
    }

    private ParticleAdapter() {
    }

    public static String getParticle(String modernName) {
        Map<ServerVersion, String> versionMap = PARTICLE_MAP.get(modernName);
        if (versionMap == null) {
            return modernName;
        }

        ServerVersion currentVersion = VersionAdapter.getVersion();
        String versionParticle = versionMap.get(currentVersion);
        if (versionParticle != null) {
            return versionParticle;
        }

        for (Map.Entry<ServerVersion, String> entry : versionMap.entrySet()) {
            if (entry.getKey().ordinal() <= currentVersion.ordinal()) {
                versionParticle = entry.getValue();
            }
        }

        if (versionParticle != null) {
            return versionParticle;
        }

        versionParticle = versionMap.get(ServerVersion.v1_9);
        if (versionParticle != null) {
            return versionParticle;
        }

        return versionMap.values().stream().findFirst().orElse(modernName);
    }

    public static void spawnParticle(Player player, String particleName, int count) {
        spawnParticle(player, player.getLocation(), particleName, count, 0.5, 0.5, 0.5, 0.1);
    }

    public static void spawnParticle(Player player, Location location, String particleName, int count,
                                     double offsetX, double offsetY, double offsetZ, double speed) {
        String resolvedParticle = getParticle(particleName);

        if (VersionAdapter.isAtLeast(ServerVersion.v1_8)) {
            spawnParticleProtocolLib(player, location, resolvedParticle, count, offsetX, offsetY, offsetZ, speed);
        }
    }

    private static void spawnParticleProtocolLib(Player player, Location location, String particleName,
                                                  int count, double offsetX, double offsetY, double offsetZ, double speed) {
        try {
            ProtocolManager protocolManager = ProtocolLibrary.getProtocolManager();
            PacketContainer packet = protocolManager.createPacket(PacketType.Play.Server.WORLD_PARTICLES);

            packet.getStrings().write(0, particleName);
            packet.getFloat().write(0, (float) location.getX());
            packet.getFloat().write(1, (float) location.getY());
            packet.getFloat().write(2, (float) location.getZ());
            packet.getFloat().write(3, (float) offsetX);
            packet.getFloat().write(4, (float) offsetY);
            packet.getFloat().write(5, (float) offsetZ);
            packet.getFloat().write(6, (float) speed);
            packet.getIntegers().write(0, count);

            protocolManager.sendServerPacket(player, packet);
        } catch (Exception e) {
            spawnParticleReflection(player, location, particleName, count, offsetX, offsetY, offsetZ, speed);
        }
    }

    private static void spawnParticleReflection(Player player, Location location, String particleName,
                                                 int count, double offsetX, double offsetY, double offsetZ, double speed) {
        try {
            Class<?> packetClass = ReflectionUtils.getNMSClass("PacketPlayOutWorldParticles");

            Object packet;

            Constructor<?> constructor = packetClass.getConstructor(
                    String.class, float.class, float.class, float.class,
                    float.class, float.class, float.class, float.class, int.class);
            packet = constructor.newInstance(particleName,
                    (float) location.getX(), (float) location.getY(), (float) location.getZ(),
                    (float) offsetX, (float) offsetY, (float) offsetZ,
                    (float) speed, count);

            ReflectionUtils.sendPacket(player, packet);
        } catch (Exception e) {
            throw new RuntimeException("Failed to spawn particle via reflection: " + particleName, e);
        }
    }

    public static void spawnParticle(World world, Location location, String particleName, int count,
                                     double offsetX, double offsetY, double offsetZ, double speed) {
        for (Player player : world.getPlayers()) {
            if (player.getLocation().distanceSquared(location) <= 25600) {
                spawnParticle(player, location, particleName, count, offsetX, offsetY, offsetZ, speed);
            }
        }
    }
}
