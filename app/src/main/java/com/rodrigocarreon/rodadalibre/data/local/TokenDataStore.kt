package com.rodrigocarreon.rodadalibre.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.gson.Gson
import com.rodrigocarreon.rodadalibre.data.model.User
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

private val Context.dataStore by preferencesDataStore("auth_prefs")

class TokenDataStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object{
        private val TOKEN_KEY = stringPreferencesKey("jwt_token")
        // Who is logged in, as JSON: the screens read it instead of asking /me each time
        private val USER_KEY = stringPreferencesKey("user")
    }

    private val gson = Gson()

    suspend fun saveToken(token: String?){
        context.dataStore.edit { prefs->
            prefs[TOKEN_KEY] = token ?: ""
        }
    }

    fun getToken(): Flow<String?> =
        context.dataStore.data.map {
                prefs -> prefs[TOKEN_KEY]
        }

    suspend fun saveUser(user: User){
        context.dataStore.edit { prefs->
            prefs[USER_KEY] = gson.toJson(user)
        }
    }

    /** The logged in user, or null without a session. Emits again on every login, logout or profile change. */
    fun getUser(): Flow<User?> =
        context.dataStore.data.map { prefs ->
            prefs[USER_KEY]?.let { runCatching { gson.fromJson(it, User::class.java) }.getOrNull() }
        }

    /** Ends the session: the token and the saved user go together. */
    suspend fun clearToken(){
        context.dataStore.edit { prefs->
            prefs.remove(TOKEN_KEY)
            prefs.remove(USER_KEY)
        }
    }
}