package dev.onlynelchilling.redischat.service;

import dev.onlynelchilling.redischat.model.ChatColorSettings;
import org.bukkit.permissions.Permissible;

import java.util.function.Predicate;

public final class ChatColorPermissionService {

    public static final String BYPASS_ALL_COLORS_PERMISSION = "redischat.bypass.colors";
    public static final String ALL_COLORS_WILDCARD_PERMISSION = "redischat.color.*";
    public static final String ALL_COLORS_SHORT_WILDCARD_PERMISSION = "redischat.colors.*";
    public static final String ALL_COLORS_PERMISSION = "redischat.color.all";
    public static final String ALL_COLORS_PLURAL_PERMISSION = "redischat.colors.all";
    public static final String ADMIN_PERMISSION = "redischat.admin";

    public static final String MINIMESSAGE_PERMISSION = "redischat.color.minimessage";
    public static final String MINIMESSAGE_SHORT_PERMISSION = "redischat.minimessage";
    public static final String GRADIENT_PERMISSION = "redischat.color.gradient";
    public static final String RAINBOW_PERMISSION = "redischat.color.rainbow";

    public static final String HEX_PERMISSION = "redischat.color.hex";
    public static final String HEX_SHORT_PERMISSION = "redischat.hex";

    public static final String LEGACY_PERMISSION = "redischat.color.legacy";
    public static final String LEGACY_COLOR_PERMISSION = "redischat.color";
    public static final String LEGACY_COLORS_PERMISSION = "redischat.colors";
    public static final String LEGACY_SHORT_PERMISSION = "redischat.legacy";

    public ChatColorSettings resolveEffectiveSettings(Permissible permissible, ChatColorSettings baseSettings) {
        if (permissible == null) {
            return baseSettings != null ? baseSettings : new ChatColorSettings(false, false, false);
        }
        return resolveEffectiveSettings(permissible::hasPermission, permissible.isOp(), baseSettings);
    }

    public ChatColorSettings resolveEffectiveSettings(
            Predicate<String> permissionChecker,
            boolean isOp,
            ChatColorSettings baseSettings
    ) {
        ChatColorSettings base = baseSettings != null ? baseSettings : new ChatColorSettings(false, false, false);
        if (permissionChecker == null) {
            return base;
        }

        boolean hasAll = isOp
                || permissionChecker.test(BYPASS_ALL_COLORS_PERMISSION)
                || permissionChecker.test(ALL_COLORS_WILDCARD_PERMISSION)
                || permissionChecker.test(ALL_COLORS_SHORT_WILDCARD_PERMISSION)
                || permissionChecker.test(ALL_COLORS_PERMISSION)
                || permissionChecker.test(ALL_COLORS_PLURAL_PERMISSION)
                || permissionChecker.test(ADMIN_PERMISSION);

        boolean miniMessage = base.miniMessage()
                || hasAll
                || permissionChecker.test(MINIMESSAGE_PERMISSION)
                || permissionChecker.test(MINIMESSAGE_SHORT_PERMISSION)
                || permissionChecker.test(GRADIENT_PERMISSION)
                || permissionChecker.test(RAINBOW_PERMISSION);

        boolean hexColors = base.hexColors()
                || hasAll
                || permissionChecker.test(HEX_PERMISSION)
                || permissionChecker.test(HEX_SHORT_PERMISSION);

        boolean legacyColors = base.legacyColors()
                || hasAll
                || permissionChecker.test(LEGACY_PERMISSION)
                || permissionChecker.test(LEGACY_COLOR_PERMISSION)
                || permissionChecker.test(LEGACY_COLORS_PERMISSION)
                || permissionChecker.test(LEGACY_SHORT_PERMISSION);

        return new ChatColorSettings(miniMessage, hexColors, legacyColors);
    }
}
