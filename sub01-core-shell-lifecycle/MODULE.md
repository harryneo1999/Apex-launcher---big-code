# Subsystem 01: Core Shell & Window Lifecycle (v2 — Hardened)

Production-grade Android library module (`:sub01-core-shell-lifecycle`) providing the complete home-screen shell, window lifecycle, display/frame-pacing engine, wallpaper compositor bridge, system-bar/inset controller, policy persistence, debug telemetry HUD, and unit test suite.

## Architecture & Guarantees
1. **Zero-Allocation Hot Paths**: `FrameTimeRingBuffer` and `FramePacingOverlayView` pre-allocate all buffers and `Paint` objects to avoid GC pauses at 120Hz/144Hz.
2. **Idle-Zero Choreographer**: `WallpaperBridge` only schedules `Choreographer` smoothing frames while `abs(target - current) > epsilon` and unregisters immediately upon settling.
3. **Thermal-Aware Refresh Pacing**: `RefreshRateCoordinator` listens to `DisplayManager.DisplayListener` (foldables/external displays) and `PowerManager.OnThermalStatusChangedListener` (API 29+) to step down refresh targets under severe thermal pressure when enabled.
4. **Wallpaper Dynamic Contrast & Zoom**: `WallpaperBridge` observes `WallpaperManager.OnColorsChangedListener` to expose `WallpaperThemeHints` (dark/light status bar auto-contrast) and supports Android 11+ `setWallpaperZoomOut()` for app-drawer/overview transitions.
5. **Complete Base Activity**: `BaseLauncherShellActivity` handles `CATEGORY_HOME` re-entry, back-button suppression on Home, immersive bar re-application on window focus change, `reportFullyDrawn()` cold-start timing, multi-window/configuration changes, and live HUD attachment.
6. **Persistence & Backup Contract**: `ShellPolicyStore` persists all shell policies with schema versioning and exports/imports a flat `Map<String, String>` for Subsystem 09 backup archives.
7. **Unit Tested**: Pure JVM JUnit 4 tests validate ring-buffer percentiles, wallpaper math, refresh-rate selection + thermal throttling, and policy serialization.
