package com.jeda.android.ui.auth

internal enum class AuthField { Name, Email, Password, Confirm }

internal fun authErrors(register: Boolean, name: String, email: String, password: String, confirm: String): Map<AuthField, String> = buildMap {
    if (register && name.trim().length !in 1..100) put(AuthField.Name, "Enter a name or alias up to 100 characters.")
    if (email.trim().length !in 3..255 || !email.trim().matches(Regex("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")))
        put(AuthField.Email, "Enter a valid email address.")
    if (password.length !in (if (register) 6 else 1)..128) put(AuthField.Password,
        if (register) "Use 6 to 128 characters." else "Enter your password (up to 128 characters).")
    if (register && (confirm.isEmpty() || confirm != password)) put(AuthField.Confirm, "Passwords do not match.")
}
