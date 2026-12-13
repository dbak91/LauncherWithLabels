package org.fossify.home.helpers

import android.content.Context
import androidx.annotation.DimenRes
import androidx.annotation.StringRes
import org.fossify.home.R

/**
 * Represents the selectable icon size presets for the home screen and app drawer.
 */
enum class IconSizeOption(
    val id: Int,
    @param:StringRes val labelResId: Int,
    @param:DimenRes val dimenResId: Int?
) {
    DEFAULT(ICON_SIZE_DEFAULT, R.string.icon_size_default, null),
    SMALL(ICON_SIZE_SMALL, R.string.icon_size_small, R.dimen.icon_size_small),
    COMPACT(ICON_SIZE_COMPACT, R.string.icon_size_compact, R.dimen.icon_size_compact),
    MEDIUM(ICON_SIZE_MEDIUM, R.string.icon_size_medium, R.dimen.icon_size_medium),
    LARGE(ICON_SIZE_LARGE, R.string.icon_size_large, R.dimen.icon_size_large),
    EXTRA_LARGE(ICON_SIZE_EXTRA_LARGE, R.string.icon_size_extra_large, R.dimen.icon_size_extra_large);

    fun resolvePx(context: Context): Int? = dimenResId?.let {
        context.resources.getDimensionPixelSize(it)
    }

    companion object {
        fun fromId(id: Int): IconSizeOption = entries.firstOrNull { it.id == id } ?: DEFAULT
    }
}
