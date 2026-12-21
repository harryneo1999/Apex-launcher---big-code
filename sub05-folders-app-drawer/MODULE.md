# Subsystem 05: Folders & App Drawer Engine

Complete, drop-in Android library module (`:sub05-folders-app-drawer`) implementing Nova Prime–class folders (multi-page/preview grids, cover styles, auto-naming, lock/rename, drag/reorder, cross-page & cross-folder moves, biometric/PIN lock-gate hook), app drawer organization (alphabetical, most-used, recent, custom tabs/groups, hidden apps, work-profile tags), `LauncherApps` & package-sync bridge, uninstalled-app pruning, versioned backup/restore codecs, `RecyclerView` adapters with diffing, custom views, Android resources, and unit + instrumentation tests.

## Contents
- **Models & Policy**: `DrawerModels.kt`, `DrawerPolicyCodec.kt`, `DrawerPolicyStore.kt`
- **Folder Engine**: `FolderModels.kt`, `FolderController.kt`, `FolderStore.kt`, `FolderLockGate.kt`
- **Drawer Indexing, Sync & Telemetry**: `AppCategoryClassifier.kt`, `DrawerEngine.kt`, `DrawerHistoryStore.kt`, `LauncherPackageSync.kt`
- **Adapters, Custom Views & Resources**: `DrawerGridAdapter.kt`, `FolderPreviewView.kt`, `DrawerTabBarView.kt`, `res/values/*`, `res/drawable/*`, `res/layout/*`
- **Tests**: JUnit 4 suites + Android instrumentation smoke test
