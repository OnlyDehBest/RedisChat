package dev.onlynelchilling.redischat.command;

import dev.onlynelchilling.redischat.RedisChat;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

final class RedisChatCommandTest {

    private ServerMock server;
    private RedisChat plugin;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(RedisChat.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void displaysPluginInfoAndReloadsConfiguration() {
        PlayerMock admin = server.addPlayer("AdminPlayer");
        admin.setOp(true);

        server.dispatchCommand(admin, "redischat");

        assertNotNull(admin.nextMessage());
        assertEquals("§7Server: server-1", admin.nextMessage());
        assertEquals("§eUsage: /redischat reload", admin.nextMessage());

        server.dispatchCommand(admin, "rc reload");
        assertEquals("§aRedisChat config reloaded!", admin.nextMessage());

        server.dispatchCommand(admin, "redischat status");
        assertNotNull(admin.nextMessage());
        assertNotNull(admin.nextMessage());
    }
}
