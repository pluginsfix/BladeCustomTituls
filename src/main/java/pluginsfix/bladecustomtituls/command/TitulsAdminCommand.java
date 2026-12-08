package pluginsfix.bladecustomtituls.command;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import pluginsfix.bladecustomtituls.BladeCustomTituls;
import pluginsfix.bladecustomtituls.model.TitleDefinition;
import pluginsfix.bladecustomtituls.service.MessageService;
import pluginsfix.bladecustomtituls.service.TitleManager;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class TitulsAdminCommand implements CommandExecutor, TabCompleter {

    private static final List<String> SUBCOMMANDS = List.of("give", "take", "set", "clear", "giveitem", "reload");

    private final BladeCustomTituls plugin;

    public TitulsAdminCommand(BladeCustomTituls plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        MessageService messages = plugin.getMessageService();
        if (!sender.hasPermission("bladecustomtituls.admin")) {
            messages.send(sender, "no-permission");
            return true;
        }
        if (args.length == 0) {
            messages.send(sender, "admin.usage");
            return true;
        }

        String sub = args[0].toLowerCase();
        if ("reload".equals(sub)) {
            plugin.reloadPlugin();
            messages.send(sender, "admin.reloaded");
            return true;
        }

        if (args.length < 2) {
            messages.send(sender, "admin.usage");
            return true;
        }

        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            messages.send(sender, "admin.player-not-found", Map.of("%player%", args[1]));
            return true;
        }

        TitleManager titleManager = plugin.getTitleManager();

        if ("clear".equals(sub)) {
            titleManager.clearActiveTitle(target.getUniqueId());
            messages.send(sender, "admin.cleared", Map.of("%player%", target.getName()));
            return true;
        }

        if (args.length < 3) {
            messages.send(sender, "admin.usage");
            return true;
        }

        String titleId = args[2];
        Optional<TitleDefinition> defOpt = titleManager.getTitle(titleId);
        if (defOpt.isEmpty()) {
            messages.send(sender, "unknown-titul");
            return true;
        }
        TitleDefinition def = defOpt.get();

        switch (sub) {
            case "give" -> {
                titleManager.grantTitle(target.getUniqueId(), titleId);
                messages.send(sender, "admin.given", Map.of("%player%", target.getName(), "%title%", def.name()));
            }
            case "take" -> {
                titleManager.revokeTitle(target.getUniqueId(), titleId);
                messages.send(sender, "admin.taken", Map.of("%player%", target.getName(), "%title%", def.name()));
            }
            case "set" -> {
                titleManager.grantTitle(target.getUniqueId(), titleId);
                titleManager.setActiveTitle(target.getUniqueId(), titleId);
                messages.send(sender, "admin.set", Map.of("%player%", target.getName(), "%title%", def.name()));
            }
            case "giveitem" -> {
                ItemStack tag = titleManager.createTagItem(def);
                Map<Integer, ItemStack> leftover = target.getInventory().addItem(tag);
                if (!leftover.isEmpty()) {
                    messages.send(sender, "inventory-full");
                    return true;
                }
                messages.send(sender, "admin.item-given", Map.of("%player%", target.getName(), "%title%", def.name()));
            }
            default -> messages.send(sender, "admin.usage");
        }
        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!sender.hasPermission("bladecustomtituls.admin")) {
            return List.of();
        }
        if (args.length == 1) {
            String prefix = args[0].toLowerCase();
            return SUBCOMMANDS.stream().filter(s -> s.startsWith(prefix)).toList();
        }
        if (args.length == 2 && !"reload".equalsIgnoreCase(args[0])) {
            String prefix = args[1].toLowerCase();
            List<String> names = new ArrayList<>();
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (p.getName().toLowerCase().startsWith(prefix)) {
                    names.add(p.getName());
                }
            }
            return names;
        }
        if (args.length == 3 && List.of("give", "take", "set", "giveitem").contains(args[0].toLowerCase())) {
            String prefix = args[2].toLowerCase();
            return plugin.getTitleManager().getAllTitleIds().stream()
                    .filter(id -> id.toLowerCase().startsWith(prefix))
                    .toList();
        }
        return List.of();
    }
}
