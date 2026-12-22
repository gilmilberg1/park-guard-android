package app.parkguard

import android.app.Activity
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.google.android.material.button.MaterialButton

/** The "night" design: dark surfaces, mint accent, amber for "needs you", red for the alert. */
object Ui {
    const val BG = 0xFF0C1012.toInt()
    const val SURF = 0xFF171D20.toInt()
    const val SURF2 = 0xFF21292D.toInt()
    const val LINE = 0xFF2A3338.toInt()
    const val INK = 0xFFE8EEF0.toInt()
    const val SUB = 0xFF94A0A6.toInt()
    const val MUTED = 0xFF6B777D.toInt()
    const val MINT = 0xFF5EEAD4.toInt()
    const val MINT_D = 0xFF123C37.toInt()
    const val AMBER = 0xFFFFB84D.toInt()
    const val AMBER_D = 0xFF33260F.toInt()
    const val RED = 0xFFFF5C5C.toInt()
    const val RED_D = 0xFF3D1418.toInt()
    /** Text on mint, amber or red buttons. */
    const val ON_ACCENT = 0xFF0C1012.toInt()
}

fun Context.dp(v: Int): Int = (v * resources.displayMetrics.density + 0.5f).toInt()

private fun lp(w: Int = ViewGroup.LayoutParams.MATCH_PARENT, h: Int = ViewGroup.LayoutParams.WRAP_CONTENT) =
    LinearLayout.LayoutParams(w, h)

fun Context.icon(kind: IconView.Kind, color: Int, bg: Int = Ui.SURF): IconView = IconView(this, kind, color, bg)

/**
 * Sets up a scrolling page with the app header. Returns the container for the
 * page's content; clear and refill it to refresh the page.
 */
fun Activity.buildPage(title: String, subtitle: String?, onSettings: (() -> Unit)?): LinearLayout {
    window.statusBarColor = Ui.BG
    window.navigationBarColor = Ui.BG
    val scroll = ScrollView(this).apply {
        setBackgroundColor(Ui.BG)
        isFillViewport = true
        fitsSystemWindows = true
        layoutDirection = View.LAYOUT_DIRECTION_RTL
    }
    val col = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(18), dp(10), dp(18), dp(28))
        layoutDirection = View.LAYOUT_DIRECTION_RTL
    }
    scroll.addView(col, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

    val header = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(0, dp(8), 0, dp(16))
    }
    header.addView(icon(IconView.Kind.LOGO, Ui.MINT, Ui.BG), lp(dp(34), dp(34)).apply { marginEnd = dp(12) })
    val titles = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    titles.addView(tv(title, 22f, bold = true))
    if (subtitle != null) titles.addView(tv(subtitle, 13f, color = Ui.SUB))
    header.addView(titles, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
    if (onSettings != null) {
        val gear = icon(IconView.Kind.SLIDERS, Ui.SUB, Ui.BG).apply {
            setPadding(dp(6), dp(6), dp(6), dp(6))
            setOnClickListener { onSettings() }
            contentDescription = "הגדרות"
        }
        header.addView(gear, lp(dp(40), dp(40)))
    }
    col.addView(header, lp())

    val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    col.addView(content, lp())
    setContentView(scroll)
    return content
}

fun Context.tv(
    text: CharSequence,
    sizeSp: Float = 16f,
    bold: Boolean = false,
    color: Int = Ui.INK,
    center: Boolean = false,
    light: Boolean = false
): TextView = TextView(this).apply {
    this.text = text
    textSize = sizeSp
    setTextColor(color)
    when {
        light -> typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
        bold -> setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL), Typeface.BOLD)
    }
    textDirection = View.TEXT_DIRECTION_ANY_RTL
    textAlignment = if (center) View.TEXT_ALIGNMENT_CENTER else View.TEXT_ALIGNMENT_VIEW_START
    setLineSpacing(0f, 1.15f)
}

fun LinearLayout.space(h: Int) {
    addView(View(context), LinearLayout.LayoutParams(1, context.dp(h)))
}

fun LinearLayout.text(
    text: CharSequence,
    sizeSp: Float = 16f,
    bold: Boolean = false,
    color: Int = Ui.INK,
    center: Boolean = false,
    topDp: Int = 0
): TextView {
    val t = context.tv(text, sizeSp, bold, color, center)
    addView(t, lp().apply { topMargin = context.dp(topDp) })
    return t
}

fun LinearLayout.section(title: String) {
    space(18)
    text(title, 15f, bold = true, color = Ui.SUB)
    space(8)
}

fun rounded(color: Int, radiusPx: Float, strokePx: Int = 0, strokeColor: Int = 0) = GradientDrawable().apply {
    cornerRadius = radiusPx
    setColor(color)
    if (strokePx > 0) setStroke(strokePx, strokeColor)
}

/** A rounded card. Returns its inner vertical layout. */
fun LinearLayout.card(bg: Int = Ui.SURF, stroke: Int = 0, padDp: Int = 18): LinearLayout {
    val c = context
    val inner = LinearLayout(c).apply {
        orientation = LinearLayout.VERTICAL
        background = rounded(bg, c.dp(20).toFloat(), if (stroke != 0) c.dp(2) else 0, stroke)
        setPadding(c.dp(padDp), c.dp(padDp - 4), c.dp(padDp), c.dp(padDp - 4))
    }
    addView(inner, lp().apply { bottomMargin = c.dp(10) })
    return inner
}

enum class BtnKind { PRIMARY, OUTLINE, DANGER, QUIET }

fun LinearLayout.button(label: String, kind: BtnKind = BtnKind.PRIMARY, heightDp: Int = 58, onClick: () -> Unit): MaterialButton {
    val c = context
    val b = if (kind == BtnKind.OUTLINE)
        MaterialButton(c, null, com.google.android.material.R.attr.materialButtonOutlinedStyle)
    else MaterialButton(c)
    b.text = label
    b.textSize = 17f
    b.isAllCaps = false
    b.cornerRadius = c.dp(heightDp / 2)
    b.insetTop = 0
    b.insetBottom = 0
    b.minHeight = c.dp(heightDp)
    b.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL), Typeface.BOLD)
    when (kind) {
        BtnKind.PRIMARY -> { b.backgroundTintList = ColorStateList.valueOf(Ui.MINT); b.setTextColor(Ui.ON_ACCENT) }
        BtnKind.DANGER -> { b.backgroundTintList = ColorStateList.valueOf(Ui.RED); b.setTextColor(Ui.ON_ACCENT) }
        BtnKind.QUIET -> { b.backgroundTintList = ColorStateList.valueOf(Ui.SURF2); b.setTextColor(Ui.INK) }
        BtnKind.OUTLINE -> {
            b.strokeColor = ColorStateList.valueOf(Ui.LINE)
            b.strokeWidth = c.dp(2)
            b.setTextColor(Ui.INK)
            b.backgroundTintList = ColorStateList.valueOf(Ui.BG)
        }
    }
    b.setOnClickListener { onClick() }
    addView(b, lp().apply { bottomMargin = c.dp(10) })
    return b
}

/** A small button for the end of a row. */
fun Context.smallButton(label: String, filled: Boolean = true, accent: Int = Ui.MINT, onClick: () -> Unit): MaterialButton {
    val b = if (filled) MaterialButton(this)
    else MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle)
    b.text = label
    b.textSize = 14f
    b.isAllCaps = false
    b.cornerRadius = dp(22)
    b.insetTop = 0
    b.insetBottom = 0
    b.minHeight = dp(42)
    b.setPadding(dp(16), 0, dp(16), 0)
    if (filled) {
        b.backgroundTintList = ColorStateList.valueOf(accent)
        b.setTextColor(Ui.ON_ACCENT)
    } else {
        b.strokeColor = ColorStateList.valueOf(Ui.LINE)
        b.setTextColor(accent)
        b.backgroundTintList = ColorStateList.valueOf(Ui.SURF)
    }
    b.setOnClickListener { onClick() }
    return b
}

/** A row: an icon, title and subtitle, and an optional view at the far (left) end. */
fun LinearLayout.row(icon: View?, title: CharSequence, sub: CharSequence? = null, end: View? = null, titleColor: Int = Ui.INK): LinearLayout {
    val c = context
    val r = LinearLayout(c).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(0, c.dp(8), 0, c.dp(8))
    }
    if (icon != null) r.addView(icon, lp(c.dp(28), c.dp(28)).apply { marginEnd = c.dp(14) })
    val texts = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
    texts.addView(c.tv(title, 16f, bold = true, color = titleColor))
    if (sub != null) texts.addView(c.tv(sub, 13f, color = Ui.SUB))
    r.addView(texts, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
    if (end != null) r.addView(end, lp(ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginStart = c.dp(10) })
    addView(r, lp())
    return r
}

fun LinearLayout.divider() {
    val v = View(context).apply { setBackgroundColor(Ui.LINE) }
    addView(v, lp(h = context.dp(1)).apply { topMargin = context.dp(2); bottomMargin = context.dp(2) })
}

/** Wraps a view (such as an icon) at a fixed size, for places that lay out with wrap_content. */
fun Context.sized(v: View, sizeDp: Int): View = android.widget.FrameLayout(this).apply {
    addView(v, android.widget.FrameLayout.LayoutParams(dp(sizeDp), dp(sizeDp)))
}

/** A rounded label, like a chip. */
fun Context.pill(text: String, bg: Int = Ui.SURF2, fg: Int = Ui.INK, sizeSp: Float = 13f): TextView =
    tv(text, sizeSp, color = fg).apply {
        background = rounded(bg, dp(16).toFloat())
        setPadding(dp(12), dp(5), dp(12), dp(5))
    }

/** Lays views out in lines that wrap, right to left. */
class FlowLayout(context: Context) : ViewGroup(context) {
    private val gap = context.dp(6)

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val maxW = MeasureSpec.getSize(widthMeasureSpec) - paddingLeft - paddingRight
        var x = 0
        var y = 0
        var lineH = 0
        for (i in 0 until childCount) {
            val ch = getChildAt(i)
            ch.measure(MeasureSpec.makeMeasureSpec(maxW, MeasureSpec.AT_MOST), MeasureSpec.UNSPECIFIED)
            if (x > 0 && x + ch.measuredWidth > maxW) {
                x = 0; y += lineH + gap; lineH = 0
            }
            x += ch.measuredWidth + gap
            lineH = maxOf(lineH, ch.measuredHeight)
        }
        setMeasuredDimension(MeasureSpec.getSize(widthMeasureSpec), y + lineH + paddingTop + paddingBottom)
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val maxW = r - l - paddingLeft - paddingRight
        var x = 0
        var y = paddingTop
        var lineH = 0
        for (i in 0 until childCount) {
            val ch = getChildAt(i)
            if (x > 0 && x + ch.measuredWidth > maxW) {
                x = 0; y += lineH + gap; lineH = 0
            }
            val right = r - l - paddingRight - x
            ch.layout(right - ch.measuredWidth, y, right, y + ch.measuredHeight)
            x += ch.measuredWidth + gap
            lineH = maxOf(lineH, ch.measuredHeight)
        }
    }
}
