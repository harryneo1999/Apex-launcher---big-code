# Subsystem 03: Dock & Search Bar Subsystem

Full-featured Android library module (`:sub03-dock-search-bar`) implementing the Nova Prime–class dock, search bar, inline micro-results, history/provider ranking, and custom UI views.

## Contents
- **Dock Engine**: `DockModels.kt`, `DockManager.kt`, `DockController.kt` (bounded undo/redo, page switching, swap/move, resize overflow handling)
- **Search & Ranking**: `SearchIndexer.kt`, `FuzzyMatcher.kt`, `SearchHistoryStore.kt`, `MicroResultEvaluator.kt`
- **UI Layer & Resources**: `DockBackdropView.kt`, `SearchBarView.kt`, `DockSlotLayoutView.kt`, `res/values/*`, `res/layout/*`, `res/drawable/*`
- **Persistence & Backup**: `DockPolicyCodec.kt`, `DockPolicyStore.kt` (`exportBackupMap()` / `importBackupMap()`)
- **Tests**: JUnit 4 unit tests + Robolectric/Android test stubs
