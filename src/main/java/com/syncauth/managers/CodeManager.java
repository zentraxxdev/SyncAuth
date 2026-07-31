package com.syncauth.managers;

import com.syncauth.SyncAuthPlugin;

import java.security.SecureRandom;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class CodeManager {

    private final SyncAuthPlugin plugin;
    private final SecureRandom random = new SecureRandom();

    // Map: Code -> CodeEntry
    private final Map<String, CodeEntry> linkCodes = new ConcurrentHashMap<>();
    private final Map<UUID, String> player2FACodes = new ConcurrentHashMap<>();

    public CodeManager(SyncAuthPlugin plugin) {
        this.plugin = plugin;
    }

    public static class CodeEntry {
        private final UUID uuid;
        private final long expirationTime;

        public CodeEntry(UUID uuid, long expirationTime) {
            this.uuid = uuid;
            this.expirationTime = expirationTime;
        }

        public UUID getUuid() {
            return uuid;
        }

        public boolean isExpired() {
            return System.currentTimeMillis() > expirationTime;
        }
    }

    public String generateLinkCode(UUID playerUuid) {
        // Invalidate any existing codes for this player
        linkCodes.entrySet().removeIf(entry -> entry.getValue().getUuid().equals(playerUuid));

        String code;
        do {
            code = String.format("%06d", random.nextInt(1000000));
        } while (linkCodes.containsKey(code));

        long expiryDurationMs = plugin.getConfigManager().getCodeExpirationSeconds() * 1000L;
        linkCodes.put(code, new CodeEntry(playerUuid, System.currentTimeMillis() + expiryDurationMs));
        return code;
    }

    public UUID validateAndConsumeLinkCode(String code) {
        CodeEntry entry = linkCodes.get(code);
        if (entry == null) {
            return null;
        }
        if (entry.isExpired()) {
            linkCodes.remove(code);
            return null;
        }
        linkCodes.remove(code);
        return entry.getUuid();
    }

    public String generate2FACode(UUID playerUuid) {
        String code = String.format("%06d", random.nextInt(1000000));
        player2FACodes.put(playerUuid, code);
        return code;
    }

    public String get2FACode(UUID playerUuid) {
        return player2FACodes.get(playerUuid);
    }

    public boolean validate2FACode(UUID playerUuid, String code) {
        String expected = player2FACodes.get(playerUuid);
        if (expected != null && expected.equalsIgnoreCase(code.trim())) {
            player2FACodes.remove(playerUuid);
            return true;
        }
        return false;
    }

    public void remove2FACode(UUID playerUuid) {
        player2FACodes.remove(playerUuid);
    }
}
