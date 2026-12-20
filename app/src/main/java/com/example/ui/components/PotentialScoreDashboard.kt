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
import androidx.compose.material.icons.rounded.Insights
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.BoothPotentialScore
import com.example.domain.TastemakerProfile
import com.example.ui.theme.BoothAccentPurple
import com.example.ui.theme.BoothCream
import com.example.ui.theme.BoothDimens
import com.example.ui.theme.BoothGlowPurple

@Composable
fun BoothPotentialScoreDashboard(
    score: BoothPotentialScore,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(BoothDimens.CardCornerRadius),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, BoothAccentPurple.copy(alpha = 0.28f), RoundedCornerShape(BoothDimens.CardCornerRadius))
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(listOf(BoothGlowPurple.copy(alpha = 0.24f), Color.Transparent))
                )
                .padding(BoothDimens.CardPadding),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Insights, contentDescription = null, tint = BoothAccentPurple)
                    Column {
                        Text(
                            text = "Booth Potential Score",
                            style = MaterialTheme.typography.titleLarge,
                            color = BoothCream
                        )
                        Text(
                            text = score.sampleSizeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (score.isLowSample) Color(0xFFFFC857) else BoothAccentPurple
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .background(BoothAccentPurple.copy(alpha = 0.22f), RoundedCornerShape(14.dp))
                        .border(1.dp, BoothAccentPurple, RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${score.overallPotentialScore}",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = BoothCream
                    )
                }
            }

            // Observable Behavior Summary (clearly separated from subjective feedback ratings)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MiniMetric("Plays", score.totalPlays.toString())
                MiniMetric("Likes", score.totalLikes.toString())
                MiniMetric("Saves", score.totalSaves.toString())
                MiniMetric("Reviews", score.reviewerCount.toString())
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

            Text(
                text = "Subjective Community Signals (0–100)",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            ScoreMetricBar("Audience Appeal", score.audienceAppeal)
            ScoreMetricBar("Replay Interest", score.replayInterest)
            ScoreMetricBar("Hook Retention", score.hookRetention)
            ScoreMetricBar("Production Feedback", score.productionFeedback)
            ScoreMetricBar("Lyrical Impact", score.lyricalImpact)
            ScoreMetricBar("Share / Save Intent", score.shareIntent)

            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Rule-Based Insights",
                    style = MaterialTheme.typography.titleMedium,
                    color = BoothCream
                )
                score.insights.forEach { insight ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = BoothAccentPurple,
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
                text = "Note: Potential Score is a directional community-feedback indicator — not a guarantee of virality or commercial performance.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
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
            Text("$value / 100", style = MaterialTheme.typography.labelSmall, color = BoothAccentPurple)
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
        ) {
            drawRoundRect(
                color = Color.White.copy(alpha = 0.1f),
                size = Size(size.width, size.height),
                cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
            )
            if (fraction > 0f) {
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(BoothAccentPurple, BoothCream)),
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
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(BoothDimens.CardCornerRadius),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(BoothDimens.CardCornerRadius))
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
                Column {
                    Text("Tastemaker Score", style = MaterialTheme.typography.titleMedium, color = BoothCream)
                    Text(
                        text = "${tastemaker.tier} Tier • Earns points via real discovery & reviews",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "${tastemaker.score} pts",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = BoothAccentPurple
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                tastemaker.badges.forEach { badge ->
                    Surface(
                        color = if (badge.unlocked) BoothAccentPurple.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.05f),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.border(
                            1.dp,
                            if (badge.unlocked) BoothAccentPurple else Color.White.copy(alpha = 0.08f),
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
                                tint = if (badge.unlocked) BoothAccentPurple else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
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
