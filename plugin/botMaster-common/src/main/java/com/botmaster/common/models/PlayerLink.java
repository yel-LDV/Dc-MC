package com.botmaster.common.models;

import com.google.gson.annotations.SerializedName;

public class PlayerLink {

    @SerializedName("minecraft_uuid")
    private String minecraftUuid;

    @SerializedName("minecraft_username")
    private String minecraftUsername;

    @SerializedName("discord_id")
    private String discordId;

    @SerializedName("linked_at")
    private String linkedAt;

    public PlayerLink() {
    }

    public PlayerLink(String minecraftUuid, String minecraftUsername, String discordId, String linkedAt) {
        this.minecraftUuid = minecraftUuid;
        this.minecraftUsername = minecraftUsername;
        this.discordId = discordId;
        this.linkedAt = linkedAt;
    }

    public String getMinecraftUuid() {
        return minecraftUuid;
    }

    public void setMinecraftUuid(String minecraftUuid) {
        this.minecraftUuid = minecraftUuid;
    }

    public String getMinecraftUsername() {
        return minecraftUsername;
    }

    public void setMinecraftUsername(String minecraftUsername) {
        this.minecraftUsername = minecraftUsername;
    }

    public String getDiscordId() {
        return discordId;
    }

    public void setDiscordId(String discordId) {
        this.discordId = discordId;
    }

    public String getLinkedAt() {
        return linkedAt;
    }

    public void setLinkedAt(String linkedAt) {
        this.linkedAt = linkedAt;
    }
}
