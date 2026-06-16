package com.botmaster.listeners;

import com.botmaster.api.VoiceAPI;
import com.botmaster.common.Protocol.PlayerPositionData;
import com.botmaster.common.Protocol.ServerMessage;
import com.botmaster.websocket.WSClient;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class VoiceListener implements Listener {

    private final JavaPlugin plugin;
    private final WSClient wsClient;
    private final Map<UUID, Long> lastVoicePositionUpdate = new ConcurrentHashMap<>();
    private static final long VOICE_POSITION_THROTTLE_MS = 500;

    public VoiceListener(JavaPlugin plugin, WSClient wsClient) {
        this.plugin = plugin;
        this.wsClient = wsClient;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();

        if (!VoiceAPI.isProximityEnabled(player)) {
            return;
        }

        UUID uuid = player.getUniqueId();
        long now = System.currentTimeMillis();
        Long lastUpdate = lastVoicePositionUpdate.get(uuid);

        if (lastUpdate != null && (now - lastUpdate) < VOICE_POSITION_THROTTLE_MS) {
            return;
        }

        if (!wsClient.isConnected()) {
            return;
        }

        Location from = event.getFrom();
        Location to = event.getTo();
        if (to == null) return;

        double dx = to.getX() - from.getX();
        double dy = to.getY() - from.getY();
        double dz = to.getZ() - from.getZ();
        double distSq = dx * dx + dy * dy + dz * dz;

        if (distSq < 0.01) {
            return;
        }

        lastVoicePositionUpdate.put(uuid, now);

        PlayerPositionData posData = new PlayerPositionData(
                player.getUniqueId().toString(),
                to.getX(), to.getY(), to.getZ(),
                to.getYaw(), to.getPitch(),
                to.getWorld().getName()
        );

        ServerMessage<PlayerPositionData> message = new ServerMessage<>(
                com.botmaster.websocket.Protocol.TYPE_PLAYER_POSITION, posData);
        wsClient.sendMessage(message);
    }

    public void registerVoiceCommand() {
        plugin.getCommand("proximidad").setExecutor(new CommandExecutor() {
            @Override
            public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
                if (!(sender instanceof Player)) {
                    sender.sendMessage(ChatColor.RED + "Only players can use this command.");
                    return true;
                }

                Player player = (Player) sender;

                if (args.length == 0) {
                    boolean enabled = VoiceAPI.isProximityEnabled(player);
                    player.sendMessage(ChatColor.GOLD + "Proximity voice is " +
                            (enabled ? ChatColor.GREEN + "enabled" : ChatColor.RED + "disabled"));
                    player.sendMessage(ChatColor.YELLOW + "Range: " + ChatColor.WHITE +
                            VoiceAPI.getVoiceRange(player) + " blocks");
                    player.sendMessage(ChatColor.YELLOW + "Usage: /proximidad <on|off|range <blocks>>");
                    return true;
                }

                switch (args[0].toLowerCase()) {
                    case "on":
                        VoiceAPI.setProximityEnabled(player, true);
                        player.sendMessage(ChatColor.GREEN + "Proximity voice enabled.");
                        break;
                    case "off":
                        VoiceAPI.setProximityEnabled(player, false);
                        player.sendMessage(ChatColor.RED + "Proximity voice disabled.");
                        break;
                    case "range":
                        if (args.length < 2) {
                            player.sendMessage(ChatColor.RED + "Usage: /proximidad range <blocks>");
                            return true;
                        }
                        try {
                            double range = Double.parseDouble(args[1]);
                            VoiceAPI.setVoiceRange(player, range);
                            player.sendMessage(ChatColor.GREEN + "Voice range set to " + range + " blocks.");
                        } catch (NumberFormatException e) {
                            player.sendMessage(ChatColor.RED + "Invalid number: " + args[1]);
                        }
                        break;
                    default:
                        player.sendMessage(ChatColor.RED + "Usage: /proximidad <on|off|range <blocks>>");
                        break;
                }

                return true;
            }
        });
    }
}
