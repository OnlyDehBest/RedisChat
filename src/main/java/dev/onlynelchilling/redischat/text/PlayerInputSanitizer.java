package dev.onlynelchilling.redischat.text;

import dev.onlynelchilling.redischat.model.ChatColorSettings;
import net.kyori.adventure.text.minimessage.MiniMessage;

import java.util.regex.Pattern;

public final class PlayerInputSanitizer {

    private static final MiniMessage FULL_MINI_MESSAGE = MiniMessage.miniMessage();
    private static final Pattern DANGEROUS_TAG_PATTERN = Pattern.compile(
            "(?i)</?(?:click|hover|insertion|font|selector|score|nbt|translatable|keybind)(?::[^>]*)?>"
    );
    private static final Pattern LEGACY_CODE_PATTERN = Pattern.compile("[&§][0-9a-fk-orA-FK-OR]");
    private static final Pattern HEX_CODE_PATTERN = Pattern.compile(
            "(?i)(?:[&§]#[0-9a-f]{6}|[&§]x(?:[&§][0-9a-f]){6}|</?(?:color:)?#[0-9a-f]{6}>)"
    );

    public String sanitize(String rawInput, ChatColorSettings settings) {
        if (rawInput == null || rawInput.isEmpty()) {
            return "";
        }
        String sanitized = DANGEROUS_TAG_PATTERN.matcher(rawInput).replaceAll("");
        if (!settings.miniMessage()) {
            sanitized = FULL_MINI_MESSAGE.stripTags(sanitized);
        }
        if (!settings.hexColors()) {
            sanitized = HEX_CODE_PATTERN.matcher(sanitized).replaceAll("");
        }
        if (!settings.legacyColors()) {
            sanitized = LEGACY_CODE_PATTERN.matcher(sanitized).replaceAll("");
        }
        return sanitized;
    }
}
