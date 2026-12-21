-keep class com.apex.primehome.diagnostics.CrashCaptureController { *; }
-keep class com.apex.primehome.diagnostics.ShellDiagnosticsBridge { *; }
-keepclassmembers class * {
    @androidx.annotation.Keep <fields>;
    @androidx.annotation.Keep <methods>;
}
