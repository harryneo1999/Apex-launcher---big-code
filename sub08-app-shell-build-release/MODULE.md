# Subsystem 08: App Shell, Build System & Release Engineering

Complete Android application shell and release-engineering module (`:sub08-app-shell-build-release`) matching the `com.apex.primehome.*` structure of Modules 5–7:
- **Multi-module Gradle helpers**: `gradle/settings.gradle.kts.template`, `gradle/root-build.gradle.kts.template`, `gradle/gradle.properties.template`, `gradle/release-signing.gradle.kts.template`
- **App Shell & Entrypoints**:
  - `LauncherActivity.kt` (edge-to-edge/wallpaper host, `AppWidgetHost` + `AppWidgetManager` wiring, `LauncherApps` + package/icon-pack receivers, back/home handling, diagnostics/export actions)
  - `LauncherCoordinator.kt` (idempotent lifecycle orchestration, `HostEventListener`, reactive state flows)
  - `WidgetHostController.kt` (real `AppWidgetHost` + `AppWidgetManager` wrapper with safe bind/allocate/delete/host-id management & injectable seam)
  - `PackageEventController.kt` (`LauncherApps.Callback` + `BroadcastReceiver` for `ACTION_PACKAGE_ADDED/REMOVED/REPLACED/CHANGED` and icon-pack changes)
  - `ShellBackupAdapter.kt` (bridges Modules 5–7 `SharedPreferences` / store snapshots to `BackupOrchestrator` envelopes and restores them safely)
  - `BackupOrchestrator.kt` (SHA-256 canonical multi-section backup export/import + atomic temp-file replacement)
  - `DiagnosticSnapshot.kt` (canonical diagnostic reports & logcat-safe redaction)
- **Build & Release Policies**: `ReleaseChannel.kt`, `BuildConfigValidator.kt`, `consumer-rules.pro`, `proguard-release.pro`, `.github/workflows/release-check.yml.template`
- **Resources & Layout**: `AndroidManifest.xml`, `res/layout/activity_launcher.xml`, `res/xml/backup_rules.xml`, `res/values/styles.xml`, `res/values/strings.xml`, `res/values/colors.xml`
- **Tests**: JUnit 4 suites + Android instrumentation smoke test
