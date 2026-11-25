package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.FxIntelligenceRepository
import com.example.ai.FxIntelligenceUiState
import com.example.data.local.PortfolioHoldingEntity
import com.example.data.local.PreferencesRepository
import com.example.data.local.RateAlertEntity
import com.example.data.local.UserPreferences
import com.example.data.model.CurrencyCatalog
import com.example.data.model.CurrencyInfo
import com.example.data.model.HistoricalSeriesResult
import com.example.data.model.HistoricalTimeframe
import com.example.data.model.MarketCategory
import com.example.data.model.MarketPairQuote
import com.example.data.model.RateFormatters
import com.example.data.model.RateSyncStatus
import com.example.data.model.TradingSessionInfo
import com.example.data.repository.ForexRepository
import com.example.notifications.AlertNotificationHelper
import com.example.worker.RateAlertWorker
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class PinnedComparisonItem(
    val currency: CurrencyInfo,
    val unitRate: Double,
    val convertedAmount: Double
)

data class PortfolioHoldingUi(
    val currency: CurrencyInfo,
    val holdingAmount: Double,
    val valueInBase: Double,
    val unitRateToBase: Double,
    val shareFraction: Float,
    val note: String
)

data class PortfolioSummaryUi(
    val baseCurrency: CurrencyInfo,
    val totalValue: Double,
    val holdings: List<PortfolioHoldingUi>
)

data class SessionClockUi(
    val localTimeText: String = "",
    val utcTimeText: String = "",
    val localTimezoneLabel: String = "",
    val overlapLabel: String? = null,
    val sessions: List<TradingSessionInfo> = emptyList()
)

class OmniRateViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = ForexRepository(application)
    private val prefsRepo = PreferencesRepository(application)
    private val notificationHelper = AlertNotificationHelper(application)
    private val intelligenceRepo = FxIntelligenceRepository()

    private val rawRatesFlow = repository.ratesFlow
    private val prefsFlow = prefsRepo.preferencesFlow

    private val _syncStatus = MutableStateFlow(RateSyncStatus())
    val syncStatus: StateFlow<RateSyncStatus> = _syncStatus.asStateFlow()

    // Bidirectional converter input state
    private val _baseAmountText = MutableStateFlow("1000")
    val baseAmountText: StateFlow<String> = _baseAmountText.asStateFlow()

    private val _quoteAmountText = MutableStateFlow("")
    val quoteAmountText: StateFlow<String> = _quoteAmountText.asStateFlow()

    private val _isEditingQuote = MutableStateFlow(false)

    // Market board filters
    private val _selectedCategory = MutableStateFlow(MarketCategory.WATCHLIST)
    val selectedCategory: StateFlow<MarketCategory> = _selectedCategory.asStateFlow()

    private val _marketSearchQuery = MutableStateFlow("")
    val marketSearchQuery: StateFlow<String> = _marketSearchQuery.asStateFlow()

    // Chart state
    private val _chartTimeframe = MutableStateFlow(HistoricalTimeframe.M1)
    val chartTimeframe: StateFlow<HistoricalTimeframe> = _chartTimeframe.asStateFlow()

    private val _chartSeries = MutableStateFlow<HistoricalSeriesResult?>(null)
    val chartSeries: StateFlow<HistoricalSeriesResult?> = _chartSeries.asStateFlow()

    private val _isChartLoading = MutableStateFlow(false)
    val isChartLoading: StateFlow<Boolean> = _isChartLoading.asStateFlow()

    // Session clock
    private val _sessionClock = MutableStateFlow(buildSessionClockSnapshot())
    val sessionClock: StateFlow<SessionClockUi> = _sessionClock.asStateFlow()

    // Notifications & Alerts
    private val _hasNotificationPermission = MutableStateFlow(notificationHelper.hasNotificationPermission())
    val hasNotificationPermission: StateFlow<Boolean> = _hasNotificationPermission.asStateFlow()

    private val _inAppTriggeredAlerts = MutableStateFlow<List<RateAlertEntity>>(emptyList())
    val inAppTriggeredAlerts: StateFlow<List<RateAlertEntity>> = _inAppTriggeredAlerts.asStateFlow()

    // Google Search Grounded FX Intelligence
    private val _hubIntelligenceState = MutableStateFlow<FxIntelligenceUiState>(FxIntelligenceUiState.Idle)
    val hubIntelligenceState: StateFlow<FxIntelligenceUiState> = _hubIntelligenceState.asStateFlow()

    private val _pairIntelligenceState = MutableStateFlow<FxIntelligenceUiState>(FxIntelligenceUiState.Idle)
    val pairIntelligenceState: StateFlow<FxIntelligenceUiState> = _pairIntelligenceState.asStateFlow()

    // Preferences StateFlow
    val preferences: StateFlow<UserPreferences> = prefsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        UserPreferences()
    )

    val usdRates: StateFlow<Map<String, Double>> = rawRatesFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        CurrencyCatalog.baselineRatesMap()
    )

    val watchlistPairIds: StateFlow<Set<String>> = repository.watchlistFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptySet()
    )

    val pinnedCodes: StateFlow<List<String>> = repository.pinnedComparisonsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        listOf("EUR", "GBP", "MWK", "ZAR", "KES", "NGN")
    )

    val rateAlerts: StateFlow<List<RateAlertEntity>> = repository.rateAlertsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val marketQuotes: StateFlow<List<MarketPairQuote>> = combine(
        usdRates,
        watchlistPairIds,
        _selectedCategory,
        _marketSearchQuery
    ) { rates, watchlist, category, query ->
        val all = repository.buildMarketQuotes(rates, watchlist)
        val byCat = when (category) {
            MarketCategory.WATCHLIST -> all.filter { it.isWatchlisted }
            else -> all.filter { it.category == category }
        }
        val q = query.trim().uppercase()
        if (q.isEmpty()) {
            byCat
        } else {
            all.filter {
                it.pairId.contains(q) || it.description.uppercase().contains(q)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pinnedComparisonItems: StateFlow<List<PinnedComparisonItem>> = combine(
        usdRates,
        preferences,
        pinnedCodes,
        _baseAmountText
    ) { rates, prefs, pins, baseInput ->
        val amount = baseInput.toDoubleOrNull() ?: 0.0
        val effectiveBase = prefs.baseCurrency
        pins.filter { it != effectiveBase }.map { code ->
            val info = CurrencyCatalog.getOrFallback(code)
            val unit = repository.convertRate(1.0, effectiveBase, code, rates)
            val converted = amount * unit * (1.0 - (prefs.spreadPercent / 100.0))
            PinnedComparisonItem(
                currency = info,
                unitRate = unit,
                convertedAmount = converted
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val portfolioSummary: StateFlow<PortfolioSummaryUi> = combine(
        repository.portfolioHoldingsFlow,
        usdRates,
        preferences
    ) { holdings, rates, prefs ->
        val baseInfo = CurrencyCatalog.getOrFallback(prefs.portfolioBaseCurrency)
        val rawItems = holdings.map { h ->
            val cur = CurrencyCatalog.getOrFallback(h.currencyCode)
            val unitRate = repository.convertRate(1.0, h.currencyCode, prefs.portfolioBaseCurrency, rates)
            val valueInBase = h.amount * unitRate
            Triple(cur, h, Pair(unitRate, valueInBase))
        }.sortedByDescending { it.third.second }

        val total = rawItems.sumOf { it.third.second }
        val uiHoldings = rawItems.map { (cur, entity, pair) ->
            val share = if (total > 0.0) (pair.second / total).toFloat().coerceIn(0f, 1f) else 0f
            PortfolioHoldingUi(
                currency = cur,
                holdingAmount = entity.amount,
                valueInBase = pair.second,
                unitRateToBase = pair.first,
                shareFraction = share,
                note = entity.note
            )
        }
        PortfolioSummaryUi(
            baseCurrency = baseInfo,
            totalValue = total,
            holdings = uiHoldings
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        PortfolioSummaryUi(CurrencyCatalog.getOrFallback("USD"), 0.0, emptyList())
    )

    init {
        notificationHelper.ensureChannel()
        RateAlertWorker.schedulePeriodicAlerts(application)

        viewModelScope.launch {
            repository.initialize()
            val initialPrefs = prefsFlow.first()
            val initialRates = rawRatesFlow.first()
            recomputeQuoteText(_baseAmountText.value, initialPrefs, initialRates)
            syncRatesNow()
        }

        // Keep quote amount synced whenever rates/prefs change while editing base
        viewModelScope.launch {
            combine(usdRates, preferences, _baseAmountText) { rates, prefs, baseText ->
                Triple(rates, prefs, baseText)
            }.collect { (rates, prefs, baseText) ->
                if (!_isEditingQuote.value) {
                    recomputeQuoteText(baseText, prefs, rates)
                }
            }
        }

        // Observe Room sync metadata for accurate Offline Mode timestamp display
        viewModelScope.launch {
            repository.syncMetadataFlow.collect { meta ->
                if (meta != null) {
                    val fmt = SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault())
                    _syncStatus.value = _syncStatus.value.copy(
                        providerName = meta.providerName,
                        lastSyncedMillis = meta.lastSyncedMillis,
                        lastSyncedFormatted = fmt.format(Date(meta.lastSyncedMillis))
                    )
                }
            }
        }

        // Load historical chart whenever chart pair, timeframe, or live rates update
        viewModelScope.launch {
            combine(preferences, _chartTimeframe, usdRates) { prefs, tf, rates ->
                Triple(prefs.chartBaseCurrency to prefs.chartQuoteCurrency, tf, rates)
            }.collect { (pair, tf, rates) ->
                loadChartSeries(pair.first, pair.second, tf, rates)
            }
        }

        // 1-second live Forex Session Clock ticker
        viewModelScope.launch {
            while (isActive) {
                _sessionClock.value = buildSessionClockSnapshot()
                delay(1000L)
            }
        }
    }

    fun syncRatesNow() {
        viewModelScope.launch {
            _syncStatus.value = _syncStatus.value.copy(isSyncing = true, errorNote = null)
            val outcome = repository.syncLiveRates(notifyOnAlert = true)
            val fmt = SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault())
            _syncStatus.value = RateSyncStatus(
                isOfflineMode = outcome.isOffline,
                isSyncing = false,
                providerName = outcome.providerName,
                lastSyncedMillis = outcome.syncedAtMillis,
                lastSyncedFormatted = fmt.format(Date(outcome.syncedAtMillis)),
                activeCurrencyCount = usdRates.value.size,
                errorNote = outcome.errorMessage
            )
            if (outcome.triggeredAlerts.isNotEmpty()) {
                _inAppTriggeredAlerts.value =
                    (_inAppTriggeredAlerts.value + outcome.triggeredAlerts).distinctBy { it.id }
            }
        }
    }

    fun toggleDarkMode() {
        viewModelScope.launch {
            prefsRepo.setDarkMode(!preferences.value.isDarkMode)
        }
    }

    // Converter Actions
    fun onBaseAmountChanged(input: String) {
        val sanitized = sanitizeNumericInput(input)
        _isEditingQuote.value = false
        _baseAmountText.value = sanitized
        recomputeQuoteText(sanitized, preferences.value, usdRates.value)
    }

    fun onQuoteAmountChanged(input: String) {
        val sanitized = sanitizeNumericInput(input)
        _isEditingQuote.value = true
        _quoteAmountText.value = sanitized
        val quoteVal = sanitized.toDoubleOrNull()
        if (quoteVal == null) {
            _baseAmountText.value = ""
            return
        }
        val prefs = preferences.value
        val midRate = repository.convertRate(1.0, prefs.baseCurrency, prefs.quoteCurrency, usdRates.value)
        val effectiveRate = midRate * (1.0 - (prefs.spreadPercent / 100.0))
        val baseVal = if (effectiveRate > 0.0) quoteVal / effectiveRate else 0.0
        _baseAmountText.value = formatEditableNumber(baseVal)
    }

    private fun recomputeQuoteText(
        baseText: String,
        prefs: UserPreferences,
        rates: Map<String, Double>
    ) {
        val baseVal = baseText.toDoubleOrNull()
        if (baseVal == null) {
            _quoteAmountText.value = ""
            return
        }
        val midRate = repository.convertRate(1.0, prefs.baseCurrency, prefs.quoteCurrency, rates)
        val effectiveRate = midRate * (1.0 - (prefs.spreadPercent / 100.0))
        _quoteAmountText.value = formatEditableNumber(baseVal * effectiveRate)
    }

    fun swapConverterCurrencies() {
        viewModelScope.launch {
            val prefs = preferences.value
            _isEditingQuote.value = false
            prefsRepo.setConverterPair(prefs.quoteCurrency, prefs.baseCurrency)
        }
    }

    fun setBaseCurrency(code: String) {
        viewModelScope.launch {
            val prefs = preferences.value
            if (code == prefs.quoteCurrency) {
                prefsRepo.setConverterPair(code, prefs.baseCurrency)
            } else {
                prefsRepo.setConverterPair(code, prefs.quoteCurrency)
            }
        }
    }

    fun setQuoteCurrency(code: String) {
        viewModelScope.launch {
            val prefs = preferences.value
            if (code == prefs.baseCurrency) {
                prefsRepo.setConverterPair(prefs.quoteCurrency, code)
            } else {
                prefsRepo.setConverterPair(prefs.baseCurrency, code)
            }
        }
    }

    fun setSpreadPercent(percent: Double) {
        viewModelScope.launch {
            _isEditingQuote.value = false
            prefsRepo.setSpreadPercent(percent)
        }
    }

    fun togglePinnedComparison(code: String) {
        viewModelScope.launch {
            val currentlyPinned = pinnedCodes.value.contains(code.uppercase())
            repository.togglePinnedComparison(code, currentlyPinned)
        }
    }

    // Market Board Actions
    fun selectMarketCategory(category: MarketCategory) {
        _selectedCategory.value = category
    }

    fun onMarketSearchChanged(query: String) {
        _marketSearchQuery.value = query
    }

    fun toggleWatchlist(quote: MarketPairQuote) {
        viewModelScope.launch {
            repository.setWatchlisted(quote.base, quote.quote, !quote.isWatchlisted)
        }
    }

    // Chart Actions
    fun selectChartPair(base: String, quote: String) {
        viewModelScope.launch {
            prefsRepo.setChartPair(base, quote)
        }
    }

    fun selectChartTimeframe(timeframe: HistoricalTimeframe) {
        _chartTimeframe.value = timeframe
    }

    private suspend fun loadChartSeries(
        base: String,
        quote: String,
        timeframe: HistoricalTimeframe,
        rates: Map<String, Double>
    ) {
        _isChartLoading.value = true
        val series = repository.getHistoricalSeries(base, quote, timeframe, rates)
        _chartSeries.value = series
        _isChartLoading.value = false
    }

    // Portfolio Actions
    fun setPortfolioBaseCurrency(code: String) {
        viewModelScope.launch {
            prefsRepo.setPortfolioBaseCurrency(code)
        }
    }

    fun upsertPortfolioHolding(code: String, amount: Double, note: String) {
        viewModelScope.launch {
            repository.upsertPortfolioHolding(code, amount, note)
        }
    }

    fun deletePortfolioHolding(code: String) {
        viewModelScope.launch {
            repository.deletePortfolioHolding(code)
        }
    }

    // Alerts & Notification Permission
    fun refreshNotificationPermission() {
        _hasNotificationPermission.value = notificationHelper.hasNotificationPermission()
    }

    fun addRateAlert(base: String, quote: String, targetRate: Double, isAbove: Boolean) {
        viewModelScope.launch {
            val result = repository.addRateAlert(base, quote, targetRate, isAbove)
            if (result != null && result.isTriggered) {
                _inAppTriggeredAlerts.value =
                    (_inAppTriggeredAlerts.value + result).distinctBy { it.id }
            }
        }
    }

    fun rearmAlert(alert: RateAlertEntity) {
        viewModelScope.launch {
            repository.rearmAlert(alert)
        }
    }

    fun deleteAlert(id: Long) {
        viewModelScope.launch {
            repository.deleteRateAlert(id)
        }
    }

    fun dismissTriggeredAlertBanner(id: Long) {
        _inAppTriggeredAlerts.value = _inAppTriggeredAlerts.value.filterNot { it.id == id }
    }

    fun triggerBackgroundAlertWorkerTest() {
        RateAlertWorker.triggerImmediateCheck(getApplication())
        syncRatesNow()
    }

    fun fetchHubIntelligence(topic: String) {
        val clean = topic.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            _hubIntelligenceState.value = FxIntelligenceUiState.Loading(clean)
            val result = intelligenceRepo.fetchMarketIntelligence(clean)
            _hubIntelligenceState.value = result.fold(
                onSuccess = { FxIntelligenceUiState.Success(it) },
                onFailure = { FxIntelligenceUiState.Error(it.message ?: "Search grounding failed.") }
            )
        }
    }

    fun fetchPairIntelligence(base: String, quote: String) {
        val topic = "$base/$quote exchange rate latest central bank news and macro drivers"
        viewModelScope.launch {
            _pairIntelligenceState.value = FxIntelligenceUiState.Loading("$base/$quote Macro Drivers")
            val result = intelligenceRepo.fetchMarketIntelligence(topic)
            _pairIntelligenceState.value = result.fold(
                onSuccess = { FxIntelligenceUiState.Success(it) },
                onFailure = { FxIntelligenceUiState.Error(it.message ?: "Search grounding failed.") }
            )
        }
    }

    fun getMidRate(base: String, quote: String): Double {
        return repository.convertRate(1.0, base, quote, usdRates.value)
    }

    private fun sanitizeNumericInput(raw: String): String {
        var seenDot = false
        return buildString {
            for (ch in raw) {
                if (ch.isDigit()) append(ch)
                else if (ch == '.' && !seenDot) {
                    seenDot = true
                    append(ch)
                }
            }
        }
    }

    private fun formatEditableNumber(value: Double): String {
        val symbols = DecimalFormatSymbols(Locale.US)
        val pattern = when {
            value >= 100.0 -> "0.00"
            value >= 1.0 -> "0.0000"
            else -> "0.000000"
        }
        return DecimalFormat(pattern, symbols).format(value)
    }

    private fun buildSessionClockSnapshot(): SessionClockUi {
        val now = Calendar.getInstance()
        val localFmt = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
        val utcFmt = SimpleDateFormat("HH:mm:ss 'UTC'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val tz = TimeZone.getDefault()
        val tzShort = tz.getDisplayName(tz.inDaylightTime(now.time), TimeZone.SHORT)

        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        val dayOfWeek = utcCal.get(Calendar.DAY_OF_WEEK)
        val isWeekend = dayOfWeek == Calendar.SATURDAY ||
            (dayOfWeek == Calendar.FRIDAY && utcCal.get(Calendar.HOUR_OF_DAY) >= 22) ||
            (dayOfWeek == Calendar.SUNDAY && utcCal.get(Calendar.HOUR_OF_DAY) < 22)

        val utcMinutes = utcCal.get(Calendar.HOUR_OF_DAY) * 60 + utcCal.get(Calendar.MINUTE)

        val sessionDefs = listOf(
            Triple("Sydney", "ASX / Oceania Desk", 22 to 7),
            Triple("Tokyo", "TSE / Asian Liquidity", 0 to 9),
            Triple("London", "LSE / European Bench", 8 to 17),
            Triple("New York", "NYSE / Americas Close", 13 to 22)
        )

        val sessions = sessionDefs.map { (city, market, hours) ->
            val (openH, closeH) = hours
            val openMin = openH * 60
            val closeMin = closeH * 60
            val durationMin = if (closeMin > openMin) closeMin - openMin else (1440 - openMin) + closeMin

            val elapsed = if (closeMin > openMin) {
                if (utcMinutes in openMin until closeMin) utcMinutes - openMin else -1
            } else {
                when {
                    utcMinutes >= openMin -> utcMinutes - openMin
                    utcMinutes < closeMin -> (1440 - openMin) + utcMinutes
                    else -> -1
                }
            }

            val isOpen = !isWeekend && elapsed >= 0
            val progress = if (isOpen) (elapsed.toFloat() / durationMin.toFloat()).coerceIn(0f, 1f) else 0f

            val localWindow = formatUtcRangeInLocal(openH, closeH)
            val statusNote = when {
                isWeekend -> "Weekend Closure"
                isOpen -> {
                    val minsLeft = (durationMin - elapsed).coerceAtLeast(0)
                    val hLeft = minsLeft / 60
                    val mLeft = minsLeft % 60
                    "Active • Closes in ${hLeft}h ${mLeft}m"
                }
                else -> "Closed • Opens at ${localWindow.substringBefore(" –")}"
            }

            TradingSessionInfo(
                city = city,
                marketName = market,
                openHourUtc = openH,
                closeHourUtc = closeH,
                localWindowText = localWindow,
                isOpen = isOpen,
                progressFraction = progress,
                statusNote = statusNote
            )
        }

        val londonOpen = sessions.find { it.city == "London" }?.isOpen == true
        val nyOpen = sessions.find { it.city == "New York" }?.isOpen == true
        val tokyoOpen = sessions.find { it.city == "Tokyo" }?.isOpen == true
        val sydneyOpen = sessions.find { it.city == "Sydney" }?.isOpen == true

        val overlap = when {
            isWeekend -> "Global Interbank FX Weekend Pause"
            londonOpen && nyOpen -> "Peak Liquidity: London + New York Overlap"
            tokyoOpen && londonOpen -> "Asian–European Transition Overlap"
            sydneyOpen && tokyoOpen -> "Asia-Pacific Session Overlap"
            else -> null
        }

        return SessionClockUi(
            localTimeText = localFmt.format(now.time),
            utcTimeText = utcFmt.format(now.time),
            localTimezoneLabel = tzShort,
            overlapLabel = overlap,
            sessions = sessions
        )
    }

    private fun formatUtcRangeInLocal(openUtcHour: Int, closeUtcHour: Int): String {
        val localFmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        val openCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(Calendar.HOUR_OF_DAY, openUtcHour)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
        }
        val closeCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(Calendar.HOUR_OF_DAY, closeUtcHour)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
        }
        return "${localFmt.format(openCal.time)} – ${localFmt.format(closeCal.time)}"
    }
}
