package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.TrafficLightCode
import com.example.domain.TrafficLightInfo
import com.example.ui.theme.AmberBg
import com.example.ui.theme.AmberBorder
import com.example.ui.theme.AmberLight
import com.example.ui.theme.AmberText
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.BorderOutline
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ErrorBorder
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.ErrorTint
import com.example.ui.theme.PureSurface
import com.example.ui.theme.SuccessBorder
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessTint
import com.example.ui.theme.SurfaceContainer
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary

fun trafficDotColor(code: TrafficLightCode): Color = when (code) {
    TrafficLightCode.GREEN -> SuccessGreen
    TrafficLightCode.YELLOW -> AmberWarn
    TrafficLightCode.RED -> ErrorRed
    TrafficLightCode.PENDING_EARLY -> AmberLight
}

@Composable
fun TrafficLightDot(
    code: TrafficLightCode,
    size: Dp = 10.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(trafficDotColor(code))
    )
}

@Composable
fun TrafficLightBadge(
    info: TrafficLightInfo,
    showDot: Boolean = false,
    onClick: (() -> Unit)? = null,
    testTag: String = "traffic_light_badge",
    modifier: Modifier = Modifier
) {
    val (bg, fg, border) = when (info.code) {
        TrafficLightCode.GREEN -> Triple(SuccessTint, EmeraldPrimary, SuccessBorder)
        TrafficLightCode.YELLOW -> Triple(AmberBg, AmberText, AmberBorder)
        TrafficLightCode.RED -> Triple(ErrorTint, ErrorRed, ErrorBorder)
        TrafficLightCode.PENDING_EARLY -> Triple(SurfaceContainer, TextSecondary, BorderOutline)
    }

    Surface(
        shape = CircleShape,
        color = bg,
        border = BorderStroke(1.dp, border),
        modifier = modifier
            .defaultMinSize(minHeight = 32.dp)
            .clip(CircleShape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            if (showDot) {
                TrafficLightDot(code = info.code, size = 8.dp)
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = info.label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun KpiCard(
    title: String,
    value: String,
    valueSuffix: String? = null,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    trailingDotColor: Color? = null,
    onClick: (() -> Unit)? = null,
    testTag: String = "kpi_card",
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = PureSurface,
        border = BorderStroke(1.dp, BorderOutline),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.padding(16.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.Bottom,
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Text(
                        text = value,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = valueColor
                    )
                    if (!valueSuffix.isNullOrBlank()) {
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = valueSuffix,
                            style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                            color = TextMuted,
                            modifier = Modifier.padding(bottom = 3.dp)
                        )
                    }
                }
            }
            if (trailingDotColor != null) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(trailingDotColor)
                )
            }
        }
    }
}

@Composable
fun StudioCard(
    modifier: Modifier = Modifier,
    borderColor: Color = BorderOutline,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = PureSurface,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier.fillMaxWidth()
    ) {
        content()
    }
}

@Composable
fun EmptyStateBox(
    message: String,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(PureSurface)
            .border(1.dp, BorderOutline, RoundedCornerShape(12.dp))
            .padding(32.dp)
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )
    }
}
