package dev.onlynelchilling.redischat.service;

import dev.onlynelchilling.redischat.cache.PlayerSpamTrackerCache;
import dev.onlynelchilling.redischat.model.AntiSpamSettings;
import dev.onlynelchilling.redischat.model.ModerationVerdict;
import dev.onlynelchilling.redischat.model.PlayerChatHistory;
import dev.onlynelchilling.redischat.model.SpamViolationType;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

public final class AntiSpamService {

    private final PlayerSpamTrackerCache trackerCache;
    private final ChatFeatureExtractor featureExtractor;

    public AntiSpamService(PlayerSpamTrackerCache trackerCache, ChatFeatureExtractor featureExtractor) {
        this.trackerCache = trackerCache;
        this.featureExtractor = featureExtractor;
    }

    public ModerationVerdict evaluateAndRecord(
            UUID playerUuid,
            String rawMessage,
            long nowMillis,
            AntiSpamSettings settings
    ) {
        if (!settings.enabled() || playerUuid == null) {
            return new ModerationVerdict.Allowed(0.0f, 0.0f);
        }

        String normalized = featureExtractor.normalizeForComparison(rawMessage);
        AtomicReference<PlayerChatHistory> historyRef = trackerCache.getOrCreate(playerUuid);

        while (true) {
            PlayerChatHistory previous = historyRef.get();

            if (previous.lastMessageTimestampMillis() > 0L) {
                long elapsed = nowMillis - previous.lastMessageTimestampMillis();
                if (elapsed >= 0L && elapsed < settings.cooldownMillis()) {
                    return new ModerationVerdict.BlockedByAntiSpam(
                            SpamViolationType.COOLDOWN,
                            1.0f,
                            settings.cooldownMessage()
                    );
                }
            }

            int messagesInWindow = previous.countWithinWindow(nowMillis, settings.windowMillis());
            if (messagesInWindow >= settings.maxMessagesPerWindow()) {
                return new ModerationVerdict.BlockedByAntiSpam(
                        SpamViolationType.RATE_LIMIT,
                        1.0f,
                        settings.rateLimitMessage()
                );
            }

            double similarity = featureExtractor.computeSimilarity(previous.lastNormalizedMessage(), normalized);
            if (!previous.lastNormalizedMessage().isEmpty() && similarity >= settings.similarityThreshold()) {
                return new ModerationVerdict.BlockedByAntiSpam(
                        SpamViolationType.DUPLICATE_MESSAGE,
                        (float) similarity,
                        settings.duplicateMessage()
                );
            }

            PlayerChatHistory updated = previous.recordMessage(
                    normalized,
                    nowMillis,
                    settings.windowMillis(),
                    settings.maxMessagesPerWindow() + 4
            );
            if (historyRef.compareAndSet(previous, updated)) {
                float burstRatio = Math.min(1.0f, (float) (messagesInWindow + 1) / (float) settings.maxMessagesPerWindow());
                return new ModerationVerdict.Allowed(Math.max((float) similarity, burstRatio), 0.0f);
            }
        }
    }

    public PlayerChatHistory peekHistory(UUID playerUuid) {
        if (playerUuid == null) {
            return PlayerChatHistory.empty();
        }
        return trackerCache.getOrCreate(playerUuid).get();
    }

    public void invalidatePlayer(UUID playerUuid) {
        trackerCache.invalidate(playerUuid);
    }

    public void invalidateAll() {
        trackerCache.invalidateAll();
    }
}
