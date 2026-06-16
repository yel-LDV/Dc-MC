package com.botmaster.api.events;

import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

public class LinkEvent extends Event {

    public enum Type {
        LINK,
        UNLINK
    }

    private static final HandlerList handlers = new HandlerList();

    private final Type type;
    private final String minecraftUuid;
    private final String discordId;

    public LinkEvent(Type type, String minecraftUuid, String discordId) {
        super(true);
        this.type = type;
        this.minecraftUuid = minecraftUuid;
        this.discordId = discordId;
    }

    public Type getType() {
        return type;
    }

    public String getMinecraftUuid() {
        return minecraftUuid;
    }

    public String getDiscordId() {
        return discordId;
    }

    @Override
    public HandlerList getHandlers() {
        return handlers;
    }

    public static HandlerList getHandlerList() {
        return handlers;
    }
}
