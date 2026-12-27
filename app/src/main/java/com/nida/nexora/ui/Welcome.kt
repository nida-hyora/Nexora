package com.nida.nexora.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nida.nexora.Auth
import com.nida.nexora.R

@Composable
private fun Page(content: @Composable ColumnScope.() -> Unit) = Column(
    Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(28.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
    horizontalAlignment = Alignment.CenterHorizontally, content = content
)

@Composable
fun Splash() = Page {
    Diamond(Modifier.size(56.dp))
    Title("Nexora"); Text("Think. Organize. Create.")
    Image(painterResource(R.drawable.cat_sleep), null, Modifier.size(220.dp))
    LinearProgressIndicator(Modifier.width(140.dp))
}

@Composable
fun Onboarding(done: () -> Unit) = Page {
    Image(painterResource(R.drawable.mountain), null, Modifier.fillMaxWidth().height(220.dp))
    Title("Your All-in-One Workspace")
    Text("Take notes, manage tasks, and organize your ideas, all in one place.", textAlign = TextAlign.Center)
    Button(done, Modifier.fillMaxWidth()) { Text("Get Started →") }
    TextButton(done) { Text("Skip") }
}

@Composable
fun AuthScreen(auth: Auth, done: () -> Unit) = Page {
    var signUp by rememberSaveable { mutableStateOf(false) }
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var show by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    Diamond(Modifier.size(56.dp))
    Title(if (signUp) "Create account" else "Welcome back!")
    if (signUp) OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Name") }, singleLine = true, shape = round)
    OutlinedTextField(email, { email = it }, Modifier.fillMaxWidth(), label = { Text("Email address") }, singleLine = true, shape = round,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email))
    OutlinedTextField(pass, { pass = it }, Modifier.fillMaxWidth(), label = { Text("Password") }, singleLine = true, shape = round,
        visualTransformation = if (show) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        trailingIcon = { TextButton({ show = !show }) { Text(if (show) "Hide" else "Show") } })
    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    Button({
        val e = email.trim().lowercase()
        busy = true; error = null
        val result = { message: String? -> busy = false; error = message; if (message == null) done() }
        if (signUp) auth.signUp(name, e, pass, result) else auth.signIn(e, pass, result)
    }, Modifier.fillMaxWidth(), enabled = !busy) { Text(if (busy) "Please wait..." else if (signUp) "Sign Up" else "Sign In") }
    val context = androidx.compose.ui.platform.LocalContext.current
    val launcher = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()) { r ->
        runCatching {
            val token = com.google.android.gms.auth.api.signin.GoogleSignIn.getSignedInAccountFromIntent(r.data)
                .getResult(com.google.android.gms.common.api.ApiException::class.java).idToken!!
            auth.google(token) { error = it; if (it == null) done() }
        }.onFailure { error = "Google sign-in failed: ${it.message}" }
    }
    OutlinedButton({
        val id = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        if (id == 0) error = "Google sign-in is not set up in Firebase yet"
        else {
            val options = com.google.android.gms.auth.api.signin.GoogleSignInOptions.Builder(com.google.android.gms.auth.api.signin.GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(context.getString(id)).requestEmail().build()
            launcher.launch(com.google.android.gms.auth.api.signin.GoogleSignIn.getClient(context, options).signInIntent)
        }
    }, Modifier.fillMaxWidth()) { Text("Continue with Google") }
    if (!signUp) TextButton({ auth.reset(email.trim()) { error = it } }) { Text("Forgot password?") }
    TextButton({ signUp = !signUp; error = null }) {
        Text(if (signUp) "Already have an account? Sign in" else "Don't have an account? Sign up")
    }
}
