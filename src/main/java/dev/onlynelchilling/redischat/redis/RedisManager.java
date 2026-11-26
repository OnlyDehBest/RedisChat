package dev.onlynelchilling.redischat.redis;

import dev.onlynelchilling.redischat.config.ConfigHandler;
import dev.onlynelchilling.redischat.util.MessageUtils;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;
import redis.clients.jedis.DefaultJedisClientConfig;
import redis.clients.jedis.HostAndPort;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisClientConfig;
import redis.clients.jedis.JedisPool;
import redis.clients.jedis.JedisPoolConfig;
import redis.clients.jedis.JedisPubSub;
import redis.clients.jedis.RedisProtocol;
import redis.clients.jedis.params.ScanParams;
import redis.clients.jedis.resps.ScanResult;

import java.time.Duration;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Logger;

public final class RedisManager {


    private final ConfigHandler config;
    private final JedisPool pool;
    private final JedisClientConfig clientConfig;
    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();
    private final AtomicBoolean running = new AtomicBoolean(true);
    private final Thread subscribeThread;
    private volatile JedisPubSub activeSub;
    private volatile Set<String> remotePlayersCache = Set.of();

    public RedisManager(JavaPlugin plugin, ConfigHandler config) {
        this.config = config;
        Logger logger = plugin.getLogger();

        JedisPoolConfig poolConfig = new JedisPoolConfig();
        poolConfig.setMaxTotal(8);
        poolConfig.setMaxIdle(4);
        poolConfig.setMinIdle(1);
        poolConfig.setTestOnBorrow(true);
        poolConfig.setBlockWhenExhausted(true);
        poolConfig.setMaxWait(Duration.ofSeconds(3));

        DefaultJedisClientConfig.Builder builder = DefaultJedisClientConfig.builder()
                .connectionTimeoutMillis(5000)
                .socketTimeoutMillis(5000)
                .protocol(RedisProtocol.RESP2)
                .ssl(config.useSsl());

        if (config.redisPassword() != null && !config.redisPassword().isEmpty()) {
            builder.password(config.redisPassword());
        }

        this.clientConfig = builder.build();
        this.pool = new JedisPool(poolConfig, new HostAndPort(config.redisHost(), config.redisPort()), this.clientConfig);

        try (Jedis jedis = pool.getResource()) {
            jedis.ping();
        }

        this.subscribeThread = Thread.ofVirtual()
                .name("RedisChat-Sub")
                .start(this::subscribeLoop);

        logger.info("Redis connected to " + config.redisHost() + ":" + config.redisPort());
    }

    public void publish(String serverName, String playerName, String prefix, String message) {
        String payload = serverName + "\0" + playerName + "\0" + prefix + "\0" + message;
        executor.execute(() -> {
            try (Jedis jedis = pool.getResource()) {
                jedis.publish(config.channel(), payload);
            } catch (Exception ignored) {}
        });
    }

    public void addPlayer(String playerName) {
        if (!config.tabSync()) return;
        String key = config.tabKey() + ":" + config.serverName();
        String updateChannel = config.tabKey() + ":updates";
        executor.execute(() -> {
            try (Jedis jedis = pool.getResource()) {
                var pipe = jedis.pipelined();
                pipe.sadd(key, playerName);
                pipe.publish(updateChannel, "refresh");
                pipe.sync();
            } catch (Exception ignored) {}
        });
    }

    public void removePlayer(String playerName) {
        if (!config.tabSync()) return;
        String key = config.tabKey() + ":" + config.serverName();
        String updateChannel = config.tabKey() + ":updates";
        executor.execute(() -> {
            try (Jedis jedis = pool.getResource()) {
                var pipe = jedis.pipelined();
                pipe.srem(key, playerName);
                pipe.publish(updateChannel, "refresh");
                pipe.sync();
            } catch (Exception ignored) {}
        });
    }

    public void removeAllPlayers() {
        if (!config.tabSync()) return;
        String key = config.tabKey() + ":" + config.serverName();
        try (Jedis jedis = pool.getResource()) {
            var pipe = jedis.pipelined();
            pipe.del(key);
            pipe.publish(config.tabKey() + ":updates", "refresh");
            pipe.sync();
        } catch (Exception ignored) {}
    }

    public void syncCurrentPlayers() {
        if (!config.tabSync()) return;
        String key = config.tabKey() + ":" + config.serverName();
        String[] names = Bukkit.getOnlinePlayers().stream()
                .map(org.bukkit.entity.Player::getName)
                .toArray(String[]::new);
        executor.execute(() -> {
            try (Jedis jedis = pool.getResource()) {
                var pipe = jedis.pipelined();
                pipe.del(key);
                if (names.length > 0) pipe.sadd(key, names);
                pipe.publish(config.tabKey() + ":updates", "refresh");
                pipe.sync();
            } catch (Exception ignored) {}
            refreshRemotePlayersCache();
        });
    }

    public void refreshRemotePlayersCache() {
        if (!config.tabSync()) return;
        try (Jedis jedis = pool.getResource()) {
            String pattern = config.tabKey() + ":*";
            String localKey = config.tabKey() + ":" + config.serverName();
            String updatesKey = config.tabKey() + ":updates";
            Set<String> all = new HashSet<>();
            ScanParams params = new ScanParams().match(pattern).count(100);
            String cursor = "0";
            do {
                ScanResult<String> result = jedis.scan(cursor, params);
                for (String k : result.getResult()) {
                    if (k.equals(localKey) || k.equals(updatesKey)) continue;
                    all.addAll(jedis.smembers(k));
                }
                cursor = result.getCursor();
            } while (!"0".equals(cursor));
            remotePlayersCache = Collections.unmodifiableSet(all);
        } catch (Exception ignored) {}
    }

    public Set<String> getRemotePlayers() {
        return remotePlayersCache;
    }

    private void subscribeLoop() {
        while (running.get()) {
            try (Jedis jedis = new Jedis(config.redisHost(), config.redisPort(), clientConfig)) {
                activeSub = new JedisPubSub() {
                    @Override
                    public void onMessage(String channel, String message) {
                        if (channel.equals(config.tabKey() + ":updates")) {
                            executor.execute(() -> refreshRemotePlayersCache());
                        } else {
                            handleIncoming(message);
                        }
                    }
                };
                String[] channels = config.tabSync()
                        ? new String[]{config.channel(), config.tabKey() + ":updates"}
                        : new String[]{config.channel()};
                jedis.subscribe(activeSub, channels);
            } catch (Exception e) {
                if (!running.get()) return;
                try {
                    Thread.sleep(3000);
                } catch (InterruptedException ignored) {
                    return;
                }
            }
        }
    }

    private void handleIncoming(String raw) {
        String[] parts = raw.split("\0", 4);
        if (parts.length != 4) return;
        String sourceServer = parts[0];
        if (sourceServer.equals(config.serverName())) return;
        String playerName = parts[1];
        String prefix = parts[2];
        String message = MessageUtils.sanitize(parts[3], config);
        Bukkit.getServer().sendMessage(MessageUtils.formatChat(config.format(), sourceServer,
                playerName, prefix, message, config));
    }

    public void shutdown() {
        running.set(false);
        removeAllPlayers();
        if (activeSub != null) {
            try { activeSub.unsubscribe(); } catch (Exception ignored) {}
        }
        subscribeThread.interrupt();
        executor.shutdownNow();
        pool.close();
    }
}

