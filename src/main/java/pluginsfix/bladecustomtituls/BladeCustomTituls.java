package pluginsfix.bladecustomtituls;

import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;
import pluginsfix.bladecustomtituls.command.TitulCommand;
import pluginsfix.bladecustomtituls.command.TitulsAdminCommand;
import pluginsfix.bladecustomtituls.command.TitulsCommand;
import pluginsfix.bladecustomtituls.hook.LuckPermsHook;
import pluginsfix.bladecustomtituls.hook.PlaceholderHook;
import pluginsfix.bladecustomtituls.listener.PlayerListener;
import pluginsfix.bladecustomtituls.service.MessageService;
import pluginsfix.bladecustomtituls.service.TitleManager;
import pluginsfix.bladecustomtituls.storage.DatabaseManager;

public final class BladeCustomTituls extends JavaPlugin {

    private MessageService messageService;
    private DatabaseManager databaseManager;
    private LuckPermsHook luckPermsHook;
    private TitleManager titleManager;
    private PlaceholderHook placeholderHook;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        this.messageService = new MessageService(this);
        this.databaseManager = new DatabaseManager(this);
        this.luckPermsHook = new LuckPermsHook();
        this.titleManager = new TitleManager(this, databaseManager, luckPermsHook);

        if (Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            this.placeholderHook = new PlaceholderHook(this);
            this.placeholderHook.register();
        }

        Bukkit.getPluginManager().registerEvents(new PlayerListener(this), this);

        PluginCommand titulsCmd = getCommand("tituls");
        if (titulsCmd != null) {
            titulsCmd.setExecutor(new TitulsCommand(this));
        }

        PluginCommand titulCmd = getCommand("titul");
        if (titulCmd != null) {
            titulCmd.setExecutor(new TitulCommand(this));
        }

        PluginCommand adminCmd = getCommand("titulsadmin");
        if (adminCmd != null) {
            TitulsAdminCommand adminExecutor = new TitulsAdminCommand(this);
            adminCmd.setExecutor(adminExecutor);
            adminCmd.setTabCompleter(adminExecutor);
        }
    }

    @Override
    public void onDisable() {
        if (placeholderHook != null) {
            placeholderHook.unregister();
        }
        if (databaseManager != null) {
            databaseManager.close();
        }
    }

    public void reloadPlugin() {
        reloadConfig();
        messageService.reload();
        titleManager.reload();
    }

    public MessageService getMessageService() {
        return messageService;
    }

    public TitleManager getTitleManager() {
        return titleManager;
    }

    public LuckPermsHook getLuckPermsHook() {
        return luckPermsHook;
    }
}
