package dev.onlynelchilling.redischat.config;

import dev.onlynelchilling.redischat.model.AntiSpamSettings;
import dev.onlynelchilling.redischat.model.ChatColorSettings;
import dev.onlynelchilling.redischat.model.ModerationSettings;
import dev.onlynelchilling.redischat.model.RedisSettings;
import dev.onlynelchilling.redischat.model.TabSyncSettings;

public record PluginSettings(
        RedisSettings redis,
        String serverName,
        String format,
        ChatColorSettings chatColors,
        TabSyncSettings tabSync,
        AntiSpamSettings antiSpam,
        ModerationSettings moderation
) {
    public PluginSettings {
        if (redis == null) {
            redis = new RedisSettings(true, "127.0.0.1", 6379, "", false, "redischat:messages");
        }
        if (serverName == null || serverName.isBlank()) {
            serverName = "server-1";
        }
        if (format == null || format.isBlank()) {
            format = "[{server}] {player} » {message}";
        }
        if (chatColors == null) {
            chatColors = new ChatColorSettings(false, true, true);
        }
        if (tabSync == null) {
            tabSync = new TabSyncSettings(true, "redischat:players");
        }
        if (antiSpam == null) {
            antiSpam = AntiSpamSettings.defaults();
        }
        if (moderation == null) {
            moderation = ModerationSettings.defaults();
        }
    }

    public PluginSettings(
            RedisSettings redis,
            String serverName,
            String format,
            ChatColorSettings chatColors,
            TabSyncSettings tabSync
    ) {
        this(
                redis,
                serverName,
                format,
                chatColors,
                tabSync,
                AntiSpamSettings.defaults(),
                ModerationSettings.defaults()
        );
    }
}
