package pluginsfix.bladecustomtituls.command;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;
import pluginsfix.bladecustomtituls.BladeCustomTituls;

import java.util.Map;

public final class TitulCommand implements CommandExecutor {

    private final BladeCustomTituls plugin;

    public TitulCommand(BladeCustomTituls plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        String link = plugin.getConfig().getString("titul.link", "");
        plugin.getMessageService().send(sender, "custom-link", Map.of("%link%", link));
        return true;
    }
}
