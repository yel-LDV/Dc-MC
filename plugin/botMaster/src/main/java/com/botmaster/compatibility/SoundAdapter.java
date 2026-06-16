package com.botmaster.compatibility;

import com.botmaster.compatibility.VersionAdapter.ServerVersion;

import java.util.HashMap;
import java.util.Map;

public final class SoundAdapter {

    private static final Map<String, Map<ServerVersion, String>> SOUND_MAP = new HashMap<>();

    static {
        addMapping("entity.explode", ServerVersion.v1_9, "ENTITY_GENERIC_EXPLODE");
        addMapping("entity.explode", ServerVersion.v1_8, "EXPLODE");

        addMapping("entity.player.levelup", ServerVersion.v1_9, "ENTITY_PLAYER_LEVELUP");
        addMapping("entity.player.levelup", ServerVersion.v1_8, "LEVEL_UP");

        addMapping("entity.arrow.shoot", ServerVersion.v1_9, "ENTITY_ARROW_SHOOT");
        addMapping("entity.arrow.shoot", ServerVersion.v1_8, "SHOOT_ARROW");

        addMapping("entity.creeper.primed", ServerVersion.v1_9, "ENTITY_CREEPER_PRIMED");
        addMapping("entity.creeper.primed", ServerVersion.v1_8, "CREEPER_HISS");

        addMapping("entity.enderman.teleport", ServerVersion.v1_9, "ENTITY_ENDERMEN_TELEPORT");
        addMapping("entity.enderman.teleport", ServerVersion.v1_8, "ENDERMAN_TELEPORT");

        addMapping("entity.ghast.warn", ServerVersion.v1_9, "ENTITY_GHAST_WARN");
        addMapping("entity.ghast.warn", ServerVersion.v1_8, "GHAST_SCREAM");

        addMapping("entity.ghast.shoot", ServerVersion.v1_9, "ENTITY_GHAST_SHOOT");
        addMapping("entity.ghast.shoot", ServerVersion.v1_8, "GHAST_FIREBALL");

        addMapping("entity.player.hurt", ServerVersion.v1_9, "ENTITY_PLAYER_HURT");
        addMapping("entity.player.hurt", ServerVersion.v1_8, "HURT_FLESH");

        addMapping("entity.player.death", ServerVersion.v1_9, "ENTITY_PLAYER_DEATH");
        addMapping("entity.player.death", ServerVersion.v1_8, "DEATH");

        addMapping("entity.lightning.thunder", ServerVersion.v1_9, "ENTITY_LIGHTNING_THUNDER");
        addMapping("entity.lightning.thunder", ServerVersion.v1_8, "AMBIENCE_THUNDER");

        addMapping("entity.tnt.primed", ServerVersion.v1_9, "ENTITY_TNT_PRIMED");
        addMapping("entity.tnt.primed", ServerVersion.v1_8, "FIZZ");

        addMapping("block.anvil.break", ServerVersion.v1_9, "BLOCK_ANVIL_BREAK");
        addMapping("block.anvil.break", ServerVersion.v1_8, "ANVIL_BREAK");

        addMapping("block.anvil.land", ServerVersion.v1_9, "BLOCK_ANVIL_LAND");
        addMapping("block.anvil.land", ServerVersion.v1_8, "ANVIL_LAND");

        addMapping("block.anvil.use", ServerVersion.v1_9, "BLOCK_ANVIL_USE");
        addMapping("block.anvil.use", ServerVersion.v1_8, "ANVIL_USE");

        addMapping("block.fire.fire", ServerVersion.v1_9, "BLOCK_FIRE_AMBIENT");
        addMapping("block.fire.fire", ServerVersion.v1_8, "FIRE");

        addMapping("block.fire.ignite", ServerVersion.v1_9, "ITEM_FLINTANDSTEEL_USE");
        addMapping("block.fire.ignite", ServerVersion.v1_8, "FIRE_IGNITE");

        addMapping("block.lava.pop", ServerVersion.v1_9, "BLOCK_LAVA_AMBIENT");
        addMapping("block.lava.pop", ServerVersion.v1_8, "LAVA");

        addMapping("block.water.ambient", ServerVersion.v1_9, "BLOCK_WATER_AMBIENT");
        addMapping("block.water.ambient", ServerVersion.v1_8, "WATER");

        addMapping("block.note.hat", ServerVersion.v1_9, "BLOCK_NOTE_HAT");
        addMapping("block.note.hat", ServerVersion.v1_8, "NOTE_STICKS");

        addMapping("block.note.bass", ServerVersion.v1_9, "BLOCK_NOTE_BASS");
        addMapping("block.note.bass", ServerVersion.v1_8, "NOTE_BASS");

        addMapping("block.note.pling", ServerVersion.v1_9, "BLOCK_NOTE_PLING");
        addMapping("block.note.pling", ServerVersion.v1_8, "NOTE_PLING");

        addMapping("block.note.snare", ServerVersion.v1_9, "BLOCK_NOTE_SNARE");
        addMapping("block.note.snare", ServerVersion.v1_8, "NOTE_SNARE");

        addMapping("music_disc.13", ServerVersion.v1_9, "MUSIC_DISC_13");
        addMapping("music_disc.13", ServerVersion.v1_8, "RECORDS_13");

        addMapping("music_disc.cat", ServerVersion.v1_9, "MUSIC_DISC_CAT");
        addMapping("music_disc.cat", ServerVersion.v1_8, "RECORDS_CAT");

        addMapping("ui.button.click", ServerVersion.v1_9, "UI_BUTTON_CLICK");
        addMapping("ui.button.click", ServerVersion.v1_8, "CLICK");

        addMapping("entity.wither.spawn", ServerVersion.v1_9, "ENTITY_WITHER_SPAWN");
        addMapping("entity.wither.spawn", ServerVersion.v1_8, "WITHER_SPAWN");

        addMapping("entity.enderdragon.growl", ServerVersion.v1_9, "ENTITY_ENDERDRAGON_GROWL");
        addMapping("entity.enderdragon.growl", ServerVersion.v1_8, "ENDERDRAGON_GROWL");
    }

    private static void addMapping(String modernName, ServerVersion version, String versionName) {
        SOUND_MAP.computeIfAbsent(modernName, k -> new HashMap<>()).put(version, versionName);
    }

    private SoundAdapter() {
    }

    public static String getSound(String modernName) {
        Map<ServerVersion, String> versionMap = SOUND_MAP.get(modernName);
        if (versionMap == null) {
            return modernName;
        }

        ServerVersion currentVersion = VersionAdapter.getVersion();
        String versionSound = versionMap.get(currentVersion);
        if (versionSound != null) {
            return versionSound;
        }

        for (Map.Entry<ServerVersion, String> entry : versionMap.entrySet()) {
            if (entry.getKey().ordinal() <= currentVersion.ordinal()) {
                versionSound = entry.getValue();
            }
        }

        if (versionSound != null) {
            return versionSound;
        }

        versionSound = versionMap.get(ServerVersion.v1_9);
        if (versionSound != null) {
            return versionSound;
        }

        return versionMap.values().stream().findFirst().orElse(modernName);
    }
}
