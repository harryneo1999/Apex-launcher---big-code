package com.apex.primehome.shell

enum class ReleaseChannel(val suffix: String, val allowDebugDiagnostics: Boolean) {
    INTERNAL("internal", allowDebugDiagnostics = true),
    BETA("beta", allowDebugDiagnostics = true),
    RELEASE("release", allowDebugDiagnostics = false);

    companion object {
        fun fromName(raw: String?): ReleaseChannel =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: RELEASE
    }
}

data class ReleaseMetadata(
    val versionName: String,
    val versionCode: Int,
    val channel: ReleaseChannel,
    val minSdk: Int = 28,
    val targetSdk: Int = 35,
    val applicationId: String = "com.apex.primehome"
)
