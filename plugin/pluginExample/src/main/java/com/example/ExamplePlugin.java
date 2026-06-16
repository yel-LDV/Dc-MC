package com.example;

import com.botmaster.api.BotMasterAPI;
import com.botmaster.api.events.DiscordMessageEvent;
import com.botmaster.api.events.LinkEvent;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;

public class ExamplePlugin extends JavaPlugin implements Listener {

    private BotMasterAPI botMasterAPI;

    @Override
    public void onEnable() {
        botMasterAPI = BotMasterAPI.get();

        if (botMasterAPI == null) {
            getLogger().warning("botMaster API not available. Is botMaster installed?");
        }

        getServer().getPluginManager().registerEvents(this, this);

        getCommand("example").setExecutor(new CommandExecutor() {
            @Override
            public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
                if (!(sender instanceof Player)) {
                    sender.sendMessage(ChatColor.RED + "Only players can use this command.");
                    return true;
                }

                Player player = (Player) sender;

                if (botMasterAPI == null) {
                    player.sendMessage(ChatColor.RED + "botMaster API is not available.");
                    return true;
                }

                boolean linked = botMasterAPI.isLinked(player.getUniqueId().toString());
                if (!linked) {
                    player.sendMessage(ChatColor.RED + "You are not linked to Discord.");
                    player.sendMessage(ChatColor.YELLOW + "Use /botmaster vincular to link your account.");
                    return true;
                }

                String message = String.join(" ", args);
                if (message.isEmpty()) {
                    player.sendMessage(ChatColor.RED + "Usage: /example <message>");
                    return true;
                }

                botMasterAPI.sendMessageToDiscord("general", message);
                player.sendMessage(ChatColor.GREEN + "Message sent to Discord!");
                return true;
            }
        });

        getLogger().info("ExamplePlugin enabled!");
    }

    @Override
    public void onDisable() {
        getLogger().info("ExamplePlugin disabled.");
    }

    @EventHandler(priority = EventPriority.NORMAL)
    public void onDiscordMessage(DiscordMessageEvent event) {
        getLogger().info("[Discord] " + event.getUsername() + ": " + event.getContent());

        Player target = getServer().getPlayerExact(event.getUsername());
        if (target != null && target.isOnline()) {
            target.sendMessage(ChatColor.AQUA + "[Discord] " +
                    event.getUsername() + ": " + event.getContent());
        }
    }

    @EventHandler(priority = EventPriority.NORMAL)
    public void onLink(LinkEvent event) {
        if (event.getType() == LinkEvent.Type.LINK) {
            getLogger().info("Player " + event.getMinecraftUuid() +
                    " linked to Discord " + event.getDiscordId());

            String playerName = getServer().getOfflinePlayer(
                    java.util.UUID.fromString(event.getMinecraftUuid())).getName();
            if (playerName != null) {
                getServer().broadcastMessage(ChatColor.GREEN + playerName +
                        " has linked their account to Discord!");
            }
        } else {
            getLogger().info("Player " + event.getMinecraftUuid() +
                    " unlinked from Discord " + event.getDiscordId());
        }
    }
}
