package dev.onlynelchilling.redischat.model;

public record AntiSpamSettings(
        boolean enabled,
        long cooldownMillis,
        int maxMessagesPerWindow,
        long windowMillis,
        double similarityThreshold,
        String cooldownMessage,
        String rateLimitMessage,
        String duplicateMessage
) {
    public AntiSpamSettings {
        if (cooldownMillis < 0L) {
            cooldownMillis = 1500L;
        }
        if (maxMessagesPerWindow <= 0) {
            maxMessagesPerWindow = 5;
        }
        if (windowMillis <= 0L) {
            windowMillis = 10000L;
        }
        if (similarityThreshold <= 0.0 || similarityThreshold > 1.0) {
            similarityThreshold = 0.85;
        }
        if (cooldownMessage == null || cooldownMessage.isBlank()) {
            cooldownMessage = "&cPlease wait before sending another message!";
        }
        if (rateLimitMessage == null || rateLimitMessage.isBlank()) {
            rateLimitMessage = "&cYou are sending messages too fast!";
        }
        if (duplicateMessage == null || duplicateMessage.isBlank()) {
            duplicateMessage = "&cPlease do not repeat the same message!";
        }
    }

    public static AntiSpamSettings defaults() {
        return new AntiSpamSettings(
                true,
                1500L,
                5,
                10000L,
                0.85,
                "&cPlease wait before sending another message!",
                "&cYou are sending messages too fast!",
                "&cPlease do not repeat the same message!"
        );
    }
}
