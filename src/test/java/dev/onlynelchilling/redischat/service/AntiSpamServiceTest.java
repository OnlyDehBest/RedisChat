package dev.onlynelchilling.redischat.service;

import dev.onlynelchilling.redischat.cache.PlayerSpamTrackerCache;
import dev.onlynelchilling.redischat.model.AntiSpamSettings;
import dev.onlynelchilling.redischat.model.ModerationVerdict;
import dev.onlynelchilling.redischat.model.SpamViolationType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

final class AntiSpamServiceTest {

    private PlayerSpamTrackerCache trackerCache;
    private ChatFeatureExtractor featureExtractor;
    private AntiSpamService antiSpamService;
    private AntiSpamSettings settings;

    @BeforeEach
    void setUp() {
        trackerCache = new PlayerSpamTrackerCache();
        featureExtractor = new ChatFeatureExtractor();
        antiSpamService = new AntiSpamService(trackerCache, featureExtractor);
        settings = new AntiSpamSettings(
                true,
                1500L,
                3,
                10000L,
                0.85,
                "&cCooldown!",
                "&cRate limit!",
                "&cDuplicate!"
        );
    }

    @Test
    void blocksMessagesSentInsideCooldownInterval() {
        UUID playerUuid = UUID.randomUUID();

        ModerationVerdict first = antiSpamService.evaluateAndRecord(
                playerUuid,
                "Primo messaggio",
                1000L,
                settings
        );
        ModerationVerdict second = antiSpamService.evaluateAndRecord(
                playerUuid,
                "Secondo messaggio diverso",
                1500L,
                settings
        );

        assertInstanceOf(ModerationVerdict.Allowed.class, first);
        ModerationVerdict.BlockedByAntiSpam blocked = assertInstanceOf(ModerationVerdict.BlockedByAntiSpam.class, second);
        assertEquals(SpamViolationType.COOLDOWN, blocked.violationType());
    }

    @Test
    void blocksDuplicateOrHighlySimilarMessages() {
        UUID playerUuid = UUID.randomUUID();

        ModerationVerdict first = antiSpamService.evaluateAndRecord(
                playerUuid,
                "Vendo spada di diamante al mercato",
                1000L,
                settings
        );
        ModerationVerdict duplicate = antiSpamService.evaluateAndRecord(
                playerUuid,
                "Vendo spada di diamante al mercato!",
                3000L,
                settings
        );

        assertInstanceOf(ModerationVerdict.Allowed.class, first);
        ModerationVerdict.BlockedByAntiSpam blocked = assertInstanceOf(ModerationVerdict.BlockedByAntiSpam.class, duplicate);
        assertEquals(SpamViolationType.DUPLICATE_MESSAGE, blocked.violationType());
    }

    @Test
    void blocksBurstExceedingMaxMessagesPerWindow() {
        UUID playerUuid = UUID.randomUUID();

        assertInstanceOf(ModerationVerdict.Allowed.class,
                antiSpamService.evaluateAndRecord(playerUuid, "Uno alfa", 1000L, settings));
        assertInstanceOf(ModerationVerdict.Allowed.class,
                antiSpamService.evaluateAndRecord(playerUuid, "Due beta", 3000L, settings));
        assertInstanceOf(ModerationVerdict.Allowed.class,
                antiSpamService.evaluateAndRecord(playerUuid, "Tre gamma", 5000L, settings));

        ModerationVerdict fourth = antiSpamService.evaluateAndRecord(
                playerUuid,
                "Quattro delta",
                7000L,
                settings
        );

        ModerationVerdict.BlockedByAntiSpam blocked = assertInstanceOf(ModerationVerdict.BlockedByAntiSpam.class, fourth);
        assertEquals(SpamViolationType.RATE_LIMIT, blocked.violationType());
    }
}
