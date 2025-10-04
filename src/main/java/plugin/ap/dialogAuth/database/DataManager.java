package plugin.ap.dialogAuth.database;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.Nullable;
import org.mindrot.jbcrypt.BCrypt;
import org.sqlite.JDBC;
import plugin.ap.dialogAuth.config.ConfigManager;

import java.io.File;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.Duration;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class DataManager {
    private final Plugin plugin;
    private final ConfigManager configManager;
    private HikariDataSource source;

    public DataManager(Plugin plugin, ConfigManager configManager) {
        this.plugin = plugin;
        this.configManager = configManager;

        initDatabase(plugin, configManager);
    }

    private void initDatabase(Plugin plugin, ConfigManager configManager) {
        File databaseFile = plugin.getDataPath().resolve(configManager.getConfig().getString("database.file")).toFile();
        if (!databaseFile.exists()) {
            try {
                databaseFile.createNewFile();
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }

        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(JDBC.PREFIX + databaseFile.getAbsolutePath());

        this.source = new HikariDataSource(config);

        try (Connection conn = source.getConnection()) {
            try (Statement statement = conn.createStatement()) {
                statement.execute("CREATE TABLE IF NOT EXISTS sessions (uuid TEXT, version TEXT, hashedAddress TEXT, expireDate BIGINTEGER)");
                statement.execute("CREATE TABLE IF NOT EXISTS passwords (uuid TEXT PRIMARY KEY, hashedPassword TEXT)");
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Nullable
    private String getPassword(Player player) {
        try (Connection conn = source.getConnection()) {
            try (PreparedStatement statement = conn.prepareStatement("SELECT hashedPassword FROM passwords WHERE uuid = ?;")) {
                statement.setString(1, player.getUniqueId().toString());

                return statement.executeQuery().getString(1);
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public boolean hasPassword(Player player) {
        return getPassword(player) != null;
    }

    public void insertPassword(Player player, String rawPassword) {
        try (Connection conn = source.getConnection()) {
            try (PreparedStatement statement = conn.prepareStatement("INSERT INTO passwords VALUES (?, ?) ON CONFLICT (uuid) DO UPDATE SET hashedPassword = ?;")) {
                statement.setString(1, player.getUniqueId().toString());

                String hashed = hash(rawPassword);
                statement.setString(2, hashed);
                statement.setString(3, hashed);

                statement.executeUpdate();
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public void insertSession(Player player) {
        try (Connection conn = source.getConnection()) {
            try (PreparedStatement statement = conn.prepareStatement("INSERT INTO sessions VALUES (?, ?, ?, ?);")) {
                statement.setString(1, player.getUniqueId().toString());
                statement.setString(2, String.format("%d-%s", player.getProtocolVersion(), player.getClientBrandName()));
                statement.setString(3, hash(player.getAddress().getAddress().getHostAddress()));
                statement.setLong(4, System.currentTimeMillis() + Duration.ofMinutes(1).toMillis());

                statement.executeUpdate();
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public void removeSession(LogSession session) {
        try (Connection conn = source.getConnection()) {
            try (PreparedStatement statement = conn.prepareStatement("DELETE FROM sessions WHERE uuid = ? AND version = ? AND hashedAddress = ? AND expireDate = ?;")) {
                statement.setString(1, session.uuid().toString());
                statement.setString(2, session.version());
                statement.setString(3, session.address());
                statement.setLong(4, session.expireDate());

                statement.executeUpdate();
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public Set<LogSession> getSessions() {
        Set<LogSession> sessions = new HashSet<>();

        try (Connection conn = source.getConnection()) {
            try (PreparedStatement statement = conn.prepareStatement("SELECT * FROM sessions;")) {
                ResultSet result = statement.executeQuery();

                while (result.next()) {
                    UUID uuid = UUID.fromString(result.getString("uuid"));
                    String version = result.getString("version");
                    String address = result.getString("hashedAddress");
                    long expireDate = result.getLong("expireDate");

                    sessions.add(new LogSession(uuid, version, address, expireDate));
                }
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

        return sessions;
    }

    public boolean hasSession(Player player) {
        return getSessions()
                .stream()
                .anyMatch(session -> session.uuid().equals(player.getUniqueId()));
    }

    public boolean isValid(Player player, String input) {
        String pass = getPassword(player);

        return pass != null && BCrypt.checkpw(input, pass);
    }

    public static String hash(String rawPassword) {
        return BCrypt.hashpw(rawPassword, BCrypt.gensalt());
    }
}
