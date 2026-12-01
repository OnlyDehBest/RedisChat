package dev.onlynelchilling.redischat.service;

import dev.onlynelchilling.redischat.model.ChatColorSettings;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class ChatColorPermissionServiceTest {

    private final ChatColorPermissionService service = new ChatColorPermissionService();

    @Test
    void returnsBaseSettingsWhenPermissibleIsNull() {
        ChatColorSettings base = new ChatColorSettings(false, true, false);

        ChatColorSettings resolved = service.resolveEffectiveSettings(null, base);

        assertEquals(base, resolved);
    }

    @Test
    void returnsBaseSettingsWhenPlayerHasNoPermissions() {
        ChatColorSettings base = new ChatColorSettings(false, false, false);

        ChatColorSettings resolved = service.resolveEffectiveSettings(perm -> false, false, base);

        assertFalse(resolved.miniMessage());
        assertFalse(resolved.hexColors());
        assertFalse(resolved.legacyColors());
    }

    @Test
    void enablesAllFormatsWhenPlayerHasBypassPermission() {
        ChatColorSettings base = new ChatColorSettings(false, false, false);

        ChatColorSettings resolved = service.resolveEffectiveSettings(
                perm -> perm.equals(ChatColorPermissionService.BYPASS_ALL_COLORS_PERMISSION),
                false,
                base
        );

        assertTrue(resolved.miniMessage());
        assertTrue(resolved.hexColors());
        assertTrue(resolved.legacyColors());
    }

    @Test
    void enablesAllFormatsWhenPlayerHasWildcardPermission() {
        ChatColorSettings base = new ChatColorSettings(false, false, false);

        ChatColorSettings resolved = service.resolveEffectiveSettings(
                perm -> perm.equals(ChatColorPermissionService.ALL_COLORS_WILDCARD_PERMISSION),
                false,
                base
        );

        assertTrue(resolved.miniMessage());
        assertTrue(resolved.hexColors());
        assertTrue(resolved.legacyColors());
    }

    @Test
    void enablesAllFormatsWhenPlayerIsOp() {
        ChatColorSettings base = new ChatColorSettings(false, false, false);

        ChatColorSettings resolved = service.resolveEffectiveSettings(perm -> false, true, base);

        assertTrue(resolved.miniMessage());
        assertTrue(resolved.hexColors());
        assertTrue(resolved.legacyColors());
    }

    @Test
    void enablesMiniMessageOnlyWhenMiniMessagePermissionGranted() {
        ChatColorSettings base = new ChatColorSettings(false, false, false);

        ChatColorSettings resolved = service.resolveEffectiveSettings(
                perm -> perm.equals(ChatColorPermissionService.MINIMESSAGE_PERMISSION),
                false,
                base
        );

        assertTrue(resolved.miniMessage());
        assertFalse(resolved.hexColors());
        assertFalse(resolved.legacyColors());
    }

    @Test
    void enablesHexOnlyWhenHexPermissionGranted() {
        ChatColorSettings base = new ChatColorSettings(false, false, false);

        ChatColorSettings resolved = service.resolveEffectiveSettings(
                perm -> perm.equals(ChatColorPermissionService.HEX_PERMISSION),
                false,
                base
        );

        assertFalse(resolved.miniMessage());
        assertTrue(resolved.hexColors());
        assertFalse(resolved.legacyColors());
    }

    @Test
    void enablesLegacyOnlyWhenLegacyPermissionGranted() {
        ChatColorSettings base = new ChatColorSettings(false, false, false);

        ChatColorSettings resolved = service.resolveEffectiveSettings(
                perm -> perm.equals(ChatColorPermissionService.LEGACY_PERMISSION),
                false,
                base
        );

        assertFalse(resolved.miniMessage());
        assertFalse(resolved.hexColors());
        assertTrue(resolved.legacyColors());
    }

    @Test
    void preservesBaseConfigSettingsWhenAlreadyTrue() {
        ChatColorSettings base = new ChatColorSettings(true, true, true);

        ChatColorSettings resolved = service.resolveEffectiveSettings(perm -> false, false, base);

        assertTrue(resolved.miniMessage());
        assertTrue(resolved.hexColors());
        assertTrue(resolved.legacyColors());
    }

    @Test
    void combinesConfigSettingsAndSpecificPermissions() {
        ChatColorSettings base = new ChatColorSettings(false, true, false);
        Set<String> permissions = Set.of(ChatColorPermissionService.MINIMESSAGE_PERMISSION);

        ChatColorSettings resolved = service.resolveEffectiveSettings(permissions::contains, false, base);

        assertTrue(resolved.miniMessage());
        assertTrue(resolved.hexColors());
        assertFalse(resolved.legacyColors());
    }
}
