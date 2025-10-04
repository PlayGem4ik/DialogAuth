package plugin.ap.dialogAuth.init;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.DialogBase;
import net.kyori.adventure.text.Component;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;
import plugin.ap.dialogAuth.command.CommandImpl;
import plugin.ap.dialogAuth.config.ConfigManager;
import plugin.ap.dialogAuth.database.DataManager;
import plugin.ap.dialogAuth.dialog.DialogManager;
import plugin.ap.dialogAuth.listeners.Events;

public final class DialogAuth extends JavaPlugin implements Listener {
    private static DialogAuth inst;

    private ConfigManager configManager;
    private DataManager dataManager;
    private DialogManager dialogManager;

    @Override
    public void onLoad() {
        inst = this;
    }

    @Override
    public void onEnable() {
        getDataFolder().mkdirs();

        saveDefaultConfig();
        saveConfig();

        this.configManager = new ConfigManager(this);
        this.dataManager = new DataManager(this, configManager);

        new CommandImpl(this, configManager, dataManager).register();

        this.dialogManager = new DialogManager(dataManager, configManager);

        getServer().getPluginManager().registerEvents(new Events(dataManager, dialogManager), this);

    }

    public static DialogAuth getInstance() {
        return inst;
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public DataManager getDataManager() {
        return dataManager;
    }

    public DialogManager getDialogManager() {
        return dialogManager;
    }
}
