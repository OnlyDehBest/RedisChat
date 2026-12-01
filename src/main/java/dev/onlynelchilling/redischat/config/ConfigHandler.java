package dev.onlynelchilling.redischat.config;

import org.bukkit.configuration.file.FileConfiguration;

@Deprecated(since = "1.0.0")
public final class ConfigHandler {

    private final SettingsHolder settingsHolder;

    public ConfigHandler(FileConfiguration config) {
        this.settingsHolder = new SettingsHolder(config);
    }

    public ConfigHandler(SettingsHolder settingsHolder) {
        this.settingsHolder = settingsHolder;
    }

    public void reload(FileConfiguration config) {
        this.settingsHolder.reload(config);
    }

    public SettingsHolder settingsHolder() {
        return settingsHolder;
    }

    public PluginSettings snapshot() {
        return settingsHolder.get();
    }

    public boolean redisEnabled() {
        return settingsHolder.get().redis().enabled();
    }

    public String redisHost() {
        return settingsHolder.get().redis().host();
    }

    public int redisPort() {
        return settingsHolder.get().redis().port();
    }

    public String redisPassword() {
        return settingsHolder.get().redis().password();
    }

    public boolean useSsl() {
        return settingsHolder.get().redis().useSsl();
    }

    public String channel() {
        return settingsHolder.get().redis().channel();
    }

    public String serverName() {
        return settingsHolder.get().serverName();
    }

    public String format() {
        return settingsHolder.get().format();
    }

    public boolean miniMessage() {
        return settingsHolder.get().chatColors().miniMessage();
    }

    public boolean hexColors() {
        return settingsHolder.get().chatColors().hexColors();
    }

    public boolean legacyColors() {
        return settingsHolder.get().chatColors().legacyColors();
    }

    public boolean tabSync() {
        return settingsHolder.get().tabSync().enabled();
    }

    public String tabKey() {
        return settingsHolder.get().tabSync().redisKey();
    }
}
