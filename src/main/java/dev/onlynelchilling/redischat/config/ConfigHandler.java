package dev.onlynelchilling.redischat.config;

import org.bukkit.configuration.file.FileConfiguration;

public final class ConfigHandler {

    private volatile boolean redisEnabled;
    private volatile String redisHost;
    private volatile int redisPort;
    private volatile String redisPassword;
    private volatile boolean useSsl;
    private volatile String channel;
    private volatile String serverName;
    private volatile String format;
    private volatile boolean miniMessage;
    private volatile boolean hexColors;
    private volatile boolean legacyColors;
    private volatile boolean tabSync;
    private volatile String tabKey;

    public ConfigHandler(FileConfiguration config) {
        load(config);
    }

    public void reload(FileConfiguration config) {
        load(config);
    }

    private void load(FileConfiguration config) {
        this.redisEnabled = config.getBoolean("redis.enabled", true);
        this.redisHost = config.getString("redis.host", "127.0.0.1");
        this.redisPort = config.getInt("redis.port", 6379);
        this.redisPassword = config.getString("redis.password", "");
        this.useSsl = config.getBoolean("redis.use-ssl", false);
        this.channel = config.getString("redis.channel", "redischat:messages");
        this.serverName = config.getString("server-name", "server-1");
        this.format = config.getString("format", "[{server}] {player} » {message}");
        this.miniMessage = config.getBoolean("chat.minimessage", false);
        this.hexColors = config.getBoolean("chat.hex-colors", true);
        this.legacyColors = config.getBoolean("chat.legacy-colors", true);
        this.tabSync = config.getBoolean("tab-sync.enabled", true);
        this.tabKey = config.getString("tab-sync.redis-key", "redischat:players");
    }

    public boolean redisEnabled() { return redisEnabled; }
    public String redisHost() { return redisHost; }
    public int redisPort() { return redisPort; }
    public String redisPassword() { return redisPassword; }
    public boolean useSsl() { return useSsl; }
    public String channel() { return channel; }
    public String serverName() { return serverName; }
    public String format() { return format; }
    public boolean miniMessage() { return miniMessage; }
    public boolean hexColors() { return hexColors; }
    public boolean legacyColors() { return legacyColors; }
    public boolean tabSync() { return tabSync; }
    public String tabKey() { return tabKey; }
}

