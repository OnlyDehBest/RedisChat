package dev.onlynelchilling.redischat.listener;

import com.destroystokyo.paper.event.server.AsyncTabCompleteEvent;
import dev.onlynelchilling.redischat.service.LocalOnlinePlayerRegistry;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.ArrayList;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class TabCompleteListenerTest {

    private ServerMock server;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void addsMatchingRemotePlayersAndSkipsLocalOnlinePlayers() {
        PlayerMock localPlayer = server.addPlayer("Steve");
        LocalOnlinePlayerRegistry localRegistry = new LocalOnlinePlayerRegistry();
        localRegistry.add("Steve");

        TabCompleteListener listener = new TabCompleteListener(
                () -> Set.of("Steve", "Stephan", "Alex"),
                localRegistry
        );

        AsyncTabCompleteEvent event = new AsyncTabCompleteEvent(
                localPlayer,
                new ArrayList<>(),
                "/msg st",
                true,
                null
        );

        listener.onTabComplete(event);

        assertEquals(1, event.getCompletions().size());
        assertTrue(event.getCompletions().contains("Stephan"));
    }

    @Test
    void ignoresRootCommandWithoutArgumentToken() {
        PlayerMock localPlayer = server.addPlayer("Steve");
        LocalOnlinePlayerRegistry localRegistry = new LocalOnlinePlayerRegistry();
        TabCompleteListener listener = new TabCompleteListener(
                () -> Set.of("Alex"),
                localRegistry
        );

        AsyncTabCompleteEvent event = new AsyncTabCompleteEvent(
                localPlayer,
                new ArrayList<>(),
                "/msg",
                true,
                null
        );

        listener.onTabComplete(event);

        assertTrue(event.getCompletions().isEmpty());
    }
}
