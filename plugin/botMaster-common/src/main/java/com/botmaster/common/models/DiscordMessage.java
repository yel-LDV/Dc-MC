package com.botmaster.common.models;

import com.google.gson.annotations.SerializedName;

public class DiscordMessage {

    @SerializedName("channel_id")
    private String channelId;

    private String content;

    private String username;

    @SerializedName("avatar_url")
    private String avatarUrl;

    private String timestamp;

    public DiscordMessage() {
    }

    public DiscordMessage(String channelId, String content, String username, String avatarUrl, String timestamp) {
        this.channelId = channelId;
        this.content = content;
        this.username = username;
        this.avatarUrl = avatarUrl;
        this.timestamp = timestamp;
    }

    public String getChannelId() {
        return channelId;
    }

    public void setChannelId(String channelId) {
        this.channelId = channelId;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getAvatarUrl() {
        return avatarUrl;
    }

    public void setAvatarUrl(String avatarUrl) {
        this.avatarUrl = avatarUrl;
    }

    public String getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(String timestamp) {
        this.timestamp = timestamp;
    }
}
