package com.jeda.android.ui.auth

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.jeda.android.auth.AuthSessionManager
import com.jeda.android.data.remote.BackendRepository
import com.jeda.android.data.remote.BackendSettings
import com.jeda.android.ui.customer.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import retrofit2.HttpException

@Composable internal fun LoginScreen(register: () -> Unit, done: () -> Unit) = AccountForm(false, done, register, done)

@Composable internal fun AccountForm(register: Boolean, back: () -> Unit, alternate: () -> Unit, done: () -> Unit,
    previewComplete: (() -> Unit)? = null, modifier: Modifier = Modifier) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var attempted by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var failure by remember { mutableStateOf<String?>(null) }
    var request by remember { mutableStateOf<Job?>(null) }
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = LocalFocusManager.current
    val fields = remember { AuthField.entries.associateWith { FocusRequester() } }
    val c = MaterialTheme.colorScheme
    val active = LocalPageActive.current
    val latestActive by rememberUpdatedState(active)
    val errors = if (attempted) authErrors(register, name, email, password, confirm) else emptyMap()
    fun clear() { request?.cancel(); password = ""; confirm = ""; focus.clearFocus(); keyboard?.hide() }
    fun leave() { clear(); back() }
    BackHandler(active) { leave() }
    LaunchedEffect(active) { if (!active) { request?.cancel(); busy = false; password = ""; confirm = "" } }
    fun submit() {
        if (busy || !active) return
        attempted = true
        failure = null
        val invalid = authErrors(register, name, email, password, confirm)
        if (invalid.isNotEmpty()) { fields[invalid.keys.first()]?.requestFocus(); return }
        focus.clearFocus(); keyboard?.hide()
        if (previewComplete != null) { clear(); previewComplete(); return }
        val endpoint = BackendSettings.config
        val original = AuthSessionManager.sessionFlow.value
        val user = name.trim(); val address = email.trim(); val secret = password
        busy = true
        request = scope.launch {
            val result = if (register) BackendRepository.register(address, user, secret, endpoint)
                else BackendRepository.login(address, secret, endpoint)
            ensureActive()
            if (!latestActive) return@launch
            busy = false
            if (BackendSettings.config != endpoint || AuthSessionManager.sessionFlow.value != original) {
                failure = "Account settings changed. Try again."; return@launch
            }
            result.onSuccess { response ->
                if (response.token.isBlank()) { failure = "The server did not confirm the account session."; return@onSuccess }
                password = ""; confirm = ""
                AuthSessionManager.saveSession(response.token, response.user)
                done()
            }.onFailure {
                failure = if (it is HttpException && it.code() in 400..499)
                    if (register) "The server could not accept those details. Check them or try signing in."
                    else "Could not sign in with those details. Check them and try again."
                else "Couldn’t reach the account service. Check your connection and try again."
            }
        }
    }
    @Composable fun input(field: AuthField, value: String, change: (String) -> Unit, label: String, type: KeyboardType, next: AuthField? = null) {
        var show by remember { mutableStateOf(false) }
        val secret = type == KeyboardType.Password
        JedaField(value, { change(it); failure = null }, label, Modifier.focusRequester(fields.getValue(field)),
            errors[field], !busy, KeyboardOptions(keyboardType = type, imeAction = if (next == null) ImeAction.Done else ImeAction.Next),
            KeyboardActions(onNext = { next?.let { fields.getValue(it).requestFocus() } }, onDone = { submit() }),
            if (secret && !show) PasswordVisualTransformation() else VisualTransformation.None,
            if (secret) ({ IconButton({ show = !show }, Modifier.size(JedaSize.Touch).semantics {
                contentDescription = (if (show) "Hide " else "Show ") + label.lowercase()
            }, enabled = !busy) { Glyph(if (show) Mark.Lock else Mark.Eye) } }) else null,
            placeholder = when (field) {
                AuthField.Name -> "Name or alias"
                AuthField.Email -> "name@example.com"
                else -> null
            })
    }
    Surface(modifier.fillMaxSize(), color = c.background, contentColor = c.onBackground) {
    Page("jeda.", Modifier.safeDrawingPadding().imePadding(), back = ::leave, compact = true) {
        Column(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 8.dp), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            MarkBadge(if (register) Mark.Shield else Mark.Person, c.primary, Modifier.size(64.dp))
            Text(if (register) "Make JEDA yours." else "Welcome back.", style = MaterialTheme.typography.headlineSmall, color = c.onBackground,
                textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() })
            Note(if (previewComplete != null) "Simulated account · use fictional details. No network request."
                else if (register) "Create an account for a more personal experience." else "Sign in to your account.", textAlign = TextAlign.Center)
        }
        failure?.let { message -> SheetSurface { Text(message, color = c.error, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) } }
        if (register) input(AuthField.Name, name, { name = it }, "Name or alias", KeyboardType.Text, AuthField.Email)
        input(AuthField.Email, email, { email = it }, "Email address", KeyboardType.Email, AuthField.Password)
        input(AuthField.Password, password, { password = it }, "Password", KeyboardType.Password, if (register) AuthField.Confirm else null)
        if (register) input(AuthField.Confirm, confirm, { confirm = it }, "Confirm password", KeyboardType.Password)
        Action(when { busy && register -> "Creating account…"; busy -> "Signing in…"; register -> "Create account"; else -> "Sign in" },
            ::submit, primary = true, busy = busy)
        if (!register) Action("Continue as guest", { clear(); if (previewComplete == null) AuthSessionManager.continueAsGuest(); done() }, neutral = true)
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Link(if (register) "Already have an account? Sign in" else "New to JEDA? Create an account", { clear(); alternate() })
        }
    }
    }
}
