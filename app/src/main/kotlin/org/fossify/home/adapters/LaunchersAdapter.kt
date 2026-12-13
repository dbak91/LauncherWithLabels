package org.fossify.home.adapters

import android.annotation.SuppressLint
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.bumptech.glide.request.target.DrawableImageViewTarget
import com.bumptech.glide.request.transition.Transition
import com.qtalk.recyclerviewfastscroller.RecyclerViewFastScroller
import org.fossify.commons.extensions.beVisibleIf
import org.fossify.commons.extensions.getColoredDrawableWithColor
import org.fossify.commons.extensions.getProperTextColor
import org.fossify.commons.extensions.realScreenSize
import org.fossify.home.R
import org.fossify.home.activities.SimpleActivity
import org.fossify.home.databinding.ItemDrawerLetterBannerBinding
import org.fossify.home.databinding.ItemLauncherLabelBinding
import org.fossify.home.extensions.animateScale
import org.fossify.home.extensions.config
import org.fossify.home.helpers.IconSizeOption
import org.fossify.home.interfaces.AllAppsListener
import org.fossify.home.models.AppDrawerItem
import org.fossify.home.models.AppLauncher

class LaunchersAdapter(
    val activity: SimpleActivity,
    val allAppsListener: AllAppsListener,
    val itemClick: (Any) -> Unit
) : ListAdapter<AppDrawerItem, RecyclerView.ViewHolder>(AppDrawerDiffCallback()),
    RecyclerViewFastScroller.OnPopupTextUpdate {

    private var textColor = activity.getProperTextColor()
    private var iconPadding = 0
    private var customIconSizePx: Int? = null

    init {
        setHasStableIds(true)
        calculateIconWidth()
    }

    override fun getItemId(position: Int): Long {
        return getItem(position).stableId
    }

    override fun getItemViewType(position: Int): Int {
        return when (getItem(position)) {
            is AppDrawerItem.LetterBanner -> VIEW_TYPE_BANNER
            is AppDrawerItem.AppEntry -> VIEW_TYPE_APP
        }
    }

    fun isBanner(position: Int): Boolean {
        return position in 0 until itemCount && getItemViewType(position) == VIEW_TYPE_BANNER
    }

    fun launchFirstApp(): Boolean {
        val entry = currentList.firstOrNull { it is AppDrawerItem.AppEntry } as? AppDrawerItem.AppEntry
            ?: return false
        itemClick(entry.app)
        return true
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            VIEW_TYPE_BANNER -> {
                val binding = ItemDrawerLetterBannerBinding.inflate(inflater, parent, false)
                BannerViewHolder(binding)
            }

            else -> {
                val binding = ItemLauncherLabelBinding.inflate(inflater, parent, false)
                AppViewHolder(binding)
            }
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val item = getItem(position)) {
            is AppDrawerItem.LetterBanner -> (holder as BannerViewHolder).bind(item)
            is AppDrawerItem.AppEntry -> (holder as AppViewHolder).bindView(item.app)
        }
    }

    override fun submitList(list: MutableList<AppDrawerItem>?) {
        calculateIconWidth()
        super.submitList(list)
    }

    private fun calculateIconWidth() {
        val currentColumnCount = activity.config.drawerColumnCount
        val desiredSize = IconSizeOption.fromId(activity.config.drawerIconSize).resolvePx(activity)
        if (desiredSize == null) {
            val iconWidth = activity.realScreenSize.x / currentColumnCount
            iconPadding = (iconWidth * DEFAULT_ICON_PADDING_RATIO).toInt()
            customIconSizePx = null
        } else {
            val gridMargin = activity.resources.getDimensionPixelSize(org.fossify.commons.R.dimen.smaller_margin)
            val itemPadding = activity.resources.getDimensionPixelSize(org.fossify.commons.R.dimen.small_margin)
            val availableWidth = (activity.realScreenSize.x - 2 * gridMargin) / currentColumnCount - 2 * itemPadding
            customIconSizePx = desiredSize.coerceIn(1, availableWidth.coerceAtLeast(1))
            iconPadding = 0
        }
    }

    @SuppressLint("NotifyDataSetChanged")
    fun updateTextColor(newTextColor: Int) {
        if (newTextColor != textColor) {
            textColor = newTextColor
            notifyDataSetChanged()
        }
    }

    inner class BannerViewHolder(
        private val binding: ItemDrawerLetterBannerBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(banner: AppDrawerItem.LetterBanner) {
            val isLightText = ColorUtils.calculateLuminance(textColor) > 0.5
            val fillRes = if (isLightText) R.color.fluent_banner_fill_dark else R.color.fluent_banner_fill_light
            val strokeRes = if (isLightText) R.color.fluent_banner_stroke_dark else R.color.fluent_banner_stroke_light

            val bg = (binding.letterBannerHolder.background?.mutate() as? GradientDrawable)
                ?: GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = 10f * activity.resources.displayMetrics.density
                }
            val strokePx = (1f * activity.resources.displayMetrics.density).toInt().coerceAtLeast(1)
            bg.setColor(ContextCompat.getColor(activity, fillRes))
            bg.setStroke(strokePx, ContextCompat.getColor(activity, strokeRes))
            binding.letterBannerHolder.background = bg

            binding.letterBannerTitle.text = banner.sectionLetter
            binding.letterBannerTitle.setTextColor(textColor)
            binding.letterBannerCount.text = banner.appCount.toString()
            binding.letterBannerCount.setTextColor(textColor)
        }
    }

    inner class AppViewHolder(
        private val binding: ItemLauncherLabelBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        @SuppressLint("ClickableViewAccessibility")
        fun bindView(launcher: AppLauncher): View {
            itemView.apply {
                binding.launcherLabel.text = launcher.title
                binding.launcherLabel.setTextColor(textColor)
                binding.launcherLabel.beVisibleIf(activity.config.showDrawerAppLabels)
                applyIconSizing()

                if (launcher.drawable != null && binding.launcherIcon.tag == true) {
                    binding.launcherIcon.setImageDrawable(launcher.drawable)
                } else {
                    val placeholderDrawable = activity.resources.getColoredDrawableWithColor(
                        drawableId = R.drawable.placeholder_drawable,
                        color = launcher.thumbnailColor
                    )
                    Glide.with(activity)
                        .load(launcher.drawable)
                        .placeholder(placeholderDrawable)
                        .diskCacheStrategy(DiskCacheStrategy.RESOURCE)
                        .into(object : DrawableImageViewTarget(binding.launcherIcon) {
                            override fun onResourceReady(
                                resource: Drawable,
                                transition: Transition<in Drawable>?
                            ) {
                                super.onResourceReady(resource, transition)
                                binding.launcherIcon.tag = true
                            }
                        })
                }

                setOnClickListener { itemClick(launcher) }
                setOnLongClickListener {
                    val location = IntArray(2)
                    getLocationOnScreen(location)
                    allAppsListener.onAppLauncherLongPressed(
                        x = (location[0] + width / 2).toFloat(),
                        y = location[1].toFloat(),
                        appLauncher = launcher
                    )
                    true
                }

                setOnTouchListener { _, event ->
                    when (event.action) {
                        MotionEvent.ACTION_DOWN -> {
                            binding.launcherIcon.drawable?.alpha = LAUNCHER_ALPHA_PRESSED
                            animateScale(
                                from = LAUNCHER_SCALE_NORMAL,
                                to = LAUNCHER_SCALE_PRESSED,
                                duration = LAUNCHER_SCALE_UP_DURATION
                            )
                        }

                        MotionEvent.ACTION_UP,
                        MotionEvent.ACTION_CANCEL -> {
                            binding.launcherIcon.drawable?.alpha = LAUNCHER_ALPHA_NORMAL
                            animateScale(
                                from = LAUNCHER_SCALE_PRESSED,
                                to = LAUNCHER_SCALE_NORMAL,
                                duration = LAUNCHER_SCALE_DOWN_DURATION
                            )
                        }
                    }
                    false
                }
            }

            return itemView
        }

        private fun applyIconSizing() {
            val layoutParams = binding.launcherIcon.layoutParams
            val targetSize = customIconSizePx
            if (targetSize != null) {
                if (layoutParams.width != targetSize || layoutParams.height != targetSize) {
                    layoutParams.width = targetSize
                    layoutParams.height = targetSize
                    binding.launcherIcon.layoutParams = layoutParams
                }
                binding.launcherIcon.setPadding(0, 0, 0, 0)
            } else {
                val defaultHeight = activity.resources.getDimensionPixelSize(R.dimen.launcher_icon_size)
                if (
                    layoutParams.width != ViewGroup.LayoutParams.MATCH_PARENT ||
                    layoutParams.height != defaultHeight
                ) {
                    layoutParams.width = ViewGroup.LayoutParams.MATCH_PARENT
                    layoutParams.height = defaultHeight
                    binding.launcherIcon.layoutParams = layoutParams
                }
                binding.launcherIcon.setPadding(iconPadding, iconPadding, iconPadding, 0)
            }
        }
    }

    override fun onChange(position: Int) = currentList.getOrNull(position)?.sectionLetter ?: ""

    companion object {
        private const val VIEW_TYPE_BANNER = 0
        private const val VIEW_TYPE_APP = 1
        private const val LAUNCHER_SCALE_NORMAL = 1f
        private const val LAUNCHER_SCALE_PRESSED = 1.15f
        private const val LAUNCHER_SCALE_UP_DURATION = 100L
        private const val LAUNCHER_SCALE_DOWN_DURATION = 50L
        private const val LAUNCHER_ALPHA_NORMAL = 255
        private const val LAUNCHER_ALPHA_PRESSED = 220
        private const val DEFAULT_ICON_PADDING_RATIO = 0.1f
    }
}

private class AppDrawerDiffCallback : DiffUtil.ItemCallback<AppDrawerItem>() {
    override fun areItemsTheSame(oldItem: AppDrawerItem, newItem: AppDrawerItem): Boolean {
        return oldItem.stableId == newItem.stableId
    }

    override fun areContentsTheSame(oldItem: AppDrawerItem, newItem: AppDrawerItem): Boolean {
        return when {
            oldItem is AppDrawerItem.LetterBanner && newItem is AppDrawerItem.LetterBanner -> {
                oldItem == newItem
            }

            oldItem is AppDrawerItem.AppEntry && newItem is AppDrawerItem.AppEntry -> {
                oldItem.app.title == newItem.app.title &&
                        oldItem.app.order == newItem.app.order &&
                        oldItem.app.thumbnailColor == newItem.app.thumbnailColor &&
                        oldItem.app.drawable != null &&
                        newItem.app.drawable != null
            }

            else -> false
        }
    }
}
