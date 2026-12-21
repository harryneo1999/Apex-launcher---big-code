# Subsystem 04: Widget Hosting Engine

Complete, drop-in Android library module (`:sub04-widget-hosting-engine`) implementing Nova Prime–class AppWidget hosting, provider discovery & permission-safe binding, size/options syncing, multi-record & ledger persistence, touch-capable resize handles, offscreen lifecycle control, safe ID allocation & orphan pruning, and unit + instrumentation tests.

## Contents
- **Models & Policy**: `WidgetModels.kt`, `WidgetPolicyCodec.kt`, `WidgetPolicyStore.kt`
- **Provider Discovery, Binding & Size Sync**: `WidgetProviderCatalog.kt`, `WidgetSizeSync.kt`, `WidgetRecordStore.kt`
- **Hosting & Lifecycle Engine**: `WidgetIdAllocator.kt`, `WidgetHostController.kt`, `WidgetResizeController.kt`
- **Custom Views & Resources**: `PrimeAppWidgetHostView.kt`, `WidgetResizeFrameView.kt`, `res/values/*`, `res/drawable/*`, `res/layout/*`
- **Tests**: JUnit 4 suites + Android instrumentation smoke test
