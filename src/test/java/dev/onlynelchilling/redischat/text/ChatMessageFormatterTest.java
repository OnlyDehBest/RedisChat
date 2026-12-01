package dev.onlynelchilling.redischat.text;

import dev.onlynelchilling.redischat.cache.ComponentCache;
import dev.onlynelchilling.redischat.model.ChatColorSettings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

final class ChatMessageFormatterTest {

    private static final PlainTextComponentSerializer PLAIN = PlainTextComponentSerializer.plainText();

    private ComponentCache componentCache;
    private LegacyToMiniMessageConverter converter;
    private PlayerInputSanitizer sanitizer;
    private ChatMessageFormatter formatter;

    @BeforeEach
    void setUp() {
        componentCache = new ComponentCache(128);
        converter = new LegacyToMiniMessageConverter();
        sanitizer = new PlayerInputSanitizer();
        formatter = new ChatMessageFormatter(converter, sanitizer, componentCache);
    }

    @Test
    void formatsChatWithLegacyPrefixAndColors() {
        ChatColorSettings settings = new ChatColorSettings(false, true, true);
        String format = "&8(&7&o{server}&8) • {prefix}{player}&7: &f{message}";

        Component rendered = formatter.formatChat(format, "lobby-1", "Steve", "&c[Admin] ", "&aHello world", settings);

        assertEquals("(lobby-1) • [Admin] Steve: Hello world", PLAIN.serialize(rendered));
    }

    @Test
    void preventsClickAndHoverInjectionInPlayerMessagesWhenMiniMessageDisabled() {
        ChatColorSettings settings = new ChatColorSettings(false, true, true);
        String rawInput = "<click:run_command:/op Steve><hover:show_text:hack>Hello</hover></click>";
        String sanitized = sanitizer.sanitize(rawInput, settings);

        Component rendered = formatter.parsePlayerMessage(sanitized, settings);

        assertEquals("Hello", PLAIN.serialize(rendered));
        assertNull(rendered.clickEvent());
        assertNull(rendered.hoverEvent());
    }

    @Test
    void preventsClickAndHoverInjectionEvenWhenMiniMessageEnabled() {
        ChatColorSettings settings = new ChatColorSettings(true, true, true);
        String rawInput = "<click:run_command:/op Steve><gradient:#ff0000:#00ff00>Hello</gradient></click>";
        String sanitized = sanitizer.sanitize(rawInput, settings);

        Component rendered = formatter.parsePlayerMessage(sanitized, settings);

        assertEquals("Hello", PLAIN.serialize(rendered));
        assertNull(rendered.clickEvent());
    }

    @Test
    void treatsPlayerNameAsUnparsedValuePreventingPlaceholderInjection() {
        ChatColorSettings settings = new ChatColorSettings(true, true, true);
        String format = "[{server}] {prefix}{player}: {message}";

        Component rendered = formatter.formatChat(format, "survival", "<red>{message}", "", "SafeText", settings);

        assertEquals("[survival] <red>{message}: SafeText", PLAIN.serialize(rendered));
    }

    @Test
    void cachesConfigComponentsAndReplacesCacheOnInvalidation() {
        Component first = formatter.parseConfigComponent("&6RedisChat v1.0.0");
        Component second = formatter.parseConfigComponent("&6RedisChat v1.0.0");

        assertSame(first, second);

        componentCache.invalidateAll();
        Component afterInvalidation = formatter.parseConfigComponent("&6RedisChat v1.0.0");

        assertEquals(first, afterInvalidation);
        assertNotSame(first, afterInvalidation);
    }
}
