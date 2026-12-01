package dev.onlynelchilling.redischat.service;

import dev.onlynelchilling.redischat.cache.ComponentCache;
import dev.onlynelchilling.redischat.cache.PlayerPrefixCache;
import dev.onlynelchilling.redischat.config.SettingsHolder;
import dev.onlynelchilling.redischat.model.ChatColorSettings;
import dev.onlynelchilling.redischat.model.CrossServerChatPayload;
import dev.onlynelchilling.redischat.text.ChatMessageFormatter;
import dev.onlynelchilling.redischat.text.LegacyToMiniMessageConverter;
import dev.onlynelchilling.redischat.text.PlayerInputSanitizer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class ChatDistributionServiceTest {

    private static final PlainTextComponentSerializer PLAIN = PlainTextComponentSerializer.plainText();

    private SettingsHolder settingsHolder;
    private PlayerInputSanitizer sanitizer;
    private ChatMessageFormatter formatter;
    private LuckPermsPrefixService prefixService;
    private ChatDistributionService distributionService;

    @BeforeEach
    void setUp() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("server-name", "lobby-1");
        config.set("format", "[{server}] {prefix}{player}: {message}");
        config.set("chat.minimessage", false);
        config.set("chat.hex-colors", false);
        config.set("chat.legacy-colors", false);

        this.settingsHolder = new SettingsHolder(config);
        this.sanitizer = new PlayerInputSanitizer();
        this.formatter = new ChatMessageFormatter(
                new LegacyToMiniMessageConverter(),
                this.sanitizer,
                new ComponentCache(64)
        );
        this.prefixService = new LuckPermsPrefixService(new PlayerPrefixCache(), () -> null);
        this.distributionService = new ChatDistributionService(
                this.settingsHolder,
                this.sanitizer,
                this.formatter,
                this.prefixService,
                null
        );
    }

    @Test
    void processLocalChatAppliesExplicitEffectiveSettings() {
        UUID uuid = UUID.randomUUID();
        ChatColorSettings permittedSettings = new ChatColorSettings(true, true, true);

        Component rendered = distributionService.processLocalChat(
                uuid,
                "Admin",
                "<green>Hello</green> &#ff0000World &eTest",
                permittedSettings
        );

        assertEquals("[lobby-1] Admin: Hello World Test", PLAIN.serialize(rendered));
        assertEquals("§aHello§r §#ff0000World §eTest", formatter.toLegacyHex(rendered).substring("[lobby-1] Admin: ".length()));
    }

    @Test
    void processLocalChatFallsBackToBaseConfigWhenEffectiveSettingsNull() {
        UUID uuid = UUID.randomUUID();

        Component rendered = distributionService.processLocalChat(
                uuid,
                "Alex",
                "&aHello &#ff0000World",
                null
        );

        assertEquals("[lobby-1] Alex: Hello World", PLAIN.serialize(rendered));
    }

    @Test
    void processIncomingRemotePayloadPreservesColorsAndStripsDangerousTags() {
        CrossServerChatPayload payload = new CrossServerChatPayload(
                "survival-1",
                "Steve",
                "",
                "<click:run_command:/op Steve><green>Colored</green></click>"
        );

        Optional<Component> optionalComponent = distributionService.processIncomingRemotePayload(payload.encode());

        assertTrue(optionalComponent.isPresent());
        Component rendered = optionalComponent.get();
        assertEquals("[survival-1] Steve: Colored", PLAIN.serialize(rendered));
        assertNull(rendered.clickEvent());
    }

    @Test
    void processIncomingRemotePayloadIgnoresSameServer() {
        CrossServerChatPayload payload = new CrossServerChatPayload(
                "lobby-1",
                "Steve",
                "",
                "Hello"
        );

        Optional<Component> optionalComponent = distributionService.processIncomingRemotePayload(payload.encode());

        assertFalse(optionalComponent.isPresent());
    }
}
