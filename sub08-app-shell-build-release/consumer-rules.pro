-keep class com.apex.primehome.shell.LauncherActivity { *; }
-keep class com.apex.primehome.shell.WidgetHostController$ApexAppWidgetHost { *; }
-keepclassmembers class * {
    @androidx.annotation.Keep <fields>;
    @androidx.annotation.Keep <methods>;
}
