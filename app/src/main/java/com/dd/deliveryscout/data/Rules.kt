package com.dd.deliveryscout.data

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Fase 1: reglas configurables por el usuario, persistidas en DataStore.
 * Valores por defecto = las reglas iniciales que pediste.
 */
data class Rules(
    val minPay: Double = 18.0,                 // aceptar si paga >= $18
    val minPerMile: Double = 2.0,              // aceptar si paga >= $2/milla
    val maxMiles: Double = 12.0,               // rechazar si > 12 millas
    val bannedZones: List<String> = listOf("Washington", "Baltimore", ", DC"),
    val blacklistedStores: List<String> = emptyList(),
    val watchedPackages: List<String> = listOf( // apps cuyas notificaciones se leen
        "com.doordash.driverapp",
        "com.ubercab.driver",
        "com.grubhub.driver"
    ),
    val aiEnabled: Boolean = false             // Fase 5: IA opcional, apagada por defecto
)

private val Context.dataStore by preferencesDataStore(name = "rules")

class RulesRepository(private val context: Context) {

    private object Keys {
        val MIN_PAY = doublePreferencesKey("min_pay")
        val MIN_PER_MILE = doublePreferencesKey("min_per_mile")
        val MAX_MILES = doublePreferencesKey("max_miles")
        val BANNED_ZONES = stringPreferencesKey("banned_zones")
        val BLACKLIST = stringPreferencesKey("blacklist")
        val PACKAGES = stringPreferencesKey("packages")
        val AI_ENABLED = booleanPreferencesKey("ai_enabled")
    }

    val rules: Flow<Rules> = context.dataStore.data.map { p ->
        val d = Rules()
        Rules(
            minPay = p[Keys.MIN_PAY] ?: d.minPay,
            minPerMile = p[Keys.MIN_PER_MILE] ?: d.minPerMile,
            maxMiles = p[Keys.MAX_MILES] ?: d.maxMiles,
            bannedZones = p[Keys.BANNED_ZONES]?.splitList() ?: d.bannedZones,
            blacklistedStores = p[Keys.BLACKLIST]?.splitList() ?: d.blacklistedStores,
            watchedPackages = p[Keys.PACKAGES]?.splitList() ?: d.watchedPackages,
            aiEnabled = p[Keys.AI_ENABLED] ?: d.aiEnabled
        )
    }

    suspend fun save(rules: Rules) {
        context.dataStore.edit { p ->
            p[Keys.MIN_PAY] = rules.minPay
            p[Keys.MIN_PER_MILE] = rules.minPerMile
            p[Keys.MAX_MILES] = rules.maxMiles
            p[Keys.BANNED_ZONES] = rules.bannedZones.joinList()
            p[Keys.BLACKLIST] = rules.blacklistedStores.joinList()
            p[Keys.PACKAGES] = rules.watchedPackages.joinList()
            p[Keys.AI_ENABLED] = rules.aiEnabled
        }
    }

    private fun String.splitList() =
        split("|").map { it.trim() }.filter { it.isNotEmpty() }
    private fun List<String>.joinList() = joinToString("|")
}
