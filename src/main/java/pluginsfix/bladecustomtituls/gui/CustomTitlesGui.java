package pluginsfix.bladecustomtituls.gui;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;
import pluginsfix.bladecustomtituls.BladeCustomTituls;
import pluginsfix.bladecustomtituls.util.TextUtil;

import java.util.List;
import java.util.Optional;

public final class CustomTitlesGui implements InventoryHolder {

    private final BladeCustomTituls plugin;
    private final Player player;
    private final NamespacedKey actionKey;
    private Inventory inventory;

    public CustomTitlesGui(BladeCustomTituls plugin, Player player) {
        this.plugin = plugin;
        this.player = player;
        this.actionKey = new NamespacedKey(plugin, "custom_gui_action");
        build();
    }

    private void build() {
        String rawTitle = plugin.getConfig().getString("tituls.custom-create.gui-title", "Кастомные титулы");
        this.inventory = Bukkit.createInventory(this, 27, TextUtil.parse(rawTitle));

        inventory.setItem(13, createButton(
                matchMaterial(plugin.getConfig().getString("tituls.custom-create.create-item.material"), Material.ANVIL),
                plugin.getConfig().getString("tituls.custom-create.create-item.name", "Создать титул"),
                plugin.getConfig().getStringList("tituls.custom-create.create-item.lore"),
                "create"
        ));

        inventory.setItem(18, createButton(
                matchMaterial(plugin.getConfig().getString("tituls.custom-create.back-item.material"), Material.ARROW),
                plugin.getConfig().getString("tituls.custom-create.back-item.name", "Назад"),
                List.of(),
                "back"
        ));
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

    public Optional<String> getAction(ItemStack item) {
        if (item == null || !item.hasItemMeta()) {
            return Optional.empty();
        }
        return Optional.ofNullable(item.getItemMeta().getPersistentDataContainer().get(actionKey, PersistentDataType.STRING));
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }
}
