package dev.onlynelchilling.redischat.service;

import dev.onlynelchilling.redischat.config.PluginSettings;
import dev.onlynelchilling.redischat.config.SettingsHolder;
import dev.onlynelchilling.redischat.model.AntiSpamSettings;
import dev.onlynelchilling.redischat.model.ChatFeatureVector;
import dev.onlynelchilling.redischat.model.ModerationScores;
import dev.onlynelchilling.redischat.model.ModerationSettings;
import dev.onlynelchilling.redischat.model.ModerationVerdict;
import dev.onlynelchilling.redischat.model.PlayerChatHistory;
import dev.onlynelchilling.redischat.model.SpamViolationType;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

public final class ChatModerationService {

    private final SettingsHolder settingsHolder;
    private final AntiSpamService antiSpamService;
    private final ChatFeatureExtractor featureExtractor;
    private final Brain4jChatClassifier brain4jClassifier;
    private final AtomicLong processedCounter = new AtomicLong();
    private final AtomicLong spamBlockedCounter = new AtomicLong();
    private final AtomicLong moderationBlockedCounter = new AtomicLong();

    public ChatModerationService(
            SettingsHolder settingsHolder,
            AntiSpamService antiSpamService,
            ChatFeatureExtractor featureExtractor,
            Brain4jChatClassifier brain4jClassifier
    ) {
        this.settingsHolder = settingsHolder;
        this.antiSpamService = antiSpamService;
        this.featureExtractor = featureExtractor;
        this.brain4jClassifier = brain4jClassifier;
    }

    public ModerationVerdict evaluateMessage(
            UUID playerUuid,
            String rawMessage,
            boolean bypassAntiSpam,
            boolean bypassModeration
    ) {
        processedCounter.incrementAndGet();
        PluginSettings settings = settingsHolder.get();
        AntiSpamSettings antiSpamSettings = settings.antiSpam();
        ModerationSettings moderationSettings = settings.moderation();
        long nowMillis = System.currentTimeMillis();

        PlayerChatHistory previousHistory = antiSpamService.peekHistory(playerUuid);
        String normalized = featureExtractor.normalizeForComparison(rawMessage);
        float similarityScore = (float) featureExtractor.computeSimilarity(
                previousHistory.lastNormalizedMessage(),
                normalized
        );
        int recentMessages = previousHistory.countWithinWindow(nowMillis, antiSpamSettings.windowMillis());
        float burstRateScore = Math.min(1.0f, (float) recentMessages / (float) antiSpamSettings.maxMessagesPerWindow());

        if (!bypassAntiSpam && antiSpamSettings.enabled()) {
            ModerationVerdict spamVerdict = antiSpamService.evaluateAndRecord(
                    playerUuid,
                    rawMessage,
                    nowMillis,
                    antiSpamSettings
            );
            if (spamVerdict instanceof ModerationVerdict.BlockedByAntiSpam blocked) {
                spamBlockedCounter.incrementAndGet();
                return blocked;
            }
        }

        if (bypassModeration || !moderationSettings.enabled()) {
            return new ModerationVerdict.Allowed(similarityScore, 0.0f);
        }

        if (featureExtractor.matchesBlockedWord(rawMessage, moderationSettings.blockedWords())) {
            moderationBlockedCounter.incrementAndGet();
            return new ModerationVerdict.BlockedByModerator(
                    "forbidden language",
                    1.0f,
                    moderationSettings.blockedMessage()
            );
        }

        double capsRatio = featureExtractor.capsRatio(rawMessage, moderationSettings.minCapsLength());
        if (capsRatio > moderationSettings.maxCapsRatio()) {
            moderationBlockedCounter.incrementAndGet();
            return new ModerationVerdict.BlockedByModerator(
                    "excessive caps",
                    (float) capsRatio,
                    moderationSettings.blockedMessage()
            );
        }

        int consecutiveRepeats = featureExtractor.maxConsecutiveRepeats(rawMessage);
        if (consecutiveRepeats > moderationSettings.maxRepeatedChars()) {
            moderationBlockedCounter.incrementAndGet();
            return new ModerationVerdict.BlockedByModerator(
                    "character flood",
                    1.0f,
                    moderationSettings.blockedMessage()
            );
        }

        ChatFeatureVector features = featureExtractor.extract(
                rawMessage,
                moderationSettings.blockedWords(),
                moderationSettings.minCapsLength(),
                similarityScore,
                burstRateScore
        );
        ModerationScores mlScores = brain4jClassifier.classify(features);
        float threshold = (float) moderationSettings.mlThreshold();

        if (!bypassAntiSpam && antiSpamSettings.enabled() && mlScores.spamProbability() >= threshold) {
            spamBlockedCounter.incrementAndGet();
            return new ModerationVerdict.BlockedByAntiSpam(
                    SpamViolationType.ML_SPAM_DETECTED,
                    mlScores.spamProbability(),
                    antiSpamSettings.rateLimitMessage()
            );
        }

        if (mlScores.toxicityProbability() >= threshold) {
            moderationBlockedCounter.incrementAndGet();
            return new ModerationVerdict.BlockedByModerator(
                    "Brain4J AI filter",
                    mlScores.toxicityProbability(),
                    moderationSettings.blockedMessage()
            );
        }

        return new ModerationVerdict.Allowed(mlScores.spamProbability(), mlScores.toxicityProbability());
    }

    public long processedCount() {
        return processedCounter.get();
    }

    public long spamBlockedCount() {
        return spamBlockedCounter.get();
    }

    public long moderationBlockedCount() {
        return moderationBlockedCounter.get();
    }

    public Brain4jChatClassifier classifier() {
        return brain4jClassifier;
    }
}
