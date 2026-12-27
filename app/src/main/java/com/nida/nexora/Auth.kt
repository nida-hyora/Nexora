package com.nida.nexora

import android.content.Context
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest

class Auth(context: Context) {
    private val p = context.getSharedPreferences("auth", Context.MODE_PRIVATE)
    private val firebase = FirebaseAuth.getInstance()
    val email get() = firebase.currentUser?.email
    val name get() = firebase.currentUser?.displayName ?: p.getString("name:$email", "") ?: ""

    // each account gets its own local database; an older on-device account with the same email keeps its notes
    private fun useDatabase() {
        val user = firebase.currentUser ?: return
        p.edit().putString("db", p.getString("db:${user.email}", null) ?: "nexora_${user.uid}.db").apply()
    }

    init { useDatabase() }

    fun signUp(name: String, e: String, pass: String, done: (String?) -> Unit) {
        if (name.isBlank() || e.isBlank() || pass.length < 8) return done("Enter name, email and 8+ character password")
        firebase.createUserWithEmailAndPassword(e, pass)
            .addOnSuccessListener { result ->
                p.edit().putString("name:$e", name.trim()).apply()
                useDatabase()
                result.user?.updateProfile(UserProfileChangeRequest.Builder().setDisplayName(name.trim()).build())
                done(null)
            }.addOnFailureListener { done(it.localizedMessage) }
    }

    fun signIn(e: String, pass: String, done: (String?) -> Unit) {
        if (e.isBlank() || pass.isBlank()) return done("Enter email and password")
        firebase.signInWithEmailAndPassword(e, pass)
            .addOnSuccessListener { useDatabase(); done(null) }
            .addOnFailureListener { done(it.localizedMessage) }
    }

    fun google(token: String, done: (String?) -> Unit) {
        firebase.signInWithCredential(com.google.firebase.auth.GoogleAuthProvider.getCredential(token, null))
            .addOnSuccessListener { useDatabase(); done(null) }
            .addOnFailureListener { done(it.localizedMessage) }
    }

    fun reset(e: String, done: (String?) -> Unit) {
        if (e.isBlank()) return done("Type your email first")
        firebase.sendPasswordResetEmail(e)
            .addOnSuccessListener { done("Reset link sent to your email") }
            .addOnFailureListener { done(it.localizedMessage) }
    }

    fun logout() = firebase.signOut()
}
