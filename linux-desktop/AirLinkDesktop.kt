import java.io.File

/**
 * Headless CLI companion. Kept for advanced users and automation.
 * The default desktop launcher opens the Swing GUI instead (AirLinkDesktopGui.kt).
 *
 *   java -cp airlink-desktop.jar AirLinkDesktopKt
 *   airlink-desktop --cli
 */
fun main() {
    val core = AirLinkDesktopCore { event ->
        println("[${event.kind}] ${event.message}")
    }
    core.start()
    println("Commands: peers | send <peer-index> <file-or-folder> | quit")
    while (true) {
        print("airlink> ")
        val line = readlnOrNull()?.trim() ?: break
        when {
            line.equals("quit", ignoreCase = true) || line.equals("exit", ignoreCase = true) -> break
            line.equals("peers", ignoreCase = true) -> {
                val list = core.peers()
                if (list.isEmpty()) println("No peers discovered yet. Keep AirLink open on the same Wi-Fi.")
                else list.forEachIndexed { i, p -> println("[$i] ${p.name} (${p.platform}) ${p.ip}:${p.port}") }
            }
            line.startsWith("send ", ignoreCase = true) -> {
                val parts = line.split(" ", limit = 3)
                if (parts.size < 3) {
                    println("Usage: send <peer-index> <file-or-folder>")
                    continue
                }
                val peer = core.peers().getOrNull(parts[1].toIntOrNull() ?: -1)
                val target = File(parts[2].removeSurrounding("\"").removeSurrounding("'"))
                if (peer == null || !target.exists()) {
                    println("Invalid peer index or file path.")
                    continue
                }
                runCatching { core.send(peer, target) }
                    .onFailure { println("Send failed: ${it.message}") }
            }
            else -> println("Unknown command: $line")
        }
    }
    core.close()
}
