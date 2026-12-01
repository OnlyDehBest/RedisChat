package dev.onlynelchilling.redischat.config;

import org.bukkit.configuration.ConfigurationSection;

import java.util.concurrent.atomic.AtomicReference;

public final class SettingsHolder {

    private final YamlSettingsLoader loader;
    private final AtomicReference<PluginSettings> currentSettings;

    public SettingsHolder(YamlSettingsLoader loader, PluginSettings initialSettings) {
        this.loader = loader;
        this.currentSettings = new AtomicReference<>(initialSettings);
    }

    public SettingsHolder(ConfigurationSection initialConfig) {
        this.loader = new YamlSettingsLoader();
        this.currentSettings = new AtomicReference<>(this.loader.load(initialConfig));
    }

    public PluginSettings get() {
        return currentSettings.get();
    }

    public PluginSettings reload(ConfigurationSection config) {
        PluginSettings updated = loader.load(config);
        currentSettings.set(updated);
        return updated;
    }

    public void set(PluginSettings settings) {
        currentSettings.set(settings);
    }
}
