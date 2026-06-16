package com.botmaster.commands;

import com.botmaster.common.Protocol.LinkUnlinkData;
import com.botmaster.common.Protocol.ServerMessage;
import com.botmaster.linking.LinkManager;
import com.botmaster.websocket.WSClient;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

public class BotMasterCommand implements CommandExecutor, TabCompleter {

    private static final List<String> SUBCOMMANDS = Arrays.asList("vincular", "desvincular", "reconectar", "estado");

    private final JavaPlugin plugin;
    private final LinkManager linkManager;
    private final WSClient wsClient;
    private final VinculateCommand vinculateCommand;

    public BotMasterCommand(JavaPlugin plugin, LinkManager linkManager, WSClient wsClient) {
        this.plugin = plugin;
        this.linkManager = linkManager;
        this.wsClient = wsClient;
        this.vinculateCommand = new VinculateCommand(plugin, linkManager, wsClient);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }

        String subcommand = args[0].toLowerCase();

        switch (subcommand) {
            case "vincular":
                if (!(sender instanceof Player)) {
                    sender.sendMessage(ChatColor.RED + "Only players can use this command.");
                    return true;
                }
                if (!sender.hasPermission("botmaster.link")) {
                    sender.sendMessage(ChatColor.RED + "You don't have permission.");
                    return true;
                }
                return vinculateCommand.execute((Player) sender, args);

            case "desvincular":
                if (!(sender instanceof Player)) {
                    sender.sendMessage(ChatColor.RED + "Only players can use this command.");
                    return true;
                }
                return executeUnlink((Player) sender);

            case "reconectar":
                if (!sender.hasPermission("botmaster.admin")) {
                    sender.sendMessage(ChatColor.RED + "You don't have permission.");
                    return true;
                }
                return executeReconnect(sender);

            case "estado":
                return executeStatus(sender);

            default:
                sender.sendMessage(ChatColor.RED + "Unknown subcommand: " + args[0]);
                sendHelp(sender);
                return true;
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            String partial = args[0].toLowerCase();
            return SUBCOMMANDS.stream()
                    .filter(s -> s.startsWith(partial))
                    .collect(Collectors.toList());
        }
        return Collections.emptyList();
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(ChatColor.GOLD + "===== botMaster Commands =====");
        sender.sendMessage(ChatColor.YELLOW + "/botmaster vincular " + ChatColor.WHITE + "- Link your Minecraft account to Discord");
        sender.sendMessage(ChatColor.YELLOW + "/botmaster desvincular " + ChatColor.WHITE + "- Unlink your Discord account");
        if (sender.hasPermission("botmaster.admin")) {
            sender.sendMessage(ChatColor.YELLOW + "/botmaster reconectar " + ChatColor.WHITE + "- Force reconnect to bot");
            sender.sendMessage(ChatColor.YELLOW + "/botmaster estado " + ChatColor.WHITE + "- Show connection status");
        }
    }

    private boolean executeUnlink(Player player) {
        String uuid = player.getUniqueId().toString();
        if (!linkManager.isLinked(uuid)) {
            player.sendMessage(ChatColor.RED + "You don't have a linked Discord account.");
            return true;
        }

        linkManager.getDiscordId(uuid).ifPresent(discordId -> {
            LinkUnlinkData unlinkData = new LinkUnlinkData(uuid, discordId);
            ServerMessage<LinkUnlinkData> message = new ServerMessage<>(
                    com.botmaster.websocket.Protocol.TYPE_LINK_UNLINK, unlinkData);
            wsClient.sendMessage(message);
        });

        linkManager.unlinkPlayer(player.getUniqueId());
        player.sendMessage(ChatColor.GREEN + "Your account has been unlinked from Discord.");
        return true;
    }

    private boolean executeReconnect(CommandSender sender) {
        sender.sendMessage(ChatColor.YELLOW + "Reconnecting to bot server...");
        wsClient.reconnect();
        return true;
    }

    private boolean executeStatus(CommandSender sender) {
        boolean connected = wsClient.isConnected();
        sender.sendMessage(ChatColor.GOLD + "===== botMaster Status =====");
        sender.sendMessage(ChatColor.YELLOW + "Connection: " + (connected ? ChatColor.GREEN + "Connected" : ChatColor.RED + "Disconnected"));
        sender.sendMessage(ChatColor.YELLOW + "Linked accounts: " + ChatColor.WHITE + linkManager.getAllLinks().size());
        return true;
    }
}
