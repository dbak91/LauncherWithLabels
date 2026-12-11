package org.fossify.home.extensions

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.RoundedCorner.POSITION_TOP_LEFT
import android.view.RoundedCorner.POSITION_TOP_RIGHT
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import org.fossify.commons.extensions.getProperBackgroundColor
import org.fossify.commons.helpers.isSPlus
import org.fossify.home.R

fun View.animateScale(
    from: Float,
    to: Float,
    duration: Long,
) = animate()
    .scaleX(to)
    .scaleY(to)
    .setDuration(duration)
    .setInterpolator(AccelerateDecelerateInterpolator())
    .withStartAction {
        scaleX = from
        scaleY = from
    }

fun View.setupDrawerBackground() {
    val baseColor = context.getProperBackgroundColor()
    val isLight = ColorUtils.calculateLuminance(baseColor) > 0.5
    val scrimColor = ContextCompat.getColor(
        context,
        if (isLight) R.color.fluent_drawer_light else R.color.fluent_drawer_dark
    )
    // Blend a touch of the user's configured theme color with our frosted glass scrim
    val drawerFill = ColorUtils.setAlphaComponent(
        ColorUtils.blendARGB(scrimColor, baseColor, 0.25f),
        208
    )
    val rimColor = if (isLight) {
        Color.argb(40, 0, 0, 0)
    } else {
        Color.argb(46, 255, 255, 255)
    }

    val fallbackRadius = 24f * resources.displayMetrics.density
    var topLeftRadius = fallbackRadius
    var topRightRadius = fallbackRadius
    val insets = rootWindowInsets
    if (isSPlus() && insets != null) {
        val cornerRight = insets.getRoundedCorner(POSITION_TOP_RIGHT)?.radius?.toFloat() ?: 0f
        val cornerLeft = insets.getRoundedCorner(POSITION_TOP_LEFT)?.radius?.toFloat() ?: 0f
        if (cornerLeft > 0f) topLeftRadius = cornerLeft
        if (cornerRight > 0f) topRightRadius = cornerRight
    }

    val strokePx = (1f * resources.displayMetrics.density).toInt().coerceAtLeast(1)
    background = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        setColor(drawerFill)
        setStroke(strokePx, rimColor)
        cornerRadii = floatArrayOf(
            topLeftRadius, topLeftRadius,
            topRightRadius, topRightRadius,
            0f, 0f,
            0f, 0f
        )
    }
}