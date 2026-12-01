package dev.onlynelchilling.redischat.config;

import dev.onlynelchilling.redischat.model.AntiSpamSettings;
import dev.onlynelchilling.redischat.model.ChatColorSettings;
import dev.onlynelchilling.redischat.model.ModerationSettings;
import dev.onlynelchilling.redischat.model.RedisSettings;
import dev.onlynelchilling.redischat.model.TabSyncSettings;
import org.bukkit.configuration.ConfigurationSection;

import java.util.List;

public final class YamlSettingsLoader {

    private static final List<String> DEFAULT_BLOCKED_WORDS = List.of("free op", "hack client", "ddos");

    public PluginSettings load(ConfigurationSection config) {
        RedisSettings redis = new RedisSettings(
                config.getBoolean("redis.enabled", true),
                config.getString("redis.host", "127.0.0.1"),
                config.getInt("redis.port", 6379),
                config.getString("redis.password", ""),
                config.getBoolean("redis.use-ssl", false),
                config.getString("redis.channel", "redischat:messages")
        );
        ChatColorSettings chatColors = new ChatColorSettings(
                config.getBoolean("chat.minimessage", false),
                config.getBoolean("chat.hex-colors", true),
                config.getBoolean("chat.legacy-colors", true)
        );
        TabSyncSettings tabSync = new TabSyncSettings(
                config.getBoolean("tab-sync.enabled", true),
                config.getString("tab-sync.redis-key", "redischat:players")
        );
        AntiSpamSettings antiSpam = new AntiSpamSettings(
                config.getBoolean("anti-spam.enabled", true),
                config.getLong("anti-spam.cooldown-ms", 1500L),
                config.getInt("anti-spam.max-messages-per-window", 5),
                config.getLong("anti-spam.window-ms", 10000L),
                config.getDouble("anti-spam.similarity-threshold", 0.85),
                config.getString("anti-spam.cooldown-message", "&cPlease wait before sending another message!"),
                config.getString("anti-spam.rate-limit-message", "&cYou are sending messages too fast!"),
                config.getString("anti-spam.duplicate-message", "&cPlease do not repeat the same message!")
        );
        List<String> blockedWords = config.contains("moderation.blocked-words")
                ? config.getStringList("moderation.blocked-words")
                : DEFAULT_BLOCKED_WORDS;
        ModerationSettings moderation = new ModerationSettings(
                config.getBoolean("moderation.enabled", true),
                config.getDouble("moderation.ml-threshold", 0.72),
                config.getDouble("moderation.max-caps-ratio", 0.75),
                config.getInt("moderation.min-caps-length", 6),
                config.getInt("moderation.max-repeated-chars", 5),
                blockedWords,
                config.getString("moderation.blocked-message", "&cYour message was blocked by chat moderation ({reason}).")
        );
        return new PluginSettings(
                redis,
                config.getString("server-name", "server-1"),
                config.getString("format", "[{server}] {player} » {message}"),
                chatColors,
                tabSync,
                antiSpam,
                moderation
        );
    }
}
