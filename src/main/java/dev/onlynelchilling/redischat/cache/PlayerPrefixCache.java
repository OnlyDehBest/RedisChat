package dev.onlynelchilling.redischat.cache;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;

import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;

public final class PlayerPrefixCache {

    private static final long DEFAULT_MAXIMUM_SIZE = 1024L;
    private static final Duration DEFAULT_TTL = Duration.ofSeconds(30);

    private final long maximumSize;
    private final Duration ttl;
    private final AtomicReference<Cache<UUID, String>> delegate;

    public PlayerPrefixCache() {
        this(DEFAULT_MAXIMUM_SIZE, DEFAULT_TTL);
    }

    public PlayerPrefixCache(long maximumSize, Duration ttl) {
        this.maximumSize = maximumSize > 0 ? maximumSize : DEFAULT_MAXIMUM_SIZE;
        this.ttl = ttl != null ? ttl : DEFAULT_TTL;
        this.delegate = new AtomicReference<>(buildCache(this.maximumSize, this.ttl));
    }

    public String getOrCompute(UUID playerUuid, Function<UUID, String> mappingFunction) {
        String value = delegate.get().get(playerUuid, mappingFunction);
        return value != null ? value : "";
    }

    public void invalidate(UUID playerUuid) {
        delegate.get().invalidate(playerUuid);
    }

    public void invalidateAll() {
        delegate.set(buildCache(maximumSize, ttl));
    }

    private static Cache<UUID, String> buildCache(long maxSize, Duration expiry) {
        return Caffeine.newBuilder()
                .maximumSize(maxSize)
                .expireAfterWrite(expiry)
                .build();
    }
}
