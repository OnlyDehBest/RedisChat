package dev.onlynelchilling.redischat.model;

public record TabSyncSettings(
        boolean enabled,
        String redisKey
) {
    public TabSyncSettings {
        if (redisKey == null || redisKey.isBlank()) {
            redisKey = "redischat:players";
        }
    }

    public String serverSetKey(String serverName) {
        return redisKey + ":" + serverName;
    }

    public String updatesChannel() {
        return redisKey + ":updates";
    }

    public String scanPattern() {
        return redisKey + ":*";
    }
}
