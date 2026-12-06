package com.jeda.android.ui.customer

import com.jeda.android.ui.auth.AuthField
import com.jeda.android.ui.auth.authErrors
import org.junit.Assert.*
import org.junit.Test

class AuthPresentationTest {
    @Test fun registrationReportsIndependentFieldErrors() {
        val errors = authErrors(true, "  ", "example", "short", "different")
        assertEquals(setOf(AuthField.Name, AuthField.Email, AuthField.Password, AuthField.Confirm), errors.keys)
    }
    @Test fun loginUsesLoginContractNotRegistrationMinimum() {
        assertTrue(authErrors(false, "", "name@example.com", "a", "").isEmpty())
        assertTrue(AuthField.Password in authErrors(false, "", "name@example.com", "a".repeat(129), ""))
    }
}
