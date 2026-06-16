package com.botmaster.commands;

import com.botmaster.common.Protocol.LinkRequestData;
import com.botmaster.common.Protocol.ServerMessage;
import com.botmaster.linking.LinkManager;
import com.botmaster.websocket.WSClient;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public class VinculateCommand {

    private final JavaPlugin plugin;
    private final LinkManager linkManager;
    private final WSClient wsClient;

    public VinculateCommand(JavaPlugin plugin, LinkManager linkManager, WSClient wsClient) {
        this.plugin = plugin;
        this.linkManager = linkManager;
        this.wsClient = wsClient;
    }

    public boolean execute(Player player, String[] args) {
        if (linkManager.isLinked(player.getUniqueId().toString())) {
            player.sendMessage(ChatColor.RED + "You already have a linked Discord account.");
            player.sendMessage(ChatColor.YELLOW + "Use /botmaster desvincular to unlink first.");
            return true;
        }

        if (!wsClient.isConnected()) {
            player.sendMessage(ChatColor.RED + "The bot is not connected. Please try again later.");
            return true;
        }

        String token = linkManager.generateToken();
        linkManager.createPendingLink(token, player.getUniqueId(), player.getName());

        LinkRequestData linkData = new LinkRequestData(token, player.getUniqueId().toString(), player.getName());
        ServerMessage<LinkRequestData> message = new ServerMessage<>(
                com.botmaster.websocket.Protocol.TYPE_LINK_REQUEST, linkData);
        wsClient.sendMessage(message);

        player.sendMessage(ChatColor.GREEN + "===== Account Linking =====");
        player.sendMessage(ChatColor.GREEN + "Your linking code: " + ChatColor.GOLD + ChatColor.BOLD + token);
        player.sendMessage(ChatColor.YELLOW + "Send this code to the Discord bot via DM to link your account.");
        player.sendMessage(ChatColor.RED + "This code expires in 60 seconds.");

        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            player.sendMessage(ChatColor.RED + "Your linking code has expired. Use /botmaster vincular to generate a new one.");
        }, 1200L);

        return true;
    }
}
