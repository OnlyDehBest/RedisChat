package dev.onlynelchilling.redischat.service;

import dev.onlynelchilling.redischat.cache.PlayerPrefixCache;
import net.luckperms.api.LuckPerms;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.cacheddata.CachedMetaData;
import net.luckperms.api.model.user.User;

import java.util.UUID;
import java.util.function.Supplier;

public final class LuckPermsPrefixService {

    private final PlayerPrefixCache prefixCache;
    private final Supplier<LuckPerms> luckPermsSupplier;

    public LuckPermsPrefixService(PlayerPrefixCache prefixCache) {
        this(prefixCache, LuckPermsPrefixService::resolveProviderSafely);
    }

    public LuckPermsPrefixService(PlayerPrefixCache prefixCache, Supplier<LuckPerms> luckPermsSupplier) {
        this.prefixCache = prefixCache;
        this.luckPermsSupplier = luckPermsSupplier;
    }

    public String resolvePrefix(UUID playerUuid) {
        if (playerUuid == null) {
            return "";
        }
        return prefixCache.getOrCompute(playerUuid, this::loadPrefixFromLuckPerms);
    }

    public void invalidate(UUID playerUuid) {
        if (playerUuid != null) {
            prefixCache.invalidate(playerUuid);
        }
    }

    public void invalidateAll() {
        prefixCache.invalidateAll();
    }

    private String loadPrefixFromLuckPerms(UUID playerUuid) {
        LuckPerms luckPerms = luckPermsSupplier.get();
        if (luckPerms == null) {
            return "";
        }
        User user = luckPerms.getUserManager().getUser(playerUuid);
        if (user == null) {
            return "";
        }
        CachedMetaData metaData = user.getCachedData().getMetaData();
        String prefix = metaData.getPrefix();
        return prefix != null ? prefix : "";
    }

    private static LuckPerms resolveProviderSafely() {
        try {
            return LuckPermsProvider.get();
        } catch (IllegalStateException ignored) {
            return null;
        }
    }
}
