package dev.onlynelchilling.redischat.util;

import dev.onlynelchilling.redischat.config.ConfigHandler;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.minimessage.tag.standard.StandardTags;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

import java.util.Map;
import java.util.regex.Pattern;

public final class MessageUtils {

    private static final MiniMessage FULL_MINI = MiniMessage.miniMessage();

    private static final MiniMessage SAFE_MINI = MiniMessage.builder()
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

    private static final LegacyComponentSerializer LEGACY_HEX = LegacyComponentSerializer.builder()
            .character('§')
            .hexCharacter('#')
            .hexColors()
            .build();

    private static final LegacyComponentSerializer LEGACY_NO_HEX = LegacyComponentSerializer.builder()
            .character('§')
            .build();

    private static final Pattern LEGACY_PATTERN = Pattern.compile("[&§][0-9a-fk-orA-FK-OR]");
    private static final Pattern HEX_PATTERN = Pattern.compile("[&§]#[0-9a-fA-F]{6}");
    private static final Pattern DANGEROUS_TAG = Pattern.compile(
            "(?i)</?(?:click|hover|insertion|font|selector|score|nbt|translatable|keybind)(?::[^>]*)?>"); 

    private static final Map<Character, String> LEGACY_TO_MM = Map.ofEntries(
            Map.entry('0', "<black>"), Map.entry('1', "<dark_blue>"), Map.entry('2', "<dark_green>"),
            Map.entry('3', "<dark_aqua>"), Map.entry('4', "<dark_red>"), Map.entry('5', "<dark_purple>"),
            Map.entry('6', "<gold>"), Map.entry('7', "<gray>"), Map.entry('8', "<dark_gray>"),
            Map.entry('9', "<blue>"), Map.entry('a', "<green>"), Map.entry('b', "<aqua>"),
            Map.entry('c', "<red>"), Map.entry('d', "<light_purple>"), Map.entry('e', "<yellow>"),
            Map.entry('f', "<white>"), Map.entry('k', "<obfuscated>"), Map.entry('l', "<bold>"),
            Map.entry('m', "<strikethrough>"), Map.entry('n', "<underlined>"), Map.entry('o', "<italic>"),
            Map.entry('r', "<reset>")
    );

    private MessageUtils() {}

    public static String sanitize(String text, ConfigHandler config) {
        text = DANGEROUS_TAG.matcher(text).replaceAll("");
        if (!config.miniMessage()) text = FULL_MINI.stripTags(text);
        if (!config.hexColors()) text = HEX_PATTERN.matcher(text).replaceAll("");
        if (!config.legacyColors()) text = LEGACY_PATTERN.matcher(text).replaceAll("");
        return text;
    }

    public static Component formatChat(String format, String server, String player,
                                        String prefix, String message, ConfigHandler config) {
        String base = format
                .replace("{server}", server)
                .replace("{player}", player)
                .replace("{prefix}", prefix);

        int idx = base.indexOf("{message}");
        if (idx == -1) return parseLegacy(base);

        String before = base.substring(0, idx);
        String after = base.substring(idx + 9);

        Component beforeComp = parseLegacy(before);
        Component messageComp = parseMessage(message, config);
        Component afterComp = after.isEmpty() ? Component.empty() : parseLegacy(after);

        return beforeComp.append(messageComp).append(afterComp);
    }

    public static Component parseLegacy(String text) {
        return LEGACY_HEX.deserialize(text.replace('&', '§'));
    }

    public static Component parseMessage(String text, ConfigHandler config) {
        if (config.miniMessage()) {
            String processed = text;
            if (config.legacyColors() || config.hexColors()) {
                processed = convertLegacyToMiniMessage(processed, config);
            }
            return SAFE_MINI.deserialize(processed);
        }
        if (config.legacyColors() && config.hexColors()) {
            return LEGACY_HEX.deserialize(text.replace('&', '§'));
        }
        if (config.legacyColors()) {
            return LEGACY_NO_HEX.deserialize(text.replace('&', '§'));
        }
        if (config.hexColors()) {
            String hexOnly = text.replaceAll("&(#[0-9a-fA-F]{6})", "§$1");
            return LEGACY_HEX.deserialize(hexOnly);
        }
        return Component.text(text);
    }

    private static String convertLegacyToMiniMessage(String text, ConfigHandler config) {
        if (config.hexColors()) {
            text = text.replaceAll("[&§](#[0-9a-fA-F]{6})", "<color:$1>");
        }
        if (config.legacyColors()) {
            var sb = new StringBuilder(text.length());
            for (int i = 0; i < text.length(); i++) {
                char c = text.charAt(i);
                if ((c == '&' || c == '§') && i + 1 < text.length()) {
                    char code = Character.toLowerCase(text.charAt(i + 1));
                    String tag = LEGACY_TO_MM.get(code);
                    if (tag != null) {
                        sb.append(tag);
                        i++;
                        continue;
                    }
                }
                sb.append(c);
            }
            text = sb.toString();
        }
        return text;
    }
}

