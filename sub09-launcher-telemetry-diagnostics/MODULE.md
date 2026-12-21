# Subsystem 09: Telemetry, Diagnostics & Crash-Safe Reporting

Complete Android library module (`:sub09-launcher-telemetry-diagnostics`) matching the `com.apex.primehome.*` multi-module layout of Modules 5–8:
- **Redaction & Privacy**: `LogRedactor.kt` (strips emails, tokens/secrets, paths, query params, and IP addresses)
- **Ring-Buffer Diagnostics**: `DiagnosticEvent.kt`, `DiagnosticRingBuffer.kt` (bounded thread-safe event log)
- **Rotating Log & Crash Store**: `RotatingLogStore.kt` (multi-file rotation, retention pruning, disk-quota guards, corruption recovery)
- **OS Signals & Frame Metrics**: `ProcessExitMonitor.kt` (`ActivityManager.getHistoricalProcessExitReasons` on API 30+), `FrameJankSampler.kt` (`Choreographer` frame-timing & dropped-frame counters)
- **Crash Capture**: `CrashCaptureController.kt` (chained `Thread.UncaughtExceptionHandler` + rotating crash report persistence)
- **Health & Budgets**: `StartupBudgetTracker.kt` (SLA budgets for cold/warm start, widget attach, catalog sync, frame jank)
- **Bundle Export & Queue**: `DiagnosticsBundleExporter.kt` (SHA-256 verified atomic export), `DiagnosticsUploadQueue.kt` (bounded retry/backoff queue)
- **Shell Integration**: `ShellDiagnosticsBridge.kt` (bridges `LauncherCoordinator` / `DiagnosticSnapshot` metadata into Module 9)
- **Tests**: JUnit 4 suites (capacity, redaction, rotation, tamper rejection, concurrency, upload queue) + Android instrumentation smoke test
