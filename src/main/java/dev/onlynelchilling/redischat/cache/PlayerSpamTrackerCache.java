package dev.onlynelchilling.redischat.cache;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import dev.onlynelchilling.redischat.model.PlayerChatHistory;

import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

public final class PlayerSpamTrackerCache {

    private static final long DEFAULT_MAXIMUM_SIZE = 2048L;
    private static final Duration DEFAULT_EXPIRY = Duration.ofMinutes(10);

    private final long maximumSize;
    private final Duration expiry;
    private final AtomicReference<Cache<UUID, AtomicReference<PlayerChatHistory>>> delegate;

    public PlayerSpamTrackerCache() {
        this(DEFAULT_MAXIMUM_SIZE, DEFAULT_EXPIRY);
    }

    public PlayerSpamTrackerCache(long maximumSize, Duration expiry) {
        this.maximumSize = maximumSize > 0 ? maximumSize : DEFAULT_MAXIMUM_SIZE;
        this.expiry = expiry != null ? expiry : DEFAULT_EXPIRY;
        this.delegate = new AtomicReference<>(buildCache(this.maximumSize, this.expiry));
    }

    public AtomicReference<PlayerChatHistory> getOrCreate(UUID playerUuid) {
        return delegate.get().get(playerUuid, ignored -> new AtomicReference<>(PlayerChatHistory.empty()));
    }

    public void invalidate(UUID playerUuid) {
        if (playerUuid != null) {
            delegate.get().invalidate(playerUuid);
        }
    }

    public void invalidateAll() {
        delegate.set(buildCache(maximumSize, expiry));
    }

    private static Cache<UUID, AtomicReference<PlayerChatHistory>> buildCache(long maxSize, Duration ttl) {
        return Caffeine.newBuilder()
                .maximumSize(maxSize)
                .expireAfterAccess(ttl)
                .build();
    }
}
