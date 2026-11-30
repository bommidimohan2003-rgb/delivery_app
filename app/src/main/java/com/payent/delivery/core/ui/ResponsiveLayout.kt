package com.payent.delivery.core.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Screen-size and density metrics for responsive mobile layouts across compact (320-359dp),
 * standard (360-479dp), and large/foldable/tablet (480dp+) viewports, including short/landscape screens.
 */
@Immutable
data class ResponsiveMetrics(
    val screenWidthDp: Int,
    val screenHeightDp: Int,
    val isCompactWidth: Boolean,
    val isExpandedWidth: Boolean,
    val isCompactHeight: Boolean,
    val isLandscape: Boolean,
    val horizontalPadding: Dp,
    val cardPadding: Dp,
    val maxContentWidth: Dp,
    val bottomDockClearance: Dp
)

@Composable
fun rememberResponsiveMetrics(): ResponsiveMetrics {
    val configuration = LocalConfiguration.current
    val widthDp = configuration.screenWidthDp
    val heightDp = configuration.screenHeightDp
    val isCompactWidth = widthDp < 360
    val isExpandedWidth = widthDp >= 520
    val isCompactHeight = heightDp < 660
    val isLandscape = widthDp > heightDp
    val horizontalPadding = when {
        widthDp < 345 -> 12.dp
        widthDp < 390 -> 16.dp
        else -> 20.dp
    }
    val cardPadding = if (isCompactWidth) 12.dp else 16.dp
    return ResponsiveMetrics(
        screenWidthDp = widthDp,
        screenHeightDp = heightDp,
        isCompactWidth = isCompactWidth,
        isExpandedWidth = isExpandedWidth,
        isCompactHeight = isCompactHeight,
        isLandscape = isLandscape,
        horizontalPadding = horizontalPadding,
        cardPadding = cardPadding,
        maxContentWidth = 580.dp,
        bottomDockClearance = 104.dp
    )
}

/**
 * Centers content cleanly on wider displays/tablets while remaining full-width on standard phones.
 */
@Composable
fun CenteredResponsiveContainer(
    modifier: Modifier = Modifier,
    maxWidth: Dp = 580.dp,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = maxWidth),
            content = content
        )
    }
}
