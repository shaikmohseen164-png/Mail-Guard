package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Report
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ml.ScanPreset
import com.example.ui.MailGuardUiState
import com.example.ui.components.ConfidenceMeter
import com.example.ui.components.DivergingTokenRow
import com.example.ui.components.SectionCard
import com.example.ui.components.VerdictBadge
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MailGuardColors
import java.util.Locale
import kotlin.math.abs

@Composable
fun ScanScreen(
    state: MailGuardUiState,
    presets: List<ScanPreset>,
    onSenderChange: (String) -> Unit,
    onSubjectChange: (String) -> Unit,
    onBodyChange: (String) -> Unit,
    onApplyPreset: (ScanPreset) -> Unit,
    onAnalyze: () -> Unit,
    onClear: () -> Unit,
    onSave: (Boolean?) -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = MailGuardColors.semantic
    val result = state.liveScanResult

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Live Email Scanner",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Instant on-device classification & explainability",
                            style = MaterialTheme.typography.bodySmall,
                            color = semantic.textMuted
                        )
                    }
                    if (state.scanSender.isNotEmpty() || state.scanSubject.isNotEmpty() || state.scanBody.isNotEmpty()) {
                        TextButton(
                            onClick = onClear,
                            modifier = Modifier.testTag("scan_clear_button")
                        ) {
                            Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Clear")
                        }
                    }
                }
            }

            // Quick Realistic Test Presets
            item {
                Column {
                    Text(
                        text = "QUICK TEST SAMPLES",
                        fontFamily = JetBrainsMono,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = semantic.textMuted
                    )
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(presets, key = { it.id }) { preset ->
                            val c = if (preset.isLikelySpam) semantic.spam else semantic.safe
                            val bg = if (preset.isLikelySpam) semantic.spamContainer else semantic.safeContainer
                            Surface(
                                onClick = { onApplyPreset(preset) },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, semantic.border),
                                modifier = Modifier.testTag("preset_${preset.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = preset.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(bg)
                                            .padding(horizontal = 5.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = preset.badge,
                                            fontFamily = JetBrainsMono,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = c
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Composer / Input Card
            item {
                SectionCard {
                    OutlinedTextField(
                        value = state.scanSender,
                        onValueChange = onSenderChange,
                        label = { Text("Sender Email Address") },
                        placeholder = { Text("e.g. alerts@paypal-verify.xyz") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = semantic.border
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("scan_sender_input")
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = state.scanSubject,
                        onValueChange = onSubjectChange,
                        label = { Text("Subject Line") },
                        placeholder = { Text("Enter email subject...") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = semantic.border
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("scan_subject_input")
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = state.scanBody,
                        onValueChange = onBodyChange,
                        label = { Text("Email Body") },
                        placeholder = { Text("Paste message text, URLs, or headers...") },
                        minLines = 4,
                        maxLines = 7,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = semantic.border
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("scan_body_input")
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = onAnalyze,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("scan_analyze_button")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Analyze with ML Classifier", fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            // Live Classification Result Card
            item {
                AnimatedVisibility(visible = result != null) {
                    if (result != null) {
                        val isSpam = result.predictedSpam
                        val accent = if (isSpam) semantic.spam else semantic.safe
                        val bg = if (isSpam) semantic.spamContainer else semantic.safeContainer
                        val maxAbs = (result.topContributions.maxOfOrNull { abs(it.logOddsImpact) } ?: 1f)

                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = bg,
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.30f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("scan_result_card")
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        VerdictBadge(isSpam = isSpam)
                                        Text(
                                            text = result.riskTier.label,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = accent,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Bottom
                                    ) {
                                        Column {
                                            Text(
                                                text = "Spam Probability",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = semantic.textMuted
                                            )
                                            Text(
                                                text = String.format(Locale.US, "%.1f%%", result.spamProbability * 100f),
                                                fontFamily = JetBrainsMono,
                                                fontSize = 30.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = "Confidence",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = semantic.textMuted
                                            )
                                            Text(
                                                text = String.format(Locale.US, "%.1f%%", result.confidence * 100f),
                                                fontFamily = JetBrainsMono,
                                                fontSize = 20.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = accent
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    ConfidenceMeter(
                                        confidence = result.spamProbability,
                                        isSpam = isSpam,
                                        height = 8.dp
                                    )
                                    Spacer(Modifier.height(14.dp))
                                    // Save & Train Feedback Buttons
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { onSave(null) },
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("scan_save_button")
                                        ) {
                                            Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Save", fontSize = 12.5.sp)
                                        }
                                        Button(
                                            onClick = { onSave(false) },
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = semantic.safe),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("scan_train_safe_button")
                                        ) {
                                            Icon(Icons.Rounded.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Safe", fontSize = 12.5.sp)
                                        }
                                        Button(
                                            onClick = { onSave(true) },
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = semantic.spam),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("scan_train_spam_button")
                                        ) {
                                            Icon(Icons.Rounded.Report, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Spam", fontSize = 12.5.sp)
                                        }
                                    }
                                }
                            }

                            if (result.topContributions.isNotEmpty()) {
                                SectionCard {
                                    Text(
                                        text = "Key Influencing Features",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "How individual tokens and rules shaped this score",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = semantic.textMuted
                                    )
                                    Spacer(Modifier.height(12.dp))
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        result.topContributions.take(6).forEach { contrib ->
                                            DivergingTokenRow(contribution = contrib, maxAbsImpact = maxAbs)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}
