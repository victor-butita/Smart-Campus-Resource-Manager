package com.tmuniveristy.smartcampusresourcemanager.auth

import android.util.Log
import androidx.lifecycle.ViewModel
import com.google.firebase.auth.FirebaseAuth

class AuthViewModel : ViewModel() {

    private val auth: FirebaseAuth = FirebaseAuth.getInstance()

    fun loginUser(email: String, password: String, onComplete: (Boolean) -> Unit) {
        if (email.isBlank() || password.isBlank()) {
            onComplete(false)
            return
        }

        auth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    Log.d("AuthViewModel", "signInWithEmail:success")
                    onComplete(true)
                } else {
                    Log.w("AuthViewModel", "signInWithEmail:failure", task.exception)
                    onComplete(false)
                }
            }
    }

    fun signUpUser(email: String, password: String, onComplete: (Boolean) -> Unit) {
        if (email.isBlank() || password.isBlank()) {
            onComplete(false)
            return
        }

        auth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    Log.d("AuthViewModel", "createUserWithEmail:success")
                    onComplete(true)
                } else {
                    Log.w("AuthViewModel", "createUserWithEmail:failure", task.exception)
                    onComplete(false)
                }
            }
    }
}