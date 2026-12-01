package dev.onlynelchilling.redischat.service;

import dev.onlynelchilling.redischat.config.PluginSettings;
import dev.onlynelchilling.redischat.config.SettingsHolder;
import dev.onlynelchilling.redischat.model.PluginStatusSnapshot;
import dev.onlynelchilling.redischat.repository.RedisMessengerRepository;

import java.util.function.Supplier;

public final class PluginStatusService {

    private final String pluginVersion;
    private final SettingsHolder settingsHolder;
    private final Supplier<RedisMessengerRepository> redisRepositorySupplier;
    private final ChatModerationService moderationService;

    public PluginStatusService(
            String pluginVersion,
            SettingsHolder settingsHolder,
            Supplier<RedisMessengerRepository> redisRepositorySupplier,
            ChatModerationService moderationService
    ) {
        this.pluginVersion = pluginVersion;
        this.settingsHolder = settingsHolder;
        this.redisRepositorySupplier = redisRepositorySupplier;
        this.moderationService = moderationService;
    }

    public PluginStatusSnapshot captureSnapshot() {
        PluginSettings settings = settingsHolder.get();
        RedisMessengerRepository repository = redisRepositorySupplier.get();
        boolean redisConnected = repository != null && repository.isConnected();
        int remotePlayers = repository != null ? repository.getRemotePlayers().size() : 0;
        String endpoint = settings.redis().host() + ":" + settings.redis().port();

        Brain4jChatClassifier classifier = moderationService.classifier();
        return new PluginStatusSnapshot(
                pluginVersion,
                settings.serverName(),
                settings.redis().enabled(),
                redisConnected,
                endpoint,
                settings.tabSync().enabled(),
                remotePlayers,
                settings.antiSpam().enabled(),
                settings.moderation().enabled(),
                classifier.brain4jVersion(),
                classifier.totalNeurons(),
                classifier.totalWeights(),
                moderationService.processedCount(),
                moderationService.spamBlockedCount(),
                moderationService.moderationBlockedCount()
        );
    }
}
