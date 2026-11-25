package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.FxIntelligenceUiState
import com.example.data.model.CurrencyCatalog
import com.example.data.model.HistoricalPoint
import com.example.data.model.HistoricalSeriesResult
import com.example.data.model.HistoricalTimeframe
import com.example.data.model.RateFormatters
import com.example.ui.components.CurrencyPickerSheet
import com.example.ui.components.InteractiveHistoryChart
import com.example.ui.components.SearchGroundedBriefCard
import com.example.ui.theme.LocalOmniColors
import com.example.ui.theme.MonoTabularLabel
import com.example.ui.theme.MonoTabularLarge
import com.example.ui.theme.MonoTabularMedium
import com.example.ui.theme.MonoTabularSmall

private enum class ChartPickerTarget { BASE, QUOTE }

@Composable
fun ChartsScreen(
    chartBase: String,
    chartQuote: String,
    liveSpotRate: Double,
    timeframe: HistoricalTimeframe,
    series: HistoricalSeriesResult?,
    isLoading: Boolean,
    pairIntelligenceState: FxIntelligenceUiState,
    onSelectPair: (String, String) -> Unit,
    onSelectTimeframe: (HistoricalTimeframe) -> Unit,
    onQuickSetAlert: (String, String, Double) -> Unit,
    onFetchPairIntelligence: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val omniColors = LocalOmniColors.current
    var pickerTarget by remember { mutableStateOf<ChartPickerTarget?>(null) }
    var scrubbedPoint by remember { mutableStateOf<HistoricalPoint?>(null) }

    val baseInfo = CurrencyCatalog.getOrFallback(chartBase)
    val quoteInfo = CurrencyCatalog.getOrFallback(chartQuote)
    val displayedRate = scrubbedPoint?.rate ?: liveSpotRate
    val deltaPct = series?.changePercent ?: 0.0
    val isPositive = deltaPct >= 0.0
    val deltaColor = if (isPositive) omniColors.gain else omniColors.loss
    val deltaBg = if (isPositive) omniColors.gainContainer else omniColors.lossContainer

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
            // Pair Selector Bar
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = omniColors.cardSurface,
                    border = BorderStroke(1.dp, omniColors.hairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = omniColors.cardElevated,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { pickerTarget = ChartPickerTarget.BASE }
                                .minimumInteractiveComponentSize()
                                .testTag("chart_base_selector")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text(text = baseInfo.flag, fontSize = 18.sp)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = baseInfo.code,
                                    style = MonoTabularMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        IconButton(
                            onClick = { onSelectPair(chartQuote, chartBase) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("chart_swap_pair")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SwapHoriz,
                                contentDescription = "Invert pair",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = omniColors.cardElevated,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { pickerTarget = ChartPickerTarget.QUOTE }
                                .minimumInteractiveComponentSize()
                                .testTag("chart_quote_selector")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text(text = quoteInfo.flag, fontSize = 18.sp)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = quoteInfo.code,
                                    style = MonoTabularMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // Headline Rate + Timeframes + Interactive Canvas Chart
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = omniColors.cardSurface,
                    border = BorderStroke(1.dp, omniColors.hairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column {
                                Text(
                                    text = "${baseInfo.code}/${quoteInfo.code} • ${scrubbedPoint?.label ?: timeframe.label}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = omniColors.textMuted
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = RateFormatters.formatRate(displayedRate),
                                    style = MonoTabularLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = deltaBg.copy(alpha = 0.65f)
                            ) {
                                Text(
                                    text = RateFormatters.formatPercent(deltaPct),
                                    style = MonoTabularSmall.copy(fontWeight = FontWeight.Bold),
                                    color = deltaColor,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }

                        // Timeframe Chips
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(HistoricalTimeframe.entries) { tf ->
                                FilterChip(
                                    selected = timeframe == tf,
                                    onClick = { onSelectTimeframe(tf) },
                                    label = { Text(tf.label, style = MonoTabularLabel) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    ),
                                    modifier = Modifier.testTag("chart_tf_${tf.name}")
                                )
                            }
                        }

                        if (isLoading && series == null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(220.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        } else if (series != null) {
                            InteractiveHistoryChart(
                                points = series.points,
                                isPositive = isPositive,
                                quoteCode = quoteInfo.code,
                                onScrubPointChanged = { scrubbedPoint = it }
                            )

                            Text(
                                text = "Feed: ${series.sourceLabel}",
                                style = MonoTabularLabel,
                                color = omniColors.textMuted
                            )
                        }
                    }
                }
            }

            // Period Statistics Card
            if (series != null) {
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
                            Text(
                                text = "${timeframe.label} Period Analytics",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                StatTile(
                                    label = "Period High",
                                    value = RateFormatters.formatRate(series.high),
                                    accent = omniColors.gain,
                                    modifier = Modifier.weight(1f)
                                )
                                StatTile(
                                    label = "Period Low",
                                    value = RateFormatters.formatRate(series.low),
                                    accent = omniColors.loss,
                                    modifier = Modifier.weight(1f)
                                )
                                StatTile(
                                    label = "Period Avg",
                                    value = RateFormatters.formatRate(series.average),
                                    accent = omniColors.accentCyan,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            FilledTonalButton(
                                onClick = { onQuickSetAlert(baseInfo.code, quoteInfo.code, liveSpotRate) },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("chart_set_alert_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.NotificationsActive,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Set Target Rate Alert for ${baseInfo.code}/${quoteInfo.code}")
                            }

                            OutlinedButton(
                                onClick = { onFetchPairIntelligence(baseInfo.code, quoteInfo.code) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("chart_search_drivers_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.TravelExplore,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Live Macro Drivers (Google Search)")
                            }

                            SearchGroundedBriefCard(state = pairIntelligenceState)
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

    when (pickerTarget) {
        ChartPickerTarget.BASE -> {
            CurrencyPickerSheet(
                title = "Chart Base Currency",
                selectedCode = chartBase,
                onSelect = { onSelectPair(it.code, chartQuote) },
                onDismiss = { pickerTarget = null }
            )
        }
        ChartPickerTarget.QUOTE -> {
            CurrencyPickerSheet(
                title = "Chart Quote Currency",
                selectedCode = chartQuote,
                onSelect = { onSelectPair(chartBase, it.code) },
                onDismiss = { pickerTarget = null }
            )
        }
        null -> Unit
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    val omniColors = LocalOmniColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = omniColors.cardElevated,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = omniColors.textMuted
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MonoTabularSmall.copy(fontWeight = FontWeight.Bold),
                color = accent
            )
        }
    }
}
