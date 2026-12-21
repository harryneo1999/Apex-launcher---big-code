package com.apex.primehome.shell

data class ValidationResult(
    val ok: Boolean,
    val errors: List<String> = emptyList(),
    val warnings: List<String> = emptyList()
)

/**
 * Pre-flight release checks for version numbers, SDK bounds, and package IDs.
 */
object BuildConfigValidator {

    fun validate(meta: ReleaseMetadata): ValidationResult {
        val errors = ArrayList<String>()
        val warnings = ArrayList<String>()

        if (meta.versionCode <= 0) errors += "versionCode must be > 0"
        if (meta.versionName.isBlank()) errors += "versionName must not be blank"
        if (meta.minSdk < 28) errors += "minSdk must be >= 28 for modern LauncherApps/widget support"
        if (meta.targetSdk < meta.minSdk) errors += "targetSdk must be >= minSdk"
        if (!meta.applicationId.matches(Regex("[a-z][a-z0-9_]*(\\.[a-z][a-z0-9_]*)+"))) {
            errors += "applicationId is not a valid Java/Android package name"
        }

        if (meta.channel == ReleaseChannel.RELEASE && meta.versionName.contains("snapshot", ignoreCase = true)) {
            warnings += "RELEASE channel uses a SNAPSHOT versionName"
        }
        if (meta.targetSdk < 35) {
            warnings += "targetSdk is below 35"
        }

        return ValidationResult(ok = errors.isEmpty(), errors = errors, warnings = warnings)
    }
}
