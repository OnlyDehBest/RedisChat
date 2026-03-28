package dev.onlynelchilling.redischat.listener;

import dev.onlynelchilling.redischat.redis.RedisManager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public final class PlayerConnectionListener implements Listener {

    private final RedisManager redisManager;

    public PlayerConnectionListener(RedisManager redisManager) {
        this.redisManager = redisManager;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        redisManager.addPlayer(event.getPlayer().getName());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        redisManager.removePlayer(event.getPlayer().getName());
    }
}

