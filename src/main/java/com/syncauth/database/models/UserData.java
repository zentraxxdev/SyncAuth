package com.syncauth.database.models;

import java.util.UUID;

public class UserData {

    private final UUID minecraftUuid;
    private String discordId;
    private boolean twoFactorEnabled;
    private long createdAt;
    private String lastIp;
    private long lastLoginTimestamp;

    public UserData(UUID minecraftUuid, String discordId, boolean twoFactorEnabled, long createdAt, String lastIp, long lastLoginTimestamp) {
        this.minecraftUuid = minecraftUuid;
        this.discordId = discordId;
        this.twoFactorEnabled = twoFactorEnabled;
        this.createdAt = createdAt;
        this.lastIp = lastIp;
        this.lastLoginTimestamp = lastLoginTimestamp;
    }

    public UserData(UUID minecraftUuid, String discordId, boolean twoFactorEnabled, long createdAt) {
        this(minecraftUuid, discordId, twoFactorEnabled, createdAt, "", 0L);
    }

    public UUID getMinecraftUuid() {
        return minecraftUuid;
    }

    public String getDiscordId() {
        return discordId;
    }

    public void setDiscordId(String discordId) {
        this.discordId = discordId;
    }

    public boolean isTwoFactorEnabled() {
        return twoFactorEnabled;
    }

    public void setTwoFactorEnabled(boolean twoFactorEnabled) {
        this.twoFactorEnabled = twoFactorEnabled;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }

    public String getLastIp() {
        return lastIp;
    }

    public void setLastIp(String lastIp) {
        this.lastIp = lastIp;
    }

    public long getLastLoginTimestamp() {
        return lastLoginTimestamp;
    }

    public void setLastLoginTimestamp(long lastLoginTimestamp) {
        this.lastLoginTimestamp = lastLoginTimestamp;
    }
}
