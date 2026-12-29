package com.stocklens.pro.core.designsystem

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.ui.unit.IntOffset

/**
 * Centralized motion tokens and screen transition presets.
 */
object StockLensMotion {
    const val INSTANT_MS = 100
    const val SMALL_MS = 180
    const val COMPONENT_MS = 260
    const val SCREEN_MS = 320
    const val COMPLEX_MS = 440

    val StandardEasing = FastOutSlowInEasing

    fun <T> bouncySpring() = spring<T>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow
    )

    fun <T> snappySpring() = spring<T>(
        dampingRatio = Spring.DampingRatioLowBouncy,
        stiffness = Spring.StiffnessMedium
    )

    fun <T> standardTween(durationMs: Int = COMPONENT_MS) = tween<T>(
        durationMillis = durationMs,
        easing = StandardEasing
    )

    val ScreenEnter: EnterTransition =
        fadeIn(animationSpec = tween(SCREEN_MS, easing = StandardEasing)) +
            slideInHorizontally(animationSpec = tween<IntOffset>(SCREEN_MS, easing = StandardEasing)) { it / 14 }

    val ScreenExit: ExitTransition =
        fadeOut(animationSpec = tween(SMALL_MS, easing = StandardEasing))

    val ScreenPopEnter: EnterTransition =
        fadeIn(animationSpec = tween(COMPONENT_MS, easing = StandardEasing)) +
            slideInHorizontally(animationSpec = tween<IntOffset>(COMPONENT_MS, easing = StandardEasing)) { -it / 16 }

    val ScreenPopExit: ExitTransition =
        fadeOut(animationSpec = tween(SMALL_MS, easing = StandardEasing)) +
            slideOutHorizontally(animationSpec = tween<IntOffset>(SMALL_MS, easing = StandardEasing)) { it / 12 }
}
