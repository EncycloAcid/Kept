package com.kept.civic.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SignInKeyRepairTest {
    @Test
    fun recognisesTheStaleKeyError() {
        val error = Exception(
            "An internal error has occurred. [ Failed to generate/retrieve public encryption key for Generic IDP flow. ]",
        )
        assertTrue(SignInKeyRepair.isKeyError(error))
    }

    @Test
    fun leavesOtherSignInErrorsAlone() {
        assertFalse(SignInKeyRepair.isKeyError(Exception("The user canceled the sign-in flow.")))
        assertFalse(SignInKeyRepair.isKeyError(Exception()))
    }

    @Test
    fun namesTheFileFirebaseUses() {
        assertEquals("com.google.firebase.auth.api.crypto.[DEFAULT]", SignInKeyRepair.firebaseKeyFile("[DEFAULT]"))
    }
}
