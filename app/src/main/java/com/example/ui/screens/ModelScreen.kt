package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ml.EmailFeatureExtractor
import com.example.ui.MailGuardUiState
import com.example.ui.TokenFilter
import com.example.ui.components.SectionCard
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MailGuardColors
import java.util.Locale

@Composable
fun ModelScreen(
    state: MailGuardUiState,
    onThresholdChange: (Float) -> Unit,
    onRetrain: () -> Unit,
    onReset: () -> Unit,
    onTokenFilterChange: (TokenFilter) -> Unit,
    onTokenQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = MailGuardColors.semantic
    val meta = state.modelMeta
    val metrics = state.metrics
    var showResetConfirm by remember { mutableStateOf(false) }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Reset Model to Baseline?") },
            text = {
                Text("This clears all user feedback corrections, custom scanned emails, and retrains the classifier on the original balanced baseline corpus.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetConfirm = false
                        onReset()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = semantic.spam),
                    modifier = Modifier.testTag("confirm_reset_button")
                ) {
                    Text("Reset")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "Model & Feedback Lab",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Tune decision threshold, inspect learned weights, and audit feedback",
                        style = MaterialTheme.typography.bodySmall,
                        color = semantic.textMuted
                    )
                }
            }

            // Summary Stats Strip
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MiniStatCard(
                        label = "Version",
                        value = "v${meta?.version ?: 1}",
                        modifier = Modifier.weight(1f)
                    )
                    MiniStatCard(
                        label = "Vocab",
                        value = "${state.vocabSize}",
                        modifier = Modifier.weight(1f)
                    )
                    MiniStatCard(
                        label = "Feedback",
                        value = "${meta?.feedbackUpdatesCount ?: 0}",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Threshold Calibration Card
            item {
                SectionCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Decision Threshold",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "${(state.threshold * 100).toInt()}%",
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Lower values catch more spam (higher recall). Higher values reduce false alarms (higher precision).",
                        style = MaterialTheme.typography.bodySmall,
                        color = semantic.textMuted
                    )
                    Spacer(Modifier.height(8.dp))
                    Slider(
                        value = state.threshold,
                        onValueChange = onThresholdChange,
                        valueRange = 0.20f..0.80f,
                        modifier = Modifier.testTag("threshold_slider")
                    )
                    if (metrics != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "P: ${String.format(Locale.US, "%.1f%%", metrics.precision * 100f)}",
                                fontFamily = JetBrainsMono,
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "R: ${String.format(Locale.US, "%.1f%%", metrics.recall * 100f)}",
                                fontFamily = JetBrainsMono,
                                fontSize = 11.5.sp,
                                color = semantic.spam,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "F1: ${String.format(Locale.US, "%.1f%%", metrics.f1Score * 100f)}",
                                fontFamily = JetBrainsMono,
                                fontSize = 11.5.sp,
                                color = semantic.safe,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onRetrain,
                            enabled = !state.isBusy,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("model_retrain_button")
                        ) {
                            Icon(Icons.Rounded.AutoMode, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Retrain Model", fontWeight = FontWeight.SemiBold)
                        }
                        OutlinedButton(
                            onClick = { showResetConfirm = true },
                            enabled = !state.isBusy,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, semantic.border),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("model_reset_button")
                        ) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Reset", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // Feedback History Log
            item {
                SectionCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Recent Feedback Updates",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    if (state.feedbackEvents.isEmpty()) {
                        Text(
                            text = "No feedback submitted yet. Open any email in Inbox and tap Mark Spam or Not Spam to retrain the model immediately.",
                            style = MaterialTheme.typography.bodySmall,
                            color = semantic.textMuted
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            state.feedbackEvents.take(6).forEach { ev ->
                                val targetColor = if (ev.correctedIsSpam) semantic.spam else semantic.safe
                                val targetBg = if (ev.correctedIsSpam) semantic.spamContainer else semantic.safeContainer
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = ev.subject,
                                            style = MaterialTheme.typography.labelLarge,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = "${(ev.probBefore * 100).toInt()}%",
                                                fontFamily = JetBrainsMono,
                                                fontSize = 10.5.sp,
                                                color = semantic.textMuted
                                            )
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                                contentDescription = null,
                                                modifier = Modifier
                                                    .padding(horizontal = 4.dp)
                                                    .size(12.dp),
                                                tint = semantic.textMuted
                                            )
                                            Text(
                                                text = "${(ev.probAfter * 100).toInt()}% spam risk",
                                                fontFamily = JetBrainsMono,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = targetColor
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(7.dp))
                                            .background(targetBg)
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = if (ev.correctedIsSpam) "SPAM" else "SAFE",
                                            fontFamily = JetBrainsMono,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = targetColor
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Learned Vocabulary Explorer Header
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Learned Feature Weights",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = state.tokenQuery,
                        onValueChange = onTokenQueryChange,
                        placeholder = { Text("Search tokens or domains...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedBorderColor = semantic.border
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("vocab_search_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TokenFilter.entries.forEach { filter ->
                            val selected = state.tokenFilter == filter
                            FilterChip(
                                selected = selected,
                                onClick = { onTokenFilterChange(filter) },
                                label = { Text(filter.label, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = Color.White,
                                    containerColor = MaterialTheme.colorScheme.surface
                                ),
                                modifier = Modifier.testTag("vocab_filter_${filter.name.lowercase(Locale.US)}")
                            )
                        }
                    }
                }
            }

            items(state.filteredTokens.take(30), key = { it.token }) { stat ->
                val (label, source) = EmailFeatureExtractor.formatTokenLabel(stat.token)
                val isSpamToken = stat.logOdds > 0f
                val color = if (isSpamToken) semantic.spam else semantic.safe
                val bg = if (isSpamToken) semantic.spamContainer else semantic.safeContainer

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, semantic.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = source,
                                        fontFamily = JetBrainsMono,
                                        fontSize = 8.5.sp,
                                        color = semantic.textMuted
                                    )
                                }
                                if (stat.isUserTouched) {
                                    Spacer(Modifier.width(4.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(MaterialTheme.colorScheme.primaryContainer)
                                            .padding(horizontal = 5.dp, vertical = 1.dp)
                                    ) {
                                        Text(
                                            text = "USER",
                                            fontFamily = JetBrainsMono,
                                            fontSize = 8.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "Spam wt ${String.format(Locale.US, "%.1f", stat.spamCount)} · Safe wt ${String.format(Locale.US, "%.1f", stat.hamCount)}",
                                fontFamily = JetBrainsMono,
                                fontSize = 10.5.sp,
                                color = semantic.textMuted
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(bg)
                                .padding(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = String.format(Locale.US, "%+.2f", stat.logOdds),
                                fontFamily = JetBrainsMono,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = color
                            )
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(14.dp)) }
        }
    }
}

@Composable
private fun MiniStatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MailGuardColors.semantic.border)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MailGuardColors.semantic.textMuted
            )
        }
    }
}
