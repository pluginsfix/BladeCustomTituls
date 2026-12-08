package pluginsfix.bladecustomtituls.storage;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public final class DatabaseManager {

    private final JavaPlugin plugin;
    private HikariDataSource dataSource;

    public DatabaseManager(JavaPlugin plugin) {
        this.plugin = plugin;
        init();
    }

    private void init() {
        File dbConfigFile = new File(plugin.getDataFolder(), "database.yml");
        if (!dbConfigFile.exists()) {
            plugin.saveResource("database.yml", false);
        }
        YamlConfiguration config = YamlConfiguration.loadConfiguration(dbConfigFile);
        String type = config.getString("type", "sqlite").toLowerCase();

        HikariConfig hikari = new HikariConfig();
        hikari.setPoolName("BladeCustomTituls-Pool");

        if ("mysql".equals(type)) {
            String host = config.getString("mysql.host", "localhost");
            int port = config.getInt("mysql.port", 3306);
            String database = config.getString("mysql.database", "minecraft");
            String username = config.getString("mysql.username", "root");
            String password = config.getString("mysql.password", "");
            boolean useSsl = config.getBoolean("mysql.use-ssl", false);
            hikari.setJdbcUrl("jdbc:mysql://" + host + ":" + port + "/" + database + "?useSSL=" + useSsl + "&autoReconnect=true");
            hikari.setUsername(username);
            hikari.setPassword(password);
            hikari.setMaximumPoolSize(10);
        } else {
            String fileName = config.getString("sqlite.file", "tituls.db");
            File dbFile = new File(plugin.getDataFolder(), fileName);
            hikari.setJdbcUrl("jdbc:sqlite:" + dbFile.getAbsolutePath());
            hikari.setMaximumPoolSize(1);
        }

        this.dataSource = new HikariDataSource(hikari);
        createTables();
    }

    private void createTables() {
        try (Connection conn = dataSource.getConnection(); Statement stmt = conn.createStatement()) {
            stmt.executeUpdate("CREATE TABLE IF NOT EXISTS bct_owned_titles (" +
                    "uuid VARCHAR(36) NOT NULL, " +
                    "title_id VARCHAR(128) NOT NULL, " +
                    "PRIMARY KEY (uuid, title_id))");
            stmt.executeUpdate("CREATE TABLE IF NOT EXISTS bct_active_titles (" +
                    "uuid VARCHAR(36) PRIMARY KEY, " +
                    "title_id VARCHAR(128))");
            stmt.executeUpdate("CREATE TABLE IF NOT EXISTS bct_custom_titles (" +
                    "title_id VARCHAR(128) PRIMARY KEY, " +
                    "owner_uuid VARCHAR(36) NOT NULL, " +
                    "name VARCHAR(255) NOT NULL, " +
                    "created_date VARCHAR(32) NOT NULL)");
        } catch (SQLException e) {
            plugin.getLogger().severe("Failed to initialize database tables: " + e.getMessage());
        }
    }

    public Set<String> loadOwnedTitles(UUID uuid) {
        Set<String> owned = new HashSet<>();
        String sql = "SELECT title_id FROM bct_owned_titles WHERE uuid = ?";
        try (Connection conn = dataSource.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, uuid.toString());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    owned.add(rs.getString("title_id"));
                }
            }
        } catch (SQLException e) {
            plugin.getLogger().warning("Failed to load owned titles for " + uuid + ": " + e.getMessage());
        }
        return owned;
    }

    public Optional<String> loadActiveTitle(UUID uuid) {
        String sql = "SELECT title_id FROM bct_active_titles WHERE uuid = ?";
        try (Connection conn = dataSource.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, uuid.toString());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.ofNullable(rs.getString("title_id"));
                }
            }
        } catch (SQLException e) {
            plugin.getLogger().warning("Failed to load active title for " + uuid + ": " + e.getMessage());
        }
        return Optional.empty();
    }

    public void addOwnedTitle(UUID uuid, String titleId) {
        String sql = "INSERT INTO bct_owned_titles (uuid, title_id) VALUES (?, ?)";
        try (Connection conn = dataSource.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, uuid.toString());
            ps.setString(2, titleId);
            ps.executeUpdate();
        } catch (SQLException ignored) {
        }
    }

    public void removeOwnedTitle(UUID uuid, String titleId) {
        String sql = "DELETE FROM bct_owned_titles WHERE uuid = ? AND title_id = ?";
        try (Connection conn = dataSource.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, uuid.toString());
            ps.setString(2, titleId);
            ps.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().warning("Failed to remove owned title for " + uuid + ": " + e.getMessage());
        }
    }

    public void setActiveTitle(UUID uuid, String titleId) {
        if (titleId == null) {
            clearActiveTitle(uuid);
            return;
        }
        String deleteSql = "DELETE FROM bct_active_titles WHERE uuid = ?";
        String insertSql = "INSERT INTO bct_active_titles (uuid, title_id) VALUES (?, ?)";
        try (Connection conn = dataSource.getConnection()) {
            try (PreparedStatement del = conn.prepareStatement(deleteSql)) {
                del.setString(1, uuid.toString());
                del.executeUpdate();
            }
            try (PreparedStatement ins = conn.prepareStatement(insertSql)) {
                ins.setString(1, uuid.toString());
                ins.setString(2, titleId);
                ins.executeUpdate();
            }
        } catch (SQLException e) {
            plugin.getLogger().warning("Failed to set active title for " + uuid + ": " + e.getMessage());
        }
    }

    public void clearActiveTitle(UUID uuid) {
        String sql = "DELETE FROM bct_active_titles WHERE uuid = ?";
        try (Connection conn = dataSource.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, uuid.toString());
            ps.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().warning("Failed to clear active title for " + uuid + ": " + e.getMessage());
        }
    }

    public record CustomTitleRow(String titleId, UUID ownerUuid, String name, String date) {
    }

    public java.util.List<CustomTitleRow> loadAllCustomTitles() {
        java.util.List<CustomTitleRow> list = new java.util.ArrayList<>();
        String sql = "SELECT title_id, owner_uuid, name, created_date FROM bct_custom_titles";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new CustomTitleRow(
                        rs.getString("title_id"),
                        UUID.fromString(rs.getString("owner_uuid")),
                        rs.getString("name"),
                        rs.getString("created_date")
                ));
            }
        } catch (SQLException e) {
            plugin.getLogger().warning("Failed to load custom titles: " + e.getMessage());
        }
        return list;
    }

    public void saveCustomTitle(String titleId, UUID ownerUuid, String name, String date) {
        String sql = "INSERT INTO bct_custom_titles (title_id, owner_uuid, name, created_date) VALUES (?, ?, ?, ?)";
        try (Connection conn = dataSource.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, titleId);
            ps.setString(2, ownerUuid.toString());
            ps.setString(3, name);
            ps.setString(4, date);
            ps.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().warning("Failed to save custom title " + titleId + ": " + e.getMessage());
        }
    }

    public void close() {
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
        }
    }
}
