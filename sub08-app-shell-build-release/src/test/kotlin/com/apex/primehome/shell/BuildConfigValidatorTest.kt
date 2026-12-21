package com.apex.primehome.shell

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BuildConfigValidatorTest {

    @Test
    fun `accepts valid release metadata and flags invalid fields`() {
        val valid = BuildConfigValidator.validate(
            ReleaseMetadata(versionName = "1.0.0", versionCode = 10, channel = ReleaseChannel.RELEASE)
        )
        assertTrue(valid.ok)

        val invalid = BuildConfigValidator.validate(
            ReleaseMetadata(
                versionName = "",
                versionCode = 0,
                channel = ReleaseChannel.BETA,
                minSdk = 24,
                targetSdk = 23,
                applicationId = "invalid"
            )
        )
        assertFalse(invalid.ok)
        assertTrue(invalid.errors.size >= 4)
    }
}
