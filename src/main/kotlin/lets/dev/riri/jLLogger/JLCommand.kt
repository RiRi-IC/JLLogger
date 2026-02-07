package lets.dev.riri.jLLogger

import org.bukkit.Bukkit
import org.bukkit.command.Command
import org.bukkit.command.CommandExecutor
import org.bukkit.command.CommandSender
import org.bukkit.command.TabCompleter
import org.bukkit.entity.Player

class JLCommand(private val plugin: JLLogger) : CommandExecutor, TabCompleter {

    override fun onCommand(sender: CommandSender, command: Command, label: String, args: Array<out String>): Boolean {
        if (!sender.hasPermission("jllogger.use")) {
            sender.sendMessage(plugin.configManager.getMessage("prefix") + plugin.configManager.getMessage("no-permission"))
            return true
        }

        if (args.isEmpty()) {
            return false
        }

        when (args[0].lowercase()) {
            "show" -> {
                if (args.size < 2) {
                    sender.sendMessage(plugin.configManager.getMessage("prefix") + plugin.configManager.getMessage("usage-show"))
                    return true
                }
                val timeStr = args[1]
                val seconds = parseTime(timeStr)
                if (seconds == null) {
                    sender.sendMessage(plugin.configManager.getMessage("prefix") + plugin.configManager.getMessage("usage-show"))
                    return true
                }

                val logs = plugin.db.getLogs(seconds)
                sender.sendMessage(plugin.configManager.getMessage("history-header", timeStr))
                logs.forEach { log ->
                    val actionKey = if (log.action == "JOIN") "join" else "leave"
                    val actionText = plugin.configManager.getMessage(actionKey)
                    val formattedTime = plugin.configManager.formatTimestamp(log.timestamp)
                    sender.sendMessage(plugin.configManager.getMessage("history-format", formattedTime, log.playerName, actionText))
                }
            }
            "player" -> {
                if (args.size < 2) {
                    sender.sendMessage(plugin.configManager.getMessage("prefix") + plugin.configManager.getMessage("usage-player"))
                    return true
                }
                val targetName = args[1]
                val target = Bukkit.getOfflinePlayer(targetName)
                val stats = plugin.db.getPlayerStats(target.uniqueId)

                if (stats == null) {
                    sender.sendMessage(plugin.configManager.getMessage("prefix") + plugin.configManager.getMessage("stats-no-data"))
                    return true
                }

                sender.sendMessage(plugin.configManager.getMessage("stats-header", targetName))
                val formattedLastLogin = plugin.configManager.formatTimestamp(stats.lastLogin)
                sender.sendMessage(plugin.configManager.getMessage("stats-last-login", formattedLastLogin))
                sender.sendMessage(plugin.configManager.getMessage("stats-duration", plugin.configManager.getDurationString(stats.totalDuration)))
            }
            "reload" -> {
                if (sender.hasPermission("jllogger.admin")) {
                    plugin.configManager.reload()
                    sender.sendMessage(plugin.configManager.getMessage("prefix") + "Config reloaded.")
                }
            }
        }

        return true
    }

    private fun parseTime(timeStr: String): Long? {
        val regex = Regex("(\\d+)([smhd])")
        val match = regex.matchEntire(timeStr) ?: return null
        val value = match.groupValues[1].toLong()
        val unit = match.groupValues[2]

        return when (unit) {
            "s" -> value
            "m" -> value * 60
            "h" -> value * 3600
            "d" -> value * 86400
            else -> null
        }
    }

    override fun onTabComplete(sender: CommandSender, command: Command, alias: String, args: Array<out String>): List<String>? {
        if (args.size == 1) {
            return listOf("show", "player", "reload").filter { it.startsWith(args[0].lowercase()) }
        }
        if (args.size == 2 && args[0].lowercase() == "show") {
            return listOf("30m", "1h", "1d").filter { it.startsWith(args[1].lowercase()) }
        }
        if (args.size == 2 && args[0].lowercase() == "player") {
            return Bukkit.getOnlinePlayers().map { it.name }.filter { it.lowercase().startsWith(args[1].lowercase()) }
        }
        return emptyList()
    }
}
