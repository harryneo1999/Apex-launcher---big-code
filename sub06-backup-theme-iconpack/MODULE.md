# Subsystem 06: Backup, Restore, Theme & Icon Pack Engine

Complete, hardened Android library module (`:sub06-backup-theme-iconpack`) implementing Nova Prime–class backup/restore archives (versioned bundles, SHA-256 integrity checks, ZIP-slip & decompression-bomb guards, dry-run diff/migration), adaptive theming (Material You / Monet dynamic colors, dark/light/AMOLED policies, accent palettes), icon pack discovery & resolution (`appfilter.xml` parsing, cache invalidation on package/config changes, `Bitmap`/`Canvas` masking & shape compositing, LRU bitmap caching), and unit + instrumentation tests.

## Contents
- **Models & Codec**: `ThemeModels.kt`, `BackupModels.kt`, `ThemePolicyCodec.kt`, `ThemePolicyStore.kt`
- **Backup & Restore Engine**: `BackupManifestCodec.kt`, `BackupArchiveManager.kt`, `BackupMigrationEngine.kt`
- **Icon Pack Engine**: `IconPackModels.kt`, `AppFilterParser.kt`, `IconCompositor.kt`, `IconPackResolver.kt`
- **Custom Views & Resources**: `ThemeSwatchView.kt`, `res/values/*`, `res/drawable/*`
- **Tests**: JUnit 4 suites (happy path + malformed XML/ZIP/checksum failures) + Android instrumentation smoke test
