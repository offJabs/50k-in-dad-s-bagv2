package com.example.dlya50kproect

import android.content.Context


class AuthManager(context: Context) {
    //    private val masterKey = MasterKey.Builder(context)
//        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
//        .build()
//
//    private val sharedPref = EncryptedSharedPreferences.create(
//        context,
//        "encrypted_auth",
//        masterKey,
//        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
//        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
//    )
    private val sharedPref = context.getSharedPreferences("auth", Context.MODE_PRIVATE)

    fun register(username: String, password: String): Boolean {
        if (!username.matches(Regex("^[a-zA-Z0-9]+\$"))) return false
        if (sharedPref.contains("user_$username")) return false
        sharedPref.edit().putString("user_$username", password).apply()
        return true
    }

    fun login(username: String, password: String): Boolean {
        val savedPassword = sharedPref.getString("user_$username", null)
        return if (savedPassword == password) {
            sharedPref.edit().putString("current_user", username).apply()
            true
        } else {
            false
        }
    }

    fun isLoggedIn(): Boolean = sharedPref.getString("current_user", null) != null

    fun logout() = sharedPref.edit().remove("current_user").apply()

    // НОВЫЙ МЕТОД ДЛЯ КЭША
    fun saveCredentials(username: String, password: String) {
        sharedPref.edit()
            .putString("cached_username", username)
            .putString("cached_password", password)
            .apply()
    }

    fun getCachedCredentials(): Pair<String, String>? {
        val username = sharedPref.getString("cached_username", null)
        val password = sharedPref.getString("cached_password", null)
        return if (username != null && password != null) Pair(username, password) else null
    }
}