package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.omniDataStore: DataStore<Preferences> by preferencesDataStore(name = "omnirate_prefs")

data class UserPreferences(
    val isDarkMode: Boolean = true,
    val baseCurrency: String = "USD",
    val quoteCurrency: String = "MWK",
    val spreadPercent: Double = 0.0,
    val portfolioBaseCurrency: String = "USD",
    val chartBaseCurrency: String = "USD",
    val chartQuoteCurrency: String = "MWK"
)

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val DARK_MODE = booleanPreferencesKey("is_dark_mode")
        val BASE_CURRENCY = stringPreferencesKey("base_currency")
        val QUOTE_CURRENCY = stringPreferencesKey("quote_currency")
        val SPREAD_PERCENT = doublePreferencesKey("spread_percent")
        val PORTFOLIO_BASE = stringPreferencesKey("portfolio_base_currency")
        val CHART_BASE = stringPreferencesKey("chart_base_currency")
        val CHART_QUOTE = stringPreferencesKey("chart_quote_currency")
    }

    val preferencesFlow: Flow<UserPreferences> = context.omniDataStore.data.map { prefs ->
        UserPreferences(
            isDarkMode = prefs[Keys.DARK_MODE] ?: true,
            baseCurrency = prefs[Keys.BASE_CURRENCY] ?: "USD",
            quoteCurrency = prefs[Keys.QUOTE_CURRENCY] ?: "MWK",
            spreadPercent = prefs[Keys.SPREAD_PERCENT] ?: 0.0,
            portfolioBaseCurrency = prefs[Keys.PORTFOLIO_BASE] ?: "USD",
            chartBaseCurrency = prefs[Keys.CHART_BASE] ?: "USD",
            chartQuoteCurrency = prefs[Keys.CHART_QUOTE] ?: "MWK"
        )
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.omniDataStore.edit { it[Keys.DARK_MODE] = enabled }
    }

    suspend fun setConverterPair(base: String, quote: String) {
        context.omniDataStore.edit {
            it[Keys.BASE_CURRENCY] = base
            it[Keys.QUOTE_CURRENCY] = quote
        }
    }

    suspend fun setSpreadPercent(percent: Double) {
        context.omniDataStore.edit { it[Keys.SPREAD_PERCENT] = percent.coerceIn(0.0, 10.0) }
    }

    suspend fun setPortfolioBaseCurrency(code: String) {
        context.omniDataStore.edit { it[Keys.PORTFOLIO_BASE] = code }
    }

    suspend fun setChartPair(base: String, quote: String) {
        context.omniDataStore.edit {
            it[Keys.CHART_BASE] = base
            it[Keys.CHART_QUOTE] = quote
        }
    }
}
