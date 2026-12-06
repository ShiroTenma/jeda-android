package com.jeda.android.ui.auth

import androidx.compose.runtime.Composable

@Composable internal fun RegisterScreen(login: () -> Unit, done: () -> Unit) = AccountForm(true, login, login, done)
