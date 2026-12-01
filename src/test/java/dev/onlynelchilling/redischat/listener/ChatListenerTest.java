package dev.onlynelchilling.redischat.listener;

import dev.onlynelchilling.redischat.cache.ComponentCache;
import dev.onlynelchilling.redischat.cache.PlayerPrefixCache;
import dev.onlynelchilling.redischat.cache.PlayerSpamTrackerCache;
import dev.onlynelchilling.redischat.config.SettingsHolder;
import dev.onlynelchilling.redischat.service.AntiSpamService;
import dev.onlynelchilling.redischat.service.Brain4jChatClassifier;
import dev.onlynelchilling.redischat.service.ChatColorPermissionService;
import dev.onlynelchilling.redischat.service.ChatDistributionService;
import dev.onlynelchilling.redischat.service.ChatFeatureExtractor;
import dev.onlynelchilling.redischat.service.ChatModerationService;
import dev.onlynelchilling.redischat.service.LuckPermsPrefixService;
import dev.onlynelchilling.redischat.text.ChatMessageFormatter;
import dev.onlynelchilling.redischat.text.LegacyToMiniMessageConverter;
import dev.onlynelchilling.redischat.text.PlayerInputSanitizer;
import io.papermc.paper.chat.ChatRenderer;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.chat.SignedMessage;
import net.kyori.adventure.text.Component;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockito.Mockito;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class ChatListenerTest {

    private ServerMock server;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void cancelsChatEventAndBroadcastsFormattedComponent() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("server-name", "lobby-1");
        config.set("format", "[{server}] {prefix}{player}: {message}");
        config.set("chat.minimessage", false);
        config.set("chat.hex-colors", true);
        config.set("chat.legacy-colors", true);

        SettingsHolder settingsHolder = new SettingsHolder(config);
        LegacyToMiniMessageConverter converter = new LegacyToMiniMessageConverter();
        PlayerInputSanitizer sanitizer = new PlayerInputSanitizer();
        ChatMessageFormatter formatter = new ChatMessageFormatter(converter, sanitizer, new ComponentCache(64));
        LuckPermsPrefixService prefixService = new LuckPermsPrefixService(new PlayerPrefixCache(), () -> null);
        ChatDistributionService distributionService = new ChatDistributionService(
                settingsHolder,
                sanitizer,
                formatter,
                prefixService,
                null
        );
        ChatListener listener = new ChatListener(distributionService);

        PlayerMock sender = server.addPlayer("Alex");
        Set<Audience> viewers = new HashSet<>();
        viewers.add(sender);
        SignedMessage signedMessage = Mockito.mock(SignedMessage.class);

        AsyncChatEvent event = new AsyncChatEvent(
                true,
                sender,
                viewers,
                ChatRenderer.defaultRenderer(),
                Component.text("&aCiao mondo"),
                Component.text("&aCiao mondo"),
                signedMessage
        );

        listener.onChat(event);

        assertTrue(event.isCancelled());
        assertEquals("[lobby-1] Alex: §aCiao mondo", sender.nextMessage());
    }

    @Test
    void blocksModeratedMessagesWithoutBroadcastingToOtherPlayers() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("server-name", "lobby-1");
        config.set("format", "[{server}] {prefix}{player}: {message}");
        config.set("moderation.enabled", true);
        config.set("moderation.blocked-words", List.of("free op"));
        config.set("moderation.blocked-message", "&cBlocked ({reason})");

        SettingsHolder settingsHolder = new SettingsHolder(config);
        LegacyToMiniMessageConverter converter = new LegacyToMiniMessageConverter();
        PlayerInputSanitizer sanitizer = new PlayerInputSanitizer();
        ChatMessageFormatter formatter = new ChatMessageFormatter(converter, sanitizer, new ComponentCache(64));
        LuckPermsPrefixService prefixService = new LuckPermsPrefixService(new PlayerPrefixCache(), () -> null);
        ChatDistributionService distributionService = new ChatDistributionService(
                settingsHolder,
                sanitizer,
                formatter,
                prefixService,
                null
        );
        ChatFeatureExtractor extractor = new ChatFeatureExtractor();
        AntiSpamService antiSpamService = new AntiSpamService(new PlayerSpamTrackerCache(), extractor);
        ChatModerationService moderationService = new ChatModerationService(
                settingsHolder,
                antiSpamService,
                extractor,
                new Brain4jChatClassifier()
        );
        ChatListener listener = new ChatListener(distributionService, moderationService, formatter);

        PlayerMock sender = server.addPlayer("Spammer");
        PlayerMock bystander = server.addPlayer("Bystander");
        Set<Audience> viewers = new HashSet<>();
        viewers.add(sender);
        viewers.add(bystander);
        SignedMessage signedMessage = Mockito.mock(SignedMessage.class);

        AsyncChatEvent event = new AsyncChatEvent(
                true,
                sender,
                viewers,
                ChatRenderer.defaultRenderer(),
                Component.text("Click here for free op now"),
                Component.text("Click here for free op now"),
                signedMessage
        );

        listener.onChat(event);

        assertTrue(event.isCancelled());
        assertEquals("§cBlocked (forbidden language)", sender.nextMessage());
        assertNull(bystander.nextMessage());
    }

    @Test
    void stripsColorsWhenDisabledInConfigAndSenderHasNoPermission() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("server-name", "lobby-1");
        config.set("format", "[{server}] {prefix}{player}: {message}");
        config.set("chat.minimessage", false);
        config.set("chat.hex-colors", false);
        config.set("chat.legacy-colors", false);

        SettingsHolder settingsHolder = new SettingsHolder(config);
        LegacyToMiniMessageConverter converter = new LegacyToMiniMessageConverter();
        PlayerInputSanitizer sanitizer = new PlayerInputSanitizer();
        ChatMessageFormatter formatter = new ChatMessageFormatter(converter, sanitizer, new ComponentCache(64));
        LuckPermsPrefixService prefixService = new LuckPermsPrefixService(new PlayerPrefixCache(), () -> null);
        ChatDistributionService distributionService = new ChatDistributionService(
                settingsHolder,
                sanitizer,
                formatter,
                prefixService,
                null
        );
        ChatColorPermissionService permissionService = new ChatColorPermissionService();
        ChatListener listener = new ChatListener(distributionService, null, formatter, permissionService, settingsHolder);

        PlayerMock sender = server.addPlayer("Alex");
        Set<Audience> viewers = new HashSet<>();
        viewers.add(sender);
        SignedMessage signedMessage = Mockito.mock(SignedMessage.class);

        AsyncChatEvent event = new AsyncChatEvent(
                true,
                sender,
                viewers,
                ChatRenderer.defaultRenderer(),
                Component.text("&aHello &#ff0000World <gradient:#ff0000:#00ff00>Grad</gradient>"),
                Component.text("&aHello &#ff0000World <gradient:#ff0000:#00ff00>Grad</gradient>"),
                signedMessage
        );

        listener.onChat(event);

        assertTrue(event.isCancelled());
        assertEquals("[lobby-1] Alex: Hello World Grad", sender.nextMessage());
    }

    @Test
    void allowsAllColorFormatsWhenSenderHasBypassPermissionEvenIfDisabledInConfig() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("server-name", "lobby-1");
        config.set("format", "[{server}] {prefix}{player}: {message}");
        config.set("chat.minimessage", false);
        config.set("chat.hex-colors", false);
        config.set("chat.legacy-colors", false);

        SettingsHolder settingsHolder = new SettingsHolder(config);
        LegacyToMiniMessageConverter converter = new LegacyToMiniMessageConverter();
        PlayerInputSanitizer sanitizer = new PlayerInputSanitizer();
        ChatMessageFormatter formatter = new ChatMessageFormatter(converter, sanitizer, new ComponentCache(64));
        LuckPermsPrefixService prefixService = new LuckPermsPrefixService(new PlayerPrefixCache(), () -> null);
        ChatDistributionService distributionService = new ChatDistributionService(
                settingsHolder,
                sanitizer,
                formatter,
                prefixService,
                null
        );
        ChatColorPermissionService permissionService = new ChatColorPermissionService();
        ChatListener listener = new ChatListener(distributionService, null, formatter, permissionService, settingsHolder);

        PlayerMock sender = server.addPlayer("Admin");
        sender.addAttachment(MockBukkit.createMockPlugin(), ChatColorPermissionService.BYPASS_ALL_COLORS_PERMISSION, true);
        Set<Audience> viewers = new HashSet<>();
        viewers.add(sender);
        SignedMessage signedMessage = Mockito.mock(SignedMessage.class);

        AsyncChatEvent event = new AsyncChatEvent(
                true,
                sender,
                viewers,
                ChatRenderer.defaultRenderer(),
                Component.text("&aGreen &#ff0000Red <bold>Bold</bold>"),
                Component.text("&aGreen &#ff0000Red <bold>Bold</bold>"),
                signedMessage
        );

        listener.onChat(event);

        assertTrue(event.isCancelled());
        assertEquals("[lobby-1] Admin: §aGreen §x§f§f§0§0§0§0Red §lBold", sender.nextMessage());
    }

    @Test
    void allowsHexWhenSenderHasHexPermissionEvenIfDisabledInConfig() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("server-name", "lobby-1");
        config.set("format", "[{server}] {prefix}{player}: {message}");
        config.set("chat.minimessage", false);
        config.set("chat.hex-colors", false);
        config.set("chat.legacy-colors", false);

        SettingsHolder settingsHolder = new SettingsHolder(config);
        LegacyToMiniMessageConverter converter = new LegacyToMiniMessageConverter();
        PlayerInputSanitizer sanitizer = new PlayerInputSanitizer();
        ChatMessageFormatter formatter = new ChatMessageFormatter(converter, sanitizer, new ComponentCache(64));
        LuckPermsPrefixService prefixService = new LuckPermsPrefixService(new PlayerPrefixCache(), () -> null);
        ChatDistributionService distributionService = new ChatDistributionService(
                settingsHolder,
                sanitizer,
                formatter,
                prefixService,
                null
        );
        ChatColorPermissionService permissionService = new ChatColorPermissionService();
        ChatListener listener = new ChatListener(distributionService, null, formatter, permissionService, settingsHolder);

        PlayerMock sender = server.addPlayer("HexUser");
        sender.addAttachment(MockBukkit.createMockPlugin(), ChatColorPermissionService.HEX_PERMISSION, true);
        Set<Audience> viewers = new HashSet<>();
        viewers.add(sender);
        SignedMessage signedMessage = Mockito.mock(SignedMessage.class);

        AsyncChatEvent event = new AsyncChatEvent(
                true,
                sender,
                viewers,
                ChatRenderer.defaultRenderer(),
                Component.text("&#ff0000Red &aGreen"),
                Component.text("&#ff0000Red &aGreen"),
                signedMessage
        );

        listener.onChat(event);

        assertTrue(event.isCancelled());
        assertEquals("[lobby-1] HexUser: §x§f§f§0§0§0§0Red Green", sender.nextMessage());
    }

    @Test
    void allowsMiniMessageWhenSenderHasMiniMessagePermissionEvenIfDisabledInConfig() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("server-name", "lobby-1");
        config.set("format", "[{server}] {prefix}{player}: {message}");
        config.set("chat.minimessage", false);
        config.set("chat.hex-colors", false);
        config.set("chat.legacy-colors", false);

        SettingsHolder settingsHolder = new SettingsHolder(config);
        LegacyToMiniMessageConverter converter = new LegacyToMiniMessageConverter();
        PlayerInputSanitizer sanitizer = new PlayerInputSanitizer();
        ChatMessageFormatter formatter = new ChatMessageFormatter(converter, sanitizer, new ComponentCache(64));
        LuckPermsPrefixService prefixService = new LuckPermsPrefixService(new PlayerPrefixCache(), () -> null);
        ChatDistributionService distributionService = new ChatDistributionService(
                settingsHolder,
                sanitizer,
                formatter,
                prefixService,
                null
        );
        ChatColorPermissionService permissionService = new ChatColorPermissionService();
        ChatListener listener = new ChatListener(distributionService, null, formatter, permissionService, settingsHolder);

        PlayerMock sender = server.addPlayer("MiniUser");
        sender.addAttachment(MockBukkit.createMockPlugin(), ChatColorPermissionService.MINIMESSAGE_PERMISSION, true);
        Set<Audience> viewers = new HashSet<>();
        viewers.add(sender);
        SignedMessage signedMessage = Mockito.mock(SignedMessage.class);

        AsyncChatEvent event = new AsyncChatEvent(
                true,
                sender,
                viewers,
                ChatRenderer.defaultRenderer(),
                Component.text("<green>Green</green> &cRed"),
                Component.text("<green>Green</green> &cRed"),
                signedMessage
        );

        listener.onChat(event);

        assertTrue(event.isCancelled());
        assertEquals("[lobby-1] MiniUser: §aGreen§r Red", sender.nextMessage());
    }

    @Test
    void allowsLegacyWhenSenderHasLegacyPermissionEvenIfDisabledInConfig() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("server-name", "lobby-1");
        config.set("format", "[{server}] {prefix}{player}: {message}");
        config.set("chat.minimessage", false);
        config.set("chat.hex-colors", false);
        config.set("chat.legacy-colors", false);

        SettingsHolder settingsHolder = new SettingsHolder(config);
        LegacyToMiniMessageConverter converter = new LegacyToMiniMessageConverter();
        PlayerInputSanitizer sanitizer = new PlayerInputSanitizer();
        ChatMessageFormatter formatter = new ChatMessageFormatter(converter, sanitizer, new ComponentCache(64));
        LuckPermsPrefixService prefixService = new LuckPermsPrefixService(new PlayerPrefixCache(), () -> null);
        ChatDistributionService distributionService = new ChatDistributionService(
                settingsHolder,
                sanitizer,
                formatter,
                prefixService,
                null
        );
        ChatColorPermissionService permissionService = new ChatColorPermissionService();
        ChatListener listener = new ChatListener(distributionService, null, formatter, permissionService, settingsHolder);

        PlayerMock sender = server.addPlayer("LegacyUser");
        sender.addAttachment(MockBukkit.createMockPlugin(), ChatColorPermissionService.LEGACY_PERMISSION, true);
        Set<Audience> viewers = new HashSet<>();
        viewers.add(sender);
        SignedMessage signedMessage = Mockito.mock(SignedMessage.class);

        AsyncChatEvent event = new AsyncChatEvent(
                true,
                sender,
                viewers,
                ChatRenderer.defaultRenderer(),
                Component.text("&bAqua &#ff0000Red"),
                Component.text("&bAqua &#ff0000Red"),
                signedMessage
        );

        listener.onChat(event);

        assertTrue(event.isCancelled());
        assertEquals("[lobby-1] LegacyUser: §bAqua Red", sender.nextMessage());
    }
}
