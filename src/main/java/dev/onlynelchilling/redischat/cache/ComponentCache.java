package dev.onlynelchilling.redischat.cache;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import net.kyori.adventure.text.Component;

import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;

public final class ComponentCache {

    private static final long DEFAULT_MAXIMUM_SIZE = 512L;

    private final long maximumSize;
    private final AtomicReference<Cache<ComponentCacheKey, Component>> componentDelegate;
    private final AtomicReference<Cache<String, String>> templateDelegate;

    public ComponentCache() {
        this(DEFAULT_MAXIMUM_SIZE);
    }

    public ComponentCache(long maximumSize) {
        this.maximumSize = maximumSize > 0 ? maximumSize : DEFAULT_MAXIMUM_SIZE;
        this.componentDelegate = new AtomicReference<>(buildComponentCache(this.maximumSize));
        this.templateDelegate = new AtomicReference<>(buildTemplateCache(this.maximumSize));
    }

    public Component getOrCompute(ComponentCacheKey key, Function<ComponentCacheKey, Component> mappingFunction) {
        return componentDelegate.get().get(key, mappingFunction);
    }

    public String getOrComputeTemplate(String rawFormat, Function<String, String> mappingFunction) {
        return templateDelegate.get().get(rawFormat, mappingFunction);
    }

    public void invalidateAll() {
        componentDelegate.set(buildComponentCache(maximumSize));
        templateDelegate.set(buildTemplateCache(maximumSize));
    }

    private static Cache<ComponentCacheKey, Component> buildComponentCache(long maxSize) {
        return Caffeine.newBuilder()
                .maximumSize(maxSize)
                .build();
    }

    private static Cache<String, String> buildTemplateCache(long maxSize) {
        return Caffeine.newBuilder()
                .maximumSize(maxSize)
                .build();
    }
}
