# Apex PrimeHome Merge Audit

## Module File Counts
- `sub01-core-shell-lifecycle`: 21 files
- `sub02-desktop-grid-engine`: 26 files
- `sub03-dock-search-bar`: 27 files
- `sub04-widget-hosting-engine`: 26 files
- `sub05-folders-app-drawer`: 30 files
- `sub06-backup-theme-iconpack`: 26 files
- `sub07-gestures-widgets-integration`: 20 files
- `sub08-app-shell-build-release`: 29 files
- `sub09-launcher-telemetry-diagnostics`: 17 files

## Duplicate Kotlin Filenames Across Modules (Verify Packages Before Release)
- `WidgetHostController.kt`: sub04-widget-hosting-engine, sub07-gestures-widgets-integration, sub08-app-shell-build-release
- `WidgetHostControllerTest.kt`: sub04-widget-hosting-engine, sub08-app-shell-build-release
- `WidgetModels.kt`: sub04-widget-hosting-engine, sub07-gestures-widgets-integration
