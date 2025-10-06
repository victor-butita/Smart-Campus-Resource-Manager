// File: ui/auth/LoginScreen.kt
package com.tmuniveristy.smartcampusresourcemanager.ui.auth

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.tmuniveristy.smartcampusresourcemanager.auth.AuthViewModel
import com.tmuniveristy.smartcampusresourcemanager.navigation.Screen

@Composable
fun LoginScreen(
    navController: NavController,
    authViewModel: AuthViewModel = viewModel()
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    val context = LocalContext.current
    var isLoading by remember { mutableStateOf(false) }

    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (isLoading) {
                CircularProgressIndicator()
            } else {
                Text("Smart Campus", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.primary)
                Text("Resource Manager", style = MaterialTheme.typography.headlineSmall)
                Spacer(modifier = Modifier.height(48.dp))
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email Address") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text("Password") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(24.dp))
                Button(
                    onClick = {
                        isLoading = true
                        // The LoginScreen's only job is to try to log in.
                        // MainActivity's listener will handle the UI switch.
                        authViewModel.loginUser(email, password) { isSuccess ->
                            if (!isSuccess) {
                                Toast.makeText(context, "Login Failed. Check credentials.", Toast.LENGTH_LONG).show()
                                isLoading = false
                            }
                            // On success, do nothing.
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Login") }
                TextButton(onClick = { navController.navigate(Screen.SignUpScreen.route) }) {
                    Text("Don't have an account? Sign Up")
                }
            }
        }
    }
}