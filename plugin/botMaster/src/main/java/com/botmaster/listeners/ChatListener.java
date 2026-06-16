package com.botmaster.listeners;

import com.botmaster.common.Protocol.PlayerChatData;
import com.botmaster.common.Protocol.ServerMessage;
import com.botmaster.websocket.WSClient;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import com.botmaster.BotMasterPlugin;

public class ChatListener implements Listener {

    private final BotMasterPlugin plugin;
    private final WSClient wsClient;
    private final boolean cancelChat;

    public ChatListener(BotMasterPlugin plugin, WSClient wsClient, boolean cancelChat) {
        this.plugin = plugin;
        this.wsClient = wsClient;
        this.cancelChat = cancelChat;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        String message = event.getMessage();
        String prefix = plugin.getConfigString("server-name", "Server");

        if (!wsClient.isConnected()) {
            return;
        }

        PlayerChatData chatData = new PlayerChatData(
                player.getName(),
                player.getUniqueId().toString(),
                message,
                prefix,
                ""
        );

        ServerMessage<PlayerChatData> packet = new ServerMessage<>(
                com.botmaster.websocket.Protocol.TYPE_PLAYER_CHAT, chatData);
        wsClient.sendMessage(packet);

        if (cancelChat) {
            event.setCancelled(true);
        }
    }
}
