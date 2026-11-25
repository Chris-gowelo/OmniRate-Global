package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.UserPreferences
import com.example.data.model.CurrencyCatalog
import com.example.data.model.RateFormatters
import com.example.data.model.SpreadPreset
import com.example.ui.components.CurrencyPickerSheet
import com.example.ui.theme.LocalOmniColors
import com.example.ui.theme.MonoTabularLabel
import com.example.ui.theme.MonoTabularLarge
import com.example.ui.theme.MonoTabularMedium
import com.example.ui.theme.MonoTabularSmall
import com.example.ui.viewmodel.PinnedComparisonItem
import java.util.Locale

private enum class ConverterPickerTarget { BASE, QUOTE, PINNED }

@Composable
fun ConverterScreen(
    preferences: UserPreferences,
    baseAmountText: String,
    quoteAmountText: String,
    midRate: Double,
    pinnedItems: List<PinnedComparisonItem>,
    pinnedCodes: Set<String>,
    onBaseAmountChange: (String) -> Unit,
    onQuoteAmountChange: (String) -> Unit,
    onSwapCurrencies: () -> Unit,
    onSelectBaseCurrency: (String) -> Unit,
    onSelectQuoteCurrency: (String) -> Unit,
    onSpreadChange: (Double) -> Unit,
    onTogglePinnedCurrency: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val omniColors = LocalOmniColors.current
    val clipboard = LocalClipboardManager.current
    var pickerTarget by remember { mutableStateOf<ConverterPickerTarget?>(null) }
    var swapRotation by remember { mutableStateOf(0f) }
    val animatedSwapRot by animateFloatAsState(targetValue = swapRotation, label = "swapAnim")

    val baseInfo = CurrencyCatalog.getOrFallback(preferences.baseCurrency)
    val quoteInfo = CurrencyCatalog.getOrFallback(preferences.quoteCurrency)
    val spreadFraction = preferences.spreadPercent / 100.0
    val buyRate = midRate * (1.0 + spreadFraction)
    val sellRate = midRate * (1.0 - spreadFraction)
    val baseNumeric = baseAmountText.toDoubleOrNull() ?: 0.0
    val spreadCostQuote = baseNumeric * midRate * spreadFraction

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
            // 1. Bidirectional Converter Card Pair
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Multi-Currency Converter",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "1 ${baseInfo.code} = ${RateFormatters.formatRate(sellRate)} ${quoteInfo.code}",
                            style = MonoTabularSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    // Quick amount presets
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf("100", "1000", "5000", "25000")) { preset ->
                            FilterChip(
                                selected = baseAmountText == preset,
                                onClick = { onBaseAmountChange(preset) },
                                label = {
                                    Text(
                                        text = "${baseInfo.symbol} $preset",
                                        style = MonoTabularLabel
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                    }

                    // Base (From) Card
                    CurrencyInputCard(
                        label = "YOU SEND (BASE)",
                        currency = baseInfo,
                        amountText = baseAmountText,
                        onAmountChange = onBaseAmountChange,
                        onPickCurrency = { pickerTarget = ConverterPickerTarget.BASE },
                        onCopy = {
                            clipboard.setText(AnnotatedString("$baseAmountText ${baseInfo.code}"))
                            onShowMessage("Copied $baseAmountText ${baseInfo.code}")
                        },
                        testTagPrefix = "base"
                    )

                    // Swap Divider Button
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        FilledTonalIconButton(
                            onClick = {
                                swapRotation += 180f
                                onSwapCurrencies()
                            },
                            shape = CircleShape,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("swap_currencies_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SwapVert,
                                contentDescription = "Swap base and target currencies",
                                modifier = Modifier.rotate(animatedSwapRot)
                            )
                        }
                    }

                    // Target (To) Card
                    CurrencyInputCard(
                        label = if (preferences.spreadPercent > 0.0) {
                            "RECIPIENT RECEIVES (AFTER ${String.format(Locale.US, "%.2f", preferences.spreadPercent)}% SPREAD)"
                        } else {
                            "RECIPIENT RECEIVES (MID-MARKET)"
                        },
                        currency = quoteInfo,
                        amountText = quoteAmountText,
                        onAmountChange = onQuoteAmountChange,
                        onPickCurrency = { pickerTarget = ConverterPickerTarget.QUOTE },
                        onCopy = {
                            clipboard.setText(AnnotatedString("$quoteAmountText ${quoteInfo.code}"))
                            onShowMessage("Copied $quoteAmountText ${quoteInfo.code}")
                        },
                        highlightBorder = true,
                        testTagPrefix = "quote"
                    )
                }
            }

            // 2. Bank / Bureau Spread Simulator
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
                                    imageVector = Icons.Filled.Tune,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Bank / Bureau Spread Simulator",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (preferences.spreadPercent == 0.0) omniColors.gainContainer
                                else omniColors.warningContainer
                            ) {
                                Text(
                                    text = "${String.format(Locale.US, "%.2f", preferences.spreadPercent)}%",
                                    style = MonoTabularSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (preferences.spreadPercent == 0.0) omniColors.gain
                                    else omniColors.warning,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(SpreadPreset.entries) { preset ->
                                val selected = kotlin.math.abs(preferences.spreadPercent - preset.percent) < 0.05
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSpreadChange(preset.percent) },
                                    label = {
                                        Text(
                                            text = "${preset.label} (${preset.percent}%)",
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                )
                            }
                        }

                        Slider(
                            value = preferences.spreadPercent.toFloat(),
                            onValueChange = { onSpreadChange((it * 20).toInt() / 20.0) },
                            valueRange = 0f..8f,
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.secondary,
                                activeTrackColor = MaterialTheme.colorScheme.secondary
                            ),
                            modifier = Modifier.testTag("spread_slider")
                        )

                        HorizontalDivider(color = omniColors.hairlineBorder)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            SpreadMetricColumn(
                                label = "Mid-Market",
                                value = RateFormatters.formatRate(midRate),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            SpreadMetricColumn(
                                label = "Bureau Buy (Ask)",
                                value = RateFormatters.formatRate(buyRate),
                                color = omniColors.accentCyan
                            )
                            SpreadMetricColumn(
                                label = "Bureau Sell (Bid)",
                                value = RateFormatters.formatRate(sellRate),
                                color = if (preferences.spreadPercent > 0.0) omniColors.warning else omniColors.gain
                            )
                        }

                        if (preferences.spreadPercent > 0.0 && baseNumeric > 0.0) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = omniColors.warningContainer.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Estimated FX Markup Cost: ${RateFormatters.formatAmount(spreadCostQuote)} ${quoteInfo.code} vs. Interbank Mid-Market",
                                    style = MonoTabularLabel,
                                    color = omniColors.warning,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 3. Multi-Currency Pinned Comparison Board
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Multi-Currency Comparison",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${RateFormatters.formatAmount(baseNumeric)} ${baseInfo.code} across ${pinnedItems.size} pinned currencies",
                            style = MaterialTheme.typography.bodySmall,
                            color = omniColors.textMuted
                        )
                    }
                    OutlinedButton(
                        onClick = { pickerTarget = ConverterPickerTarget.PINNED },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("manage_pinned_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Pin", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            items(pinnedItems, key = { it.currency.code }) { item ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = omniColors.cardSurface,
                    border = BorderStroke(1.dp, omniColors.hairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(text = item.currency.flag, fontSize = 22.sp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = item.currency.code,
                                    style = MonoTabularMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "1 ${baseInfo.code} = ${RateFormatters.formatRate(item.unitRate)} ${item.currency.code}",
                                    style = MonoTabularLabel,
                                    color = omniColors.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = RateFormatters.formatAmount(item.convertedAmount),
                                    style = MonoTabularMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = item.currency.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = omniColors.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            IconButton(
                                onClick = {
                                    val formatted = "${RateFormatters.formatAmount(item.convertedAmount)} ${item.currency.code}"
                                    clipboard.setText(AnnotatedString(formatted))
                                    onShowMessage("Copied $formatted")
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("copy_${item.currency.code}")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = "Copy ${item.currency.code} conversion",
                                    tint = omniColors.textMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

    when (pickerTarget) {
        ConverterPickerTarget.BASE -> {
            CurrencyPickerSheet(
                title = "Select Base Currency",
                selectedCode = preferences.baseCurrency,
                onSelect = { onSelectBaseCurrency(it.code) },
                onDismiss = { pickerTarget = null }
            )
        }
        ConverterPickerTarget.QUOTE -> {
            CurrencyPickerSheet(
                title = "Select Target Currency",
                selectedCode = preferences.quoteCurrency,
                onSelect = { onSelectQuoteCurrency(it.code) },
                onDismiss = { pickerTarget = null }
            )
        }
        ConverterPickerTarget.PINNED -> {
            CurrencyPickerSheet(
                title = "Pin Comparison Currencies",
                pinnedCodes = pinnedCodes,
                isMultiPinMode = true,
                onSelect = { onTogglePinnedCurrency(it.code) },
                onDismiss = { pickerTarget = null }
            )
        }
        null -> Unit
    }
}

@Composable
private fun CurrencyInputCard(
    label: String,
    currency: com.example.data.model.CurrencyInfo,
    amountText: String,
    onAmountChange: (String) -> Unit,
    onPickCurrency: () -> Unit,
    onCopy: () -> Unit,
    highlightBorder: Boolean = false,
    testTagPrefix: String
) {
    val omniColors = LocalOmniColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = omniColors.cardSurface,
        border = BorderStroke(
            width = if (highlightBorder) 1.5.dp else 1.dp,
            color = if (highlightBorder) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
            else omniColors.hairlineBorder
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = omniColors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onCopy,
                    modifier = Modifier
                        .size(32.dp)
                        .testTag("${testTagPrefix}_copy_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.ContentCopy,
                        contentDescription = "Copy $label",
                        tint = omniColors.textMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = omniColors.cardElevated,
                    border = BorderStroke(1.dp, omniColors.hairlineBorder),
                    modifier = Modifier
                        .clickable(onClick = onPickCurrency)
                        .minimumInteractiveComponentSize()
                        .testTag("${testTagPrefix}_currency_selector")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = currency.flag, fontSize = 22.sp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = currency.code,
                                style = MonoTabularMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = currency.symbol,
                                style = MaterialTheme.typography.labelSmall,
                                color = omniColors.textMuted
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Filled.KeyboardArrowDown,
                            contentDescription = "Choose currency",
                            tint = omniColors.textMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                BasicTextField(
                    value = amountText,
                    onValueChange = onAmountChange,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = MonoTabularLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.End
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("${testTagPrefix}_amount_input"),
                    decorationBox = { innerTextField ->
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            if (amountText.isEmpty()) {
                                Text(
                                    text = "0.00",
                                    style = MonoTabularLarge,
                                    color = omniColors.textMuted.copy(alpha = 0.5f),
                                    textAlign = TextAlign.End
                                )
                            }
                            innerTextField()
                        }
                    }
                )
            }

            Text(
                text = currency.name,
                style = MaterialTheme.typography.bodySmall,
                color = omniColors.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SpreadMetricColumn(
    label: String,
    value: String,
    color: androidx.compose.ui.graphics.Color
) {
    val omniColors = LocalOmniColors.current
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = omniColors.textMuted
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MonoTabularSmall.copy(fontWeight = FontWeight.Bold),
            color = color
        )
    }
}
