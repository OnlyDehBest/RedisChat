package dev.onlynelchilling.redischat.config;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class YamlSettingsLoaderTest {

    @Test
    void loadsConfiguredValuesIntoImmutablePluginSettings() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("redis.enabled", true);
        yaml.set("redis.host", "10.0.0.5");
        yaml.set("redis.port", 6380);
        yaml.set("redis.password", "secret");
        yaml.set("redis.use-ssl", true);
        yaml.set("redis.channel", "custom:chat");
        yaml.set("server-name", "faction-1");
        yaml.set("format", "{server} {player}: {message}");
        yaml.set("chat.minimessage", true);
        yaml.set("chat.hex-colors", false);
        yaml.set("chat.legacy-colors", true);
        yaml.set("tab-sync.enabled", false);
        yaml.set("tab-sync.redis-key", "custom:players");

        YamlSettingsLoader loader = new YamlSettingsLoader();
        PluginSettings settings = loader.load(yaml);

        assertTrue(settings.redis().enabled());
        assertEquals("10.0.0.5", settings.redis().host());
        assertEquals(6380, settings.redis().port());
        assertEquals("secret", settings.redis().password());
        assertTrue(settings.redis().useSsl());
        assertEquals("custom:chat", settings.redis().channel());
        assertEquals("faction-1", settings.serverName());
        assertEquals("{server} {player}: {message}", settings.format());
        assertTrue(settings.chatColors().miniMessage());
        assertFalse(settings.chatColors().hexColors());
        assertTrue(settings.chatColors().legacyColors());
        assertFalse(settings.tabSync().enabled());
        assertEquals("custom:players", settings.tabSync().redisKey());
    }

    @Test
    void updatesAtomicReferenceSnapshotOnReload() {
        YamlConfiguration initial = new YamlConfiguration();
        initial.set("server-name", "lobby-1");
        SettingsHolder holder = new SettingsHolder(initial);

        assertEquals("lobby-1", holder.get().serverName());

        YamlConfiguration updated = new YamlConfiguration();
        updated.set("server-name", "lobby-2");
        holder.reload(updated);

        assertEquals("lobby-2", holder.get().serverName());
    }
}
