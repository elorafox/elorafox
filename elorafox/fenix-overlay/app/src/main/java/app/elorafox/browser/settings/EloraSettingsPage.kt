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
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.ViewOutlineProvider
import android.widget.LinearLayout
import androidx.annotation.ColorInt
import androidx.appcompat.R as appcompatR
import androidx.appcompat.content.res.AppCompatResources
import androidx.appcompat.widget.Toolbar
import androidx.core.graphics.ColorUtils
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.doOnAttach
import androidx.core.view.updatePadding
import androidx.preference.Preference
import androidx.preference.PreferenceCategory
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.PreferenceGroupAdapter
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.R as materialR
import mozilla.components.support.ktx.android.content.getColorFromAttr
import mozilla.components.ui.icons.R as iconsR
import org.mozilla.fenix.R

private const val LIGHT_LUMINANCE = 0.5
private const val TOP_SPACE_DP = 10
private const val BOTTOM_SPACE_DP = 16
private const val SHEET_CORNER_DP = 28
private const val TOOLBAR_HEIGHT_DP = 72
private const val HEADER_TINT = 0.7f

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
    list.addItemDecoration(EloraCardDecoration(context, colors.card))

    content.setBackgroundColor(colors.page)
    content.outlineProvider = SheetOutline(SHEET_CORNER_DP.dp(context).toInt())
    content.clipToOutline = true

    val page =
        LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(colors.header)
            addView(eloraToolbar(context, title, onSearch), LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
            addView(content, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))
        }
    val topSpace = TOP_SPACE_DP.dp(context).toInt()
    val bottomSpace = BOTTOM_SPACE_DP.dp(context).toInt()
    ViewCompat.setOnApplyWindowInsetsListener(page) { view, insets ->
        val space =
            insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or
                    WindowInsetsCompat.Type.displayCutout() or
                    WindowInsetsCompat.Type.ime()
            )
        view.updatePadding(left = space.left, top = space.top, right = space.right)
        list.updatePadding(top = topSpace, bottom = space.bottom + bottomSpace)
        insets
    }
    page.doOnAttach { ViewCompat.requestApplyInsets(it) }
    return page
}

private fun PreferenceFragmentCompat.eloraToolbar(context: Context, title: CharSequence, onSearch: (() -> Unit)?) =
    Toolbar(context).apply {
        fun icon(id: Int) =
            AppCompatResources.getDrawable(context, id)?.mutate()?.apply {
                setTint(context.getColorFromAttr(materialR.attr.colorOnSurface))
            }

        minimumHeight = TOOLBAR_HEIGHT_DP.dp(context).toInt()
        setTitleTextAppearance(context, R.style.AppBarTitleTextStyle)
        this.title = title
        navigationIcon = icon(iconsR.drawable.mozac_ic_back_24)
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

/** Rounds the top corners of the page's sheet: the bottom ones fall outside of it. */
private class SheetOutline(private val corner: Int) : ViewOutlineProvider() {
    override fun getOutline(view: View, outline: Outline) {
        outline.setRoundRect(0, 0, view.width, view.height + corner, corner.toFloat())
    }
}

/** The same colors as [eloraPalette], for pages made of views. */
private class EloraPageColors(context: Context) {
    private val surface = context.getColorFromAttr(materialR.attr.colorSurface)
    private val isLight = ColorUtils.calculateLuminance(surface) > LIGHT_LUMINANCE

    @ColorInt
    val header: Int =
        if (isLight) {
            0xFFE1ECFA.toInt()
        } else {
            ColorUtils.blendARGB(surface, context.getColorFromAttr(materialR.attr.colorPrimaryContainer), HEADER_TINT)
        }

    @ColorInt
    val page: Int = if (isLight) 0xFFF1F5FC.toInt() else surface

    @ColorInt
    val card: Int = if (isLight) 0xFFFFFFFF.toInt() else context.getColorFromAttr(materialR.attr.colorSurfaceContainer)
}

/** Draws neighbouring rows as one rounded card, split by thin gaps. Category titles start a new card. */
private class EloraCardDecoration(context: Context, @ColorInt cardColor: Int) : RecyclerView.ItemDecoration() {
    private val margin = 14.dp(context).toInt()
    private val gap = 2.dp(context).toInt()
    private val outerCorner = 20.dp(context)
    private val innerCorner = 4.dp(context)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cardColor }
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
            paint.alpha = (row.alpha * OPAQUE).toInt()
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
        return preference != null && preference !is PreferenceCategory && preference !is EloraPlainPreference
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

    private companion object {
        const val OPAQUE = 255
    }
}

private fun Int.dp(context: Context): Float = this * context.resources.displayMetrics.density
