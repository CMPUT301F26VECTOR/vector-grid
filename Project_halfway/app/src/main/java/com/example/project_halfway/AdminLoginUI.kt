package com.example.project_halfway

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Admin login screen. The account has to have role "admin" to get past it
 * (US 03.11.01); AdminAccess explains how that is checked.
 *
 * Outstanding issues: there is no back arrow to the welcome screen, and the
 * password is shown as it is typed.
 *
 * @param onLoginSuccess called once an admin is signed in
 * @param signIn signs in and checks the role, giving null or a message;
 * AdminAccess.signInAsAdmin by default, and replaced in tests
 */
@Preview(showBackground = true, showSystemUi = true)
@Composable
fun AdminLoginScreenUI (
    onLoginSuccess: () -> Unit = {},
    signIn: (String, String, (String?) -> Unit) -> Unit = AdminAccess::signInAsAdmin
) {
    var Email by remember{ mutableStateOf("") }
    var Password by remember {mutableStateOf("")}
    var loginMessage by remember{mutableStateOf("")}
    val context  = LocalContext.current

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment =Alignment.CenterHorizontally
    ){
        Spacer(modifier = Modifier.height(150.dp))
        Text(text ="Campsite\nReservation\nSystem",
            fontWeight = FontWeight.Thin,
            fontFamily = FontFamily.SansSerif,
            fontSize =  64.sp,
            textAlign = TextAlign.Center,
            lineHeight = 48.sp,
            color = Color(0xff566C11)
        )
        Spacer(modifier = Modifier.height(10.dp))

        Text(text = "ADMIN LOGIN",
            modifier = Modifier.align(Alignment.Start)
                .padding(20.dp),
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Bold,
            fontSize = 32.sp)



        // EMAIL
        OutlinedTextField(
            modifier = Modifier.fillMaxWidth()
                .padding(horizontal = 20.dp),
            value = Email,
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Email,
                    contentDescription = "Email image"

                )
            },
            onValueChange = {Email = it},
            label ={Text(text="Email")},
            placeholder = {Text(text="ABC@gmail.com")}
        )




        //Password
        OutlinedTextField(
            modifier = Modifier.fillMaxWidth()
                .padding(horizontal = 20.dp),
            value = Password,
            leadingIcon ={
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = "lock image"
                )
            },
            onValueChange = {Password = it},
            label = {Text(text = "Password")},
            placeholder = {Text(text="**********")}
        )

        Row(
            modifier = Modifier.fillMaxWidth()
                .padding(20.dp),
            horizontalArrangement  = Arrangement.SpaceEvenly
        ){


            //SIGN IN
            Button(
                modifier = Modifier.weight(1f)
                    .width(40.dp)
                    .height(40.dp),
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
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xff566C11)
                )

            ){
                Text(text = "SIGN IN ")

            }


        }

        Text(text=loginMessage)


    }
}