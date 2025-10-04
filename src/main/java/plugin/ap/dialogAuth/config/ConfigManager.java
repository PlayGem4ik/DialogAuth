package plugin.ap.dialogAuth.config;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;

import java.nio.file.Path;

public class ConfigManager {
    private FileConfiguration config;
    private final Plugin plugin;
    private final Path configPath;

    public ConfigManager(Plugin plugin) {
        this.plugin = plugin;
        this.configPath = plugin.getDataPath().resolve("config.yml");

        reload();
    }

    public FileConfiguration getConfig() {
        return config;
    }

    public void reload() {
        this.config = YamlConfiguration.loadConfiguration(configPath.toFile());
    }
}
