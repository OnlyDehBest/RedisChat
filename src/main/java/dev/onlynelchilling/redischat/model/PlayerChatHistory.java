package dev.onlynelchilling.redischat.model;

public record PlayerChatHistory(
        String lastNormalizedMessage,
        long lastMessageTimestampMillis,
        long[] recentTimestampsMillis
) {
    private static final long[] EMPTY_TIMESTAMPS = new long[0];

    public PlayerChatHistory {
        if (lastNormalizedMessage == null) {
            lastNormalizedMessage = "";
        }
        if (recentTimestampsMillis == null) {
            recentTimestampsMillis = EMPTY_TIMESTAMPS;
        }
    }

    public static PlayerChatHistory empty() {
        return new PlayerChatHistory("", 0L, EMPTY_TIMESTAMPS);
    }

    public int countWithinWindow(long nowMillis, long windowMillis) {
        long cutoff = nowMillis - windowMillis;
        int count = 0;
        for (long timestamp : recentTimestampsMillis) {
            if (timestamp >= cutoff) {
                count++;
            }
        }
        return count;
    }

    public PlayerChatHistory recordMessage(String normalizedMessage, long nowMillis, long windowMillis, int maxTracked) {
        long cutoff = nowMillis - windowMillis;
        int validCount = 0;
        for (long timestamp : recentTimestampsMillis) {
            if (timestamp >= cutoff) {
                validCount++;
            }
        }
        int cap = maxTracked > 0 ? maxTracked : 32;
        int newLength = Math.min(validCount + 1, cap);
        long[] updated = new long[newLength];
        int targetIndex = 0;
        int skip = Math.max(0, (validCount + 1) - cap);
        for (long timestamp : recentTimestampsMillis) {
            if (timestamp >= cutoff) {
                if (skip > 0) {
                    skip--;
                } else if (targetIndex < newLength - 1) {
                    updated[targetIndex++] = timestamp;
                }
            }
        }
        updated[newLength - 1] = nowMillis;
        return new PlayerChatHistory(normalizedMessage, nowMillis, updated);
    }
}
