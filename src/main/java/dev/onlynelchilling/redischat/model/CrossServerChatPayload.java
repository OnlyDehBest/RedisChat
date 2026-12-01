package dev.onlynelchilling.redischat.model;

import java.util.Optional;

public record CrossServerChatPayload(
        String serverName,
        String playerName,
        String prefix,
        String message
) {
    private static final char DELIMITER = '\0';

    public String encode() {
        int capacity = serverName.length() + playerName.length() + prefix.length() + message.length() + 3;
        StringBuilder builder = new StringBuilder(capacity);
        builder.append(serverName).append(DELIMITER)
                .append(playerName).append(DELIMITER)
                .append(prefix).append(DELIMITER)
                .append(message);
        return builder.toString();
    }

    public static Optional<CrossServerChatPayload> decode(String raw) {
        if (raw == null || raw.isEmpty()) {
            return Optional.empty();
        }
        int first = raw.indexOf(DELIMITER);
        if (first < 0) {
            return Optional.empty();
        }
        int second = raw.indexOf(DELIMITER, first + 1);
        if (second < 0) {
            return Optional.empty();
        }
        int third = raw.indexOf(DELIMITER, second + 1);
        if (third < 0) {
            return Optional.empty();
        }
        return Optional.of(new CrossServerChatPayload(
                raw.substring(0, first),
                raw.substring(first + 1, second),
                raw.substring(second + 1, third),
                raw.substring(third + 1)
        ));
    }
}
