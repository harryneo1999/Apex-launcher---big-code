package com.apex.primehome.drawer

/**
 * Pluggable biometric/PIN authentication gate for locked folders so the library
 * stays decoupled from specific BiometricPrompt/Keyguard UI implementations.
 */
fun interface FolderLockAuthenticator {
    fun authenticate(
        folder: FolderRecord,
        onResult: (FolderLockAuthResult) -> Unit
    )
}

class FolderLockGate(
    private val authenticator: FolderLockAuthenticator? = null,
    private val sessionGraceMs: Long = 30_000L
) {
    private val unlockedUntilByFolder = HashMap<String, Long>()

    fun isUnlocked(folder: FolderRecord, nowMs: Long = System.currentTimeMillis()): Boolean {
        if (!folder.locked) return true
        val expiry = unlockedUntilByFolder[folder.folderId] ?: return false
        return nowMs <= expiry
    }

    fun requestOpen(
        folder: FolderRecord,
        nowMs: Long = System.currentTimeMillis(),
        onResult: (FolderLockAuthResult) -> Unit
    ) {
        if (isUnlocked(folder, nowMs)) {
            onResult(FolderLockAuthResult.UNLOCKED)
            return
        }
        val auth = authenticator
        if (auth == null) {
            onResult(FolderLockAuthResult.UNAVAILABLE)
            return
        }
        auth.authenticate(folder) { outcome ->
            if (outcome == FolderLockAuthResult.UNLOCKED) {
                unlockedUntilByFolder[folder.folderId] = System.currentTimeMillis() + sessionGraceMs
            }
            onResult(outcome)
        }
    }

    fun revokeSession(folderId: String) {
        unlockedUntilByFolder.remove(folderId)
    }
}
