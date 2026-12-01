package dev.onlynelchilling.redischat.service;

import dev.onlynelchilling.redischat.cache.PlayerSpamTrackerCache;
import dev.onlynelchilling.redischat.config.SettingsHolder;
import dev.onlynelchilling.redischat.model.ModerationVerdict;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

final class ChatModerationServiceTest {

    private static Brain4jChatClassifier sharedClassifier;

    private ChatModerationService moderationService;

    @BeforeAll
    static void setUpClassifier() {
        sharedClassifier = new Brain4jChatClassifier();
    }

    @BeforeEach
    void setUp() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("anti-spam.enabled", true);
        config.set("anti-spam.cooldown-ms", 1000L);
        config.set("anti-spam.max-messages-per-window", 5);
        config.set("anti-spam.window-ms", 10000L);
        config.set("anti-spam.similarity-threshold", 0.85);
        config.set("moderation.enabled", true);
        config.set("moderation.ml-threshold", 0.70);
        config.set("moderation.max-caps-ratio", 0.75);
        config.set("moderation.min-caps-length", 6);
        config.set("moderation.max-repeated-chars", 5);
        config.set("moderation.blocked-words", List.of("free op", "badword"));

        SettingsHolder settingsHolder = new SettingsHolder(config);
        PlayerSpamTrackerCache trackerCache = new PlayerSpamTrackerCache();
        ChatFeatureExtractor extractor = new ChatFeatureExtractor();
        AntiSpamService antiSpamService = new AntiSpamService(trackerCache, extractor);
        moderationService = new ChatModerationService(
                settingsHolder,
                antiSpamService,
                extractor,
                sharedClassifier
        );
    }

    @Test
    void allowsCleanPlayerMessages() {
        ModerationVerdict verdict = moderationService.evaluateMessage(
                UUID.randomUUID(),
                "Cerco diamanti da scambiare allo spawn",
                false,
                false
        );

        assertInstanceOf(ModerationVerdict.Allowed.class, verdict);
        assertEquals(1L, moderationService.processedCount());
    }

    @Test
    void blocksObfuscatedForbiddenWordsAndIncrementsCounter() {
        ModerationVerdict verdict = moderationService.evaluateMessage(
                UUID.randomUUID(),
                "Scrivi subito per avere f.r.3.3 o.p gratis!",
                false,
                false
        );

        assertInstanceOf(ModerationVerdict.BlockedByModerator.class, verdict);
        assertEquals(1L, moderationService.moderationBlockedCount());
    }

    @Test
    void blocksExcessiveCapsMessages() {
        ModerationVerdict verdict = moderationService.evaluateMessage(
                UUID.randomUUID(),
                "GUARDATE TUTTI IL MIO NUOVO NEGOZIO ALLO SPAWN",
                false,
                false
        );

        assertInstanceOf(ModerationVerdict.BlockedByModerator.class, verdict);
    }
}
