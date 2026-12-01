package dev.onlynelchilling.redischat.command;

import dev.onlynelchilling.redischat.RedisChat;
import dev.onlynelchilling.redischat.config.SettingsHolder;
import dev.onlynelchilling.redischat.model.PluginStatusSnapshot;
import dev.onlynelchilling.redischat.service.PluginStatusService;
import dev.onlynelchilling.redischat.text.ChatMessageFormatter;
import org.bukkit.command.CommandSender;
import revxrsal.commands.annotation.Command;
import revxrsal.commands.annotation.CommandPlaceholder;
import revxrsal.commands.annotation.Description;
import revxrsal.commands.annotation.Subcommand;
import revxrsal.commands.bukkit.annotation.CommandPermission;

@Command({"redischat", "rc"})
@CommandPermission("redischat.admin")
public final class RedisChatCommand {

    private final RedisChat plugin;
    private final SettingsHolder settingsHolder;
    private final ChatMessageFormatter messageFormatter;
    private final PluginStatusService statusService;

    public RedisChatCommand(RedisChat plugin) {
        this(plugin, plugin.settingsHolder(), plugin.messageFormatter(), plugin.statusService());
    }

    public RedisChatCommand(
            RedisChat plugin,
            SettingsHolder settingsHolder,
            ChatMessageFormatter messageFormatter
    ) {
        this(plugin, settingsHolder, messageFormatter, plugin.statusService());
    }

    public RedisChatCommand(
            RedisChat plugin,
            SettingsHolder settingsHolder,
            ChatMessageFormatter messageFormatter,
            PluginStatusService statusService
    ) {
        this.plugin = plugin;
        this.settingsHolder = settingsHolder;
        this.messageFormatter = messageFormatter;
        this.statusService = statusService;
    }

    @CommandPlaceholder
    @Description("Show plugin info")
    public void onDefault(CommandSender sender) {
        String version = plugin.getPluginMeta().getVersion();
        String serverName = settingsHolder.get().serverName();
        sender.sendMessage(messageFormatter.parseConfigComponent("<gold>RedisChat v" + version));
        sender.sendMessage(messageFormatter.parseConfigComponent("<gray>Server: " + serverName));
        sender.sendMessage(messageFormatter.parseConfigComponent("<yellow>Usage: /redischat reload"));
    }

    @Subcommand("reload")
    @Description("Reload configuration")
    public void onReload(CommandSender sender) {
        plugin.reload();
        sender.sendMessage(messageFormatter.parseConfigComponent("<green>RedisChat config reloaded!"));
    }

    @Subcommand("status")
    @Description("Show plugin, Redis, Anti-Spam and Brain4J ML moderator status")
    public void onStatus(CommandSender sender) {
        PluginStatusSnapshot snapshot = statusService.captureSnapshot();
        String redisState = !snapshot.redisEnabled()
                ? "<gray>Disabled"
                : (snapshot.redisConnected() ? "<green>Connected" : "<red>Disconnected");
        String tabSyncState = snapshot.tabSyncEnabled() ? "<green>Enabled" : "<red>Disabled";
        String antiSpamState = snapshot.antiSpamEnabled() ? "<green>Enabled" : "<red>Disabled";
        String moderationState = snapshot.moderationEnabled() ? "<green>Enabled" : "<red>Disabled";

        sender.sendMessage(messageFormatter.parseConfigComponent(
                "<gold>RedisChat v" + snapshot.pluginVersion() + " <dark_gray>| <gray>Server: <white>" + snapshot.serverName()
        ));
        sender.sendMessage(messageFormatter.parseConfigComponent(
                "<gray>Redis: " + redisState + " <dark_gray>(" + snapshot.redisEndpoint() + ") <dark_gray>| <gray>Tab-Sync: "
                        + tabSyncState + " <dark_gray>(<aqua>" + snapshot.remotePlayersCount() + " remote<dark_gray>)"
        ));
        sender.sendMessage(messageFormatter.parseConfigComponent(
                "<gray>Anti-Spam: " + antiSpamState + " <dark_gray>| <gray>Blocked: <yellow>" + snapshot.spamBlockedMessages()
        ));
        sender.sendMessage(messageFormatter.parseConfigComponent(
                "<gray>Chat Moderator: " + moderationState + " <dark_gray>| <gray>Brain4J v" + snapshot.brain4jVersion()
                        + " <dark_gray>(<aqua>" + snapshot.modelNeurons() + " neurons, " + snapshot.modelWeights()
                        + " weights<dark_gray>) | <gray>Blocked: <yellow>" + snapshot.moderationBlockedMessages()
        ));
        sender.sendMessage(messageFormatter.parseConfigComponent(
                "<gray>Total Processed Messages: <white>" + snapshot.processedMessages()
        ));
    }
}
