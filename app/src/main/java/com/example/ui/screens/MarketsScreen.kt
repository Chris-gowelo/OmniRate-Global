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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CurrencyCatalog
import com.example.data.model.MarketCategory
import com.example.data.model.MarketPairQuote
import com.example.data.model.RateFormatters
import com.example.ui.components.SparklineCanvas
import com.example.ui.theme.LocalOmniColors
import com.example.ui.theme.MonoTabularLabel
import com.example.ui.theme.MonoTabularMedium
import com.example.ui.theme.MonoTabularSmall

@Composable
fun MarketsScreen(
    selectedCategory: MarketCategory,
    searchQuery: String,
    quotes: List<MarketPairQuote>,
    onSelectCategory: (MarketCategory) -> Unit,
    onSearchChange: (String) -> Unit,
    onToggleWatchlist: (MarketPairQuote) -> Unit,
    onOpenChart: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val omniColors = LocalOmniColors.current

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Live FX Market Board",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        placeholder = { Text("Filter pairs (e.g. USD/MWK, XAU, EUR)") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchChange("") }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Clear filter")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("market_search_input")
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(MarketCategory.entries) { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { onSelectCategory(cat) },
                                label = { Text(cat.label, style = MaterialTheme.typography.labelMedium) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                modifier = Modifier.testTag("market_tab_${cat.name}")
                            )
                        }
                    }
                }
            }

            if (quotes.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = omniColors.cardSurface,
                        border = BorderStroke(1.dp, omniColors.hairlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.StarBorder,
                                contentDescription = null,
                                tint = omniColors.textMuted,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = if (selectedCategory == MarketCategory.WATCHLIST && searchQuery.isBlank()) {
                                    "Your Watchlist is empty"
                                } else {
                                    "No matching pairs found"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Tap the star icon on any Majors, Minors, Exotics, or Commodities pair to pin it here.",
                                style = MaterialTheme.typography.bodySmall,
                                color = omniColors.textMuted,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(quotes, key = { it.pairId }) { quote ->
                    MarketQuoteCard(
                        quote = quote,
                        onToggleWatchlist = { onToggleWatchlist(quote) },
                        onClick = { onOpenChart(quote.base, quote.quote) }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun MarketQuoteCard(
    quote: MarketPairQuote,
    onToggleWatchlist: () -> Unit,
    onClick: () -> Unit
) {
    val omniColors = LocalOmniColors.current
    val baseInfo = CurrencyCatalog.getOrFallback(quote.base)
    val quoteInfo = CurrencyCatalog.getOrFallback(quote.quote)
    val isUp = quote.changePercent24h >= 0.0
    val deltaColor = if (isUp) omniColors.gain else omniColors.loss
    val deltaBg = if (isUp) omniColors.gainContainer else omniColors.lossContainer

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = omniColors.cardSurface,
        border = BorderStroke(1.dp, omniColors.hairlineBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("market_pair_${quote.pairId}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(text = "${baseInfo.flag}${quoteInfo.flag}", fontSize = 18.sp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = quote.pairId,
                                style = MonoTabularMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = omniColors.cardElevated
                            ) {
                                Text(
                                    text = quote.category.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = omniColors.textMuted,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = quote.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = omniColors.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Sparkline + Change %
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SparklineCanvas(
                        values = quote.sparkline,
                        lineColor = deltaColor,
                        modifier = Modifier
                            .width(64.dp)
                            .height(28.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                        onClick = onToggleWatchlist,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("star_${quote.pairId}")
                    ) {
                        Icon(
                            imageVector = if (quote.isWatchlisted) Icons.Filled.Star else Icons.Outlined.StarBorder,
                            contentDescription = if (quote.isWatchlisted) "Remove from Watchlist" else "Add to Watchlist",
                            tint = if (quote.isWatchlisted) omniColors.warning else omniColors.textMuted
                        )
                    }
                }
            }

            HorizontalDivider(color = omniColors.hairlineBorder)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "MID-MARKET",
                        style = MaterialTheme.typography.labelSmall,
                        color = omniColors.textMuted
                    )
                    Text(
                        text = RateFormatters.formatRate(quote.midRate),
                        style = MonoTabularMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "BID / ASK",
                        style = MaterialTheme.typography.labelSmall,
                        color = omniColors.textMuted
                    )
                    Text(
                        text = "${RateFormatters.formatRate(quote.bidRate)} / ${RateFormatters.formatRate(quote.askRate)}",
                        style = MonoTabularLabel,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = deltaBg.copy(alpha = 0.65f)
                ) {
                    Text(
                        text = RateFormatters.formatPercent(quote.changePercent24h),
                        style = MonoTabularSmall.copy(fontWeight = FontWeight.Bold),
                        color = deltaColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "24H Low: ${RateFormatters.formatRate(quote.low24h)}",
                    style = MonoTabularLabel,
                    color = omniColors.textMuted
                )
                Text(
                    text = "24H High: ${RateFormatters.formatRate(quote.high24h)}",
                    style = MonoTabularLabel,
                    color = omniColors.textMuted
                )
            }
        }
    }
}
