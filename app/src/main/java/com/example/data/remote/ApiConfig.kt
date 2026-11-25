package com.example.data.remote

/**
 * OmniRate Global — API Provider & Failover Configuration
 * Developed by tech with gowelo (twg)
 *
 * ============================================================================
 * UPGRADING FROM FREE NO-KEY ENDPOINTS TO PREMIUM REAL-TIME FEEDS
 * ============================================================================
 * By default, OmniRate Global uses a 3-tier zero-key failover chain:
 *   1. Primary:   https://open.er-api.com/v6/latest/USD (160+ fiat currencies)
 *   2. Secondary: https://cdn.jsdelivr.net/npm/@fawazahmed0/currency-api@latest/v1/currencies/usd.json
 *                 (200+ fiat currencies + XAU/XAG/XPT/XPD precious metals)
 *   3. Tertiary:  https://api.frankfurter.app/latest?from=USD (ECB reference rates)
 *   4. History:   https://api.frankfurter.app/{start}..{end}?from={BASE}&to={QUOTE}
 *
 * To plug in a premium commercial API key later (for sub-minute institutional ticks):
 *   Step 1: Add your key to the AI Studio Secrets panel (or `.env` locally):
 *           EXCHANGERATE_PRO_KEY=your_key_here
 *           FIXER_API_KEY=your_key_here
 *           TWELVE_DATA_KEY=your_key_here
 *   Step 2: Expose it via BuildConfig in `app/build.gradle.kts` (Secrets Gradle Plugin
 *           automatically injects keys from `.env` into `BuildConfig.<KEY_NAME>`).
 *   Step 3: Replace `PREMIUM_PROVIDER` below and pass `BuildConfig.EXCHANGERATE_PRO_KEY`
 *           (or `FIXER_API_KEY` / `TWELVE_DATA_KEY`) into `ForexApiClient`:
 *
 *   Example — ExchangeRate-API Pro (v6):
 *     https://v6.exchangerate-api.com/v6/{API_KEY}/latest/USD
 *
 *   Example — Fixer.io:
 *     https://data.fixer.io/api/latest?access_key={API_KEY}&base=USD
 *
 *   Example — Twelve Data (FX & Commodities time series):
 *     https://api.twelvedata.com/time_series?symbol=EUR/USD&interval=1h&apikey={API_KEY}
 * ============================================================================
 */
object ApiConfig {
    const val ER_API_BASE_URL = "https://open.er-api.com/"
    const val FRANKFURTER_BASE_URL = "https://api.frankfurter.app/"
    const val FAWAZ_CURRENCY_CDN_URL =
        "https://cdn.jsdelivr.net/npm/@fawazahmed0/currency-api@latest/v1/currencies/usd.json"

    // Optional Premium Endpoint Switch (keep empty for zero-key free endpoints)
    const val PREMIUM_EXCHANGERATE_API_KEY: String = ""
    const val PREMIUM_FIXER_API_KEY: String = ""
    const val PREMIUM_TWELVE_DATA_KEY: String = ""

    fun buildPremiumErApiUrlOrNull(): String? =
        PREMIUM_EXCHANGERATE_API_KEY
            .takeIf { it.isNotBlank() }
            ?.let { key -> "https://v6.exchangerate-api.com/v6/$key/latest/USD" }
}
