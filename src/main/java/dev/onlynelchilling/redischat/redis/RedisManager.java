package dev.onlynelchilling.redischat.redis;

import dev.onlynelchilling.redischat.config.ConfigHandler;
import dev.onlynelchilling.redischat.model.CrossServerChatPayload;
import dev.onlynelchilling.redischat.repository.RedisMessengerRepository;
import dev.onlynelchilling.redischat.util.MessageUtils;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Collection;
import java.util.Optional;
import java.util.Set;

@Deprecated(since = "1.0.0")
public final class RedisManager {

    private final RedisMessengerRepository delegate;

    public RedisManager(JavaPlugin plugin, ConfigHandler config) {
        this.delegate = new RedisMessengerRepository(
                config.settingsHolder(),
                raw -> handleIncomingCompat(raw, config),
                plugin != null ? plugin.getLogger() : null
        );
    }

    public RedisManager(RedisMessengerRepository delegate) {
        this.delegate = delegate;
    }

    public RedisMessengerRepository repository() {
        return delegate;
    }

    public void publish(String serverName, String playerName, String prefix, String message) {
        delegate.publish(serverName, playerName, prefix, message);
    }

    public void addPlayer(String playerName) {
        delegate.addPlayer(playerName);
    }

    public void removePlayer(String playerName) {
        delegate.removePlayer(playerName);
    }

    public void removeAllPlayers() {
        delegate.removeAllPlayers();
    }

    public void syncCurrentPlayers() {
        Collection<? extends Player> onlinePlayers = Bukkit.getOnlinePlayers();
        String[] names = new String[onlinePlayers.size()];
        int index = 0;
        for (Player player : onlinePlayers) {
            names[index++] = player.getName();
        }
        delegate.syncPlayers(names);
    }

    public void refreshRemotePlayersCache() {
        delegate.refreshRemotePlayersCache();
    }

    public Set<String> getRemotePlayers() {
        return delegate.getRemotePlayers();
    }

    public void shutdown() {
        delegate.shutdown();
    }

    private static void handleIncomingCompat(String raw, ConfigHandler config) {
        Optional<CrossServerChatPayload> decoded = CrossServerChatPayload.decode(raw);
        if (decoded.isEmpty()) {
            return;
        }
        CrossServerChatPayload payload = decoded.get();
        if (payload.serverName().equals(config.serverName())) {
            return;
        }
        String message = MessageUtils.sanitize(payload.message(), config);
        Bukkit.getServer().sendMessage(MessageUtils.formatChat(
                config.format(),
                payload.serverName(),
                payload.playerName(),
                payload.prefix(),
                message,
                config
        ));
    }
}
