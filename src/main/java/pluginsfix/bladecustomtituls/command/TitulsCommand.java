package pluginsfix.bladecustomtituls.command;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import pluginsfix.bladecustomtituls.BladeCustomTituls;
import pluginsfix.bladecustomtituls.gui.TitlesGui;

public final class TitulsCommand implements CommandExecutor {

    private final BladeCustomTituls plugin;

    public TitulsCommand(BladeCustomTituls plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player player)) {
            plugin.getMessageService().send(sender, "only-players");
            return true;
        }
        if (!player.hasPermission("bladecustomtituls.use")) {
            plugin.getMessageService().send(player, "no-permission");
            return true;
        }
        new TitlesGui(plugin, player, 1, false).open();
        return true;
    }
}
