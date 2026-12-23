package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Report
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.EmailEntity
import com.example.ml.ClassificationResult
import com.example.ui.components.DivergingTokenRow
import com.example.ui.components.RingGauge
import com.example.ui.components.SectionCard
import com.example.ui.components.VerdictBadge
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MailGuardColors
import java.util.Locale
import kotlin.math.abs

@Composable
fun EmailDetailScreen(
    email: EmailEntity,
    classification: ClassificationResult?,
    onBack: () -> Unit,
    onFeedback: (Boolean) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val semantic = MailGuardColors.semantic
    val isSpam = classification?.predictedSpam ?: email.predictedSpam
    val spamProb = classification?.spamProbability ?: email.spamProbability
    val confidence = classification?.confidence ?: email.confidence
    val accent = if (isSpam) semantic.spam else semantic.safe

    Column(modifier = modifier.fillMaxSize()) {
        // Top App Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("detail_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back)
                    )
                }
                Text(
                    text = "Classification Inspector",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("detail_delete_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete email",
                    tint = semantic.textMuted
                )
            }
        }
        HorizontalDivider(color = semantic.border)

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Verdict Banner Card
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = if (isSpam) semantic.spamContainer else semantic.safeContainer,
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                VerdictBadge(isSpam = isSpam, isReviewed = email.userLabel != null)
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = classification?.riskTier?.label ?: if (isSpam) "Likely Spam" else "Likely Safe",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Spam likelihood: ${String.format(Locale.US, "%.1f%%", spamProb * 100f)} (Threshold ${((classification?.thresholdUsed ?: 0.5f) * 100).toInt()}%)",
                                    fontFamily = JetBrainsMono,
                                    fontSize = 11.5.sp,
                                    color = semantic.textMuted
                                )
                                if (email.userLabel != null) {
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = if (email.userLabel == true) "Feedback applied: Trained as SPAM"
                                        else "Feedback applied: Trained as SAFE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = accent,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            RingGauge(
                                progress = confidence,
                                label = "CERTAINTY",
                                accentColor = accent,
                                trackColor = accent.copy(alpha = 0.16f),
                                textColor = MaterialTheme.colorScheme.onSurface,
                                subTextColor = semantic.textMuted,
                                size = 94.dp,
                                strokeWidth = 8.dp
                            )
                        }
                    }
                }

                // Email Content Card
                item {
                    SectionCard {
                        Text(
                            text = email.subject,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "FROM",
                                    fontFamily = JetBrainsMono,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = semantic.textMuted
                                )
                            }
                            Text(
                                text = email.sender,
                                fontFamily = JetBrainsMono,
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        HorizontalDivider(color = semantic.border)
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = email.body,
                            style = MaterialTheme.typography.bodyMedium,
                            lineHeight = 22.sp
                        )
                    }
                }

                // Score Breakdown
                if (classification != null) {
                    item {
                        val b = classification.breakdown
                        SectionCard {
                            Text(
                                text = "Log-Odds Score Breakdown",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Positive values push toward Spam; negative toward Safe",
                                style = MaterialTheme.typography.bodySmall,
                                color = semantic.textMuted
                            )
                            Spacer(Modifier.height(12.dp))
                            BreakdownRow("Sender & Domain", b.senderScore)
                            BreakdownRow("Subject Line", b.subjectScore)
                            BreakdownRow("Message Body", b.bodyScore)
                            BreakdownRow("Structural Heuristics", b.heuristicScore)
                            BreakdownRow("Class Prior", b.priorLogOdds)
                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = semantic.border)
                            BreakdownRow("Total Log-Odds", b.totalLogOdds, bold = true)
                        }
                    }

                    // Detected Risk / Trust Signals
                    if (classification.riskSignals.isNotEmpty()) {
                        item {
                            SectionCard {
                                Text(
                                    text = "Heuristic Risk & Trust Signals",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.height(10.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    classification.riskSignals.forEach { sig ->
                                        val c = if (sig.isThreat) semantic.spam else semantic.safe
                                        val bg = if (sig.isThreat) semantic.spamContainer else semantic.safeContainer
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(bg)
                                                .padding(12.dp),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Icon(
                                                imageVector = if (sig.isThreat) Icons.Rounded.WarningAmber else Icons.Rounded.CheckCircle,
                                                contentDescription = null,
                                                tint = c,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = sig.title,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = sig.detail,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = semantic.textMuted
                                                )
                                            }
                                            Text(
                                                text = String.format(Locale.US, "%+.2f", sig.logOddsImpact),
                                                fontFamily = JetBrainsMono,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = c
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Top Token Contributions
                    if (classification.topContributions.isNotEmpty()) {
                        item {
                            val maxAbs = classification.topContributions.maxOf { abs(it.logOddsImpact) }
                            SectionCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "Feature Attribution",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "← Safe influence    |    Spam influence →",
                                            fontFamily = JetBrainsMono,
                                            fontSize = 10.sp,
                                            color = semantic.textMuted
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.Shield,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(Modifier.height(14.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    classification.topContributions.forEach { contrib ->
                                        DivergingTokenRow(contribution = contrib, maxAbsImpact = maxAbs)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Sticky User Feedback Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, semantic.border),
            tonalElevation = 2.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Text(
                    text = "Help improve the ML model — verify this classification:",
                    style = MaterialTheme.typography.labelMedium,
                    color = semantic.textMuted
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (isSpam) {
                        OutlinedButton(
                            onClick = { onFeedback(false) },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, semantic.safe),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = semantic.safe),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("detail_mark_safe_button")
                        ) {
                            Icon(Icons.Rounded.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Not Spam", fontWeight = FontWeight.SemiBold)
                        }
                        Button(
                            onClick = { onFeedback(true) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = semantic.spam),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("detail_confirm_spam_button")
                        ) {
                            Icon(Icons.Rounded.Report, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Confirm Spam", fontWeight = FontWeight.SemiBold)
                        }
                    } else {
                        OutlinedButton(
                            onClick = { onFeedback(true) },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, semantic.spam),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = semantic.spam),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("detail_mark_spam_button")
                        ) {
                            Icon(Icons.Rounded.Report, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Mark Spam", fontWeight = FontWeight.SemiBold)
                        }
                        Button(
                            onClick = { onFeedback(false) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = semantic.safe),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("detail_confirm_safe_button")
                        ) {
                            Icon(Icons.Rounded.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Confirm Safe", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BreakdownRow(label: String, value: Float, bold: Boolean = false) {
    val semantic = MailGuardColors.semantic
    val color = when {
        value > 0.05f -> semantic.spam
        value < -0.05f -> semantic.safe
        else -> semantic.textMuted
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = String.format(Locale.US, "%+.2f", value),
            fontFamily = JetBrainsMono,
            fontSize = if (bold) 14.sp else 12.5.sp,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
            color = color
        )
    }
}
