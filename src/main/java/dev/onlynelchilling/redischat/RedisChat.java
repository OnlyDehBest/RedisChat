package dev.onlynelchilling.redischat;

import dev.onlynelchilling.redischat.cache.ComponentCache;
import dev.onlynelchilling.redischat.cache.PlayerPrefixCache;
import dev.onlynelchilling.redischat.cache.PlayerSpamTrackerCache;
import dev.onlynelchilling.redischat.command.RedisChatCommand;
import dev.onlynelchilling.redischat.config.ConfigHandler;
import dev.onlynelchilling.redischat.config.PluginSettings;
import dev.onlynelchilling.redischat.config.SettingsHolder;
import dev.onlynelchilling.redischat.listener.ChatListener;
import dev.onlynelchilling.redischat.listener.PlayerConnectionListener;
import dev.onlynelchilling.redischat.listener.TabCompleteListener;
import dev.onlynelchilling.redischat.redis.RedisManager;
import dev.onlynelchilling.redischat.repository.RedisMessengerRepository;
import dev.onlynelchilling.redischat.service.AntiSpamService;
import dev.onlynelchilling.redischat.service.Brain4jChatClassifier;
import dev.onlynelchilling.redischat.service.ChatColorPermissionService;
import dev.onlynelchilling.redischat.service.ChatDistributionService;
import dev.onlynelchilling.redischat.service.ChatFeatureExtractor;
import dev.onlynelchilling.redischat.service.ChatModerationService;
import dev.onlynelchilling.redischat.service.LocalOnlinePlayerRegistry;
import dev.onlynelchilling.redischat.service.LuckPermsPrefixService;
import dev.onlynelchilling.redischat.service.PluginStatusService;
import dev.onlynelchilling.redischat.text.ChatMessageFormatter;
import dev.onlynelchilling.redischat.text.LegacyToMiniMessageConverter;
import dev.onlynelchilling.redischat.text.PlayerInputSanitizer;
import net.kyori.adventure.text.Component;
import org.bukkit.event.HandlerList;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;
import revxrsal.commands.Lamp;
import revxrsal.commands.bukkit.BukkitLamp;
import revxrsal.commands.bukkit.BukkitLampConfig;
import revxrsal.commands.bukkit.actor.BukkitCommandActor;

import java.util.Optional;

public class RedisChat extends JavaPlugin {

    private SettingsHolder settingsHolder;
    private ComponentCache componentCache;
    private PlayerPrefixCache playerPrefixCache;
    private PlayerSpamTrackerCache playerSpamTrackerCache;
    private ChatMessageFormatter messageFormatter;
    private LuckPermsPrefixService prefixService;
    private LocalOnlinePlayerRegistry localPlayerRegistry;
    private AntiSpamService antiSpamService;
    private Brain4jChatClassifier brain4jChatClassifier;
    private ChatModerationService chatModerationService;
    private ChatColorPermissionService colorPermissionService;
    private ChatDistributionService chatDistributionService;
    private PluginStatusService statusService;
    private RedisMessengerRepository redisRepository;
    private Lamp<BukkitCommandActor> commandHandler;
    private ConfigHandler legacyConfigHandler;
    private RedisManager legacyRedisManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        reloadConfig();

        this.settingsHolder = new SettingsHolder(getConfig());
        this.componentCache = new ComponentCache(512);
        this.playerPrefixCache = new PlayerPrefixCache();
        this.playerSpamTrackerCache = new PlayerSpamTrackerCache();

        LegacyToMiniMessageConverter legacyConverter = new LegacyToMiniMessageConverter();
        PlayerInputSanitizer inputSanitizer = new PlayerInputSanitizer();
        ChatFeatureExtractor featureExtractor = new ChatFeatureExtractor();

        this.messageFormatter = new ChatMessageFormatter(legacyConverter, inputSanitizer, this.componentCache);
        this.prefixService = new LuckPermsPrefixService(this.playerPrefixCache);
        this.localPlayerRegistry = new LocalOnlinePlayerRegistry();
        this.antiSpamService = new AntiSpamService(this.playerSpamTrackerCache, featureExtractor);
        this.brain4jChatClassifier = new Brain4jChatClassifier();
        this.chatModerationService = new ChatModerationService(
                this.settingsHolder,
                this.antiSpamService,
                featureExtractor,
                this.brain4jChatClassifier
        );
        this.colorPermissionService = new ChatColorPermissionService();
        this.chatDistributionService = new ChatDistributionService(
                this.settingsHolder,
                inputSanitizer,
                this.messageFormatter,
                this.prefixService,
                null
        );

        PluginSettings settings = this.settingsHolder.get();
        if (settings.redis().enabled()) {
            try {
                this.redisRepository = new RedisMessengerRepository(
                        this.settingsHolder,
                        this::handleIncomingPayload,
                        getLogger()
                );
                this.chatDistributionService.updateRedisRepository(this.redisRepository);
                this.legacyRedisManager = new RedisManager(this.redisRepository);
            } catch (Exception e) {
                getLogger().warning("Redis connection failed: " + e.getMessage());
                getLogger().warning("Running in local-only mode");
            }
        }

        this.statusService = new PluginStatusService(
                getPluginMeta().getVersion(),
                this.settingsHolder,
                () -> this.redisRepository,
                this.chatModerationService
        );
        this.legacyConfigHandler = new ConfigHandler(this.settingsHolder);

        PluginManager pluginManager = getServer().getPluginManager();
        pluginManager.registerEvents(
                new ChatListener(
                        this.chatDistributionService,
                        this.chatModerationService,
                        this.messageFormatter,
                        this.colorPermissionService,
                        this.settingsHolder
                ),
                this
        );

        String[] initialOnlineNames = this.localPlayerRegistry.replaceFromOnlinePlayers(getServer().getOnlinePlayers());
        pluginManager.registerEvents(
                new PlayerConnectionListener(
                        this.redisRepository,
                        this.localPlayerRegistry,
                        this.prefixService,
                        this.antiSpamService
                ),
                this
        );
        if (settings.tabSync().enabled() && this.redisRepository != null) {
            pluginManager.registerEvents(
                    new TabCompleteListener(this.redisRepository, this.localPlayerRegistry),
                    this
            );
            this.redisRepository.syncPlayers(initialOnlineNames);
        }

        this.commandHandler = createCommandHandler();
        this.commandHandler.register(new RedisChatCommand(
                this,
                this.settingsHolder,
                this.messageFormatter,
                this.statusService
        ));

        getLogger().info("RedisChat enabled - server: " + settings.serverName());
    }

    @Override
    public void onDisable() {
        if (this.commandHandler != null) {
            this.commandHandler.unregisterAllCommands();
        }
        HandlerList.unregisterAll(this);
        if (this.redisRepository != null) {
            this.redisRepository.shutdown();
        }
        if (this.localPlayerRegistry != null) {
            this.localPlayerRegistry.clear();
        }
        if (this.componentCache != null) {
            this.componentCache.invalidateAll();
        }
        if (this.playerPrefixCache != null) {
            this.playerPrefixCache.invalidateAll();
        }
        if (this.playerSpamTrackerCache != null) {
            this.playerSpamTrackerCache.invalidateAll();
        }
        getLogger().info("RedisChat disabled");
    }

    public void reload() {
        reloadConfig();
        this.settingsHolder.reload(getConfig());
        this.componentCache.invalidateAll();
        this.playerPrefixCache.invalidateAll();
        if (this.playerSpamTrackerCache != null) {
            this.playerSpamTrackerCache.invalidateAll();
        }
    }

    public SettingsHolder settingsHolder() {
        return settingsHolder;
    }

    public ChatMessageFormatter messageFormatter() {
        return messageFormatter;
    }

    public ChatModerationService chatModerationService() {
        return chatModerationService;
    }

    public ChatColorPermissionService colorPermissionService() {
        return colorPermissionService;
    }

    public PluginStatusService statusService() {
        return statusService;
    }

    public RedisMessengerRepository redisRepository() {
        return redisRepository;
    }

    @Deprecated(since = "1.0.0")
    public RedisManager getRedisManager() {
        return legacyRedisManager;
    }

    @Deprecated(since = "1.0.0")
    public ConfigHandler getConfigHandler() {
        return legacyConfigHandler;
    }

    private Lamp<BukkitCommandActor> createCommandHandler() {
        try {
            return BukkitLamp.builder(this).build();
        } catch (Throwable ignored) {
            return BukkitLamp.builder(BukkitLampConfig.builder(this).disableBrigadier().build()).build();
        }
    }

    private void handleIncomingPayload(String rawPayload) {
        Optional<Component> formatted = this.chatDistributionService.processIncomingRemotePayload(rawPayload);
        if (formatted.isPresent()) {
            Component message = formatted.get();
            try {
                getServer().sendMessage(message);
            } catch (RuntimeException ignored) {
                getServer().broadcast(message);
            }
        }
    }
}
