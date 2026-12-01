package dev.onlynelchilling.redischat.model;

public sealed interface ModerationVerdict permits
        ModerationVerdict.Allowed,
        ModerationVerdict.BlockedByAntiSpam,
        ModerationVerdict.BlockedByModerator {

    record Allowed(
            float spamProbability,
            float toxicityProbability
    ) implements ModerationVerdict {
    }

    record BlockedByAntiSpam(
            SpamViolationType violationType,
            float spamProbability,
            String noticeTemplate
    ) implements ModerationVerdict {
    }

    record BlockedByModerator(
            String reason,
            float toxicityProbability,
            String noticeTemplate
    ) implements ModerationVerdict {
    }
}
