package com.example.project_halfway

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Admin login screen. The account has to have role "admin" to get past it
 * (US 03.11.01); AdminAccess explains how that is checked.
 *
 * It has the same look as the owner login.
 *
 * Outstanding issues: none known.
 *
 * @param onLoginSuccess called once an admin is signed in
 * @param onBackClick called when the back arrow (or the phone's back button) is
 * pressed, to return to the welcome screen
 * @param signIn signs in and checks the role, giving null or a message;
 * AdminAccess.signInAsAdmin by default, and replaced in tests
 */
@Preview(showBackground = true, showSystemUi = true)
@Composable
fun AdminLoginScreenUI (
    onLoginSuccess: () -> Unit = {},
    onBackClick: () -> Unit = {},
    signIn: (String, String, (String?) -> Unit) -> Unit = AdminAccess::signInAsAdmin
) {
    var Email by remember{ mutableStateOf("") }
    var Password by remember {mutableStateOf("")}
    var loginMessage by remember{mutableStateOf("")}

    // The phone's back button/gesture does the same as the back arrow
    BackHandler(onBack = onBackClick)

    LightStatusBarIcons()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppGreen)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Back arrow: returns to the welcome screen
        Box(modifier = Modifier.fillMaxWidth()) {
            GreenScreenHeader(title = "Admin Login", onBackClick = onBackClick)
        }

        Spacer(modifier = Modifier.height(24.dp))
        CampermaxLogo(
            tileSize = 96.dp,
            nameSize = 26,
            nameColor = Color.White,
            taglineColor = Color.White.copy(alpha = 0.8f)
        )
        Spacer(modifier = Modifier.height(28.dp))

        WhitePanel {
            Text(text = "ADMIN LOGIN", fontWeight = FontWeight.Bold, fontSize = 24.sp)
            Spacer(modifier = Modifier.height(12.dp))

            // EMAIL
            OutlinedTextField(
                modifier = Modifier.fillMaxWidth(),
                value = Email,
                leadingIcon = {
                    Icon(imageVector = Icons.Default.Email, contentDescription = "Email image")
                },
                onValueChange = { Email = it },
                label = { Text(text = "Email") },
                placeholder = { Text(text = "ABC@gmail.com") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                colors = greenFieldColors()
            )
            PanelGap()

            // Password, shown as dots
            OutlinedTextField(
                modifier = Modifier.fillMaxWidth(),
                value = Password,
                leadingIcon = {
                    Icon(imageVector = Icons.Default.Lock, contentDescription = "lock image")
                },
                onValueChange = { Password = it },
                label = { Text(text = "Password") },
                placeholder = { Text(text = "**********") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                colors = greenFieldColors()
            )
            Spacer(modifier = Modifier.height(20.dp))

            // SIGN IN
            Button(
                modifier = Modifier.fillMaxWidth().height(48.dp),
                onClick = {
                    //this part of code was made with ChatGPT OpenAI and TA resources 2026-10-25
                    //"help me with syntax and listeners for signin firebase"
                    if (Email.isBlank() || Password.isBlank()) {
                        loginMessage = "Please enter your email and password."
                    } else {
                        loginMessage = "Signing in..."
                        // US 03.11.01: signs in, then lets only role "admin" through
                        signIn(Email.trim(), Password) { problem ->
                            if (problem == null) {
                                loginMessage = "Login successful!"
                                onLoginSuccess()
                            } else {
                                loginMessage = problem
                            }
                        }
                    }
                },
                colors = greenButtonColors()
            ) {
                Text(text = "SIGN IN ", fontWeight = FontWeight.Bold)
            }

            if (loginMessage.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(text = loginMessage, color = MaterialTheme.colorScheme.error)
            }
        }
    }
}
