package com.botmaster.listeners;

import com.botmaster.BotMasterPlugin;
import com.botmaster.common.Protocol.PlayerJoinData;
import com.botmaster.common.Protocol.PlayerLeaveData;
import com.botmaster.common.Protocol.PlayerPositionData;
import com.botmaster.common.Protocol.ServerMessage;
import com.botmaster.websocket.WSClient;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import java.util.Collections;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class PlayerListener implements Listener {

    private final BotMasterPlugin plugin;
    private final WSClient wsClient;
    private final Set<UUID> onlinePlayers = Collections.synchronizedSet(new HashSet<>());
    private final Map<UUID, Long> lastPositionUpdate = new ConcurrentHashMap<>();
    private static final long POSITION_THROTTLE_MS = 2000;

    public PlayerListener(BotMasterPlugin plugin, WSClient wsClient) {
        this.plugin = plugin;
        this.wsClient = wsClient;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        onlinePlayers.add(player.getUniqueId());

        if (!wsClient.isConnected()) {
            return;
        }

        String serverName = plugin.getConfigString("server-name", "Server");
        PlayerJoinData joinData = new PlayerJoinData(
                player.getName(),
                player.getUniqueId().toString(),
                serverName
        );

        ServerMessage<PlayerJoinData> message = new ServerMessage<>(
                com.botmaster.websocket.Protocol.TYPE_PLAYER_JOIN, joinData);
        wsClient.sendMessage(message);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        onlinePlayers.remove(player.getUniqueId());
        lastPositionUpdate.remove(player.getUniqueId());

        if (!wsClient.isConnected()) {
            return;
        }

        com.botmaster.common.Protocol.PlayerLeaveData leaveData =
                new com.botmaster.common.Protocol.PlayerLeaveData(
                        player.getName(),
                        player.getUniqueId().toString()
                );

        ServerMessage<com.botmaster.common.Protocol.PlayerLeaveData> message = new ServerMessage<>(
                com.botmaster.websocket.Protocol.TYPE_PLAYER_LEAVE, leaveData);
        wsClient.sendMessage(message);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();
        long now = System.currentTimeMillis();

        Long lastUpdate = lastPositionUpdate.get(uuid);
        if (lastUpdate != null && (now - lastUpdate) < POSITION_THROTTLE_MS) {
            return;
        }

        if (!wsClient.isConnected()) {
            return;
        }

        lastPositionUpdate.put(uuid, now);

        PlayerPositionData posData = new PlayerPositionData(
                player.getUniqueId().toString(),
                player.getLocation().getX(),
                player.getLocation().getY(),
                player.getLocation().getZ(),
                player.getLocation().getYaw(),
                player.getLocation().getPitch(),
                player.getWorld().getName()
        );

        ServerMessage<PlayerPositionData> message = new ServerMessage<>(
                com.botmaster.websocket.Protocol.TYPE_PLAYER_POSITION, posData);
        wsClient.sendMessage(message);
    }

    public Set<UUID> getOnlinePlayers() {
        return onlinePlayers;
    }
}
