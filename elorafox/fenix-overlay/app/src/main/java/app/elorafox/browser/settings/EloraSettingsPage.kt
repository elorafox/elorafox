/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package app.elorafox.browser.settings

import android.content.Context
import android.graphics.Canvas
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.drawable.GradientDrawable
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewOutlineProvider
import android.widget.FrameLayout
import androidx.annotation.ColorInt
import androidx.appcompat.R as appcompatR
import androidx.appcompat.content.res.AppCompatResources
import androidx.appcompat.widget.Toolbar
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.drawable.toDrawable
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.doOnAttach
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import androidx.preference.Preference
import androidx.preference.PreferenceCategory
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.PreferenceGroupAdapter
import androidx.recyclerview.widget.RecyclerView
import app.elorafox.browser.insetsInsideWindowPadding
import app.elorafox.browser.ui.EloraBehind
import app.elorafox.browser.ui.EloraPageGlass
import app.elorafox.browser.ui.EloraPageGlassDrawable
import com.google.android.material.R as materialR
import mozilla.components.compose.base.theme.EloraAccent
import mozilla.components.support.ktx.android.content.getColorFromAttr
import mozilla.components.ui.icons.R as iconsR
import org.mozilla.fenix.R

private const val LIGHT_LUMINANCE = 0.5
private const val TOP_SPACE_DP = 10
private const val BOTTOM_SPACE_DP = 16
internal const val SHEET_CORNER_DP = 28
internal const val TOOLBAR_HEIGHT_DP = 72
private const val HEADER_TINT = 0.7f
private const val OPAQUE = 255

/** A preference that sits directly on the page instead of on a card. */
interface EloraPlainPreference

/**
 * ELORAFOX: puts a preference list on an EloraFox settings page: its own header, and rows grouped on rounded cards.
 *
 * Call it from onCreateView with the view the preference library made. The page draws behind the system bars, so the
 * fragment must not be a SystemInsetsPaddedFragment, and it should hide the activity's toolbar.
 *
 * @param content The view returned by [PreferenceFragmentCompat.onCreateView].
 * @param title The title of the page.
 * @param onSearch Shows a search button that runs this, if given.
 */
fun PreferenceFragmentCompat.eloraSettingsPage(
    content: View,
    title: CharSequence,
    onSearch: (() -> Unit)? = null,
): View {
    val context = requireContext()
    val colors = EloraPageColors(context)
    val list = listView
    setDivider(null)
    list.clipToPadding = false
    val topSpace = TOP_SPACE_DP.dp(context).toInt()
    list.addItemDecoration(EloraSheetDecoration(colors.page, SHEET_CORNER_DP.dp(context), topSpace))
    list.addItemDecoration(EloraCardDecoration(context, colors.card))

    // The header slides away with the list and comes back as soon as the list is scrolled up, see EloraPage
    val toolbar = eloraToolbar(context, title, onSearch)
    val toolbarHeight = TOOLBAR_HEIGHT_DP.dp(context).toInt()
    val fade =
        View(context).apply {
            background =
                GradientDrawable(
                    GradientDrawable.Orientation.TOP_BOTTOM,
                    HEADER_FADE.map { ColorUtils.setAlphaComponent(colors.header, (it * OPAQUE).toInt()) }.toIntArray(),
                )
            alpha = 0f
        }
    val page =
        FrameLayout(context).apply {
            background = colors.glass?.let { EloraPageGlassDrawable(it) } ?: colors.header.toDrawable()
            addView(content, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
            addView(fade, FrameLayout.LayoutParams(MATCH_PARENT, toolbarHeight))
            addView(toolbar, FrameLayout.LayoutParams(MATCH_PARENT, toolbarHeight))
        }
    fun moveHeader(scrolledBy: Int) {
        val isAtTop = !list.canScrollVertically(-1)
        val offset = if (isAtTop) 0f else (toolbar.translationY - scrolledBy).coerceIn(-toolbar.bottom.toFloat(), 0f)
        toolbar.translationY = offset
        fade.translationY = offset.coerceAtLeast(-toolbarHeight.toFloat())
        fade.alpha =
            if (isAtTop) 0f else (list.computeVerticalScrollOffset() / toolbarHeight.toFloat()).coerceIn(0f, 1f)
    }
    list.addOnScrollListener(
        object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) = moveHeader(dy)
        }
    )
    // Rows that are hidden after the page has opened can bring the list back to its top without scrolling
    list.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> moveHeader(0) }
    list.isVerticalScrollBarEnabled = false

    val bottomSpace = BOTTOM_SPACE_DP.dp(context).toInt()
    // Before Android 13 the window may keep the insets for itself, so there must be room for the header without them too
    list.updatePadding(top = toolbarHeight + topSpace, bottom = bottomSpace)
    ViewCompat.setOnApplyWindowInsetsListener(page) { view, insets ->
        val space =
            view.insetsInsideWindowPadding(insets).getInsets(
                WindowInsetsCompat.Type.systemBars() or
                    WindowInsetsCompat.Type.displayCutout() or
                    WindowInsetsCompat.Type.ime()
            )
        view.updatePadding(left = space.left, right = space.right)
        toolbar.updateLayoutParams<FrameLayout.LayoutParams> { topMargin = space.top }
        fade.updateLayoutParams { height = space.top + toolbarHeight }
        val top = space.top + toolbarHeight + topSpace
        // Rows that were laid out before the space was known would stay where they are, under the header
        val mustMoveDown = top != list.paddingTop && list.childCount > 0 && !list.canScrollVertically(-1)
        list.updatePadding(top = top, bottom = space.bottom + bottomSpace)
        if (mustMoveDown) list.scrollToPosition(0)
        insets
    }
    page.doOnAttach { ViewCompat.requestApplyInsets(it) }
    return page
}

private fun PreferenceFragmentCompat.eloraToolbar(context: Context, title: CharSequence, onSearch: (() -> Unit)?) =
    Toolbar(context).apply {
        fun icon(id: Int, color: Int = materialR.attr.colorOnSurface) =
            AppCompatResources.getDrawable(context, id)?.mutate()?.apply {
                setTint(context.getColorFromAttr(color))
            }

        minimumHeight = TOOLBAR_HEIGHT_DP.dp(context).toInt()
        setTitleTextAppearance(context, R.style.AppBarTitleTextStyle)
        this.title = title
        navigationIcon = icon(iconsR.drawable.mozac_ic_back_24, appcompatR.attr.colorPrimary)
        setNavigationContentDescription(appcompatR.string.abc_action_bar_up_description)
        setNavigationOnClickListener { requireActivity().onBackPressedDispatcher.onBackPressed() }
        if (onSearch != null) {
            menu.add(R.string.settings_search_button_content_description).apply {
                icon = icon(iconsR.drawable.mozac_ic_search_24)
                setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS)
                setOnMenuItemClickListener {
                    onSearch()
                    true
                }
            }
        }
    }

/** Draws the page's sheet behind the rows, with rounded top corners. It scrolls with the first row. */
private class EloraSheetDecoration(@ColorInt color: Int, private val corner: Float, private val topSpace: Int) :
    RecyclerView.ItemDecoration() {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }

    override fun onDraw(canvas: Canvas, parent: RecyclerView, state: RecyclerView.State) {
        val first = parent.getChildAt(0)
        val firstTop =
            when {
                first == null -> parent.paddingTop
                parent.getChildAdapterPosition(first) > 0 -> 0
                else -> first.top
            }
        val top = (firstTop - topSpace).toFloat().coerceAtLeast(-corner)
        canvas.drawRoundRect(0f, top, parent.width.toFloat(), parent.height + corner, corner, corner, paint)
    }
}

/** The same colors as [eloraPalette], for pages made of views. */
internal class EloraPageColors(context: Context) {
    private val surface = context.getColorFromAttr(materialR.attr.colorSurface)
    private val isLight = ColorUtils.calculateLuminance(surface) > LIGHT_LUMINANCE
    private val isPureBlack = surface == android.graphics.Color.BLACK

    val glass =
        EloraBehind.backdrop?.takeUnless { isPureBlack }?.let {
            EloraPageGlass(it, Color(surface), Color(context.getColorFromAttr(materialR.attr.colorOnSurface)))
        }

    @ColorInt
    val header: Int =
        if (glass != null) {
            glass.average.toArgb()
        } else if (isLight) {
            EloraAccent.current.page.header.toArgb()
        } else if (isPureBlack) {
            surface
        } else {
            ColorUtils.blendARGB(surface, context.getColorFromAttr(materialR.attr.colorPrimaryContainer), HEADER_TINT)
        }

    @ColorInt
    val page: Int =
        when {
            glass != null -> Color(surface).copy(alpha = GLASS_SHEET_ALPHA).toArgb()
            isLight -> EloraAccent.current.page.cardSheet.toArgb()
            else -> surface
        }

    @ColorInt
    val card: Int =
        when {
            glass != null -> Color.White.copy(if (isLight) GLASS_CARD_ALPHA_LIGHT else GLASS_CARD_ALPHA_DARK).toArgb()
            isLight -> Color.White.toArgb()
            else -> context.getColorFromAttr(materialR.attr.colorSurfaceContainer)
        }
}

/** Draws neighbouring rows as one rounded card, split by thin gaps. Category titles start a new card. */
internal class EloraCardDecoration(context: Context, @ColorInt cardColor: Int) : RecyclerView.ItemDecoration() {
    private val margin = 14.dp(context).toInt()
    private val gap = 2.dp(context).toInt()
    private val outerCorner = 20.dp(context)
    private val innerCorner = 4.dp(context)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cardColor }
    private val cardAlpha = paint.alpha
    private val path = Path()

    override fun getItemOffsets(outRect: Rect, view: View, parent: RecyclerView, state: RecyclerView.State) {
        if (parent.isCard(parent.getChildAdapterPosition(view))) {
            outRect.set(margin, 0, margin, gap)
        } else {
            outRect.setEmpty()
        }
    }

    override fun onDraw(canvas: Canvas, parent: RecyclerView, state: RecyclerView.State) {
        for (index in 0 until parent.childCount) {
            val row = parent.getChildAt(index)
            val position = parent.getChildAdapterPosition(row)
            if (!parent.isCard(position)) continue

            val isFirst = !parent.isCard(position - 1)
            val isLast = !parent.isCard(position + 1)
            val top = if (isFirst) outerCorner else innerCorner
            val bottom = if (isLast) outerCorner else innerCorner
            path.reset()
            path.addRoundRect(
                row.left + row.translationX,
                row.top + row.translationY,
                row.right + row.translationX,
                row.bottom + row.translationY,
                floatArrayOf(top, top, top, top, bottom, bottom, bottom, bottom),
                Path.Direction.CW,
            )
            paint.alpha = (row.alpha * cardAlpha).toInt()
            canvas.drawPath(path, paint)
            row.clipPressEffect(isFirst, isLast)
        }
    }

    /** Keeps the touch ripple inside the card's rounded ends. */
    private fun View.clipPressEffect(isFirst: Boolean, isLast: Boolean) {
        val current = outlineProvider as? CardOutline
        if (current?.isFirst == isFirst && current.isLast == isLast) return
        outlineProvider = CardOutline(isFirst, isLast, outerCorner)
        clipToOutline = true
    }

    private fun RecyclerView.isCard(position: Int): Boolean {
        val adapter = adapter as? PreferenceGroupAdapter ?: return false
        if (position !in 0 until adapter.itemCount) return false
        val preference: Preference? = adapter.getItem(position)
        return preference != null &&
            preference !is PreferenceCategory &&
            preference !is EloraPlainPreference &&
            preference.layoutResource != R.layout.preference_spacer
    }

    private class CardOutline(val isFirst: Boolean, val isLast: Boolean, private val corner: Float) :
        ViewOutlineProvider() {
        override fun getOutline(view: View, outline: Outline) {
            // Rounding only one end: let the other end's corners fall outside the row
            val overflow = corner.toInt()
            val top = if (isFirst) 0 else -overflow
            val bottom = if (isLast) view.height else view.height + overflow
            outline.setRoundRect(0, top, view.width, bottom, if (isFirst || isLast) corner else 0f)
        }
    }

}

private fun Int.dp(context: Context): Float = this * context.resources.displayMetrics.density
