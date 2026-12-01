package dev.onlynelchilling.redischat.model;

import java.util.List;

public record ModerationSettings(
        boolean enabled,
        double mlThreshold,
        double maxCapsRatio,
        int minCapsLength,
        int maxRepeatedChars,
        List<String> blockedWords,
        String blockedMessage
) {
    public ModerationSettings {
        if (mlThreshold <= 0.0 || mlThreshold > 1.0) {
            mlThreshold = 0.72;
        }
        if (maxCapsRatio <= 0.0 || maxCapsRatio > 1.0) {
            maxCapsRatio = 0.75;
        }
        if (minCapsLength <= 0) {
            minCapsLength = 6;
        }
        if (maxRepeatedChars <= 0) {
            maxRepeatedChars = 5;
        }
        if (blockedWords == null) {
            blockedWords = List.of();
        } else {
            blockedWords = List.copyOf(blockedWords);
        }
        if (blockedMessage == null || blockedMessage.isBlank()) {
            blockedMessage = "&cYour message was blocked by chat moderation ({reason}).";
        }
    }

    public static ModerationSettings defaults() {
        return new ModerationSettings(
                true,
                0.72,
                0.75,
                6,
                5,
                List.of("free op", "hack client", "ddos"),
                "&cYour message was blocked by chat moderation ({reason})."
        );
    }
}
