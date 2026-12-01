package dev.onlynelchilling.redischat.model;

public record PluginStatusSnapshot(
        String pluginVersion,
        String serverName,
        boolean redisEnabled,
        boolean redisConnected,
        String redisEndpoint,
        boolean tabSyncEnabled,
        int remotePlayersCount,
        boolean antiSpamEnabled,
        boolean moderationEnabled,
        String brain4jVersion,
        int modelNeurons,
        int modelWeights,
        long processedMessages,
        long spamBlockedMessages,
        long moderationBlockedMessages
) {
}
