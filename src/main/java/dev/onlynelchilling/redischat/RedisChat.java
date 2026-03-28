package dev.onlynelchilling.redischat;

import co.aikar.commands.PaperCommandManager;
import dev.onlynelchilling.redischat.command.RedisChatCommand;
import dev.onlynelchilling.redischat.config.ConfigHandler;
import dev.onlynelchilling.redischat.listener.ChatListener;
import dev.onlynelchilling.redischat.listener.PlayerConnectionListener;
import dev.onlynelchilling.redischat.listener.TabCompleteListener;
import dev.onlynelchilling.redischat.redis.RedisManager;
import org.bukkit.plugin.java.JavaPlugin;

public final class RedisChat extends JavaPlugin {

    private RedisManager redisManager;
    private ConfigHandler configHandler;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        reloadConfig();

        this.configHandler = new ConfigHandler(getConfig());

        if (configHandler.redisEnabled()) {
            try {
                this.redisManager = new RedisManager(this, configHandler);
            } catch (Exception e) {
                getLogger().warning("Redis connection failed: " + e.getMessage());
                getLogger().warning("Running in local-only mode");
            }
        }

        getServer().getPluginManager().registerEvents(new ChatListener(redisManager, configHandler), this);

        if (configHandler.tabSync() && redisManager != null) {
            getServer().getPluginManager().registerEvents(new PlayerConnectionListener(redisManager), this);
            getServer().getPluginManager().registerEvents(new TabCompleteListener(redisManager), this);
            redisManager.syncCurrentPlayers();
        }

        PaperCommandManager commandManager = new PaperCommandManager(this);
        commandManager.registerCommand(new RedisChatCommand(this));

        getLogger().info("RedisChat enabled - server: " + configHandler.serverName());
    }

    @Override
    public void onDisable() {
        if (redisManager != null) redisManager.shutdown();
        getLogger().info("RedisChat disabled");
    }

    public void reload() {
        reloadConfig();
        configHandler.reload(getConfig());
    }

    public RedisManager getRedisManager() { return redisManager; }
    public ConfigHandler getConfigHandler() { return configHandler; }
}

