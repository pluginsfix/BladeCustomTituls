package pluginsfix.bladecustomtituls.gui;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;
import pluginsfix.bladecustomtituls.BladeCustomTituls;
import pluginsfix.bladecustomtituls.model.Rarity;
import pluginsfix.bladecustomtituls.model.TitleDefinition;
import pluginsfix.bladecustomtituls.service.MessageService;
import pluginsfix.bladecustomtituls.service.TitleManager;
import pluginsfix.bladecustomtituls.util.TextUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public final class TitlesGui implements InventoryHolder {

    private static final int ITEMS_PER_PAGE = 45;

    private final BladeCustomTituls plugin;
    private final Player player;
    private final int page;
    private final boolean ownedOnly;
    private final NamespacedKey actionKey;
    private final NamespacedKey titleIdKey;
    private Inventory inventory;

    public TitlesGui(BladeCustomTituls plugin, Player player, int page, boolean ownedOnly) {
        this.plugin = plugin;
        this.player = player;
        this.page = Math.max(1, page);
        this.ownedOnly = ownedOnly;
        this.actionKey = new NamespacedKey(plugin, "gui_action");
        this.titleIdKey = new NamespacedKey(plugin, "gui_title_id");
        build();
    }

    private void build() {
        TitleManager titleManager = plugin.getTitleManager();
        MessageService messages = plugin.getMessageService();

        List<TitleDefinition> all = titleManager.getSortedTitles();
        Set<String> owned = titleManager.getOwnedTitles(player.getUniqueId());
        List<TitleDefinition> filtered = ownedOnly
                ? all.stream().filter(t -> owned.contains(t.id())).toList()
                : all;

        int maxPage = Math.max(1, (int) Math.ceil((double) filtered.size() / ITEMS_PER_PAGE));
        int currentPage = Math.min(page, maxPage);

        String rawTitle = plugin.getConfig().getString("tituls.gui.title", "Титулы (%page%/%max_page%)")
                .replace("%page%", String.valueOf(currentPage))
                .replace("%max_page%", String.valueOf(maxPage));

        int size = plugin.getConfig().getInt("tituls.gui.size", 54);
        this.inventory = Bukkit.createInventory(this, size, TextUtil.parse(rawTitle));

        String activeId = titleManager.getActiveTitle(player.getUniqueId()).map(TitleDefinition::id).orElse(null);

        int startIndex = (currentPage - 1) * ITEMS_PER_PAGE;
        int endIndex = Math.min(startIndex + ITEMS_PER_PAGE, filtered.size());

        Material unlockedMat = matchMaterial(plugin.getConfig().getString("tituls.gui.unlocked-material"), Material.NAME_TAG);
        Material lockedMat = matchMaterial(plugin.getConfig().getString("tituls.gui.locked-material"), Material.GRAY_DYE);
        boolean glow = plugin.getConfig().getBoolean("tituls.gui.selected-glow", true);

        for (int i = startIndex; i < endIndex; i++) {
            TitleDefinition def = filtered.get(i);
            boolean isOwned = owned.contains(def.id());
            boolean isSelected = def.id().equals(activeId);

            ItemStack item = new ItemStack(isOwned ? unlockedMat : lockedMat);
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.displayName(TextUtil.parseItem(def.name()));

                String status = isSelected
                        ? messages.getRaw("gui.status-selected")
                        : (isOwned ? messages.getRaw("gui.status-owned") : messages.getRaw("gui.status-locked"));
                String rarityDisplay = titleManager.getRarity(def.rarityId()).map(Rarity::display).orElse(def.rarityId());

                List<String> loreLines = new ArrayList<>();
                for (String line : messages.getRawList("gui.item-lore")) {
                    loreLines.add(MessageService.applyPlaceholders(line, Map.of(
                            "%rarity%", rarityDisplay,
                            "%date%", def.date(),
                            "%status%", status
                    )));
                }
                meta.lore(TextUtil.parseItemLore(loreLines));

                if (isSelected && glow) {
                    meta.addEnchant(Enchantment.UNBREAKING, 1, true);
                    meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
                }

                meta.getPersistentDataContainer().set(actionKey, PersistentDataType.STRING, "select");
                meta.getPersistentDataContainer().set(titleIdKey, PersistentDataType.STRING, def.id());
                item.setItemMeta(meta);
            }
            inventory.setItem(i - startIndex, item);
        }

        if (currentPage > 1) {
            int slot = plugin.getConfig().getInt("tituls.gui.prev-page-slot", 45);
            inventory.setItem(slot, createButton(
                    matchMaterial(plugin.getConfig().getString("tituls.gui.prev-page-item.material"), Material.ARROW),
                    plugin.getConfig().getString("tituls.gui.prev-page-item.name", "Предыдущая"),
                    List.of(),
                    "prev"
            ));
        }

        if (currentPage < maxPage) {
            int slot = plugin.getConfig().getInt("tituls.gui.next-page-slot", 53);
            inventory.setItem(slot, createButton(
                    matchMaterial(plugin.getConfig().getString("tituls.gui.next-page-item.material"), Material.ARROW),
                    plugin.getConfig().getString("tituls.gui.next-page-item.name", "Следующая"),
                    List.of(),
                    "next"
            ));
        }

        int clearSlot = plugin.getConfig().getInt("tituls.gui.clear-slot", 49);
        inventory.setItem(clearSlot, createButton(
                matchMaterial(plugin.getConfig().getString("tituls.gui.clear-item.material"), Material.BARRIER),
                plugin.getConfig().getString("tituls.gui.clear-item.name", "Снять титул"),
                plugin.getConfig().getStringList("tituls.gui.clear-item.lore"),
                "clear"
        ));

        int filterSlot = plugin.getConfig().getInt("tituls.gui.filter-slot", 50);
        String filterName = ownedOnly ? messages.getRaw("gui.filter-owned") : messages.getRaw("gui.filter-all");
        inventory.setItem(filterSlot, createButton(
                matchMaterial(plugin.getConfig().getString("tituls.gui.filter-item.material"), Material.HOPPER),
                plugin.getConfig().getString("tituls.gui.filter-item.name", "%filter%").replace("%filter%", filterName),
                plugin.getConfig().getStringList("tituls.gui.filter-item.lore"),
                "filter"
        ));

        if (plugin.getConfig().getBoolean("tituls.custom-titles-button", true)) {
            int customSlot = plugin.getConfig().getInt("tituls.gui.custom-slot", 48);
            inventory.setItem(customSlot, createButton(
                    matchMaterial(plugin.getConfig().getString("tituls.custom-titles-item.material"), Material.ITEM_FRAME),
                    plugin.getConfig().getString("tituls.custom-titles-item.name", "Кастомные титулы"),
                    plugin.getConfig().getStringList("tituls.custom-titles-item.lore"),
                    "custom"
            ));
        }
    }

    private ItemStack createButton(Material material, String name, List<String> lore, String action) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(TextUtil.parseItem(name));
            if (lore != null && !lore.isEmpty()) {
                meta.lore(TextUtil.parseItemLore(lore));
            }
            meta.getPersistentDataContainer().set(actionKey, PersistentDataType.STRING, action);
            item.setItemMeta(meta);
        }
        return item;
    }

    private static Material matchMaterial(String name, Material fallback) {
        if (name == null || name.isEmpty()) {
            return fallback;
        }
        Material mat = Material.matchMaterial(name);
        return mat != null ? mat : fallback;
    }

    public void open() {
        player.openInventory(inventory);
    }

    public int getPage() {
        return page;
    }

    public boolean isOwnedOnly() {
        return ownedOnly;
    }

    public Optional<String> getAction(ItemStack item) {
        if (item == null || !item.hasItemMeta()) {
            return Optional.empty();
        }
        return Optional.ofNullable(item.getItemMeta().getPersistentDataContainer().get(actionKey, PersistentDataType.STRING));
    }

    public Optional<String> getTitleId(ItemStack item) {
        if (item == null || !item.hasItemMeta()) {
            return Optional.empty();
        }
        return Optional.ofNullable(item.getItemMeta().getPersistentDataContainer().get(titleIdKey, PersistentDataType.STRING));
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }
}
