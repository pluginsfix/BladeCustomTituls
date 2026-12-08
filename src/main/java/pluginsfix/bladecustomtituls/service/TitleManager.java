package pluginsfix.bladecustomtituls.service;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import pluginsfix.bladecustomtituls.hook.LuckPermsHook;
import pluginsfix.bladecustomtituls.model.Rarity;
import pluginsfix.bladecustomtituls.model.TitleDefinition;
import pluginsfix.bladecustomtituls.storage.DatabaseManager;
import pluginsfix.bladecustomtituls.util.TextUtil;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class TitleManager {

    private final JavaPlugin plugin;
    private final DatabaseManager database;
    private final LuckPermsHook luckPermsHook;
    private final NamespacedKey tagKey;

    private final Map<String, Rarity> rarities = new LinkedHashMap<>();
    private final Map<String, TitleDefinition> titles = new ConcurrentHashMap<>();
    private final Map<String, UUID> customTitleOwners = new ConcurrentHashMap<>();
    private final Map<UUID, Set<String>> ownedCache = new ConcurrentHashMap<>();
    private final Map<UUID, String> activeCache = new ConcurrentHashMap<>();

    public TitleManager(JavaPlugin plugin, DatabaseManager database, LuckPermsHook luckPermsHook) {
        this.plugin = plugin;
        this.database = database;
        this.luckPermsHook = luckPermsHook;
        this.tagKey = new NamespacedKey(plugin, "titul_id");
        reload();
    }

    public void reload() {
        File file = new File(plugin.getDataFolder(), "tituls.yml");
        if (!file.exists()) {
            plugin.saveResource("tituls.yml", false);
        }
        YamlConfiguration config = YamlConfiguration.loadConfiguration(file);

        rarities.clear();
        ConfigurationSection raritySection = config.getConfigurationSection("rarities");
        if (raritySection != null) {
            for (String key : raritySection.getKeys(false)) {
                String display = raritySection.getString(key + ".display", key);
                int order = raritySection.getInt(key + ".order", 999);
                int sortGroup = raritySection.getInt(key + ".sort-group", 0);
                rarities.put(key, new Rarity(key, display, order, sortGroup));
            }
        }

        titles.clear();
        customTitleOwners.clear();
        ConfigurationSection titleSection = config.getConfigurationSection("titles");
        if (titleSection != null) {
            for (String key : titleSection.getKeys(false)) {
                String type = titleSection.getString(key + ".type", "CASE");
                String name = titleSection.getString(key + ".name", key);
                String date = titleSection.getString(key + ".date", "");
                titles.put(key, new TitleDefinition(key, type, name, date));
            }
        }

        String customRarity = plugin.getConfig().getString("tituls.custom-create.rarity", "CUSTOM");
        for (DatabaseManager.CustomTitleRow row : database.loadAllCustomTitles()) {
            titles.put(row.titleId(), new TitleDefinition(row.titleId(), customRarity, row.name(), row.date()));
            customTitleOwners.put(row.titleId(), row.ownerUuid());
        }
    }

    public NamespacedKey getTagKey() {
        return tagKey;
    }

    public Optional<Rarity> getRarity(String id) {
        return Optional.ofNullable(rarities.get(id));
    }

    public Optional<TitleDefinition> getTitle(String id) {
        return Optional.ofNullable(titles.get(id));
    }

    public List<TitleDefinition> getSortedTitles() {
        List<TitleDefinition> list = new ArrayList<>(titles.values());
        list.sort(Comparator
                .comparingInt((TitleDefinition t) -> rarities.getOrDefault(t.rarityId(), new Rarity(t.rarityId(), t.rarityId(), 999, 0)).sortGroup())
                .thenComparingInt(t -> rarities.getOrDefault(t.rarityId(), new Rarity(t.rarityId(), t.rarityId(), 999, 0)).order())
                .thenComparing(TitleDefinition::id));
        return list;
    }

    public Set<String> getAllTitleIds() {
        return Collections.unmodifiableSet(titles.keySet());
    }

    public int getCustomTitleCount(UUID owner) {
        int count = 0;
        for (UUID u : customTitleOwners.values()) {
            if (owner.equals(u)) {
                count++;
            }
        }
        return count;
    }

    public TitleDefinition createCustomTitle(UUID owner, String rawName) {
        String id = "custom_" + owner.toString().substring(0, 8) + "_" + System.currentTimeMillis();
        String rarity = plugin.getConfig().getString("tituls.custom-create.rarity", "CUSTOM");
        String date = java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy"));
        TitleDefinition def = new TitleDefinition(id, rarity, rawName, date);
        titles.put(id, def);
        customTitleOwners.put(id, owner);
        grantTitle(owner, id);
        Bukkit.getAsyncScheduler().runNow(plugin, task -> database.saveCustomTitle(id, owner, rawName, date));
        return def;
    }

    public void loadPlayerAsync(UUID uuid) {
        Bukkit.getAsyncScheduler().runNow(plugin, task -> {
            Set<String> owned = ConcurrentHashMap.newKeySet();
            owned.addAll(database.loadOwnedTitles(uuid));
            ownedCache.put(uuid, owned);
            Optional<String> active = database.loadActiveTitle(uuid);
            if (active.isPresent()) {
                activeCache.put(uuid, active.get());
                syncLuckPerms(uuid, active.get());
            } else {
                activeCache.remove(uuid);
            }
        });
    }

    public void unloadPlayer(UUID uuid) {
        ownedCache.remove(uuid);
        activeCache.remove(uuid);
    }

    public Set<String> getOwnedTitles(UUID uuid) {
        return ownedCache.getOrDefault(uuid, Collections.emptySet());
    }

    public boolean hasTitle(UUID uuid, String titleId) {
        return getOwnedTitles(uuid).contains(titleId);
    }

    public Optional<TitleDefinition> getActiveTitle(UUID uuid) {
        String id = activeCache.get(uuid);
        if (id == null) {
            return Optional.empty();
        }
        return getTitle(id);
    }

    public boolean grantTitle(UUID uuid, String titleId) {
        if (!titles.containsKey(titleId)) {
            return false;
        }
        Set<String> owned = ownedCache.computeIfAbsent(uuid, k -> ConcurrentHashMap.newKeySet());
        if (!owned.add(titleId)) {
            return false;
        }
        Bukkit.getAsyncScheduler().runNow(plugin, task -> database.addOwnedTitle(uuid, titleId));
        return true;
    }

    public boolean revokeTitle(UUID uuid, String titleId) {
        Set<String> owned = ownedCache.get(uuid);
        boolean removed = owned != null && owned.remove(titleId);
        if (titleId.equals(activeCache.get(uuid))) {
            clearActiveTitle(uuid);
        }
        Bukkit.getAsyncScheduler().runNow(plugin, task -> database.removeOwnedTitle(uuid, titleId));
        return removed;
    }

    public void setActiveTitle(UUID uuid, String titleId) {
        if (!titles.containsKey(titleId)) {
            return;
        }
        activeCache.put(uuid, titleId);
        Bukkit.getAsyncScheduler().runNow(plugin, task -> database.setActiveTitle(uuid, titleId));
        syncLuckPerms(uuid, titleId);
    }

    public void clearActiveTitle(UUID uuid) {
        activeCache.remove(uuid);
        Bukkit.getAsyncScheduler().runNow(plugin, task -> database.clearActiveTitle(uuid));
        if (plugin.getConfig().getBoolean("tituls.luckperms-suffix", true)) {
            int priority = plugin.getConfig().getInt("tituls.suffix-priority", 1000);
            luckPermsHook.clearSuffix(uuid, priority);
        }
    }

    private void syncLuckPerms(UUID uuid, String titleId) {
        if (!plugin.getConfig().getBoolean("tituls.luckperms-suffix", true)) {
            return;
        }
        TitleDefinition def = titles.get(titleId);
        if (def == null) {
            return;
        }
        int priority = plugin.getConfig().getInt("tituls.suffix-priority", 1000);
        luckPermsHook.setSuffix(uuid, def.name(), priority);
    }

    public ItemStack createTagItem(TitleDefinition title) {
        String matName = plugin.getConfig().getString("tituls.tag-item.material", "NAME_TAG");
        Material material = Material.matchMaterial(matName);
        if (material == null) {
            material = Material.NAME_TAG;
        }
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            String nameTemplate = plugin.getConfig().getString("tituls.tag-item.name", "%name%");
            meta.displayName(TextUtil.parseItem(nameTemplate.replace("%name%", title.name())));

            String rarityDisplay = getRarity(title.rarityId()).map(Rarity::display).orElse(title.rarityId());
            List<String> rawLore = plugin.getConfig().getStringList("tituls.tag-lore");
            List<String> formattedLore = new ArrayList<>(rawLore.size());
            for (String line : rawLore) {
                formattedLore.add(line
                        .replace("%rarity%", rarityDisplay)
                        .replace("%date%", title.date())
                        .replace("%name%", title.name()));
            }
            meta.lore(TextUtil.parseItemLore(formattedLore));
            meta.getPersistentDataContainer().set(tagKey, PersistentDataType.STRING, title.id());
            item.setItemMeta(meta);
        }
        return item;
    }
}
