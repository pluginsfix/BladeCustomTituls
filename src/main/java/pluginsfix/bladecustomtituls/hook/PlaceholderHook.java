package pluginsfix.bladecustomtituls.hook;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;
import pluginsfix.bladecustomtituls.BladeCustomTituls;
import pluginsfix.bladecustomtituls.model.TitleDefinition;

import java.util.Optional;

public final class PlaceholderHook extends PlaceholderExpansion {

    private final BladeCustomTituls plugin;

    public PlaceholderHook(BladeCustomTituls plugin) {
        this.plugin = plugin;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "bladecustomtituls";
    }

    @Override
    public @NotNull String getAuthor() {
        return "pluginsfix";
    }

    @Override
    public @NotNull String getVersion() {
        return plugin.getPluginMeta().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onRequest(OfflinePlayer player, @NotNull String params) {
        if (player == null) {
            return "";
        }
        Optional<TitleDefinition> active = plugin.getTitleManager().getActiveTitle(player.getUniqueId());
        String rawTitle = active.map(TitleDefinition::name).orElse("");

        return switch (params.toLowerCase()) {
            case "title" -> rawTitle.isEmpty() ? plugin.getMessageService().getRaw("placeholder.none") : rawTitle;
            case "tab" -> rawTitle.isEmpty() ? "" : plugin.getConfig().getString("tituls.placeholders.tab", "%title%")
                    .replace("%title%", rawTitle);
            case "board" -> {
                String none = plugin.getMessageService().getRaw("placeholder.none");
                String board = plugin.getConfig().getString("tituls.placeholders.board", "%title%");
                yield board.replace("%title%", rawTitle.isEmpty() ? none : rawTitle);
            }
            case "count" -> String.valueOf(plugin.getTitleManager().getOwnedTitles(player.getUniqueId()).size());
            default -> null;
        };
    }
}
