package lets.dev.riri.jLLogger

import org.bukkit.ChatColor
import org.bukkit.configuration.file.YamlConfiguration
import org.bukkit.plugin.java.JavaPlugin
import java.io.File
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

class ConfigManager(private val plugin: JavaPlugin) {
    private lateinit var config: YamlConfiguration
    private lateinit var messages: YamlConfiguration
    private lateinit var zoneId: ZoneId
    private val dbFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")

    init {
        reload()
    }

    fun reload() {
        plugin.saveDefaultConfig()
        plugin.reloadConfig()
        config = plugin.config as YamlConfiguration

        val lang = config.getString("language", "ja") ?: "ja"
        val messageFile = File(plugin.dataFolder, "messages_$lang.yml")
        if (!messageFile.exists()) {
            plugin.saveResource("messages_$lang.yml", false)
        }
        messages = YamlConfiguration.loadConfiguration(messageFile)

        val tzStr = config.getString("timezone", "Asia/Tokyo") ?: "Asia/Tokyo"
        zoneId = if (tzStr.equals("System", ignoreCase = true)) {
            ZoneId.systemDefault()
        } else {
            try {
                ZoneId.of(tzStr)
            } catch (e: Exception) {
                plugin.logger.warning("Invalid timezone '$tzStr', defaulting to Asia/Tokyo")
                ZoneId.of("Asia/Tokyo")
            }
        }
    }

    fun formatTimestamp(utcString: String): String {
        return try {
            val localDateTime = LocalDateTime.parse(utcString, dbFormatter)
            val utcZonedDateTime = localDateTime.atZone(ZoneOffset.UTC)
            val targetZonedDateTime = utcZonedDateTime.withZoneSameInstant(zoneId)
            targetZonedDateTime.format(dbFormatter)
        } catch (e: Exception) {
            utcString
        }
    }

    fun getMessage(key: String, vararg args: Any): String {
        val raw = messages.getString(key, "Message key '$key' not found") ?: "Message key '$key' not found"
        var formatted = ChatColor.translateAlternateColorCodes('&', raw)
        args.forEachIndexed { index, arg ->
            formatted = formatted.replace("{$index}", arg.toString())
        }
        return formatted
    }

    fun getDurationString(seconds: Long): String {
        val h = seconds / 3600
        val m = (seconds % 3600) / 60
        val s = seconds % 60
        return if (h > 0) "${h}h ${m}m ${s}s" else if (m > 0) "${m}m ${s}s" else "${s}s"
    }
}
