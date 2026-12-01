package dev.onlynelchilling.redischat.repository;

import dev.onlynelchilling.redischat.config.SettingsHolder;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.ServerSocket;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertThrows;

final class RedisMessengerRepositoryTest {

    @Test
    void constructorFailsFastWhenRedisIsUnreachable() throws IOException {
        int closedPort;
        try (ServerSocket socket = new ServerSocket(0)) {
            closedPort = socket.getLocalPort();
        }
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("redis.enabled", true);
        yaml.set("redis.host", "127.0.0.1");
        yaml.set("redis.port", closedPort);

        assertThrows(RuntimeException.class, () -> new RedisMessengerRepository(
                new SettingsHolder(yaml),
                payload -> {
                },
                Logger.getAnonymousLogger()
        ));
    }
}
