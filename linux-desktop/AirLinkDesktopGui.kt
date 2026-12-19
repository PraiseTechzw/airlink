import java.awt.BorderLayout
import java.awt.Color
import java.awt.Dimension
import java.awt.Font
import java.awt.datatransfer.DataFlavor
import javax.swing.DropMode
import java.awt.event.WindowAdapter
import java.awt.event.WindowEvent
import java.io.File
import javax.swing.BorderFactory
import javax.swing.Box
import javax.swing.BoxLayout
import javax.swing.DefaultListModel
import javax.swing.JButton
import javax.swing.JFileChooser
import javax.swing.JFrame
import javax.swing.JLabel
import javax.swing.JList
import javax.swing.JMenu
import javax.swing.JMenuBar
import javax.swing.JMenuItem
import javax.swing.JOptionPane
import javax.swing.JPanel
import javax.swing.JScrollPane
import javax.swing.JSplitPane
import javax.swing.JTextArea
import javax.swing.SwingUtilities
import javax.swing.Timer
import javax.swing.TransferHandler
import javax.swing.TransferHandler.TransferSupport
import javax.swing.UIManager
import javax.swing.event.ListSelectionEvent
import javax.swing.event.ListSelectionListener

/**
 * Cross-platform graphical AirLink desktop companion (Linux / Windows / macOS).
 * Uses the same AirLink Protocol v1 engine as the CLI and the Android app.
 */
class AirLinkDesktopGui : JFrame("AirLink — Offline File Sharing") {

    private val core = AirLinkDesktopCore { event -> onTransferEvent(event) }
    private val peerModel = DefaultListModel<String>()
    private var currentPeers: List<PeerInfo> = emptyList()
    private val peerList = JList(peerModel)
    private val logArea = JTextArea().apply {
        isEditable = false
        lineWrap = true
        wrapStyleWord = true
        font = Font(Font.MONOSPACED, Font.PLAIN, 12)
        background = Color(28, 30, 36)
        foreground = Color(220, 230, 240)
        caretColor = Color(90, 200, 160)
    }
    private val statusLabel = JLabel("Starting…")
    private val sendFilesButton = JButton("📤  Send files")
    private val sendFolderButton = JButton("📁  Send folder")
    private val downloadsButton = JButton("⬇  Open downloads")
    private val refreshButton = JButton("🔄  Refresh")
    private val refreshTimer: Timer

    init {
        runCatching { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()) }
        defaultCloseOperation = DO_NOTHING_ON_CLOSE
        addWindowListener(object : WindowAdapter() {
            override fun windowClosing(e: WindowEvent?) = closeApp()
        })

        buildMenuBar()
        layout = BorderLayout(12, 12)
        val root = JPanel(BorderLayout(12, 12)).apply { border = BorderFactory.createEmptyBorder(14, 14, 14, 14) }

        root.add(buildHeader(), BorderLayout.NORTH)
        root.add(buildToolbar(), BorderLayout.WEST)
        root.add(buildCenter(), BorderLayout.CENTER)
        root.add(buildFooter(), BorderLayout.SOUTH)
        add(root)

        peerList.selectionMode = javax.swing.ListSelectionModel.SINGLE_SELECTION
        peerList.dropMode = DropMode.ON
        peerList.transferHandler = createDropHandler()
        peerList.addListSelectionListener(object : ListSelectionListener {
            override fun valueChanged(e: ListSelectionEvent?) {
                if (e?.valueIsAdjusting == true) return
                updateButtons()
            }
        })

        refreshTimer = Timer(1200) { refreshPeers() }
        refreshTimer.start()

        core.start()
        appendLog("AirLink is ready. Keep this window open to share and receive.")
        appendLog("Nearby devices appear automatically. Select one, then send files or drop them onto the list.")
        refreshPeers()
        updateButtons()

        size = Dimension(920, 600)
        minimumSize = Dimension(720, 480)
        setLocationRelativeTo(null)
        isVisible = true
    }

    private fun buildHeader(): JPanel = JPanel().apply {
        layout = BoxLayout(this, BoxLayout.Y_AXIS)
        val title = JLabel("📡  AirLink").apply {
            font = font.deriveFont(Font.BOLD, 24f)
            alignmentX = JLabel.LEFT_ALIGNMENT
        }
        val subtitle = JLabel("Offline, encrypted file & folder sharing").apply {
            foreground = Color(110, 120, 135)
            alignmentX = JLabel.LEFT_ALIGNMENT
        }
        statusLabel.font = statusLabel.font.deriveFont(Font.PLAIN, 12f)
        statusLabel.foreground = Color(40, 130, 100)
        statusLabel.alignmentX = JLabel.LEFT_ALIGNMENT
        add(title)
        add(Box.createVerticalStrut(2))
        add(subtitle)
        add(Box.createVerticalStrut(4))
        add(statusLabel)
    }

    private fun buildToolbar(): JPanel = JPanel().apply {
        layout = BoxLayout(this, BoxLayout.Y_AXIS)
        border = BorderFactory.createEmptyBorder(0, 0, 0, 6)
        listOf(sendFilesButton, sendFolderButton, downloadsButton, refreshButton).forEach { button ->
            button.alignmentX = JButton.CENTER_ALIGNMENT
            button.maximumSize = Dimension(180, 40)
            button.preferredSize = Dimension(180, 40)
            add(button)
            add(Box.createVerticalStrut(8))
        }
        sendFilesButton.addActionListener { sendFiles() }
        sendFolderButton.addActionListener { sendFolder() }
        downloadsButton.addActionListener { openDownloads() }
        refreshButton.addActionListener { refreshPeers() }
    }

    private fun buildCenter(): JSplitPane {
        val devicesPanel = JPanel(BorderLayout(6, 6)).apply {
            border = BorderFactory.createTitledBorder("Nearby devices")
            add(JScrollPane(peerList), BorderLayout.CENTER)
        }
        val logPanel = JPanel(BorderLayout(6, 6)).apply {
            border = BorderFactory.createTitledBorder("Activity")
            add(JScrollPane(logArea), BorderLayout.CENTER)
        }
        return JSplitPane(JSplitPane.HORIZONTAL_SPLIT, devicesPanel, logPanel).apply {
            dividerLocation = 360
            resizeWeight = 0.35
        }
    }

    private fun buildFooter(): JLabel = JLabel(
        "<html><body style='color:#666'>Tip: drag files from your file manager onto a device to send them instantly.</body></html>"
    ).apply { border = BorderFactory.createEmptyBorder(0, 4, 0, 0) }

    private fun buildMenuBar() {
        jMenuBar = JMenuBar().apply {
            val fileMenu = JMenu("File")
            fileMenu.add(JMenuItem("Send files…").apply { addActionListener { sendFiles() } })
            fileMenu.add(JMenuItem("Send folder…").apply { addActionListener { sendFolder() } })
            fileMenu.addSeparator()
            fileMenu.add(JMenuItem("Open downloads").apply { addActionListener { openDownloads() } })
            fileMenu.addSeparator()
            fileMenu.add(JMenuItem("Exit").apply { addActionListener { closeApp() } })
            add(fileMenu)

            val helpMenu = JMenu("Help")
            helpMenu.add(JMenuItem("About AirLink").apply { addActionListener { showAbout() } })
            add(helpMenu)
        }
    }

    private fun refreshPeers() {
        val selectedId = currentPeers.getOrNull(peerList.selectedIndex)?.id
        val list = core.peers()
        currentPeers = list
        peerModel.clear()
        if (list.isEmpty()) {
            peerModel.addElement("Searching… keep AirLink open on the other device")
        } else {
            list.forEach { p ->
                val age = (System.currentTimeMillis() - p.lastSeenMs) / 1000
                peerModel.addElement("${p.name}  ·  ${p.platform}  ·  ${p.ip}:${p.port}  (${age}s ago)")
            }
            val idx = list.indexOfFirst { it.id == selectedId }
            peerList.selectedIndex = if (idx >= 0) idx else 0
        }
        statusLabel.text = "Ready · ${core.hostName} · port ${core.listeningPort()} · ${list.size} device(s) nearby"
        updateButtons()
    }

    private fun selectedPeer(): PeerInfo? = currentPeers.getOrNull(peerList.selectedIndex)

    private fun updateButtons() {
        val hasPeer = selectedPeer() != null
        sendFilesButton.isEnabled = hasPeer
        sendFolderButton.isEnabled = hasPeer
    }

    private fun setBusy(busy: Boolean) {
        listOf(sendFilesButton, sendFolderButton, refreshButton).forEach { it.isEnabled = !busy }
        statusLabel.text = if (busy) "Sending… please keep both devices nearby" else "Ready"
        updateButtons()
    }

    private fun sendFiles() {
        val peer = selectedPeer() ?: return noPeer()
        val chooser = JFileChooser(File(System.getProperty("user.home"))).apply {
            dialogTitle = "Select files or folders to send to ${peer.name}"
            fileSelectionMode = JFileChooser.FILES_AND_DIRECTORIES
            isMultiSelectionEnabled = true
        }
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            sendToSelected(peer, chooser.selectedFiles.toList())
        }
    }

    private fun sendFolder() {
        val peer = selectedPeer() ?: return noPeer()
        val chooser = JFileChooser(File(System.getProperty("user.home"))).apply {
            dialogTitle = "Select a folder to send to ${peer.name}"
            fileSelectionMode = JFileChooser.DIRECTORIES_ONLY
        }
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            sendToSelected(peer, listOf(chooser.selectedFile))
        }
    }

    private fun noPeer() {
        JOptionPane.showMessageDialog(
            this,
            "Select a nearby device from the list first.",
            "No device selected",
            JOptionPane.INFORMATION_MESSAGE
        )
    }

    private fun sendToSelected(peer: PeerInfo, targets: List<File>) {
        if (targets.isEmpty()) return
        setBusy(true)
        appendLog("Sending ${targets.size} item(s) to ${peer.name}…")
        Thread({
            val failures = mutableListOf<String>()
            targets.forEach { target ->
                runCatching { core.send(peer, target) }
                    .onFailure { failures += "${target.name}: ${it.message}" }
            }
            SwingUtilities.invokeLater {
                setBusy(false)
                refreshPeers()
                if (failures.isEmpty()) {
                    appendLog("Finished sending to ${peer.name}.")
                } else {
                    appendLog("Send failed: ${failures.joinToString("; ")}")
                    JOptionPane.showMessageDialog(
                        this,
                        failures.joinToString("\n"),
                        "Some items could not be sent",
                        JOptionPane.WARNING_MESSAGE
                    )
                }
            }
        }, "airlink-send-ui").apply { isDaemon = true }.start()
    }

    private fun openDownloads() {
        val dir = core.receiveDir
        dir.mkdirs()
        runCatching { java.awt.Desktop.getDesktop().open(dir) }
            .onFailure { JOptionPane.showMessageDialog(this, "Open this folder manually:\n${dir.absolutePath}") }
    }

    private fun createDropHandler() = object : TransferHandler() {
        override fun canImport(support: TransferSupport): Boolean =
            support.isDataFlavorSupported(DataFlavor.javaFileListFlavor)

        @Suppress("UNCHECKED_CAST")
        override fun importData(support: TransferSupport): Boolean {
            if (!canImport(support)) return false
            val files = support.transferable.getTransferData(DataFlavor.javaFileListFlavor) as List<File>
            val peer = selectedPeer() ?: run {
                JOptionPane.showMessageDialog(this@AirLinkDesktopGui, "Select a device first, then drop files.")
                return false
            }
            sendToSelected(peer, files)
            return true
        }
    }

    private fun onTransferEvent(event: TransferEvent) {
        val prefix = when (event.kind) {
            TransferEvent.Kind.INFO -> "•"
            TransferEvent.Kind.SENT -> "↑"
            TransferEvent.Kind.RECEIVED -> "↓"
            TransferEvent.Kind.WARN -> "!"
        }
        appendLog("$prefix ${event.message}")
    }

    private fun appendLog(message: String) {
        SwingUtilities.invokeLater {
            logArea.append("$message\n")
            logArea.caretPosition = logArea.document.length
        }
    }

    private fun showAbout() {
        JOptionPane.showMessageDialog(
            this,
            "AirLink 1.0.0\n\nOffline, encrypted peer-to-peer file and folder sharing.\nProtocol v1 · ECDH P-256 · AES-256-GCM · SHA-256\n\nWorks with AirLink for Android and other AirLink desktop companions.",
            "About AirLink",
            JOptionPane.INFORMATION_MESSAGE
        )
    }

    private fun closeApp() {
        refreshTimer.stop()
        core.close()
        dispose()
    }
}

fun main() {
    SwingUtilities.invokeLater { AirLinkDesktopGui() }
}
