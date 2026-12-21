package com.apex.primehome

import android.app.Application
import com.apex.primehome.diagnostics.DiagnosticSeverity
import com.apex.primehome.diagnostics.ShellDiagnosticsBridge
import com.apex.primehome.shell.BuildConfigValidator
import com.apex.primehome.shell.ReleaseChannel
import com.apex.primehome.shell.ReleaseMetadata
import java.io.File

class ApexPrimeApplication : Application() {

    lateinit var diagnosticsBridge: ShellDiagnosticsBridge
        private set

    override fun onCreate() {
        super.onCreate()
        val meta = ReleaseMetadata(
            versionName = "1.0.0",
            versionCode = 1,
            channel = ReleaseChannel.RELEASE,
            minSdk = 28,
            targetSdk = 35,
            applicationId = packageName
        )
        val validation = BuildConfigValidator.validate(meta)
        val bridge = ShellDiagnosticsBridge(File(filesDir, "diagnostics"))
        bridge.crashController.install()
        bridge.recordShellEvent(
            timestampMs = System.currentTimeMillis(),
            severity = if (validation.ok) DiagnosticSeverity.INFO else DiagnosticSeverity.WARN,
            tag = "ApexPrimeApplication",
            message = "boot valid=${validation.ok} errors=${validation.errors.size}"
        )
        diagnosticsBridge = bridge
    }
}
