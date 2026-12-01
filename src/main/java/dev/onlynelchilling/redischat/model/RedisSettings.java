package dev.onlynelchilling.redischat.model;

public record RedisSettings(
        boolean enabled,
        String host,
        int port,
        String password,
        boolean useSsl,
        String channel
) {
    public RedisSettings {
        if (host == null || host.isBlank()) {
            host = "127.0.0.1";
        }
        if (port <= 0 || port > 65535) {
            port = 6379;
        }
        if (password == null) {
            password = "";
        }
        if (channel == null || channel.isBlank()) {
            channel = "redischat:messages";
        }
    }
}
