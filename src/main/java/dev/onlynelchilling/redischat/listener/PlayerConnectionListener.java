package dev.onlynelchilling.redischat.listener;

import dev.onlynelchilling.redischat.redis.RedisManager;
import dev.onlynelchilling.redischat.repository.RedisMessengerRepository;
import dev.onlynelchilling.redischat.service.AntiSpamService;
import dev.onlynelchilling.redischat.service.LocalOnlinePlayerRegistry;
import dev.onlynelchilling.redischat.service.LuckPermsPrefixService;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.UUID;

public final class PlayerConnectionListener implements Listener {

    private final RedisMessengerRepository redisRepository;
    private final LocalOnlinePlayerRegistry localPlayerRegistry;
    private final LuckPermsPrefixService prefixService;
    private final AntiSpamService antiSpamService;

    public PlayerConnectionListener(
            RedisMessengerRepository redisRepository,
            LocalOnlinePlayerRegistry localPlayerRegistry,
            LuckPermsPrefixService prefixService,
            AntiSpamService antiSpamService
    ) {
        this.redisRepository = redisRepository;
        this.localPlayerRegistry = localPlayerRegistry;
        this.prefixService = prefixService;
        this.antiSpamService = antiSpamService;
    }

    public PlayerConnectionListener(
            RedisMessengerRepository redisRepository,
            LocalOnlinePlayerRegistry localPlayerRegistry,
            LuckPermsPrefixService prefixService
    ) {
        this(redisRepository, localPlayerRegistry, prefixService, null);
    }

    @Deprecated(since = "1.0.0")
    public PlayerConnectionListener(RedisManager redisManager) {
        this(
                redisManager != null ? redisManager.repository() : null,
                new LocalOnlinePlayerRegistry(),
                null,
                null
        );
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        String playerName = event.getPlayer().getName();
        localPlayerRegistry.add(playerName);
        if (redisRepository != null) {
            redisRepository.addPlayer(playerName);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        String playerName = player.getName();
        UUID playerUuid = player.getUniqueId();
        localPlayerRegistry.remove(playerName);
        if (prefixService != null) {
            prefixService.invalidate(playerUuid);
        }
        if (antiSpamService != null) {
            antiSpamService.invalidatePlayer(playerUuid);
        }
        if (redisRepository != null) {
            redisRepository.removePlayer(playerName);
        }
    }
}
