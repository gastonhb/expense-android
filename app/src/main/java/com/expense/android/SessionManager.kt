package com.expense.android

import android.content.Context

class SessionManager(context: Context) {
    private val preferences =
        context.getSharedPreferences("expense_android", Context.MODE_PRIVATE)

    var idToken: String?
        get() = preferences.getString("id_token", null)
        set(value) {
            preferences.edit().putString("id_token", value).apply()
        }

    val isAuthenticated: Boolean
        get() = !idToken.isNullOrBlank()

    fun clear() {
        preferences.edit().remove("id_token").apply()
    }
}
