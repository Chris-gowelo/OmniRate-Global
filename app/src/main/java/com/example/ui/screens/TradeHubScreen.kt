package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AddAlert
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ai.FxIntelligenceUiState
import com.example.data.local.RateAlertEntity
import com.example.data.model.RateFormatters
import com.example.data.model.TradingSessionInfo
import com.example.ui.components.CurrencyPickerSheet
import com.example.ui.components.SearchGroundedBriefCard
import com.example.ui.theme.LocalOmniColors
import com.example.ui.theme.MonoTabularLabel
import com.example.ui.theme.MonoTabularLarge
import com.example.ui.theme.MonoTabularMedium
import com.example.ui.theme.MonoTabularSmall
import com.example.ui.viewmodel.SessionClockUi

private data class ReferenceGuideItem(
    val title: String,
    val badge: String,
    val summary: String,
    val detail: String
)

@Composable
fun TradeHubScreen(
    sessionClock: SessionClockUi,
    alerts: List<RateAlertEntity>,
    triggeredBanners: List<RateAlertEntity>,
    hasNotificationPermission: Boolean,
    initialAlertBase: String,
    initialAlertQuote: String,
    hubIntelligenceState: FxIntelligenceUiState,
    getSpotRate: (String, String) -> Double,
    onPermissionResult: () -> Unit,
    onAddAlert: (String, String, Double, Boolean) -> Unit,
    onRearmAlert: (RateAlertEntity) -> Unit,
    onDeleteAlert: (Long) -> Unit,
    onDismissBanner: (Long) -> Unit,
    onRunBackgroundCheck: () -> Unit,
    onFetchIntelligence: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val omniColors = LocalOmniColors.current
    var showCreateAlertDialog by remember { mutableStateOf(false) }
    var intelligenceQuery by remember { mutableStateOf("USD/MWK Reserve Bank & IMF FX outlook") }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        onPermissionResult()
    }

    val referenceGuides = remember {
        listOf(
            ReferenceGuideItem(
                title = "Mid-Market Rate (Interbank Spot)",
                badge = "BENCHMARK",
                summary = "The true midpoint between global institutional Bid and Ask quotes.",
                detail = "Derived from wholesale Tier-1 liquidity pools (EBS, Refinitiv). Mid-market rates carry 0% retail markup and serve as the neutral benchmark for treasury accounting, cross-border invoicing, and FX spread audits."
            ),
            ReferenceGuideItem(
                title = "Interbank Settlement (T+2 / CLS)",
                badge = "WHOLESALE",
                summary = "Continuous Linked Settlement across central bank clearing corridors.",
                detail = "Major G10 spot trades settle T+2 business days (T+1 for USD/CAD). Central banks publish official daily fixings (ECB 14:15 CET, Fed H.10, SARB, RBM, CBK) used for customs valuation and sovereign reporting."
            ),
            ReferenceGuideItem(
                title = "Commercial Bank & Bureau Settlement",
                badge = "RETAIL DESK",
                summary = "Includes FX spread (1.5%–5.0%), correspondent SWIFT fees, and liquidity buffers.",
                detail = "Commercial wires and cash bureaus widen Bid/Ask spreads to cover settlement risk, local FX reserve requirements, and Nostro/Vostro liquidity. Use the Converter's Spread Simulator to model exact landing costs."
            )
        )
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Institutional Hero Card
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, omniColors.hairlineBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(152.dp)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_trade_hub_banner),
                            contentDescription = "Global FX liquidity network artwork",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            Color(0xE6080D18),
                                            Color(0x99080D18)
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFF10B981).copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = "TRADE & CENTRAL BANK HUB",
                                    style = MonoTabularLabel,
                                    color = Color(0xFF6EE7B7),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }

                            Column {
                                Text(
                                    text = "Global FX Sessions & Rate Alerts",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = Color.White
                                )
                                Text(
                                    text = "Institutional reference context • Developed by tech with gowelo (twg)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFCBD5E1)
                                )
                            }
                        }
                    }
                }
            }

            // Triggered Alert Banners
            if (triggeredBanners.isNotEmpty()) {
                items(triggeredBanners, key = { "banner_${it.id}" }) { banner ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = omniColors.gainContainer,
                        border = BorderStroke(1.5.dp, omniColors.gain),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.NotificationsActive,
                                    contentDescription = null,
                                    tint = omniColors.gain
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Alert Triggered: ${banner.baseCode}/${banner.quoteCode}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = omniColors.gain
                                    )
                                    val dir = if (banner.isAbove) "≥" else "≤"
                                    val hit = banner.triggeredRate?.let { RateFormatters.formatRate(it) } ?: "--"
                                    Text(
                                        text = "Target $dir ${RateFormatters.formatRate(banner.targetRate)} • Reached $hit",
                                        style = MonoTabularLabel,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                            IconButton(onClick = { onDismissBanner(banner.id) }) {
                                Icon(Icons.Filled.Close, contentDescription = "Dismiss alert")
                            }
                        }
                    }
                }
            }

            // 2. Global Forex Session Clock
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = omniColors.cardSurface,
                    border = BorderStroke(1.dp, omniColors.hairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Schedule,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Global Forex Session Clock",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = sessionClock.localTimezoneLabel,
                                style = MonoTabularLabel,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Column {
                                Text(
                                    text = "LOCAL TIME",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = omniColors.textMuted
                                )
                                Text(
                                    text = sessionClock.localTimeText,
                                    style = MonoTabularLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.testTag("local_session_clock")
                                )
                            }
                            Text(
                                text = sessionClock.utcTimeText,
                                style = MonoTabularSmall,
                                color = omniColors.textMuted
                            )
                        }

                        sessionClock.overlapLabel?.let { overlap ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = omniColors.accentCyanContainer.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Public,
                                        contentDescription = null,
                                        tint = omniColors.accentCyan,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = overlap,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = omniColors.accentCyan
                                    )
                                }
                            }
                        }

                        sessionClock.sessions.forEach { session ->
                            SessionStatusRow(session = session)
                        }
                    }
                }
            }

            // 3. Rate Alert Manager + Background Worker Push Notifications
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = omniColors.cardSurface,
                    border = BorderStroke(1.dp, omniColors.hairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Rate Alert Manager",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Background WorkManager service monitors alerts even when closed",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = omniColors.textMuted
                                )
                            }
                            Button(
                                onClick = { showCreateAlertDialog = true },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("create_alert_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AddAlert,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("New Alert", style = MaterialTheme.typography.labelMedium)
                            }
                        }

                        // Notification Permission & Background Worker Bar
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (hasNotificationPermission) omniColors.gainContainer.copy(alpha = 0.45f)
                            else omniColors.warningContainer.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = if (hasNotificationPermission) Icons.Filled.NotificationsActive
                                        else Icons.Filled.NotificationsOff,
                                        contentDescription = null,
                                        tint = if (hasNotificationPermission) omniColors.gain else omniColors.warning,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (hasNotificationPermission) {
                                            "Push Alerts Active (Background Sync)"
                                        } else {
                                            "Enable push notifications for background triggers"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                if (!hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    TextButton(
                                        onClick = {
                                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        },
                                        modifier = Modifier.testTag("request_notification_permission")
                                    ) {
                                        Text("Allow")
                                    }
                                } else {
                                    OutlinedButton(
                                        onClick = onRunBackgroundCheck,
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.testTag("check_alerts_now_button")
                                    ) {
                                        Text("Check Now", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }

                        if (alerts.isEmpty()) {
                            Text(
                                text = "No price alerts configured. Tap \"New Alert\" to monitor USD/MWK, EUR/USD, or any pair.",
                                style = MaterialTheme.typography.bodySmall,
                                color = omniColors.textMuted
                            )
                        } else {
                            alerts.forEach { alert ->
                                AlertRowCard(
                                    alert = alert,
                                    liveRate = getSpotRate(alert.baseCode, alert.quoteCode),
                                    onRearm = { onRearmAlert(alert) },
                                    onDelete = { onDeleteAlert(alert.id) }
                                )
                            }
                        }
                    }
                }
            }

            // 4. Live Central Bank & FX Intelligence (Google Search Grounding)
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = omniColors.cardSurface,
                    border = BorderStroke(1.dp, omniColors.accentCyan.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.TravelExplore,
                                    contentDescription = null,
                                    tint = omniColors.accentCyan,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "Live Central Bank & FX Brief",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Real-time Google Search Grounding via Gemini",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = omniColors.textMuted
                                    )
                                }
                            }
                        }

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val quickTopics = listOf(
                                "USD/MWK Reserve Bank of Malawi rate",
                                "EUR/USD ECB & Fed interest rates",
                                "USD/ZAR SARB repo rate outlook",
                                "Gold XAU spot price macro drivers"
                            )
                            items(quickTopics) { topic ->
                                FilterChip(
                                    selected = intelligenceQuery == topic,
                                    onClick = {
                                        intelligenceQuery = topic
                                        onFetchIntelligence(topic)
                                    },
                                    label = {
                                        Text(
                                            text = topic,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = intelligenceQuery,
                                onValueChange = { intelligenceQuery = it },
                                label = { Text("Ask about any currency or central bank") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("hub_intelligence_input")
                            )
                            Button(
                                onClick = { onFetchIntelligence(intelligenceQuery) },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("hub_intelligence_search_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.TravelExplore,
                                    contentDescription = "Search grounded FX intelligence",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        SearchGroundedBriefCard(state = hubIntelligenceState)
                    }
                }
            }

            // 5. Trade-Weighted & Central Bank Settlement Context
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.AccountBalance,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Trade & Central Bank Reference Guide",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            items(referenceGuides, key = { it.title }) { guide ->
                ExpandableReferenceCard(guide = guide)
            }

            // 5. Institutional Attribution & API Upgrade Note
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = omniColors.cardSurface,
                    border = BorderStroke(1.dp, omniColors.hairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Rate to Rate Global • Offline-First FX Architecture",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Automatic failover across open.er-api.com, fawazahmed0 CDN (incl. XAU/XAG), and Frankfurter ECB feeds with Room SQLite local caching. Upgradeable to ExchangeRate-API Pro, Fixer.io, or Twelve Data in ApiConfig.kt.",
                            style = MaterialTheme.typography.bodySmall,
                            color = omniColors.textMuted
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Developed by tech with gowelo (twg)",
                            style = MonoTabularLabel.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

    if (showCreateAlertDialog) {
        CreateRateAlertDialog(
            initialBase = initialAlertBase,
            initialQuote = initialAlertQuote,
            getSpotRate = getSpotRate,
            onCreate = { base, quote, target, isAbove ->
                onAddAlert(base, quote, target, isAbove)
                showCreateAlertDialog = false
            },
            onDismiss = { showCreateAlertDialog = false }
        )
    }
}

@Composable
private fun SessionStatusRow(session: TradingSessionInfo) {
    val omniColors = LocalOmniColors.current
    val statusColor = if (session.isOpen) omniColors.gain else omniColors.textMuted

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = omniColors.cardElevated,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(statusColor)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "${session.city} — ${session.marketName}",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Local Hours: ${session.localWindowText}",
                            style = MonoTabularLabel,
                            color = omniColors.textMuted
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (session.isOpen) omniColors.gainContainer else omniColors.cardSurface
                ) {
                    Text(
                        text = if (session.isOpen) "OPEN" else "CLOSED",
                        style = MonoTabularLabel.copy(fontWeight = FontWeight.Bold),
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            if (session.isOpen) {
                LinearProgressIndicator(
                    progress = { session.progressFraction },
                    color = omniColors.gain,
                    trackColor = omniColors.hairlineBorder,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
            }

            Text(
                text = session.statusNote,
                style = MaterialTheme.typography.bodySmall,
                color = if (session.isOpen) omniColors.gain else omniColors.textMuted
            )
        }
    }
}

@Composable
private fun AlertRowCard(
    alert: RateAlertEntity,
    liveRate: Double,
    onRearm: () -> Unit,
    onDelete: () -> Unit
) {
    val omniColors = LocalOmniColors.current
    val dirLabel = if (alert.isAbove) "Crosses Above ≥" else "Crosses Below ≤"
    val badgeBg = when {
        alert.isTriggered -> omniColors.gainContainer
        alert.isActive -> omniColors.accentCyanContainer
        else -> omniColors.cardElevated
    }
    val badgeFg = when {
        alert.isTriggered -> omniColors.gain
        alert.isActive -> omniColors.accentCyan
        else -> omniColors.textMuted
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = omniColors.cardElevated,
        border = BorderStroke(1.dp, omniColors.hairlineBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${alert.baseCode}/${alert.quoteCode}",
                        style = MonoTabularMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(shape = RoundedCornerShape(6.dp), color = badgeBg) {
                        Text(
                            text = if (alert.isTriggered) "TRIGGERED" else "ARMED",
                            style = MonoTabularLabel,
                            color = badgeFg,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "$dirLabel ${RateFormatters.formatRate(alert.targetRate)} (Live: ${RateFormatters.formatRate(liveRate)})",
                    style = MonoTabularLabel,
                    color = omniColors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (alert.isTriggered) {
                    IconButton(onClick = onRearm) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Re-arm alert",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = "Delete alert",
                        tint = omniColors.loss
                    )
                }
            }
        }
    }
}

@Composable
private fun ExpandableReferenceCard(guide: ReferenceGuideItem) {
    val omniColors = LocalOmniColors.current
    var expanded by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = omniColors.cardSurface,
        border = BorderStroke(1.dp, omniColors.hairlineBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded }
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = omniColors.accentCyanContainer
                    ) {
                        Text(
                            text = guide.badge,
                            style = MonoTabularLabel,
                            color = omniColors.accentCyan,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = guide.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    tint = omniColors.textMuted
                )
            }

            Text(
                text = guide.summary,
                style = MaterialTheme.typography.bodySmall,
                color = omniColors.textMuted
            )

            AnimatedVisibility(visible = expanded) {
                Text(
                    text = guide.detail,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun CreateRateAlertDialog(
    initialBase: String,
    initialQuote: String,
    getSpotRate: (String, String) -> Double,
    onCreate: (String, String, Double, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var base by remember { mutableStateOf(initialBase) }
    var quote by remember { mutableStateOf(initialQuote) }
    val spot = getSpotRate(base, quote)
    var targetText by remember(base, quote) { mutableStateOf(RateFormatters.formatRate(spot).replace(",", "")) }
    var isAbove by remember { mutableStateOf(true) }
    var pickTarget by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create FX Rate Alert", style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { pickTarget = "BASE" },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Base: $base", style = MonoTabularSmall)
                    }
                    OutlinedButton(
                        onClick = { pickTarget = "QUOTE" },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Quote: $quote", style = MonoTabularSmall)
                    }
                }

                Text(
                    text = "Current Live Spot: ${RateFormatters.formatRate(spot)} $quote",
                    style = MonoTabularLabel,
                    color = MaterialTheme.colorScheme.primary
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = isAbove,
                        onClick = { isAbove = true },
                        label = { Text("Above ≥") }
                    )
                    FilterChip(
                        selected = !isAbove,
                        onClick = { isAbove = false },
                        label = { Text("Below ≤") }
                    )
                }

                OutlinedTextField(
                    value = targetText,
                    onValueChange = { raw -> targetText = raw.filter { it.isDigit() || it == '.' } },
                    label = { Text("Target Rate ($base/$quote)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("alert_target_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val target = targetText.toDoubleOrNull()
                    if (target != null && target > 0.0) {
                        onCreate(base, quote, target, isAbove)
                    }
                },
                enabled = (targetText.toDoubleOrNull() ?: 0.0) > 0.0,
                modifier = Modifier.testTag("confirm_create_alert_button")
            ) {
                Text("Arm Alert")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )

    when (pickTarget) {
        "BASE" -> CurrencyPickerSheet(
            title = "Alert Base Currency",
            selectedCode = base,
            onSelect = { base = it.code },
            onDismiss = { pickTarget = null }
        )
        "QUOTE" -> CurrencyPickerSheet(
            title = "Alert Quote Currency",
            selectedCode = quote,
            onSelect = { quote = it.code },
            onDismiss = { pickTarget = null }
        )
    }
}
