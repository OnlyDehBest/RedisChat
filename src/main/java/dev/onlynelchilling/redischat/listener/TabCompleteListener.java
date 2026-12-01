package dev.onlynelchilling.redischat.listener;

import com.destroystokyo.paper.event.server.AsyncTabCompleteEvent;
import dev.onlynelchilling.redischat.redis.RedisManager;
import dev.onlynelchilling.redischat.repository.RedisMessengerRepository;
import dev.onlynelchilling.redischat.service.LocalOnlinePlayerRegistry;
import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

import java.util.Set;
import java.util.function.Supplier;

public final class TabCompleteListener implements Listener {

    private final Supplier<Set<String>> remotePlayersSupplier;
    private final LocalOnlinePlayerRegistry localPlayerRegistry;

    public TabCompleteListener(
            RedisMessengerRepository redisRepository,
            LocalOnlinePlayerRegistry localPlayerRegistry
    ) {
        this(
                redisRepository != null ? redisRepository::getRemotePlayers : Set::of,
                localPlayerRegistry
        );
    }

    public TabCompleteListener(
            Supplier<Set<String>> remotePlayersSupplier,
            LocalOnlinePlayerRegistry localPlayerRegistry
    ) {
        this.remotePlayersSupplier = remotePlayersSupplier;
        this.localPlayerRegistry = localPlayerRegistry;
    }

    @Deprecated(since = "1.0.0")
    public TabCompleteListener(RedisManager redisManager) {
        this(
                redisManager != null ? redisManager::getRemotePlayers : Set::of,
                new LocalOnlinePlayerRegistry()
        );
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onTabComplete(AsyncTabCompleteEvent event) {
        String buffer = event.getBuffer();
        if (buffer.isEmpty()) {
            return;
        }

        int lastSpaceIndex = buffer.lastIndexOf(' ');
        if (buffer.charAt(0) == '/' && lastSpaceIndex == -1) {
            return;
        }

        String lastToken = lastSpaceIndex == -1 ? buffer : buffer.substring(lastSpaceIndex + 1);
        int tokenLength = lastToken.length();
        if (tokenLength == 0) {
            return;
        }

        Set<String> remotePlayers = remotePlayersSupplier.get();
        if (remotePlayers.isEmpty()) {
            return;
        }

        boolean primaryThread = Bukkit.isPrimaryThread();
        for (String name : remotePlayers) {
            if (name.length() < tokenLength) {
                continue;
            }
            if (localPlayerRegistry.isOnlineLocally(name)) {
                continue;
            }
            if (primaryThread && Bukkit.getPlayerExact(name) != null) {
                continue;
            }
            if (name.regionMatches(true, 0, lastToken, 0, tokenLength)) {
                event.completions().add(AsyncTabCompleteEvent.Completion.completion(name));
            }
        }
    }
}
