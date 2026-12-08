package pluginsfix.bladecustomtituls.listener;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import pluginsfix.bladecustomtituls.BladeCustomTituls;
import pluginsfix.bladecustomtituls.gui.CustomTitlesGui;
import pluginsfix.bladecustomtituls.gui.TitlesGui;
import pluginsfix.bladecustomtituls.model.TitleDefinition;
import pluginsfix.bladecustomtituls.service.MessageService;
import pluginsfix.bladecustomtituls.service.TitleManager;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class PlayerListener implements Listener {

    private final BladeCustomTituls plugin;
    private final Set<UUID> awaitingTitleInput = ConcurrentHashMap.newKeySet();

    public PlayerListener(BladeCustomTituls plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        plugin.getTitleManager().loadPlayerAsync(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID uuid = event.getPlayer().getUniqueId();
        awaitingTitleInput.remove(uuid);
        plugin.getTitleManager().unloadPlayer(uuid);
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        ItemStack item = event.getItem();
        if (item == null || !item.hasItemMeta()) {
            return;
        }
        ItemMeta meta = item.getItemMeta();
        TitleManager titleManager = plugin.getTitleManager();
        String titleId = meta.getPersistentDataContainer().get(titleManager.getTagKey(), PersistentDataType.STRING);
        if (titleId == null) {
            return;
        }

        event.setCancelled(true);
        Player player = event.getPlayer();
        MessageService messages = plugin.getMessageService();

        Optional<TitleDefinition> def = titleManager.getTitle(titleId);
        if (def.isEmpty()) {
            messages.send(player, "unknown-titul");
            return;
        }
        if (titleManager.hasTitle(player.getUniqueId(), titleId)) {
            messages.send(player, "already-owned");
            return;
        }

        item.setAmount(item.getAmount() - 1);
        titleManager.grantTitle(player.getUniqueId(), titleId);
        messages.send(player, "activated");
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof TitlesGui gui)) {
            return;
        }
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        ItemStack clicked = event.getCurrentItem();
        Optional<String> actionOpt = gui.getAction(clicked);
        if (actionOpt.isEmpty()) {
            return;
        }

        TitleManager titleManager = plugin.getTitleManager();
        MessageService messages = plugin.getMessageService();
        String action = actionOpt.get();

        switch (action) {
            case "prev" -> new TitlesGui(plugin, player, gui.getPage() - 1, gui.isOwnedOnly()).open();
            case "next" -> new TitlesGui(plugin, player, gui.getPage() + 1, gui.isOwnedOnly()).open();
            case "filter" -> new TitlesGui(plugin, player, 1, !gui.isOwnedOnly()).open();
            case "clear" -> {
                titleManager.clearActiveTitle(player.getUniqueId());
                messages.send(player, "title-cleared");
                new TitlesGui(plugin, player, gui.getPage(), gui.isOwnedOnly()).open();
            }
            case "custom" -> {
                if (!player.hasPermission("bladecustomtituls.create")) {
                    player.closeInventory();
                    messages.send(player, "custom-create.no-permission");
                    return;
                }
                new CustomTitlesGui(plugin, player).open();
            }
            case "select" -> {
                Optional<String> titleIdOpt = gui.getTitleId(clicked);
                if (titleIdOpt.isEmpty()) {
                    return;
                }
                String titleId = titleIdOpt.get();
                if (!titleManager.hasTitle(player.getUniqueId(), titleId)) {
                    messages.send(player, "title-not-owned");
                    return;
                }
                Optional<TitleDefinition> def = titleManager.getTitle(titleId);
                if (def.isEmpty()) {
                    messages.send(player, "unknown-titul");
                    return;
                }
                titleManager.setActiveTitle(player.getUniqueId(), titleId);
                messages.send(player, "title-selected", Map.of("%title%", def.get().name()));
                new TitlesGui(plugin, player, gui.getPage(), gui.isOwnedOnly()).open();
            }
            default -> {
            }
        }
    }

    @EventHandler
    public void onCustomGuiClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof CustomTitlesGui gui)) {
            return;
        }
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        Optional<String> actionOpt = gui.getAction(event.getCurrentItem());
        if (actionOpt.isEmpty()) {
            return;
        }
        MessageService messages = plugin.getMessageService();
        switch (actionOpt.get()) {
            case "back" -> new TitlesGui(plugin, player, 1, false).open();
            case "create" -> {
                if (!player.hasPermission("bladecustomtituls.create")) {
                    player.closeInventory();
                    messages.send(player, "custom-create.no-permission");
                    return;
                }
                int maxPerPlayer = plugin.getConfig().getInt("tituls.custom-create.max-per-player", 3);
                int current = plugin.getTitleManager().getCustomTitleCount(player.getUniqueId());
                if (current >= maxPerPlayer && !player.hasPermission("bladecustomtituls.admin")) {
                    player.closeInventory();
                    messages.send(player, "custom-create.limit-reached", Map.of("%limit%", String.valueOf(maxPerPlayer)));
                    return;
                }
                player.closeInventory();
                awaitingTitleInput.add(player.getUniqueId());
                messages.send(player, "custom-create.enter-name");
            }
            default -> {
            }
        }
    }

    @EventHandler
    public void onAsyncChat(AsyncChatEvent event) {
        Player player = event.getPlayer();
        if (!awaitingTitleInput.remove(player.getUniqueId())) {
            return;
        }
        event.setCancelled(true);

        String rawInput = PlainTextComponentSerializer.plainText().serialize(event.message()).trim();
        MessageService messages = plugin.getMessageService();

        if (rawInput.equalsIgnoreCase("отмена") || rawInput.equalsIgnoreCase("cancel")) {
            messages.send(player, "custom-create.cancelled");
            return;
        }

        String stripped = rawInput.replaceAll("&#[A-Fa-f0-9]{6}", "").replaceAll("&[0-9A-Za-z]", "");
        int minLen = plugin.getConfig().getInt("tituls.custom-create.min-length", 2);
        int maxLen = plugin.getConfig().getInt("tituls.custom-create.max-length", 24);
        if (stripped.length() < minLen || stripped.length() > maxLen) {
            messages.send(player, "custom-create.invalid-length", Map.of(
                    "%min%", String.valueOf(minLen),
                    "%max%", String.valueOf(maxLen)
            ));
            return;
        }

        TitleDefinition created = plugin.getTitleManager().createCustomTitle(player.getUniqueId(), rawInput);
        plugin.getTitleManager().setActiveTitle(player.getUniqueId(), created.id());
        messages.send(player, "custom-create.created", Map.of("%title%", created.name()));
    }
}
