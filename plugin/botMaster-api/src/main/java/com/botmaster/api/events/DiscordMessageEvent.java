package com.botmaster.api.events;

import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

public class DiscordMessageEvent extends Event {

    private static final HandlerList handlers = new HandlerList();

    private final String channelId;
    private final String content;
    private final String username;
    private final String avatarUrl;

    public DiscordMessageEvent(String channelId, String content, String username, String avatarUrl) {
        super(true);
        this.channelId = channelId;
        this.content = content;
        this.username = username;
        this.avatarUrl = avatarUrl;
    }

    public String getChannelId() {
        return channelId;
    }

    public String getContent() {
        return content;
    }

    public String getUsername() {
        return username;
    }

    public String getAvatarUrl() {
        return avatarUrl;
    }

    @Override
    public HandlerList getHandlers() {
        return handlers;
    }

    public static HandlerList getHandlerList() {
        return handlers;
    }
}
