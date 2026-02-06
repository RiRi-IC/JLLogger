package lets.dev.riri.jLLogger

import org.bukkit.plugin.java.JavaPlugin
import java.sql.Connection
import java.sql.DriverManager
import java.sql.SQLException
import java.util.*

class DatabaseManager(private val plugin: JavaPlugin) {
    private var connection: Connection? = null

    init {
        setupDatabase()
    }

    private fun setupDatabase() {
        try {
            val dataFolder = plugin.dataFolder
            if (!dataFolder.exists()) {
                dataFolder.mkdirs()
            }
            val dbFile = java.io.File(dataFolder, "data.db")
            Class.forName("org.sqlite.JDBC")
            connection = DriverManager.getConnection("jdbc:sqlite:${dbFile.absolutePath}")

            val statement = connection?.createStatement()
            statement?.executeUpdate("""
                CREATE TABLE IF NOT EXISTS logs (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    uuid TEXT NOT NULL,
                    player_name TEXT NOT NULL,
                    action TEXT NOT NULL,
                    timestamp DATETIME DEFAULT CURRENT_TIMESTAMP
                )
            """.trimIndent())
            
            statement?.executeUpdate("""
                CREATE TABLE IF NOT EXISTS player_stats (
                    uuid TEXT PRIMARY KEY,
                    last_login DATETIME,
                    total_duration INTEGER DEFAULT 0
                )
            """.trimIndent())
            statement?.close()
        } catch (e: Exception) {
            plugin.logger.severe("Could not connect to SQLite database: ${e.message}")
        }
    }

    fun logEvent(uuid: UUID, name: String, action: String) {
        try {
            val pstmt = connection?.prepareStatement("INSERT INTO logs (uuid, player_name, action) VALUES (?, ?, ?)")
            pstmt?.setString(1, uuid.toString())
            pstmt?.setString(2, name)
            pstmt?.setString(3, action)
            pstmt?.executeUpdate()
            pstmt?.close()
        } catch (e: SQLException) {
            plugin.logger.warning("Failed to log event: ${e.message}")
        }
    }

    fun updateLastLogin(uuid: UUID) {
        try {
            val pstmt = connection?.prepareStatement("""
                INSERT INTO player_stats (uuid, last_login) VALUES (?, CURRENT_TIMESTAMP)
                ON CONFLICT(uuid) DO UPDATE SET last_login = CURRENT_TIMESTAMP
            """.trimIndent())
            pstmt?.setString(1, uuid.toString())
            pstmt?.executeUpdate()
            pstmt?.close()
        } catch (e: SQLException) {
            plugin.logger.warning("Failed to update last login: ${e.message}")
        }
    }

    fun updateDuration(uuid: UUID, durationSeconds: Long) {
        try {
            val pstmt = connection?.prepareStatement("""
                INSERT INTO player_stats (uuid, total_duration) VALUES (?, ?)
                ON CONFLICT(uuid) DO UPDATE SET total_duration = total_duration + ?
            """.trimIndent())
            pstmt?.setString(1, uuid.toString())
            pstmt?.setLong(2, durationSeconds)
            pstmt?.setLong(3, durationSeconds)
            pstmt?.executeUpdate()
            pstmt?.close()
        } catch (e: SQLException) {
            plugin.logger.warning("Failed to update duration: ${e.message}")
        }
    }

    fun getLogs(timeRangeSeconds: Long): List<LogEntry> {
        val logs = mutableListOf<LogEntry>()
        try {
            val pstmt = connection?.prepareStatement("""
                SELECT player_name, action, timestamp FROM logs 
                WHERE timestamp >= datetime('now', '-$timeRangeSeconds seconds')
                ORDER BY timestamp DESC
            """.trimIndent())
            val rs = pstmt?.executeQuery()
            while (rs?.next() == true) {
                logs.add(LogEntry(
                    rs.getString("player_name"),
                    rs.getString("action"),
                    rs.getString("timestamp")
                ))
            }
            rs?.close()
            pstmt?.close()
        } catch (e: SQLException) {
            plugin.logger.warning("Failed to query logs: ${e.message}")
        }
        return logs
    }

    fun getPlayerStats(uuid: UUID): PlayerStats? {
        try {
            val pstmt = connection?.prepareStatement("SELECT last_login, total_duration FROM player_stats WHERE uuid = ?")
            pstmt?.setString(1, uuid.toString())
            val rs = pstmt?.executeQuery()
            if (rs?.next() == true) {
                return PlayerStats(
                    rs.getString("last_login"),
                    rs.getLong("total_duration")
                )
            }
            rs?.close()
            pstmt?.close()
        } catch (e: SQLException) {
            plugin.logger.warning("Failed to query player stats: ${e.message}")
        }
        return null
    }

    fun close() {
        try {
            connection?.close()
        } catch (e: SQLException) {
            plugin.logger.warning("Failed to close database connection: ${e.message}")
        }
    }

    data class LogEntry(val playerName: String, val action: String, val timestamp: String)
    data class PlayerStats(val lastLogin: String, val totalDuration: Long)
}
