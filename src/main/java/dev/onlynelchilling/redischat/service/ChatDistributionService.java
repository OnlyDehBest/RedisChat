package dev.onlynelchilling.redischat.service;

import dev.onlynelchilling.redischat.config.PluginSettings;
import dev.onlynelchilling.redischat.config.SettingsHolder;
import dev.onlynelchilling.redischat.model.ChatColorSettings;
import dev.onlynelchilling.redischat.model.CrossServerChatPayload;
import dev.onlynelchilling.redischat.repository.RedisMessengerRepository;
import dev.onlynelchilling.redischat.text.ChatMessageFormatter;
import dev.onlynelchilling.redischat.text.PlayerInputSanitizer;
import net.kyori.adventure.text.Component;

import java.util.Optional;
import java.util.UUID;

public final class ChatDistributionService {

    private static final ChatColorSettings REMOTE_CHAT_COLORS = new ChatColorSettings(true, true, true);

    private final SettingsHolder settingsHolder;
    private final PlayerInputSanitizer inputSanitizer;
    private final ChatMessageFormatter messageFormatter;
    private final LuckPermsPrefixService prefixService;
    private volatile RedisMessengerRepository redisRepository;

    public ChatDistributionService(
            SettingsHolder settingsHolder,
            PlayerInputSanitizer inputSanitizer,
            ChatMessageFormatter messageFormatter,
            LuckPermsPrefixService prefixService,
            RedisMessengerRepository redisRepository
    ) {
        this.settingsHolder = settingsHolder;
        this.inputSanitizer = inputSanitizer;
        this.messageFormatter = messageFormatter;
        this.prefixService = prefixService;
        this.redisRepository = redisRepository;
    }

    public void updateRedisRepository(RedisMessengerRepository redisRepository) {
        this.redisRepository = redisRepository;
    }

    public Component processLocalChat(UUID playerUuid, String playerName, String rawMessage) {
        return processLocalChat(playerUuid, playerName, rawMessage, settingsHolder.get().chatColors());
    }

    public Component processLocalChat(
            UUID playerUuid,
            String playerName,
            String rawMessage,
            ChatColorSettings colorSettings
    ) {
        PluginSettings settings = settingsHolder.get();
        ChatColorSettings effectiveColors = colorSettings != null ? colorSettings : settings.chatColors();
        String sanitizedMessage = inputSanitizer.sanitize(rawMessage, effectiveColors);
        String prefix = prefixService.resolvePrefix(playerUuid);

        RedisMessengerRepository activeRepository = this.redisRepository;
        if (activeRepository != null) {
            CrossServerChatPayload payload = new CrossServerChatPayload(
                    settings.serverName(),
                    playerName,
                    prefix,
                    sanitizedMessage
            );
            activeRepository.publishChat(payload);
        }

        return messageFormatter.formatChat(
                settings.format(),
                settings.serverName(),
                playerName,
                prefix,
                sanitizedMessage,
                effectiveColors
        );
    }

    public ChatColorSettings baseChatColorSettings() {
        return settingsHolder.get().chatColors();
    }

    public Optional<Component> processIncomingRemotePayload(String rawPayload) {
        Optional<CrossServerChatPayload> decoded = CrossServerChatPayload.decode(rawPayload);
        if (decoded.isEmpty()) {
            return Optional.empty();
        }
        CrossServerChatPayload payload = decoded.get();
        PluginSettings settings = settingsHolder.get();
        if (payload.serverName().equals(settings.serverName())) {
            return Optional.empty();
        }
        String sanitizedMessage = inputSanitizer.sanitize(payload.message(), REMOTE_CHAT_COLORS);
        Component formatted = messageFormatter.formatChat(
                settings.format(),
                payload.serverName(),
                payload.playerName(),
                payload.prefix(),
                sanitizedMessage,
                REMOTE_CHAT_COLORS
        );
        return Optional.of(formatted);
    }
}
