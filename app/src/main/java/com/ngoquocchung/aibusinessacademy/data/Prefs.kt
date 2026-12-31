package com.ngoquocchung.aibusinessacademy.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.ngoquocchung.aibusinessacademy.core.Profile
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.store: DataStore<Preferences> by preferencesDataStore("settings")

data class Settings(val theme: String = "system", val reminder: Boolean = false, val analytics: Boolean = false, val proSeen: Boolean = false)

class Prefs(private val context: Context) {
    private object K {
        val onboarded = booleanPreferencesKey("onboarded"); val industry = stringPreferencesKey("industry")
        val product = stringPreferencesKey("product"); val price = stringPreferencesKey("price")
        val customer = stringPreferencesKey("customer"); val advantage = stringPreferencesKey("advantage")
        val channels = stringSetPreferencesKey("channels"); val level = stringPreferencesKey("level"); val goal = stringPreferencesKey("goal")
        val theme = stringPreferencesKey("theme"); val reminder = booleanPreferencesKey("reminder")
        val analytics = booleanPreferencesKey("analytics"); val proSeen = booleanPreferencesKey("pro_seen")
        val installId = stringPreferencesKey("install_id"); val grant = stringPreferencesKey("grant")
    }

    val profile: Flow<Profile> = context.store.data.map { p ->
        val d = Profile()
        Profile(
            p[K.onboarded] ?: false, p[K.industry] ?: d.industry, p[K.product].orEmpty(), p[K.price].orEmpty(), p[K.customer].orEmpty(),
            p[K.advantage].orEmpty(), p[K.channels] ?: d.channels, p[K.level] ?: d.level, p[K.goal] ?: d.goal,
        )
    }
    val settings: Flow<Settings> = context.store.data.map {
        Settings(it[K.theme] ?: "system", it[K.reminder] ?: false, it[K.analytics] ?: false, it[K.proSeen] ?: false)
    }
    val grant: Flow<String> = context.store.data.map { it[K.grant].orEmpty() }

    suspend fun saveProfile(v: Profile) {
        context.store.edit {
            it[K.onboarded] = v.onboarded; it[K.industry] = v.industry; it[K.product] = v.product; it[K.price] = v.price
            it[K.customer] = v.customer; it[K.advantage] = v.advantage; it[K.channels] = v.channels; it[K.level] = v.level; it[K.goal] = v.goal
        }
    }
    suspend fun saveSettings(v: Settings) {
        context.store.edit { it[K.theme] = v.theme; it[K.reminder] = v.reminder; it[K.analytics] = v.analytics; it[K.proSeen] = v.proSeen }
    }
    suspend fun saveGrant(token: String) { context.store.edit { it[K.grant] = token } }

    /** Mã ngẫu nhiên cho lần cài này, không gắn với danh tính hay thiết bị. */
    suspend fun installId(): String {
        context.store.data.first()[K.installId]?.let { return it }
        var id = UUID.randomUUID().toString()
        context.store.edit { p -> id = p[K.installId] ?: id.also { p[K.installId] = it } }
        return id
    }
}
