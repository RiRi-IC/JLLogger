package lets.dev.riri.jLLogger

import org.bukkit.ChatColor
import org.bukkit.configuration.file.YamlConfiguration
import org.bukkit.plugin.java.JavaPlugin
import java.io.File

class ConfigManager(private val plugin: JavaPlugin) {
    private lateinit var config: YamlConfiguration
    private lateinit var messages: YamlConfiguration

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
