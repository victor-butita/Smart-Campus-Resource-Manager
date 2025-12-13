package com.tmuniveristy.smartcampusresourcemanager.ui.auth

import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.tmuniveristy.smartcampusresourcemanager.auth.AuthViewModel

@Composable
fun SignUpScreen(
    navController: NavController,
    authViewModel: AuthViewModel = viewModel()
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var emailError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current

    val isSignUpEnabled = email.isNotBlank() && password.isNotBlank() && emailError == null && passwordError == null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = "Create an Account", style = MaterialTheme.typography.headlineMedium)

        Spacer(modifier = Modifier.height(32.dp))

        OutlinedTextField(
            value = email,
            onValueChange = {
                email = it
                emailError = if (android.util.Patterns.EMAIL_ADDRESS.matcher(it).matches()) null else "Invalid email format"
            },
            label = { Text("Email Address") },
            isError = emailError != null,
            supportingText = {
                emailError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        )

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = password,
            onValueChange = {
                password = it
                passwordError = if (it.length >= 6) null else "Password must be at least 6 characters"
            },
            label = { Text("Password") },
            visualTransformation = PasswordVisualTransformation(),
            isError = passwordError != null,
            supportingText = {
                passwordError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        )

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = {
                // Client-side validation before calling ViewModel
                emailError = if (android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) null else "Invalid email format"
                passwordError = if (password.length >= 6) null else "Password must be at least 6 characters"

                if (emailError == null && passwordError == null) {
                    authViewModel.signUpUser(email, password) { isSuccess, message ->
                        if (isSuccess) {
                            Log.d("SignUpScreen", "Sign up successful!")
                            Toast.makeText(context, "Account Created!", Toast.LENGTH_SHORT).show()
                            navController.popBackStack() // Go back to the Login screen
                        } else {
                            Log.w("SignUpScreen", "Sign up failed: $message")
                            Toast.makeText(context, message ?: "Sign Up Failed.", Toast.LENGTH_LONG).show()
                        }
                    }
                }
            },
            enabled = isSignUpEnabled
        ) {
            Text("Sign Up")
        }

        TextButton(onClick = {
            navController.popBackStack() // Go back to the Login screen
        }) {
            Text("Already have an account? Login")
        }
    }
}