package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CurrencyCatalog
import com.example.data.model.RateFormatters
import com.example.data.model.RateSyncStatus
import com.example.export.PortfolioExporter
import com.example.ui.components.CurrencyPickerSheet
import com.example.ui.theme.LocalOmniColors
import com.example.ui.theme.MonoTabularLabel
import com.example.ui.theme.MonoTabularLarge
import com.example.ui.theme.MonoTabularMedium
import com.example.ui.theme.MonoTabularSmall
import com.example.ui.viewmodel.PortfolioHoldingUi
import com.example.ui.viewmodel.PortfolioSummaryUi
import java.util.Locale

@Composable
fun PortfolioScreen(
    summary: PortfolioSummaryUi,
    syncStatus: RateSyncStatus,
    onSelectBaseCurrency: (String) -> Unit,
    onUpsertHolding: (String, Double, String) -> Unit,
    onDeleteHolding: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val omniColors = LocalOmniColors.current
    val context = LocalContext.current
    var showBasePicker by remember { mutableStateOf(false) }
    var showAddEditDialog by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var editingHolding by remember { mutableStateOf<PortfolioHoldingUi?>(null) }

    val saveCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    PortfolioExporter.writeCsv(out, summary, syncStatus)
                }
            }.onSuccess {
                onShowMessage("Portfolio CSV exported")
            }.onFailure { err ->
                onShowMessage("CSV export failed: ${err.localizedMessage ?: "Error"}")
            }
        }
    }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    PortfolioExporter.writePdf(out, summary, syncStatus)
                }
            }.onSuccess {
                onShowMessage("Portfolio PDF statement saved")
            }.onFailure { err ->
                onShowMessage("PDF export failed: ${err.localizedMessage ?: "Error"}")
            }
        }
    }

    val allocationPalette = listOf(
        omniColors.gain,
        omniColors.accentCyan,
        omniColors.warning,
        MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
        MaterialTheme.colorScheme.secondary.copy(alpha = 0.7f)
    )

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
            // Header & Preferred Base Selector
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "FX Treasury Portfolio",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Aggregated across local cached & live FX rates",
                            style = MaterialTheme.typography.bodySmall,
                            color = omniColors.textMuted
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = omniColors.cardSurface,
                        border = BorderStroke(1.dp, omniColors.hairlineBorder),
                        modifier = Modifier
                            .clickable { showBasePicker = true }
                            .minimumInteractiveComponentSize()
                            .testTag("portfolio_base_selector")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = summary.baseCurrency.flag, fontSize = 18.sp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = summary.baseCurrency.code,
                                style = MonoTabularSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Icon(
                                imageVector = Icons.Filled.KeyboardArrowDown,
                                contentDescription = "Change portfolio base currency",
                                tint = omniColors.textMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            // Total Valuation Hero Card
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = omniColors.cardSurface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "TOTAL PORTFOLIO VALUE (${summary.baseCurrency.code})",
                                style = MaterialTheme.typography.labelSmall,
                                color = omniColors.textMuted
                            )
                            Text(
                                text = "${summary.holdings.size} Positions",
                                style = MonoTabularLabel,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Text(
                            text = "${summary.baseCurrency.symbol} ${RateFormatters.formatAmount(summary.totalValue)}",
                            style = MonoTabularLarge.copy(fontSize = 30.sp),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.testTag("portfolio_total_value")
                        )

                        // Visual Allocation Stacked Bar
                        if (summary.holdings.isNotEmpty() && summary.totalValue > 0.0) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(10.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(omniColors.cardElevated),
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    summary.holdings.take(5).forEachIndexed { idx, holding ->
                                        val weight = holding.shareFraction.coerceAtLeast(0.02f)
                                        Box(
                                            modifier = Modifier
                                                .weight(weight)
                                                .fillMaxHeight()
                                                .background(allocationPalette[idx % allocationPalette.size])
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    summary.holdings.take(4).forEachIndexed { idx, h ->
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(allocationPalette[idx % allocationPalette.size])
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "${h.currency.code} ${String.format(Locale.US, "%.0f", h.shareFraction * 100f)}%",
                                                style = MonoTabularLabel,
                                                color = omniColors.textMuted
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Valued at ${syncStatus.lastSyncedFormatted}",
                                style = MonoTabularLabel,
                                color = omniColors.textMuted
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { showExportDialog = true },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("export_portfolio_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Download,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Export", style = MaterialTheme.typography.labelMedium)
                                }

                                Button(
                                    onClick = {
                                        editingHolding = null
                                        showAddEditDialog = true
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("add_holding_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Add", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }

            // Holdings List or Inviting Empty State
            if (summary.holdings.isEmpty()) {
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
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AccountBalanceWallet,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(40.dp)
                            )
                            Text(
                                text = "Track Your Multi-Currency Holdings",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Enter balances you hold in USD, MWK, EUR, ZAR, KES, Gold (XAU), or any of 165+ currencies to see real-time aggregated value in ${summary.baseCurrency.code}.",
                                style = MaterialTheme.typography.bodySmall,
                                color = omniColors.textMuted,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                itemsIndexed(summary.holdings, key = { _, item -> item.currency.code }) { idx, holding ->
                    val dotColor = allocationPalette[idx % allocationPalette.size]
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = omniColors.cardSurface,
                        border = BorderStroke(1.dp, omniColors.hairlineBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("holding_card_${holding.currency.code}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(4.dp)
                                        .height(42.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(dotColor)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(text = holding.currency.flag, fontSize = 24.sp)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "${RateFormatters.formatAmount(holding.holdingAmount)} ${holding.currency.code}",
                                            style = MonoTabularMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    val sub = if (holding.note.isNotBlank()) {
                                        "${holding.note} • ${String.format(Locale.US, "%.1f", holding.shareFraction * 100f)}%"
                                    } else {
                                        "1 ${holding.currency.code} = ${RateFormatters.formatRate(holding.unitRateToBase)} ${summary.baseCurrency.code}"
                                    }
                                    Text(
                                        text = sub,
                                        style = MonoTabularLabel,
                                        color = omniColors.textMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "${summary.baseCurrency.symbol} ${RateFormatters.formatAmount(holding.valueInBase)}",
                                    style = MonoTabularSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Row {
                                    IconButton(
                                        onClick = {
                                            editingHolding = holding
                                            showAddEditDialog = true
                                        },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Edit,
                                            contentDescription = "Edit ${holding.currency.code} holding",
                                            tint = omniColors.textMuted,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteHolding(holding.currency.code) },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.DeleteOutline,
                                            contentDescription = "Remove ${holding.currency.code} holding",
                                            tint = omniColors.loss,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

    if (showBasePicker) {
        CurrencyPickerSheet(
            title = "Portfolio Base Currency",
            selectedCode = summary.baseCurrency.code,
            onSelect = { onSelectBaseCurrency(it.code) },
            onDismiss = { showBasePicker = false }
        )
    }

    if (showAddEditDialog) {
        AddEditHoldingDialog(
            initialHolding = editingHolding,
            onSave = { code, amount, note ->
                onUpsertHolding(code, amount, note)
                showAddEditDialog = false
            },
            onDismiss = { showAddEditDialog = false }
        )
    }

    if (showExportDialog) {
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            title = {
                Text("Export Portfolio Statement", style = MaterialTheme.typography.titleMedium)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Save or share your ${summary.holdings.size} currency positions valued in ${summary.baseCurrency.code}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = omniColors.textMuted
                    )

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = omniColors.cardElevated,
                        border = BorderStroke(1.dp, omniColors.hairlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Description,
                                    contentDescription = null,
                                    tint = omniColors.gain
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text("CSV Spreadsheet", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "Machine-readable trade log for Excel & Sheets",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = omniColors.textMuted
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        showExportDialog = false
                                        saveCsvLauncher.launch(PortfolioExporter.defaultFileName("csv"))
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("save_csv_button")
                                ) {
                                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Save CSV")
                                }
                                Button(
                                    onClick = {
                                        showExportDialog = false
                                        runCatching {
                                            PortfolioExporter.sharePortfolioReport(
                                                context = context,
                                                summary = summary,
                                                syncStatus = syncStatus,
                                                isPdf = false
                                            )
                                        }.onFailure {
                                            onShowMessage("Unable to share CSV: ${it.localizedMessage ?: "Error"}")
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("share_csv_button")
                                ) {
                                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Share")
                                }
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = omniColors.cardElevated,
                        border = BorderStroke(1.dp, omniColors.hairlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.PictureAsPdf,
                                    contentDescription = null,
                                    tint = omniColors.accentCyan
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text("PDF Statement", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "Formatted A4 treasury valuation report",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = omniColors.textMuted
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        showExportDialog = false
                                        savePdfLauncher.launch(PortfolioExporter.defaultFileName("pdf"))
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("save_pdf_button")
                                ) {
                                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Save PDF")
                                }
                                Button(
                                    onClick = {
                                        showExportDialog = false
                                        runCatching {
                                            PortfolioExporter.sharePortfolioReport(
                                                context = context,
                                                summary = summary,
                                                syncStatus = syncStatus,
                                                isPdf = true
                                            )
                                        }.onFailure {
                                            onShowMessage("Unable to share PDF: ${it.localizedMessage ?: "Error"}")
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("share_pdf_button")
                                ) {
                                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Share")
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showExportDialog = false }) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
private fun AddEditHoldingDialog(
    initialHolding: PortfolioHoldingUi?,
    onSave: (String, Double, String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedCode by remember { mutableStateOf(initialHolding?.currency?.code ?: "USD") }
    var amountText by remember {
        mutableStateOf(initialHolding?.holdingAmount?.let { it.toString() } ?: "")
    }
    var noteText by remember { mutableStateOf(initialHolding?.note ?: "") }
    var showCurrencyPicker by remember { mutableStateOf(false) }

    val selectedInfo = CurrencyCatalog.getOrFallback(selectedCode)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialHolding == null) "Add Currency Holding" else "Edit ${selectedInfo.code} Holding",
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = initialHolding == null) { showCurrencyPicker = true }
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = selectedInfo.flag, fontSize = 20.sp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = selectedInfo.code,
                                    style = MonoTabularSmall.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = selectedInfo.name,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                        if (initialHolding == null) {
                            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Pick currency")
                        }
                    }
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { raw ->
                        amountText = raw.filter { it.isDigit() || it == '.' }
                    },
                    label = { Text("Amount Held (${selectedInfo.code})") },
                    placeholder = { Text("e.g. 2500.00") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("holding_amount_input")
                )

                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("Account / Label (Optional)") },
                    placeholder = { Text("e.g. Treasury Reserve, Bank Desk") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.toDoubleOrNull()
                    if (amt != null && amt >= 0.0) {
                        onSave(selectedCode, amt, noteText)
                    }
                },
                enabled = (amountText.toDoubleOrNull() ?: -1.0) >= 0.0,
                modifier = Modifier.testTag("save_holding_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )

    if (showCurrencyPicker) {
        CurrencyPickerSheet(
            title = "Select Holding Currency",
            selectedCode = selectedCode,
            onSelect = { selectedCode = it.code },
            onDismiss = { showCurrencyPicker = false }
        )
    }
}
