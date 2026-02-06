package lets.dev.riri.jLLogger

import org.bukkit.plugin.java.JavaPlugin

class JLLogger : JavaPlugin() {
    lateinit var db: DatabaseManager
    lateinit var configManager: ConfigManager

    override fun onEnable() {
        db = DatabaseManager(this)
        configManager = ConfigManager(this)

        server.pluginManager.registerEvents(JLListener(this), this)
        
        val jlCmd = JLCommand(this)
        getCommand("jl")?.let {
            it.setExecutor(jlCmd)
            it.tabCompleter = jlCmd
        }

        logger.info("JLLogger version ${description.version} enabled!")
    }

    override fun onDisable() {
        db.close()
        logger.info("JLLogger disabled.")
    }
}
