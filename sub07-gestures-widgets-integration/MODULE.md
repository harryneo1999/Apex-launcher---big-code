# Subsystem 07: Gestures, Widgets, Shortcuts & Integration Hub (v3)

Hardened, drop-in Android library module (`:sub07-gestures-widgets-integration`) implementing:
- Gesture dispatch, versioned persistence & migration, `ACTION_POINTER_UP` tracking, edge-inset exclusions
- App-widget host lifecycle, custom `AppWidgetHost` callbacks, provider resize metadata & constraints, collision detection/resolution, multi-page compaction/spillover, provider pruning
- `LauncherApps` shortcut queries, disabled-shortcut/profile checks, startShortcut + component fallback
- Cross-subsystem integration hub wiring backup-section export/import
