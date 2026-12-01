package dev.onlynelchilling.redischat.text;

import dev.onlynelchilling.redischat.cache.ComponentCache;
import dev.onlynelchilling.redischat.cache.ComponentCacheKey;
import dev.onlynelchilling.redischat.model.ChatColorSettings;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.minimessage.tag.standard.StandardTags;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

public final class ChatMessageFormatter {

    private static final MiniMessage SAFE_MINI_MESSAGE = MiniMessage.builder()
            .tags(TagResolver.builder()
                    .resolver(StandardTags.color())
                    .resolver(StandardTags.decorations())
                    .resolver(StandardTags.gradient())
                    .resolver(StandardTags.rainbow())
                    .resolver(StandardTags.reset())
                    .resolver(StandardTags.newline())
                    .build())
            .strict(false)
            .build();

    private static final LegacyComponentSerializer LEGACY_HEX_SERIALIZER = LegacyComponentSerializer.builder()
            .character('§')
            .hexCharacter('#')
            .hexColors()
            .build();

    private final LegacyToMiniMessageConverter legacyConverter;
    private final PlayerInputSanitizer inputSanitizer;
    private final ComponentCache componentCache;

    public ChatMessageFormatter(
            LegacyToMiniMessageConverter legacyConverter,
            PlayerInputSanitizer inputSanitizer,
            ComponentCache componentCache
    ) {
        this.legacyConverter = legacyConverter;
        this.inputSanitizer = inputSanitizer;
        this.componentCache = componentCache;
    }

    public Component parseConfigComponent(String rawConfigText) {
        if (rawConfigText == null || rawConfigText.isEmpty()) {
            return Component.empty();
        }
        ComponentCacheKey cacheKey = new ComponentCacheKey(rawConfigText, true, true, true);
        return componentCache.getOrCompute(cacheKey, key -> {
            String converted = legacyConverter.convert(key.rawText(), key.hexColors(), key.legacyColors());
            return SAFE_MINI_MESSAGE.deserialize(converted);
        });
    }

    public Component parsePlayerMessage(String message, ChatColorSettings settings) {
        if (message == null || message.isEmpty()) {
            return Component.empty();
        }
        if (!settings.miniMessage() && !settings.hexColors() && !settings.legacyColors()) {
            return Component.text(message);
        }
        String sanitized = inputSanitizer.sanitize(message, settings);
        String baseText = settings.miniMessage() ? sanitized : SAFE_MINI_MESSAGE.escapeTags(sanitized);
        String converted = legacyConverter.convert(baseText, settings.hexColors(), settings.legacyColors());
        return SAFE_MINI_MESSAGE.deserialize(converted);
    }

    public Component formatChat(
            String format,
            String serverName,
            String playerName,
            String prefix,
            String message,
            ChatColorSettings settings
    ) {
        String safeFormat = format != null ? format : "[{server}] {player} » {message}";
        String safeServer = serverName != null ? serverName : "";
        String safePlayer = playerName != null ? playerName : "";
        String safePrefix = prefix != null ? prefix : "";

        String cachedTemplate = componentCache.getOrComputeTemplate(safeFormat, raw -> {
            String withTags = raw
                    .replace("{server}", "<server>")
                    .replace("{player}", "<player>")
                    .replace("{prefix}", "<prefix>")
                    .replace("{message}", "<message>");
            return legacyConverter.convert(withTags, true, true);
        });

        String convertedPrefix = safePrefix.isEmpty() ? "" : legacyConverter.convert(safePrefix, true, true);
        String resolvedTemplate = cachedTemplate.replace("<prefix>", convertedPrefix);
        Component renderedMessage = parsePlayerMessage(message, settings);

        TagResolver resolvers = TagResolver.builder()
                .resolver(Placeholder.unparsed("server", safeServer))
                .resolver(Placeholder.unparsed("player", safePlayer))
                .resolver(Placeholder.component("message", renderedMessage))
                .build();

        return SAFE_MINI_MESSAGE.deserialize(resolvedTemplate, resolvers);
    }

    public String toLegacyHex(Component component) {
        if (component == null) {
            return "";
        }
        return LEGACY_HEX_SERIALIZER.serialize(component);
    }
}
