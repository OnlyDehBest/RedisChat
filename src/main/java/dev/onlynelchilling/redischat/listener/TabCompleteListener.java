package dev.onlynelchilling.redischat.listener;

import com.destroystokyo.paper.event.server.AsyncTabCompleteEvent;
import dev.onlynelchilling.redischat.redis.RedisManager;
import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

import java.util.Locale;
import java.util.Set;

public final class TabCompleteListener implements Listener {

    private final RedisManager redisManager;

    public TabCompleteListener(RedisManager redisManager) {
        this.redisManager = redisManager;
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onTabComplete(AsyncTabCompleteEvent event) {
        String buffer = event.getBuffer();
        if (buffer.isEmpty()) return;

        String lastToken;
        if (buffer.startsWith("/")) {
            String[] parts = buffer.split(" ", -1);
            if (parts.length < 2) return;
            lastToken = parts[parts.length - 1].toLowerCase(Locale.ROOT);
        } else {
            String[] parts = buffer.split(" ", -1);
            lastToken = parts[parts.length - 1].toLowerCase(Locale.ROOT);
        }

        if (lastToken.isEmpty()) return;

        Set<String> remotePlayers = redisManager.getRemotePlayers();
        for (String name : remotePlayers) {
            if (Bukkit.getPlayerExact(name) != null) continue;
            if (name.toLowerCase(Locale.ROOT).startsWith(lastToken)) {
                event.completions().add(AsyncTabCompleteEvent.Completion.completion(name));
            }
        }
    }
}
