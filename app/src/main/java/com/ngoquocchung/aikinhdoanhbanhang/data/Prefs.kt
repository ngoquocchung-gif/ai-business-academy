package com.ngoquocchung.aikinhdoanhbanhang.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.ngoquocchung.aikinhdoanhbanhang.core.Grant
import com.ngoquocchung.aikinhdoanhbanhang.core.Profile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.store: DataStore<Preferences> by preferencesDataStore("settings")

data class Settings(val theme: String = "system", val reminder: Boolean = false)

class Prefs(private val context: Context) {
    private object K {
        val onboarded = booleanPreferencesKey("onboarded"); val industry = stringPreferencesKey("industry")
        val product = stringPreferencesKey("product"); val price = stringPreferencesKey("price")
        val customer = stringPreferencesKey("customer"); val advantage = stringPreferencesKey("advantage")
        val channels = stringSetPreferencesKey("channels"); val level = stringPreferencesKey("level"); val goal = stringPreferencesKey("goal")
        val theme = stringPreferencesKey("theme"); val reminder = booleanPreferencesKey("reminder")
        val proChecked = longPreferencesKey("pro_checked"); val proRenews = booleanPreferencesKey("pro_renews"); val proForever = booleanPreferencesKey("pro_forever")
    }

    val profile: Flow<Profile> = context.store.data.map { p ->
        val d = Profile()
        Profile(
            p[K.onboarded] ?: false, p[K.industry] ?: d.industry, p[K.product].orEmpty(), p[K.price].orEmpty(), p[K.customer].orEmpty(),
            p[K.advantage].orEmpty(), p[K.channels] ?: d.channels, p[K.level] ?: d.level, p[K.goal] ?: d.goal,
        )
    }
    val settings: Flow<Settings> = context.store.data.map {
        Settings(it[K.theme] ?: "system", it[K.reminder] ?: false)
    }
    val grant: Flow<Grant?> = context.store.data.map { p -> p[K.proChecked]?.let { Grant(it, p[K.proRenews] ?: false, p[K.proForever] ?: false) } }

    suspend fun saveProfile(v: Profile) {
        context.store.edit {
            it[K.onboarded] = v.onboarded; it[K.industry] = v.industry; it[K.product] = v.product; it[K.price] = v.price
            it[K.customer] = v.customer; it[K.advantage] = v.advantage; it[K.channels] = v.channels; it[K.level] = v.level; it[K.goal] = v.goal
        }
    }
    suspend fun saveSettings(v: Settings) {
        context.store.edit { it[K.theme] = v.theme; it[K.reminder] = v.reminder }
    }
    suspend fun saveGrant(g: Grant?) {
        context.store.edit { if (g == null) { it.remove(K.proChecked); it.remove(K.proRenews); it.remove(K.proForever) } else { it[K.proChecked] = g.checkedAt; it[K.proRenews] = g.renews; it[K.proForever] = g.forever } }
    }
}
