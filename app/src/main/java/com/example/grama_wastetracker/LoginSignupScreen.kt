package com.example.grama_wastetracker

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.*

@Composable
fun LoginSignupScreen(onAuthSuccess: () -> Unit) {
    val auth = FirebaseAuth.getInstance()
    val context = LocalContext.current
    
    var isLogin by remember { mutableStateOf(true) }
    var useEmail by remember { mutableStateOf(false) } // Default to Phone Login
    
    var email by remember { mutableStateOf("") }
    var phoneNumber by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    
    var isLoading by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = if (isLogin) "Login" else "Create Account",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(8.dp))
        
        Text(
            text = if (useEmail) "Sign in with Email" else "Sign in with Phone Number",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.secondary
        )

        Spacer(modifier = Modifier.height(32.dp))

        if (!isLogin) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Full Name") },
                modifier = Modifier.fillMaxWidth(),
                enabled = !isLoading,
                singleLine = true
            )
            Spacer(modifier = Modifier.height(12.dp))
        }

        if (useEmail) {
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Email Address") },
                modifier = Modifier.fillMaxWidth(),
                enabled = !isLoading,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
            )
        } else {
            OutlinedTextField(
                value = phoneNumber,
                onValueChange = { if (it.length <= 10) phoneNumber = it },
                label = { Text("Mobile Number") },
                modifier = Modifier.fillMaxWidth(),
                enabled = !isLoading,
                singleLine = true,
                prefix = { Text("+91 ") },
                placeholder = { Text("10-digit number") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Password") },
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth(),
            enabled = !isLoading,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
        )

        Spacer(modifier = Modifier.height(24.dp))

        if (isLoading) {
            CircularProgressIndicator()
        } else {
            Button(
                onClick = {
                    val finalIdentity = if (useEmail) email.trim() else "${phoneNumber.trim()}@gramawaste.com"
                    handleAuthAction(context, auth, isLogin, finalIdentity, password, name, { isLoading = it }, onAuthSuccess)
                },
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium
            ) {
                Text(if (isLogin) "Login" else "Sign Up")
            }

            Spacer(modifier = Modifier.height(16.dp))

            TextButton(onClick = { 
                useEmail = !useEmail 
                phoneNumber = ""
                email = ""
            }) {
                Text(if (useEmail) "Use Phone Number instead" else "Use Email Address instead")
            }

            TextButton(onClick = { isLogin = !isLogin }) {
                Text(if (isLogin) "Don't have an account? Sign Up" else "Already have an account? Login")
            }
        }
    }
}

private fun handleAuthAction(
    context: android.content.Context,
    auth: FirebaseAuth,
    isLogin: Boolean,
    identity: String,
    password: String,
    name: String,
    setLoading: (Boolean) -> Unit,
    onAuthSuccess: () -> Unit
) {
    if (identity.isBlank() || password.isBlank() || (!isLogin && name.isBlank())) {
        Toast.makeText(context, "Please fill all fields", Toast.LENGTH_SHORT).show()
        return
    }

    if (!identity.contains("@")) {
        Toast.makeText(context, "Invalid input format", Toast.LENGTH_SHORT).show()
        return
    }

    setLoading(true)
    if (isLogin) {
        auth.signInWithEmailAndPassword(identity, password)
            .addOnCompleteListener { task ->
                setLoading(false)
                if (task.isSuccessful) {
                    onAuthSuccess()
                } else {
                    val error = task.exception?.message ?: "Authentication failed"
                    Toast.makeText(context, error, Toast.LENGTH_LONG).show()
                }
            }
    } else {
        auth.createUserWithEmailAndPassword(identity, password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val profileUpdates = UserProfileChangeRequest.Builder()
                        .setDisplayName(name)
                        .build()
                    auth.currentUser?.updateProfile(profileUpdates)?.addOnCompleteListener {
                        setLoading(false)
                        onAuthSuccess()
                    }
                } else {
                    setLoading(false)
                    val error = task.exception?.message ?: "Registration failed"
                    Toast.makeText(context, error, Toast.LENGTH_LONG).show()
                }
            }
    }
}
