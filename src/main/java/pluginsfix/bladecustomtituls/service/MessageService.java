package pluginsfix.bladecustomtituls.service;

import net.kyori.adventure.text.Component;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import pluginsfix.bladecustomtituls.util.TextUtil;

import java.io.File;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public final class MessageService {

    private final JavaPlugin plugin;
    private YamlConfiguration messages;

    public MessageService(JavaPlugin plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        File file = new File(plugin.getDataFolder(), "messages.yml");
        if (!file.exists()) {
            plugin.saveResource("messages.yml", false);
        }
        this.messages = YamlConfiguration.loadConfiguration(file);
    }

    public String getRaw(String key) {
        String value = messages.getString(key);
        return value != null ? value : "";
    }

    public List<String> getRawList(String key) {
        if (messages.isList(key)) {
            return messages.getStringList(key);
        }
        String single = messages.getString(key);
        if (single != null) {
            return List.of(single);
        }
        return Collections.emptyList();
    }

    public Component getComponent(String key, Map<String, String> placeholders) {
        return TextUtil.parse(applyPlaceholders(getRaw(key), placeholders));
    }

    public void send(CommandSender sender, String key) {
        send(sender, key, Collections.emptyMap());
    }

    public void send(CommandSender sender, String key, Map<String, String> placeholders) {
        for (String line : getRawList(key)) {
            sender.sendMessage(TextUtil.parse(applyPlaceholders(line, placeholders)));
        }
    }

    public static String applyPlaceholders(String text, Map<String, String> placeholders) {
        if (text == null || text.isEmpty() || placeholders == null || placeholders.isEmpty()) {
            return text == null ? "" : text;
        }
        String result = text;
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            result = result.replace(entry.getKey(), entry.getValue());
        }
        return result;
    }
}
