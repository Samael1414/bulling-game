package com.example.bullynggame.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

internal data class AdaptiveScreenInfo(
    val maxWidth: Dp,
    val maxHeight: Dp,
    val contentMaxWidth: Dp,
    val isLandscape: Boolean,
    val isTablet: Boolean
)

internal val LocalAdaptiveScreenInfo = staticCompositionLocalOf {
    AdaptiveScreenInfo(
        maxWidth = 0.dp,
        maxHeight = 0.dp,
        contentMaxWidth = 0.dp,
        isLandscape = false,
        isTablet = false
    )
}

@Composable
internal fun AdaptiveScrollableScreen(
    backgroundColor: Color,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    horizontalAlignment: Alignment.Horizontal = Alignment.CenterHorizontally,
    verticalArrangement: Arrangement.Vertical = Arrangement.Center,
    content: @Composable ColumnScope.(isLandscape: Boolean) -> Unit
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundColor)
    ) {
        val minContentHeight = (maxHeight -
                contentPadding.calculateTopPadding() -
                contentPadding.calculateBottomPadding())
            .coerceAtLeast(0.dp)
        val isLandscape = maxWidth > maxHeight
        val isTablet = minOf(maxWidth, maxHeight) >= 600.dp
        val maxContentWidth = when {
            isLandscape && isTablet -> 1100.dp
            isLandscape -> 780.dp
            isTablet -> 640.dp
            else -> maxWidth
        }
        val screenInfo = AdaptiveScreenInfo(
            maxWidth = maxWidth,
            maxHeight = maxHeight,
            contentMaxWidth = maxContentWidth,
            isLandscape = isLandscape,
            isTablet = isTablet
        )

        CompositionLocalProvider(LocalAdaptiveScreenInfo provides screenInfo) {
            Box(
                modifier = Modifier
                    .fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = maxContentWidth)
                        .fillMaxWidth()
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(contentPadding)
                        .heightIn(min = minContentHeight),
                    horizontalAlignment = horizontalAlignment,
                    verticalArrangement = verticalArrangement
                ) {
                    content(isLandscape)
                }
            }
        }
    }
}
