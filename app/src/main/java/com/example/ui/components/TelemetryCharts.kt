package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ModelSnapshotEntity
import com.example.ml.ConfidenceBucket
import com.example.ml.ConfusionMatrix
import com.example.ml.TokenContribution
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MailGuardColors
import java.util.Locale
import kotlin.math.abs

@Composable
fun SectionCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MailGuardColors.semantic.border),
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content
        )
    }
}

@Composable
fun VerdictBadge(
    isSpam: Boolean,
    isReviewed: Boolean = false,
    modifier: Modifier = Modifier
) {
    val semantic = MailGuardColors.semantic
    val bgColor = if (isSpam) semantic.spamContainer else semantic.safeContainer
    val fgColor = if (isSpam) semantic.spam else semantic.safe
    val label = buildString {
        append(if (isSpam) "SPAM" else "SAFE")
        if (isReviewed) append(" ✓")
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .border(1.dp, fgColor.copy(alpha = 0.25f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = fgColor,
            fontFamily = JetBrainsMono,
            fontWeight = FontWeight.Bold,
            fontSize = 10.5.sp,
            letterSpacing = 0.6.sp
        )
    }
}

@Composable
fun ConfidenceMeter(
    confidence: Float,
    isSpam: Boolean,
    modifier: Modifier = Modifier,
    height: Dp = 6.dp
) {
    val semantic = MailGuardColors.semantic
    val color = when {
        confidence < 0.72f -> semantic.warn
        isSpam -> semantic.spam
        else -> semantic.safe
    }
    val animatedProgress by animateFloatAsState(
        targetValue = confidence.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = 280f),
        label = "confidence_bar"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(animatedProgress)
                .fillMaxHeight()
                .clip(CircleShape)
                .background(color)
        )
    }
}

@Composable
fun RingGauge(
    progress: Float,
    label: String,
    accentColor: Color,
    trackColor: Color = Color.White.copy(alpha = 0.16f),
    textColor: Color = Color.White,
    subTextColor: Color = Color.White.copy(alpha = 0.72f),
    size: Dp = 104.dp,
    strokeWidth: Dp = 9.dp,
    modifier: Modifier = Modifier
) {
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = 220f),
        label = "ring_gauge"
    )
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            drawArc(
                color = accentColor,
                startAngle = -90f,
                sweepAngle = 360f * animated,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = String.format(Locale.US, "%.1f%%", animated * 100f),
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.Bold,
                fontSize = if (size >= 96.dp) 18.sp else 15.sp,
                color = textColor
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = subTextColor
            )
        }
    }
}

@Composable
fun ConfusionMatrixGrid(
    matrix: ConfusionMatrix,
    modifier: Modifier = Modifier
) {
    val semantic = MailGuardColors.semantic
    val maxCell = maxOf(
        matrix.truePositives,
        matrix.falsePositives,
        matrix.trueNegatives,
        matrix.falseNegatives,
        1
    ).toFloat()

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Spacer(modifier = Modifier.width(56.dp))
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Text(
                    "PRED SPAM",
                    fontFamily = JetBrainsMono,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = semantic.textMuted
                )
            }
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Text(
                    "PRED SAFE",
                    fontFamily = JetBrainsMono,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = semantic.textMuted
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(modifier = Modifier.width(56.dp), contentAlignment = Alignment.CenterEnd) {
                Text(
                    "ACTUAL\nSPAM",
                    fontFamily = JetBrainsMono,
                    fontSize = 10.sp,
                    lineHeight = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = semantic.textMuted
                )
            }
            MatrixCell(
                tag = "TP",
                caption = "True Positive",
                count = matrix.truePositives,
                ratio = matrix.truePositives / maxCell,
                baseColor = semantic.safe,
                modifier = Modifier.weight(1f)
            )
            MatrixCell(
                tag = "FN",
                caption = "Missed Spam",
                count = matrix.falseNegatives,
                ratio = matrix.falseNegatives / maxCell,
                baseColor = semantic.spam,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(modifier = Modifier.width(56.dp), contentAlignment = Alignment.CenterEnd) {
                Text(
                    "ACTUAL\nSAFE",
                    fontFamily = JetBrainsMono,
                    fontSize = 10.sp,
                    lineHeight = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = semantic.textMuted
                )
            }
            MatrixCell(
                tag = "FP",
                caption = "False Alarm",
                count = matrix.falsePositives,
                ratio = matrix.falsePositives / maxCell,
                baseColor = semantic.warn,
                modifier = Modifier.weight(1f)
            )
            MatrixCell(
                tag = "TN",
                caption = "True Negative",
                count = matrix.trueNegatives,
                ratio = matrix.trueNegatives / maxCell,
                baseColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun MatrixCell(
    tag: String,
    caption: String,
    count: Int,
    ratio: Float,
    baseColor: Color,
    modifier: Modifier = Modifier
) {
    val bgAlpha = if (count == 0) 0.06f else (0.14f + ratio * 0.24f)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(baseColor.copy(alpha = bgAlpha))
            .border(1.dp, baseColor.copy(alpha = if (count == 0) 0.14f else 0.35f), RoundedCornerShape(14.dp))
            .padding(vertical = 12.dp, horizontal = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = tag,
            fontFamily = JetBrainsMono,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            color = baseColor
        )
        Text(
            text = "$count",
            fontFamily = JetBrainsMono,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = caption,
            style = MaterialTheme.typography.labelSmall,
            color = MailGuardColors.semantic.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun ConfidenceHistogramChart(
    buckets: List<ConfidenceBucket>,
    modifier: Modifier = Modifier
) {
    val semantic = MailGuardColors.semantic
    val maxTotal = maxOf(buckets.maxOfOrNull { it.spamCount + it.safeCount } ?: 1, 1).toFloat()

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(126.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            buckets.forEach { bucket ->
                val spamH = (bucket.spamCount / maxTotal).coerceIn(0f, 1f)
                val safeH = (bucket.safeCount / maxTotal).coerceIn(0f, 1f)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Text(
                        text = "${bucket.spamCount + bucket.safeCount}",
                        fontFamily = JetBrainsMono,
                        fontSize = 10.sp,
                        color = semantic.textMuted
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Box(
                            modifier = Modifier
                                .width(13.dp)
                                .fillMaxHeight(if (bucket.spamCount == 0) 0.04f else spamH.coerceAtLeast(0.08f))
                                .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                                .background(
                                    if (bucket.spamCount == 0) semantic.spam.copy(alpha = 0.14f)
                                    else semantic.spam
                                )
                        )
                        Box(
                            modifier = Modifier
                                .width(13.dp)
                                .fillMaxHeight(if (bucket.safeCount == 0) 0.04f else safeH.coerceAtLeast(0.08f))
                                .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                                .background(
                                    if (bucket.safeCount == 0) semantic.safe.copy(alpha = 0.14f)
                                    else semantic.safe
                                )
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = bucket.label.replace("%", ""),
                        fontFamily = JetBrainsMono,
                        fontSize = 9.5.sp,
                        color = semantic.textMuted,
                        maxLines = 1
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendDot(color = semantic.spam, label = "Spam predictions")
            LegendDot(color = semantic.safe, label = "Safe predictions")
        }
    }
}

@Composable
fun ModelTrendChart(
    snapshots: List<ModelSnapshotEntity>,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val safe = MailGuardColors.semantic.safe
    val gridColor = MailGuardColors.semantic.border
    val textMuted = MailGuardColors.semantic.textMuted

    if (snapshots.isEmpty()) return

    val minVal = (snapshots.minOf { minOf(it.accuracy, it.f1Score) } - 0.10f).coerceAtLeast(0.35f)
    val maxVal = 1.02f
    val span = (maxVal - minVal).coerceAtLeast(0.10f)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .height(132.dp)
                    .padding(end = 8.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "${(maxVal * 100).toInt()}%",
                    fontFamily = JetBrainsMono,
                    fontSize = 9.5.sp,
                    color = textMuted
                )
                Text(
                    "${(((maxVal + minVal) / 2f) * 100).toInt()}%",
                    fontFamily = JetBrainsMono,
                    fontSize = 9.5.sp,
                    color = textMuted
                )
                Text(
                    "${(minVal * 100).toInt()}%",
                    fontFamily = JetBrainsMono,
                    fontSize = 9.5.sp,
                    color = textMuted
                )
            }
            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(132.dp)
            ) {
                val w = size.width
                val h = size.height
                val padY = 10.dp.toPx()
                val plotH = h - padY * 2

                // Horizontal reference grid lines
                listOf(0f, 0.5f, 1f).forEach { frac ->
                    val y = padY + plotH * frac
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                val stepX = if (snapshots.size > 1) w / (snapshots.size - 1) else 0f

                fun pointFor(index: Int, value: Float): Offset {
                    val x = if (snapshots.size == 1) w / 2f else index * stepX
                    val normalized = ((value - minVal) / span).coerceIn(0f, 1f)
                    val y = padY + plotH * (1f - normalized)
                    return Offset(x, y)
                }

                val accPoints = snapshots.mapIndexed { i, s -> pointFor(i, s.accuracy) }
                val f1Points = snapshots.mapIndexed { i, s -> pointFor(i, s.f1Score) }

                // Area fill under accuracy curve
                if (accPoints.size > 1) {
                    val fillPath = Path().apply {
                        moveTo(accPoints.first().x, h - padY)
                        accPoints.forEach { lineTo(it.x, it.y) }
                        lineTo(accPoints.last().x, h - padY)
                        close()
                    }
                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(primary.copy(alpha = 0.22f), Color.Transparent)
                        )
                    )
                }

                // F1 line
                if (f1Points.size > 1) {
                    val f1Path = Path().apply {
                        moveTo(f1Points.first().x, f1Points.first().y)
                        for (i in 1 until f1Points.size) lineTo(f1Points[i].x, f1Points[i].y)
                    }
                    drawPath(f1Path, color = safe, style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round))
                }

                // Accuracy line
                if (accPoints.size > 1) {
                    val accPath = Path().apply {
                        moveTo(accPoints.first().x, accPoints.first().y)
                        for (i in 1 until accPoints.size) lineTo(accPoints[i].x, accPoints[i].y)
                    }
                    drawPath(accPath, color = primary, style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round))
                }

                // Data nodes
                f1Points.forEach { pt ->
                    drawCircle(color = safe, radius = 3.5.dp.toPx(), center = pt)
                }
                accPoints.forEach { pt ->
                    drawCircle(color = Color.White, radius = 5.dp.toPx(), center = pt)
                    drawCircle(color = primary, radius = 3.5.dp.toPx(), center = pt)
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 34.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val labelsToShow = if (snapshots.size <= 5) snapshots else listOf(
                snapshots.first(),
                snapshots[snapshots.size / 2],
                snapshots.last()
            )
            labelsToShow.forEach { snap ->
                Text(
                    text = snap.label,
                    fontFamily = JetBrainsMono,
                    fontSize = 9.5.sp,
                    color = textMuted
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            LegendDot(color = primary, label = "Accuracy")
            LegendDot(color = safe, label = "F1 Score")
        }
    }
}

@Composable
fun DivergingTokenRow(
    contribution: TokenContribution,
    maxAbsImpact: Float,
    modifier: Modifier = Modifier
) {
    val semantic = MailGuardColors.semantic
    val isSpamPush = contribution.logOddsImpact >= 0f
    val color = if (isSpamPush) semantic.spam else semantic.safe
    val ratio = (abs(contribution.logOddsImpact) / maxAbsImpact.coerceAtLeast(0.5f)).coerceIn(0.08f, 1f)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = contribution.displayLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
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
                        text = contribution.source,
                        fontFamily = JetBrainsMono,
                        fontSize = 8.5.sp,
                        color = semantic.textMuted
                    )
                }
                if (contribution.isUserReinforced) {
                    Spacer(Modifier.width(4.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = "LEARNED",
                            fontFamily = JetBrainsMono,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = String.format(Locale.US, "%+.2f", contribution.logOddsImpact),
                fontFamily = JetBrainsMono,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = color
            )
        }
        Spacer(Modifier.height(5.dp))
        // Center-zero diverging bar
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
        ) {
            val mid = size.width / 2f
            drawRoundRect(
                color = semantic.border.copy(alpha = 0.7f),
                topLeft = Offset.Zero,
                size = size,
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
            val barW = (size.width / 2f) * ratio
            val left = if (isSpamPush) mid else mid - barW
            drawRoundRect(
                color = color,
                topLeft = Offset(left, 0f),
                size = Size(barW, size.height),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
            drawLine(
                color = Color.Gray.copy(alpha = 0.55f),
                start = Offset(mid, -1.dp.toPx()),
                end = Offset(mid, size.height + 1.dp.toPx()),
                strokeWidth = 1.dp.toPx()
            )
        }
    }
}

@Composable
fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MailGuardColors.semantic.textMuted
        )
    }
}
