package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.BoothPotentialScore
import com.example.domain.TastemakerProfile
import com.example.ui.theme.BoothAccentPurple
import com.example.ui.theme.BoothAccentPurpleBright
import com.example.ui.theme.BoothAccentPurpleSoft
import com.example.ui.theme.BoothCream
import com.example.ui.theme.BoothDimens
import com.example.ui.theme.BoothGlowPurple
import com.example.ui.theme.BoothNeonPurple
import com.example.ui.theme.BoothSurface
import com.example.ui.theme.BoothSurfaceElevated
import com.example.ui.theme.BoothSurfaceStroke

@Composable
fun BoothPotentialScoreDashboard(
    score: BoothPotentialScore,
    modifier: Modifier = Modifier
) {
    val signalPoints = listOf(
        score.audienceAppeal,
        score.replayInterest,
        score.hookRetention,
        score.productionFeedback,
        score.lyricalImpact,
        score.shareIntent
    )

    Surface(
        color = BoothSurface,
        shape = RoundedCornerShape(22.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, BoothAccentPurple.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(listOf(BoothGlowPurple.copy(alpha = 0.28f), Color.Transparent))
                )
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Header: Score + Ring Gauge / Area Curve
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "BOOTH POTENTIAL SCORE",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "${score.overallPotentialScore}",
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 42.sp,
                                lineHeight = 44.sp
                            ),
                            color = BoothCream
                        )
                        Text(
                            text = "/100",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 5.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (score.isLowSample) Color(0x28FFC857) else BoothNeonPurple.copy(alpha = 0.25f),
                        modifier = Modifier.border(
                            1.dp,
                            if (score.isLowSample) Color(0x66FFC857) else BoothAccentPurpleBright.copy(alpha = 0.5f),
                            RoundedCornerShape(999.dp)
                        )
                    ) {
                        Text(
                            text = score.sampleSizeLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (score.isLowSample) Color(0xFFFFD875) else BoothAccentPurpleSoft,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                // Circular Ring Gauge matching Reference Board 2
                ScoreRingGauge(
                    score = score.overallPotentialScore,
                    modifier = Modifier.size(92.dp)
                )
            }

            // Glowing Smooth Area Chart from Real Signal Breakdown
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Signal Profile (Appeal → Replay → Hook → Prod → Lyrics → Intent)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                SignalAreaCurveChart(
                    points = signalPoints,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(86.dp)
                )
            }

            // 3 Compact KPI Sub-Cards matching Reference Board 1
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KpiTile("Audience Appeal", score.audienceAppeal, Modifier.weight(1f))
                KpiTile("Replay Interest", score.replayInterest, Modifier.weight(1f))
                KpiTile("Hook Retention", score.hookRetention, Modifier.weight(1f))
            }

            // Observable Real Totals
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BoothSurfaceElevated, RoundedCornerShape(14.dp))
                    .border(1.dp, BoothSurfaceStroke, RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MiniMetric("Plays", score.totalPlays.toString())
                MiniMetric("Likes", score.totalLikes.toString())
                MiniMetric("Saves", score.totalSaves.toString())
                MiniMetric("Reviews", score.reviewerCount.toString())
            }

            // Remaining Detailed Signal Bars
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ScoreMetricBar("Production Feedback", score.productionFeedback)
                ScoreMetricBar("Lyrical Impact", score.lyricalImpact)
                ScoreMetricBar("Share / Save Intent", score.shareIntent)
            }

            HorizontalDivider(color = BoothSurfaceStroke)

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Top Insights",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = BoothCream
                )
                score.insights.forEach { insight ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = BoothAccentPurpleBright,
                            modifier = Modifier.size(16.dp).padding(top = 2.dp)
                        )
                        Text(
                            text = insight,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Text(
                text = "Directional community-feedback indicator based strictly on real reviews & engagement — not a guarantee of commercial performance.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
            )
        }
    }
}

@Composable
private fun ScoreRingGauge(
    score: Int,
    modifier: Modifier = Modifier
) {
    val sweep = (score.coerceIn(0, 100) / 100f) * 360f
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(92.dp)) {
            val stroke = 9.dp.toPx()
            drawArc(
                color = BoothSurfaceElevated,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            drawArc(
                brush = Brush.sweepGradient(
                    listOf(BoothNeonPurple, BoothAccentPurpleBright, BoothAccentPurpleSoft, BoothNeonPurple)
                ),
                startAngle = -90f,
                sweepAngle = sweep.coerceAtLeast(8f),
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$score",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = BoothCream
            )
            Text(
                text = "/100",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SignalAreaCurveChart(
    points: List<Int>,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (points.size < 2) return@Canvas
        val w = size.width
        val h = size.height
        val padTop = 8.dp.toPx()
        val usableH = (h - padTop - 4.dp.toPx()).coerceAtLeast(10f)
        val stepX = w / (points.size - 1).toFloat()

        val coords = points.mapIndexed { idx, value ->
            val frac = (value.coerceIn(0, 100) / 100f)
            Offset(idx * stepX, padTop + usableH * (1f - frac))
        }

        val linePath = Path().apply {
            moveTo(coords.first().x, coords.first().y)
            for (i in 1 until coords.size) {
                val prev = coords[i - 1]
                val curr = coords[i]
                val cx = (prev.x + curr.x) / 2f
                cubicTo(cx, prev.y, cx, curr.y, curr.x, curr.y)
            }
        }

        val fillPath = Path().apply {
            addPath(linePath)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                listOf(BoothAccentPurpleBright.copy(alpha = 0.42f), Color.Transparent)
            )
        )
        drawPath(
            path = linePath,
            brush = Brush.horizontalGradient(listOf(BoothNeonPurple, BoothAccentPurpleSoft)),
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )
        coords.forEach { pt ->
            drawCircle(color = BoothCream, radius = 4.dp.toPx(), center = pt)
            drawCircle(color = BoothNeonPurple, radius = 2.dp.toPx(), center = pt)
        }
    }
}

@Composable
private fun KpiTile(label: String, value: Int, modifier: Modifier = Modifier) {
    Surface(
        color = BoothSurfaceElevated,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.border(1.dp, BoothSurfaceStroke, RoundedCornerShape(14.dp))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = "$value",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = BoothCream
            )
            Text(
                text = "out of 100",
                style = MaterialTheme.typography.labelSmall,
                color = BoothAccentPurpleSoft
            )
        }
    }
}

@Composable
private fun MiniMetric(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = BoothCream)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ScoreMetricBar(label: String, value: Int) {
    val fraction = (value.coerceIn(0, 100) / 100f)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = BoothCream)
            Text("$value / 100", style = MaterialTheme.typography.labelSmall, color = BoothAccentPurpleSoft)
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
        ) {
            drawRoundRect(
                color = BoothSurfaceElevated,
                size = Size(size.width, size.height),
                cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
            )
            if (fraction > 0f) {
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(BoothNeonPurple, BoothAccentPurpleSoft)),
                    size = Size(size.width * fraction, size.height),
                    cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TastemakerBadgesCard(
    tastemaker: TastemakerProfile,
    modifier: Modifier = Modifier
) {
    Surface(
        color = BoothSurface,
        shape = RoundedCornerShape(20.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, BoothSurfaceStroke, RoundedCornerShape(20.dp))
    ) {
        Column(
            modifier = Modifier.padding(BoothDimens.CardPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Tastemaker Score", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = BoothCream)
                    Text(
                        text = "${tastemaker.tier} Tier • Earned from real discovery & reviews",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "${tastemaker.score} pts",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = BoothAccentPurpleSoft
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                tastemaker.badges.forEach { badge ->
                    Surface(
                        color = if (badge.unlocked) BoothNeonPurple.copy(alpha = 0.28f) else BoothSurfaceElevated,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.border(
                            1.dp,
                            if (badge.unlocked) BoothAccentPurpleBright else BoothSurfaceStroke,
                            RoundedCornerShape(999.dp)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = null,
                                tint = if (badge.unlocked) BoothAccentPurpleBright else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = badge.title,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (badge.unlocked) BoothCream else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
