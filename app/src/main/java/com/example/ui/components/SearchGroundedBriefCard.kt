package com.example.ui.components

import android.content.Intent
import android.net.Uri
import android.webkit.WebView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ai.FxIntelligenceUiState
import com.example.ui.theme.LocalOmniColors
import com.example.ui.theme.MonoTabularLabel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchGroundedBriefCard(
    state: FxIntelligenceUiState,
    modifier: Modifier = Modifier
) {
    val omniColors = LocalOmniColors.current
    val context = LocalContext.current

    when (state) {
        FxIntelligenceUiState.Idle -> Unit

        is FxIntelligenceUiState.Loading -> {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = omniColors.cardElevated,
                border = BorderStroke(1.dp, omniColors.accentCyan.copy(alpha = 0.35f)),
                modifier = modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.TravelExplore,
                            contentDescription = null,
                            tint = omniColors.accentCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Grounding with Google Search: ${state.query}",
                            style = MaterialTheme.typography.labelMedium,
                            color = omniColors.accentCyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    LinearProgressIndicator(
                        color = omniColors.accentCyan,
                        trackColor = omniColors.hairlineBorder,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        is FxIntelligenceUiState.Error -> {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = omniColors.lossContainer.copy(alpha = 0.5f),
                border = BorderStroke(1.dp, omniColors.loss.copy(alpha = 0.6f)),
                modifier = modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.ErrorOutline,
                        contentDescription = null,
                        tint = omniColors.loss,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        is FxIntelligenceUiState.Success -> {
            val brief = state.brief
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = omniColors.cardElevated,
                border = BorderStroke(1.dp, omniColors.accentCyan.copy(alpha = 0.4f)),
                modifier = modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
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
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = brief.query,
                                style = MaterialTheme.typography.titleSmall,
                                color = omniColors.accentCyan,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = omniColors.accentCyanContainer
                        ) {
                            Text(
                                text = "SEARCH GROUNDED",
                                style = MonoTabularLabel,
                                color = omniColors.accentCyan,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Text(
                        text = brief.summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    if (brief.sources.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Verified Web Sources",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = omniColors.textMuted
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                brief.sources.take(6).forEach { source ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = omniColors.cardSurface,
                                        border = BorderStroke(1.dp, omniColors.hairlineBorder),
                                        modifier = Modifier.clickable {
                                            runCatching {
                                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(source.uri))
                                                context.startActivity(intent)
                                            }
                                        }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = source.title,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = omniColors.accentCyan,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                                contentDescription = "Open source",
                                                tint = omniColors.accentCyan,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (!brief.searchWidgetHtml.isNullOrBlank()) {
                        AndroidView(
                            factory = { ctx ->
                                WebView(ctx).apply {
                                    setBackgroundColor(android.graphics.Color.TRANSPARENT)
                                    settings.javaScriptEnabled = false
                                }
                            },
                            update = { webView ->
                                webView.loadDataWithBaseURL(
                                    "https://www.google.com",
                                    brief.searchWidgetHtml,
                                    "text/html",
                                    "UTF-8",
                                    null
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 36.dp, max = 96.dp)
                        )
                    }
                }
            }
        }
    }
}
