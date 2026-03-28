package dev.onlynelchilling.redischat.listener;

import dev.onlynelchilling.redischat.config.ConfigHandler;
import dev.onlynelchilling.redischat.redis.RedisManager;
import dev.onlynelchilling.redischat.util.MessageUtils;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.luckperms.api.LuckPerms;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.cacheddata.CachedMetaData;
import net.luckperms.api.model.user.User;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class ChatListener implements Listener {

    private static final PlainTextComponentSerializer PLAIN = PlainTextComponentSerializer.plainText();
    private static final long PREFIX_TTL = 30_000L;

    private final RedisManager redisManager;
    private final ConfigHandler config;
    private final ConcurrentHashMap<UUID, CachedPrefix> prefixCache = new ConcurrentHashMap<>();
    private LuckPerms luckPerms;

    public ChatListener(RedisManager redisManager, ConfigHandler config) {
        this.redisManager = redisManager;
        this.config = config;
        try {
            this.luckPerms = LuckPermsProvider.get();
        } catch (IllegalStateException ignored) {
            this.luckPerms = null;
        }
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onChat(AsyncChatEvent event) {
        String playerName = event.getPlayer().getName();
        String rawMessage = PLAIN.serialize(event.message());
        String message = MessageUtils.sanitize(rawMessage, config);
        String prefix = resolvePrefix(event.getPlayer().getUniqueId());

        if (redisManager != null) {
            redisManager.publish(config.serverName(), playerName, prefix, message);
        }

        Component rendered = MessageUtils.formatChat(config.format(), config.serverName(),
                playerName, prefix, message, config);

        event.setCancelled(true);
        event.getPlayer().getServer().sendMessage(rendered);
    }

    private String resolvePrefix(UUID uuid) {
        CachedPrefix cached = prefixCache.get(uuid);
        if (cached != null && cached.isValid()) return cached.value;
        if (luckPerms == null) return "";
        User user = luckPerms.getUserManager().getUser(uuid);
        if (user == null) return "";
        CachedMetaData meta = user.getCachedData().getMetaData();
        String p = meta.getPrefix();
        String result = p != null ? p : "";
        prefixCache.put(uuid, new CachedPrefix(result, System.currentTimeMillis() + PREFIX_TTL));
        return result;
    }

    private record CachedPrefix(String value, long expiry) {
        boolean isValid() { return System.currentTimeMillis() < expiry; }
    }
}

