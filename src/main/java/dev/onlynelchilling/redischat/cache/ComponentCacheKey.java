package dev.onlynelchilling.redischat.cache;

public record ComponentCacheKey(
        String rawText,
        boolean miniMessage,
        boolean hexColors,
        boolean legacyColors
) {
    public ComponentCacheKey {
        if (rawText == null) {
            rawText = "";
        }
    }
}
