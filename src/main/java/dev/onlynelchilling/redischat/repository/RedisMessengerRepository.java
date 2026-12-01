package dev.onlynelchilling.redischat.repository;

import dev.onlynelchilling.redischat.config.PluginSettings;
import dev.onlynelchilling.redischat.config.SettingsHolder;
import dev.onlynelchilling.redischat.model.CrossServerChatPayload;
import dev.onlynelchilling.redischat.model.RedisSettings;
import dev.onlynelchilling.redischat.model.TabSyncSettings;
import redis.clients.jedis.DefaultJedisClientConfig;
import redis.clients.jedis.HostAndPort;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisClientConfig;
import redis.clients.jedis.JedisPool;
import redis.clients.jedis.JedisPoolConfig;
import redis.clients.jedis.JedisPubSub;
import redis.clients.jedis.Pipeline;
import redis.clients.jedis.Response;
import redis.clients.jedis.params.ScanParams;
import redis.clients.jedis.resps.ScanResult;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.logging.Logger;

public final class RedisMessengerRepository {

    private static final String REFRESH_SIGNAL = "refresh";
    private static final int SCAN_BATCH_SIZE = 100;
    private static final long RECONNECT_DELAY_MILLIS = 3000L;

    private final SettingsHolder settingsHolder;
    private final Consumer<String> incomingPayloadConsumer;
    private final JedisPool pool;
    private final JedisClientConfig clientConfig;
    private final HostAndPort hostAndPort;
    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();
    private final AtomicBoolean running = new AtomicBoolean(true);
    private final AtomicReference<Set<String>> remotePlayersSnapshot = new AtomicReference<>(Set.of());
    private final Thread subscribeThread;
    private final Logger logger;
    private volatile JedisPubSub activeSubscriber;
    private volatile boolean subscribed;

    public RedisMessengerRepository(
            SettingsHolder settingsHolder,
            Consumer<String> incomingPayloadConsumer,
            Logger logger
    ) {
        this.settingsHolder = settingsHolder;
        this.incomingPayloadConsumer = incomingPayloadConsumer;
        this.logger = logger;

        RedisSettings redisSettings = settingsHolder.get().redis();
        JedisPoolConfig poolConfig = new JedisPoolConfig();
        poolConfig.setMaxTotal(8);
        poolConfig.setMaxIdle(4);
        poolConfig.setMinIdle(1);
        poolConfig.setTestOnBorrow(true);
        poolConfig.setBlockWhenExhausted(true);
        poolConfig.setMaxWait(Duration.ofSeconds(3));

        DefaultJedisClientConfig.Builder configBuilder = DefaultJedisClientConfig.builder()
                .connectionTimeoutMillis(5000)
                .socketTimeoutMillis(5000)
                .ssl(redisSettings.useSsl());

        if (!redisSettings.password().isEmpty()) {
            configBuilder.password(redisSettings.password());
        }

        this.clientConfig = configBuilder.build();
        this.hostAndPort = new HostAndPort(redisSettings.host(), redisSettings.port());
        this.pool = new JedisPool(poolConfig, this.hostAndPort, this.clientConfig);

        try (Jedis jedis = pool.getResource()) {
            jedis.ping();
        } catch (RuntimeException e) {
            pool.close();
            throw e;
        }

        this.subscribeThread = Thread.ofVirtual()
                .name("RedisChat-Subscriber")
                .start(this::subscribeLoop);

        if (logger != null) {
            logger.info("Redis connected to " + redisSettings.host() + ":" + redisSettings.port());
        }
    }

    public void publishChat(CrossServerChatPayload payload) {
        String encoded = payload.encode();
        String channel = settingsHolder.get().redis().channel();
        executor.execute(() -> {
            if (!running.get()) {
                return;
            }
            try (Jedis jedis = pool.getResource()) {
                jedis.publish(channel, encoded);
            } catch (Exception ignored) {
            }
        });
    }

    public void publish(String serverName, String playerName, String prefix, String message) {
        publishChat(new CrossServerChatPayload(serverName, playerName, prefix, message));
    }

    public void addPlayer(String playerName) {
        PluginSettings settings = settingsHolder.get();
        TabSyncSettings tabSync = settings.tabSync();
        if (!tabSync.enabled()) {
            return;
        }
        String key = tabSync.serverSetKey(settings.serverName());
        String updateChannel = tabSync.updatesChannel();
        executor.execute(() -> {
            if (!running.get()) {
                return;
            }
            try (Jedis jedis = pool.getResource()) {
                Pipeline pipeline = jedis.pipelined();
                pipeline.sadd(key, playerName);
                pipeline.publish(updateChannel, REFRESH_SIGNAL);
                pipeline.sync();
            } catch (Exception ignored) {
            }
        });
    }

    public void removePlayer(String playerName) {
        PluginSettings settings = settingsHolder.get();
        TabSyncSettings tabSync = settings.tabSync();
        if (!tabSync.enabled()) {
            return;
        }
        String key = tabSync.serverSetKey(settings.serverName());
        String updateChannel = tabSync.updatesChannel();
        executor.execute(() -> {
            if (!running.get()) {
                return;
            }
            try (Jedis jedis = pool.getResource()) {
                Pipeline pipeline = jedis.pipelined();
                pipeline.srem(key, playerName);
                pipeline.publish(updateChannel, REFRESH_SIGNAL);
                pipeline.sync();
            } catch (Exception ignored) {
            }
        });
    }

    public void removeAllPlayers() {
        PluginSettings settings = settingsHolder.get();
        TabSyncSettings tabSync = settings.tabSync();
        if (!tabSync.enabled()) {
            return;
        }
        String key = tabSync.serverSetKey(settings.serverName());
        String updateChannel = tabSync.updatesChannel();
        try (Jedis jedis = pool.getResource()) {
            Pipeline pipeline = jedis.pipelined();
            pipeline.del(key);
            pipeline.publish(updateChannel, REFRESH_SIGNAL);
            pipeline.sync();
        } catch (Exception ignored) {
        }
    }

    public void syncPlayers(String[] playerNames) {
        PluginSettings settings = settingsHolder.get();
        TabSyncSettings tabSync = settings.tabSync();
        if (!tabSync.enabled()) {
            return;
        }
        String key = tabSync.serverSetKey(settings.serverName());
        String updateChannel = tabSync.updatesChannel();
        executor.execute(() -> {
            if (!running.get()) {
                return;
            }
            try (Jedis jedis = pool.getResource()) {
                Pipeline pipeline = jedis.pipelined();
                pipeline.del(key);
                if (playerNames.length > 0) {
                    pipeline.sadd(key, playerNames);
                }
                pipeline.publish(updateChannel, REFRESH_SIGNAL);
                pipeline.sync();
            } catch (Exception ignored) {
            }
            refreshRemotePlayersCache();
        });
    }

    public void refreshRemotePlayersCache() {
        PluginSettings settings = settingsHolder.get();
        TabSyncSettings tabSync = settings.tabSync();
        if (!tabSync.enabled() || !running.get()) {
            return;
        }
        try (Jedis jedis = pool.getResource()) {
            String pattern = tabSync.scanPattern();
            String localKey = tabSync.serverSetKey(settings.serverName());
            String updatesKey = tabSync.updatesChannel();
            ScanParams scanParams = new ScanParams().match(pattern).count(SCAN_BATCH_SIZE);
            List<String> remoteKeys = new ArrayList<>();
            String cursor = ScanParams.SCAN_POINTER_START;
            do {
                ScanResult<String> scanResult = jedis.scan(cursor, scanParams);
                for (String key : scanResult.getResult()) {
                    if (!key.equals(localKey) && !key.equals(updatesKey)) {
                        remoteKeys.add(key);
                    }
                }
                cursor = scanResult.getCursor();
            } while (!ScanParams.SCAN_POINTER_START.equals(cursor));

            if (remoteKeys.isEmpty()) {
                remotePlayersSnapshot.set(Set.of());
                return;
            }

            Pipeline pipeline = jedis.pipelined();
            List<Response<Set<String>>> responses = new ArrayList<>(remoteKeys.size());
            for (String remoteKey : remoteKeys) {
                responses.add(pipeline.smembers(remoteKey));
            }
            pipeline.sync();

            Set<String> aggregatedPlayers = new HashSet<>();
            for (Response<Set<String>> response : responses) {
                Set<String> members = response.get();
                if (members != null) {
                    aggregatedPlayers.addAll(members);
                }
            }
            remotePlayersSnapshot.set(Set.copyOf(aggregatedPlayers));
        } catch (Exception ignored) {
        }
    }

    public Set<String> getRemotePlayers() {
        return remotePlayersSnapshot.get();
    }

    private void subscribeLoop() {
        while (running.get()) {
            PluginSettings snapshot = settingsHolder.get();
            String chatChannel = snapshot.redis().channel();
            String updatesChannel = snapshot.tabSync().updatesChannel();
            boolean tabSyncEnabled = snapshot.tabSync().enabled();

            try (Jedis subscriberJedis = new Jedis(hostAndPort, clientConfig)) {
                JedisPubSub pubSub = new JedisPubSub() {
                    @Override
                    public void onSubscribe(String channel, int subscribedChannels) {
                        subscribed = true;
                    }

                    @Override
                    public void onMessage(String channel, String message) {
                        try {
                            if (channel.equals(updatesChannel)) {
                                executor.execute(() -> refreshRemotePlayersCache());
                            } else if (incomingPayloadConsumer != null) {
                                incomingPayloadConsumer.accept(message);
                            }
                        } catch (RuntimeException e) {
                            if (running.get() && logger != null) {
                                logger.warning("Failed to handle Redis message on " + channel + ": " + e);
                            }
                        }
                    }
                };
                this.activeSubscriber = pubSub;
                String[] channels = tabSyncEnabled
                        ? new String[]{chatChannel, updatesChannel}
                        : new String[]{chatChannel};
                subscriberJedis.subscribe(pubSub, channels);
            } catch (Exception e) {
                if (!running.get()) {
                    return;
                }
                if (subscribed && logger != null) {
                    logger.warning("Redis subscriber disconnected, retrying: " + e.getMessage());
                }
                try {
                    Thread.sleep(RECONNECT_DELAY_MILLIS);
                } catch (InterruptedException ignored) {
                    Thread.currentThread().interrupt();
                    return;
                }
            } finally {
                subscribed = false;
            }
        }
    }

    public boolean isConnected() {
        return running.get() && subscribed;
    }

    public void shutdown() {
        if (!running.compareAndSet(true, false)) {
            return;
        }
        removeAllPlayers();
        JedisPubSub subscriber = this.activeSubscriber;
        if (subscriber != null) {
            try {
                subscriber.unsubscribe();
            } catch (Exception ignored) {
            }
        }
        subscribeThread.interrupt();
        executor.shutdownNow();
        pool.close();
    }
}
