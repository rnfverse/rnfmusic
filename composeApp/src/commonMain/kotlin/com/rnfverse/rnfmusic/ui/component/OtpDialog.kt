package com.rnfverse.rnfmusic.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.rnfverse.rnfmusic.auth.AuthBridge
import kotlinx.coroutines.launch

private enum class OtpStep { EMAIL, CODE, PASSWORD }

/** Forgot password: email a code, sign in with it, then change the password or keep it. */
@Composable
fun OtpDialog(
    startEmail: String,
    onDismiss: () -> Unit,
    onSignedIn: () -> Unit,
) {
    var step by remember { mutableStateOf(OtpStep.EMAIL) }
    var email by remember { mutableStateOf(startEmail) }
    var code by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun finish() {
        AuthBridge.refresh()
        onSignedIn()
    }

    fun run(
        action: suspend () -> String?,
        then: () -> Unit,
    ) {
        busy = true
        error = ""
        scope.launch {
            val problem = action()
            busy = false
            if (problem == null) then() else error = problem
        }
    }

    AlertDialog(
        // Once signed in, closing means "keep my password".
        onDismissRequest = { if (step == OtpStep.PASSWORD) finish() else onDismiss() },
        title = {
            Text(
                when (step) {
                    OtpStep.EMAIL -> "Forgot password"
                    OtpStep.CODE -> "Enter the code"
                    OtpStep.PASSWORD -> "You are signed in"
                },
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                when (step) {
                    OtpStep.EMAIL -> OutlinedTextField(email, { email = it }, label = { Text("Email") }, singleLine = true)
                    OtpStep.CODE -> {
                        Text("If $email has an account, a 6-digit code is on its way. Check spam too.")
                        OutlinedTextField(code, { code = it.filter(Char::isDigit).take(6) }, label = { Text("Code") }, singleLine = true)
                    }
                    OtpStep.PASSWORD -> {
                        Text("Set a new password, or keep your old one.")
                        OutlinedTextField(
                            password,
                            { password = it },
                            label = { Text("New password") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                        )
                    }
                }
                if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            val ready =
                when (step) {
                    OtpStep.EMAIL -> email.contains('@')
                    OtpStep.CODE -> code.length == 6
                    OtpStep.PASSWORD -> password.length >= 6
                }
            TextButton(
                enabled = ready && !busy,
                onClick = {
                    val provider = AuthBridge.provider ?: return@TextButton
                    when (step) {
                        OtpStep.EMAIL -> run({ provider.sendOtp(email.trim()) }) { step = OtpStep.CODE }
                        OtpStep.CODE -> run({ provider.signInWithOtp(email.trim(), code) }) { step = OtpStep.PASSWORD }
                        OtpStep.PASSWORD -> run({ provider.updatePassword(password) }) { finish() }
                    }
                },
            ) {
                Text(
                    when {
                        busy -> "Please wait…"
                        step == OtpStep.EMAIL -> "Send code"
                        step == OtpStep.CODE -> "Verify"
                        else -> "Change password"
                    },
                )
            }
        },
        dismissButton = {
            TextButton(onClick = { if (step == OtpStep.PASSWORD) finish() else onDismiss() }) {
                Text(if (step == OtpStep.PASSWORD) "Keep password" else "Cancel")
            }
        },
    )
}
