package dev.onlynelchilling.redischat.command;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.annotation.CommandAlias;
import co.aikar.commands.annotation.CommandPermission;
import co.aikar.commands.annotation.Default;
import co.aikar.commands.annotation.Description;
import co.aikar.commands.annotation.Subcommand;
import dev.onlynelchilling.redischat.RedisChat;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.CommandSender;

@CommandAlias("redischat|rc")
@CommandPermission("redischat.admin")
public final class RedisChatCommand extends BaseCommand {

    private final RedisChat plugin;

    public RedisChatCommand(RedisChat plugin) {
        this.plugin = plugin;
    }

    @Default
    @Description("Show plugin info")
    public void onDefault(CommandSender sender) {
        sender.sendMessage(Component.text("RedisChat v" + plugin.getPluginMeta().getVersion(), NamedTextColor.GOLD));
        sender.sendMessage(Component.text("Server: " + plugin.getConfigHandler().serverName(), NamedTextColor.GRAY));
        sender.sendMessage(Component.text("Usage: /redischat reload", NamedTextColor.YELLOW));
    }

    @Subcommand("reload")
    @Description("Reload configuration")
    public void onReload(CommandSender sender) {
        plugin.reload();
        sender.sendMessage(Component.text("RedisChat config reloaded!", NamedTextColor.GREEN));
    }
}

