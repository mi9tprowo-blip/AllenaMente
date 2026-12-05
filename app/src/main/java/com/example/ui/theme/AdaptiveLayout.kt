package com.example.ui.theme

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Material 3 container-driven Window Width Classes for phones, foldables, tablets, and ChromeOS.
 * Computed from actual available container constraints (BoxWithConstraints) so split-screen
 * multi-window and foldable hinge transitions adapt dynamically without relying on screen pixels.
 */
enum class AppWidthClass {
    /** < 600.dp — Portrait phones and narrow split-screen windows. */
    COMPACT,
    /** 600.dp..839.dp — Foldables unfolded, small tablets portrait, large phones landscape. */
    MEDIUM,
    /** >= 840.dp — Tablets landscape, large tablets portrait, ChromeOS / desktop windows. */
    EXPANDED
}

@Immutable
data class AdaptiveLayoutInfo(
    val widthClass: AppWidthClass = AppWidthClass.COMPACT,
    val availableWidth: Dp = 412.dp,
    val availableHeight: Dp = 915.dp
) {
    /** True on Medium & Expanded containers (foldables, tablets, wide landscape). */
    val isTabletOrFoldable: Boolean get() = widthClass != AppWidthClass.COMPACT

    /** True on Expanded containers (>= 840.dp) that support side-by-side canonical 2-pane layouts. */
    val useTwoPaneLayout: Boolean get() = widthClass == AppWidthClass.EXPANDED

    /** Replace bottom NavigationBar with left NavigationRail on Medium & Expanded screens. */
    val useNavigationRail: Boolean get() = widthClass != AppWidthClass.COMPACT

    /** True when vertical space is tight (e.g. phone in landscape). */
    val isCompactHeight: Boolean get() = availableHeight < 500.dp

    /** Number of columns for the Core Suite catalog grid inside its pane. */
    val catalogColumns: Int
        get() = when (widthClass) {
            AppWidthClass.COMPACT -> 2
            AppWidthClass.MEDIUM -> 3
            // In EXPANDED mode the catalog shares horizontal space with the supporting detail pane.
            AppWidthClass.EXPANDED -> if (availableWidth >= 1160.dp) 3 else 2
        }

    /** Comfortable max readable width for single-column focused screens (games, settings, etc.). */
    val gameBoardMaxWidth: Dp
        get() = when (widthClass) {
            AppWidthClass.COMPACT -> 600.dp
            AppWidthClass.MEDIUM -> 680.dp
            AppWidthClass.EXPANDED -> 740.dp
        }
}

object AdaptiveLayoutCalculator {
    fun compute(maxWidth: Dp, maxHeight: Dp): AdaptiveLayoutInfo {
        val widthClass = when {
            maxWidth >= 840.dp -> AppWidthClass.EXPANDED
            maxWidth >= 600.dp -> AppWidthClass.MEDIUM
            else -> AppWidthClass.COMPACT
        }
        return AdaptiveLayoutInfo(
            widthClass = widthClass,
            availableWidth = maxWidth,
            availableHeight = maxHeight
        )
    }
}

val LocalAdaptiveLayout = staticCompositionLocalOf { AdaptiveLayoutInfo() }

/**
 * Provides container-measured [AdaptiveLayoutInfo] to the Compose subtree via [LocalAdaptiveLayout].
 */
@Composable
fun ProvideAdaptiveLayout(
    modifier: Modifier = Modifier,
    content: @Composable (AdaptiveLayoutInfo) -> Unit
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val info = remember(maxWidth, maxHeight) {
            AdaptiveLayoutCalculator.compute(maxWidth, maxHeight)
        }
        CompositionLocalProvider(LocalAdaptiveLayout provides info) {
            content(info)
        }
    }
}
