package dev.onlynelchilling.redischat.util;

import dev.onlynelchilling.redischat.cache.ComponentCache;
import dev.onlynelchilling.redischat.config.ConfigHandler;
import dev.onlynelchilling.redischat.model.ChatColorSettings;
import dev.onlynelchilling.redischat.text.ChatMessageFormatter;
import dev.onlynelchilling.redischat.text.LegacyToMiniMessageConverter;
import dev.onlynelchilling.redischat.text.PlayerInputSanitizer;
import net.kyori.adventure.text.Component;

@Deprecated(since = "1.0.0")
public final class MessageUtils {

    private static final LegacyToMiniMessageConverter CONVERTER = new LegacyToMiniMessageConverter();
    private static final PlayerInputSanitizer SANITIZER = new PlayerInputSanitizer();
    private static final ComponentCache CACHE = new ComponentCache(512);
    private static final ChatMessageFormatter FORMATTER = new ChatMessageFormatter(CONVERTER, SANITIZER, CACHE);

    private MessageUtils() {
    }

    public static String sanitize(String text, ConfigHandler config) {
        ChatColorSettings settings = new ChatColorSettings(
                config.miniMessage(),
                config.hexColors(),
                config.legacyColors()
        );
        return SANITIZER.sanitize(text, settings);
    }

    public static Component formatChat(
            String format,
            String server,
            String player,
            String prefix,
            String message,
            ConfigHandler config
    ) {
        ChatColorSettings settings = new ChatColorSettings(
                config.miniMessage(),
                config.hexColors(),
                config.legacyColors()
        );
        return FORMATTER.formatChat(format, server, player, prefix, message, settings);
    }

    public static Component parseLegacy(String text) {
        return FORMATTER.parseConfigComponent(text);
    }

    public static Component parseMessage(String text, ConfigHandler config) {
        ChatColorSettings settings = new ChatColorSettings(
                config.miniMessage(),
                config.hexColors(),
                config.legacyColors()
        );
        return FORMATTER.parsePlayerMessage(text, settings);
    }
}
