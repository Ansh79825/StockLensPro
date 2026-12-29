package com.stocklens.pro.core.designsystem

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stocklens.pro.core.common.Formatters
import com.stocklens.pro.core.model.ThemeMode
import kotlin.math.abs

@Composable
fun StockLensHairlineDivider(
    modifier: Modifier = Modifier,
    alpha: Float = 0.65f
) {
    val c = StockLensUi.colors
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(0.8.dp)
            .background(c.border.copy(alpha = alpha))
    )
}

@Composable
fun StockLensSearchTriggerBar(
    placeholder: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = StockLensUi.colors
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(46.dp)
            .clickable { onClick() }
            .semantics { contentDescription = placeholder },
        shape = RoundedCornerShape(12.dp),
        color = c.surface,
        border = BorderStroke(1.dp, c.border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = c.textMuted,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = placeholder,
                style = MaterialTheme.typography.bodyMedium,
                color = c.textMuted
            )
        }
    }
}

@Composable
fun StockLensPrivacyToggle(
    privacyEnabled: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = StockLensUi.colors
    val haptics = LocalHapticFeedback.current
    IconButton(
        onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onToggle()
        },
        modifier = modifier.size(48.dp)
    ) {
        Icon(
            imageVector = if (privacyEnabled) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
            contentDescription = if (privacyEnabled) "Show monetary balances" else "Hide monetary balances",
            tint = if (privacyEnabled) c.primary else c.textSecondary,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
fun StockLensAnimatedCount(
    countText: String,
    modifier: Modifier = Modifier,
    color: Color = StockLensUi.colors.primary
) {
    AnimatedContent(
        targetState = countText,
        transitionSpec = {
            (slideInVertically(StockLensMotion.standardTween(StockLensMotion.SMALL_MS)) { -it / 2 } + fadeIn())
                .togetherWith(slideOutVertically(StockLensMotion.standardTween(StockLensMotion.SMALL_MS)) { it / 2 } + fadeOut())
        },
        label = "animatedCount",
        modifier = modifier
    ) { target ->
        Text(
            text = target,
            style = MaterialTheme.typography.labelLarge.merge(TabularNumberStyle),
            color = color,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun StockLensRangeBar(
    low: Double,
    high: Double,
    current: Double,
    modifier: Modifier = Modifier
) {
    val c = StockLensUi.colors
    val raw = ((current - low) / (high - low).coerceAtLeast(1.0)).coerceIn(0.0, 1.0).toFloat()
    val animatedPct by animateFloatAsState(
        targetValue = raw,
        animationSpec = StockLensMotion.standardTween(StockLensMotion.COMPLEX_MS),
        label = "rangeProgress"
    )
    Column(modifier = modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                text = "52W Low ${Formatters.formatPrice(low)}",
                style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle),
                color = c.textMuted
            )
            Text(
                text = "52W High ${Formatters.formatPrice(high)}",
                style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle),
                color = c.textMuted
            )
        }
        Spacer(Modifier.height(6.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
                .semantics {
                    contentDescription = "Current price at ${(raw * 100).toInt()} percent of 52-week range"
                }
        ) {
            val midY = size.height / 2f
            drawLine(c.surfaceMuted, Offset(0f, midY), Offset(size.width, midY), strokeWidth = 5.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
            val markerX = size.width * animatedPct
            drawLine(c.primary, Offset(0f, midY), Offset(markerX, midY), strokeWidth = 5.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
            drawCircle(c.background, radius = 7.dp.toPx(), center = Offset(markerX, midY))
            drawCircle(c.primary, radius = 4.8.dp.toPx(), center = Offset(markerX, midY))
        }
    }
}

@Composable
fun StockLensSectorPerformanceRow(
    name: String,
    changePct: Double,
    maxAbsChange: Double,
    leadSymbol: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = StockLensUi.colors
    val frac by animateFloatAsState(
        targetValue = (abs(changePct) / maxAbsChange.coerceAtLeast(0.5)).coerceIn(0.05, 1.0).toFloat(),
        animationSpec = StockLensMotion.standardTween(StockLensMotion.COMPLEX_MS),
        label = "sectorBar"
    )
    val barColor = if (changePct >= 0) c.positive else c.negative
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 8.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(name, style = MaterialTheme.typography.bodyLarge, color = c.textPrimary, fontWeight = FontWeight.Medium)
                Text(leadSymbol, style = MaterialTheme.typography.labelSmall, color = c.textMuted)
            }
            Text(
                text = Formatters.formatPercent(changePct),
                style = MaterialTheme.typography.labelLarge.merge(TabularNumberStyle),
                color = barColor,
                fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(Modifier.height(5.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(c.surfaceMuted)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(frac)
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(barColor.copy(alpha = 0.85f))
            )
        }
    }
}

@Composable
fun StockLensThemePreviewCard(
    mode: ThemeMode,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = StockLensUi.colors
    val haptics = LocalHapticFeedback.current
    val (bgSwatch, cardSwatch, accentSwatch) = when (mode) {
        ThemeMode.SYSTEM -> Triple(Color(0xFF1E293B), Color(0xFF334155), Color(0xFF38D9A9))
        ThemeMode.DARK -> Triple(Color(0xFF090E17), Color(0xFF111827), Color(0xFF38D9A9))
        ThemeMode.AMOLED -> Triple(Color(0xFF000000), Color(0xFF080C12), Color(0xFF38D9A9))
        ThemeMode.LIGHT -> Triple(Color(0xFFF6F8FB), Color(0xFFFFFFFF), Color(0xFF059669))
    }
    val borderCol by animateColorAsState(
        targetValue = if (selected) c.primary else c.border,
        animationSpec = StockLensMotion.standardTween(StockLensMotion.SMALL_MS),
        label = "themeBorder"
    )
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(c.surfaceElevated)
            .border(if (selected) 1.8.dp else 1.dp, borderCol, RoundedCornerShape(12.dp))
            .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Mini preview window
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(bgSwatch)
                .padding(5.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Box(Modifier.fillMaxWidth(0.6f).height(4.dp).clip(CircleShape).background(accentSwatch))
                Box(Modifier.fillMaxWidth().height(16.dp).clip(RoundedCornerShape(4.dp)).background(cardSwatch))
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Selected",
                    tint = accentSwatch,
                    modifier = Modifier.size(14.dp).align(Alignment.TopEnd)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = mode.label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) c.primary else c.textSecondary,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            fontSize = 11.sp
        )
    }
}
