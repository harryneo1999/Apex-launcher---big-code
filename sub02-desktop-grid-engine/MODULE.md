# Subsystem 02: Desktop & Grid Engine

Expanded production-grade Android library module (`:sub02-desktop-grid-engine`) implementing the Nova-class desktop workspace, subgrid positioning engine, collision/occupancy solver, widget resize snapping, drag-and-drop state machine, page management, scroll transformers, Android resources, and zero-allocation UI views.

## Contents
- **Grid & Subgrid Engine**: `DesktopModels.kt`, `OccupancyGrid.kt`, `ResizeSnapHelper.kt`
- **State & Undo Layer**: `DragDropController.kt`, `DesktopEngine.kt`, `DesktopController.kt`
- **Page & Scroll Layer**: `PageManager.kt`, `WorkspaceScrollTransformer.kt`
- **UI Layer & Resources**: `CellLayoutView.kt`, `PageIndicatorView.kt`, `res/values/*`, `res/drawable/*`
- **Persistence & Backup**: `DesktopPolicyCodec.kt`, `DesktopPolicyStore.kt` (`exportBackupMap()` / `importBackupMap()`)
- **Tests**: JUnit 4 unit tests + Android instrumentation smoke test
