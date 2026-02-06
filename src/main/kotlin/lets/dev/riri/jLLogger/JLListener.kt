package lets.dev.riri.jLLogger

import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.player.PlayerJoinEvent
import org.bukkit.event.player.PlayerQuitEvent
import java.util.*

class JLListener(private val plugin: JLLogger) : Listener {
    private val sessionStart = mutableMapOf<UUID, Long>()

    @EventHandler
    fun onJoin(event: PlayerJoinEvent) {
        val player = event.player
        plugin.db.logEvent(player.uniqueId, player.name, "JOIN")
        plugin.db.updateLastLogin(player.uniqueId)
        sessionStart[player.uniqueId] = System.currentTimeMillis()
    }

    @EventHandler
    fun onQuit(event: PlayerQuitEvent) {
        val player = event.player
        plugin.db.logEvent(player.uniqueId, player.name, "LEAVE")
        
        val start = sessionStart.remove(player.uniqueId)
        if (start != null) {
            val durationSeconds = (System.currentTimeMillis() - start) / 1000
            plugin.db.updateDuration(player.uniqueId, durationSeconds)
        }
    }
}
