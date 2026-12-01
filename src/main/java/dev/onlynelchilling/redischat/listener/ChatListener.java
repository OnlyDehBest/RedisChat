package dev.onlynelchilling.redischat.listener;

import dev.onlynelchilling.redischat.cache.ComponentCache;
import dev.onlynelchilling.redischat.cache.PlayerPrefixCache;
import dev.onlynelchilling.redischat.config.ConfigHandler;
import dev.onlynelchilling.redischat.config.SettingsHolder;
import dev.onlynelchilling.redischat.model.ChatColorSettings;
import dev.onlynelchilling.redischat.model.ModerationVerdict;
import dev.onlynelchilling.redischat.redis.RedisManager;
import dev.onlynelchilling.redischat.service.ChatColorPermissionService;
import dev.onlynelchilling.redischat.service.ChatDistributionService;
import dev.onlynelchilling.redischat.service.ChatModerationService;
import dev.onlynelchilling.redischat.service.LuckPermsPrefixService;
import dev.onlynelchilling.redischat.text.ChatMessageFormatter;
import dev.onlynelchilling.redischat.text.LegacyToMiniMessageConverter;
import dev.onlynelchilling.redischat.text.PlayerInputSanitizer;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

public final class ChatListener implements Listener {

    private static final PlainTextComponentSerializer PLAIN_SERIALIZER = PlainTextComponentSerializer.plainText();
    private static final String BYPASS_ANTISPAM_PERMISSION = "redischat.bypass.antispam";
    private static final String BYPASS_MODERATION_PERMISSION = "redischat.bypass.moderation";

    private final ChatDistributionService chatDistributionService;
    private final ChatModerationService chatModerationService;
    private final ChatMessageFormatter messageFormatter;
    private final ChatColorPermissionService colorPermissionService;
    private final SettingsHolder settingsHolder;

    public ChatListener(
            ChatDistributionService chatDistributionService,
            ChatModerationService chatModerationService,
            ChatMessageFormatter messageFormatter,
            ChatColorPermissionService colorPermissionService,
            SettingsHolder settingsHolder
    ) {
        this.chatDistributionService = chatDistributionService;
        this.chatModerationService = chatModerationService;
        this.messageFormatter = messageFormatter;
        this.colorPermissionService = colorPermissionService != null ? colorPermissionService : new ChatColorPermissionService();
        this.settingsHolder = settingsHolder;
    }

    public ChatListener(
            ChatDistributionService chatDistributionService,
            ChatModerationService chatModerationService,
            ChatMessageFormatter messageFormatter
    ) {
        this(chatDistributionService, chatModerationService, messageFormatter, new ChatColorPermissionService(), null);
    }

    public ChatListener(ChatDistributionService chatDistributionService) {
        this(chatDistributionService, null, null, new ChatColorPermissionService(), null);
    }

    @Deprecated(since = "1.0.0")
    public ChatListener(RedisManager redisManager, ConfigHandler config) {
        LegacyToMiniMessageConverter converter = new LegacyToMiniMessageConverter();
        PlayerInputSanitizer sanitizer = new PlayerInputSanitizer();
        ComponentCache componentCache = new ComponentCache(512);
        ChatMessageFormatter formatter = new ChatMessageFormatter(converter, sanitizer, componentCache);
        LuckPermsPrefixService prefixService = new LuckPermsPrefixService(new PlayerPrefixCache());
        this.chatDistributionService = new ChatDistributionService(
                config.settingsHolder(),
                sanitizer,
                formatter,
                prefixService,
                redisManager != null ? redisManager.repository() : null
        );
        this.chatModerationService = null;
        this.messageFormatter = formatter;
        this.colorPermissionService = new ChatColorPermissionService();
        this.settingsHolder = config.settingsHolder();
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onChat(AsyncChatEvent event) {
        Player player = event.getPlayer();
        String rawMessage = PLAIN_SERIALIZER.serialize(event.message());

        if (chatModerationService != null) {
            boolean bypassAntiSpam = player.hasPermission(BYPASS_ANTISPAM_PERMISSION);
            boolean bypassModeration = player.hasPermission(BYPASS_MODERATION_PERMISSION);
            ModerationVerdict verdict = chatModerationService.evaluateMessage(
                    player.getUniqueId(),
                    rawMessage,
                    bypassAntiSpam,
                    bypassModeration
            );
            switch (verdict) {
                case ModerationVerdict.Allowed ignored -> distributeChat(event, player, rawMessage);
                case ModerationVerdict.BlockedByAntiSpam blockedSpam -> {
                    event.setCancelled(true);
                    sendNotice(player, blockedSpam.noticeTemplate());
                }
                case ModerationVerdict.BlockedByModerator blockedMod -> {
                    event.setCancelled(true);
                    String formattedNotice = blockedMod.noticeTemplate().replace("{reason}", blockedMod.reason());
                    sendNotice(player, formattedNotice);
                }
            }
            return;
        }

        distributeChat(event, player, rawMessage);
    }

    private void distributeChat(AsyncChatEvent event, Player player, String rawMessage) {
        ChatColorSettings baseColors = settingsHolder != null
                ? settingsHolder.get().chatColors()
                : (chatDistributionService != null ? chatDistributionService.baseChatColorSettings() : new ChatColorSettings(false, true, true));
        ChatColorSettings effectiveColors = colorPermissionService.resolveEffectiveSettings(player, baseColors);
        Component rendered = chatDistributionService.processLocalChat(
                player.getUniqueId(),
                player.getName(),
                rawMessage,
                effectiveColors
        );
        event.setCancelled(true);
        try {
            player.getServer().sendMessage(rendered);
        } catch (RuntimeException ignored) {
            player.getServer().broadcast(rendered);
        }
    }

    private void sendNotice(Player player, String rawNotice) {
        if (messageFormatter != null) {
            player.sendMessage(messageFormatter.parseConfigComponent(rawNotice));
        } else {
            player.sendMessage(Component.text(rawNotice));
        }
    }
}
