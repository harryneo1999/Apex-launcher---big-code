package com.apex.primehome.shell

import android.os.Bundle
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.io.File

/**
 * Home-screen host Activity wiring edge-to-edge insets, widget hosting,
 * package/icon-pack callbacks, and backup exports.
 */
class LauncherActivity : AppCompatActivity(), HostLifecycleBridge, PackageEventListener {

    private val coordinator = LauncherCoordinator(
        lifecycleBridge = this,
        releaseMetadata = ReleaseMetadata(
            versionName = "1.0.0",
            versionCode = 1,
            channel = ReleaseChannel.RELEASE
        )
    )

    private lateinit var widgetHostController: WidgetHostController
    private lateinit var packageEventController: PackageEventController
    private lateinit var backupAdapter: ShellBackupAdapter

    private var widgetContainer: ViewGroup? = null
    private var statusText: TextView? = null
    private var mountedWidgetCount: Int = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_launcher)

        widgetHostController = WidgetHostController(AndroidWidgetHostGateway(this))
        packageEventController = PackageEventController(this, this)
        backupAdapter = ShellBackupAdapter(this)

        val root = findViewById<ViewGroup>(R.id.shell_root)
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        widgetContainer = findViewById(R.id.widget_host_container)
        statusText = findViewById(R.id.shell_status_text)
        findViewById<Button>(R.id.shell_backup_button)?.setOnClickListener {
            exportShellBackup()
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                // Home launchers absorb back presses to stay anchored on the home surface.
                refreshStatusText()
            }
        })

        reloadWidgets()
        refreshStatusText()
    }

    override fun onStart() {
        super.onStart()
        coordinator.onStart()
    }

    override fun onResume() {
        super.onResume()
        coordinator.onResume()
        reloadWidgets()
        refreshStatusText()
    }

    override fun onPause() {
        coordinator.onPause()
        super.onPause()
    }

    override fun onStop() {
        coordinator.onStop()
        super.onStop()
    }

    override fun startHostListening() {
        widgetHostController.startListening()
    }

    override fun stopHostListening() {
        widgetHostController.stopListening()
    }

    override fun registerReceivers() {
        packageEventController.register()
    }

    override fun unregisterReceivers() {
        packageEventController.unregister()
    }

    override fun onPackageCatalogChanged(reason: String, packageName: String?) {
        coordinator.recordCatalogChange()
        reloadWidgets()
        refreshStatusText()
    }

    override fun onIconPackChanged(packageName: String?) {
        coordinator.recordCatalogChange()
        refreshStatusText()
    }

    private fun reloadWidgets() {
        val container = widgetContainer ?: return
        val prefs = getSharedPreferences("apex_widget_placements", MODE_PRIVATE)
        val ids = prefs.getStringSet("widget_ids", emptySet())
            .orEmpty()
            .mapNotNull { it.toIntOrNull() }
            .sorted()
        mountedWidgetCount = widgetHostController.attachWidgets(this, container, ids)
    }

    private fun exportShellBackup() {
        val outFile = File(filesDir, "backups/apex_shell_backup.env")
        val res = backupAdapter.exportBundle(outFile)
        statusText?.text = if (res.ok) {
            getString(R.string.shell_backup_exported, res.sha256Hex.take(8))
        } else {
            getString(R.string.shell_backup_failed, res.error ?: "unknown")
        }
    }

    private fun refreshStatusText() {
        statusText?.text = getString(
            R.string.shell_status_widgets,
            mountedWidgetCount,
            coordinator.catalogRevision.value
        )
    }
}
