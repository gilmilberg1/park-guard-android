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
import com.google.android.material.card.MaterialCardView

/** Small helpers to build the right-to-left screens in code. */
object Ui {
    const val BG = 0xFFF4F6F8.toInt()
    const val INK = 0xFF141C26.toInt()
    const val SUB = 0xFF5C6876.toInt()
    const val MUTED = 0xFF8C96A2.toInt()
    const val LINE = 0xFFE2E6EB.toInt()
    const val WHITE = 0xFFFFFFFF.toInt()
    const val TEAL = 0xFF0D6E68.toInt()
    const val TEAL_L = 0xFFDCF1EE.toInt()
    const val GREEN = 0xFF168C4C.toInt()
    const val GREEN_L = 0xFFDFF5E8.toInt()
    const val GREEN_B = 0xFFB4E1C6.toInt()
    const val AMBER = 0xFFB46E00.toInt()
    const val AMBER_L = 0xFFFFF3D6.toInt()
    const val AMBER_B = 0xFFF0CD82.toInt()
    const val RED = 0xFFC82828.toInt()
    const val RED_L = 0xFFFDE4E4.toInt()
    const val RED_B = 0xFFF0B4B4.toInt()
}

fun Context.dp(v: Int): Int = (v * resources.displayMetrics.density + 0.5f).toInt()

private fun lp(w: Int = ViewGroup.LayoutParams.MATCH_PARENT, h: Int = ViewGroup.LayoutParams.WRAP_CONTENT) =
    LinearLayout.LayoutParams(w, h)

/**
 * Sets up a scrolling page with the app header. Returns the container for the
 * page's content; clear and refill it to refresh the page.
 */
fun Activity.buildPage(title: String, subtitle: String?, onGear: (() -> Unit)?): LinearLayout {
    val scroll = ScrollView(this).apply {
        setBackgroundColor(Ui.BG)
        isFillViewport = true
        fitsSystemWindows = true
        layoutDirection = View.LAYOUT_DIRECTION_RTL
    }
    val col = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(18), dp(12), dp(18), dp(28))
        layoutDirection = View.LAYOUT_DIRECTION_RTL
    }
    scroll.addView(col, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

    val header = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(0, dp(8), 0, dp(14))
    }
    header.addView(tv("🛡️", 30f), lp(ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(10) })
    val titles = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    titles.addView(tv(title, 26f, bold = true))
    if (subtitle != null) titles.addView(tv(subtitle, 14f, color = Ui.SUB))
    header.addView(titles, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
    if (onGear != null) {
        val gear = tv("⚙️", 26f).apply {
            setPadding(dp(10), dp(6), dp(10), dp(6))
            setOnClickListener { onGear() }
            contentDescription = "הגדרות"
        }
        header.addView(gear, lp(ViewGroup.LayoutParams.WRAP_CONTENT))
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
    center: Boolean = false
): TextView = TextView(this).apply {
    this.text = text
    textSize = sizeSp
    setTextColor(color)
    if (bold) setTypeface(typeface, Typeface.BOLD)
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
    text(title, 19f, bold = true)
    space(8)
}

/** A rounded card. Returns its inner vertical layout. */
fun LinearLayout.card(bg: Int = Ui.WHITE, stroke: Int = Ui.LINE, padDp: Int = 18): LinearLayout {
    val c = context
    val card = MaterialCardView(c).apply {
        radius = c.dp(20).toFloat()
        cardElevation = 0f
        setCardBackgroundColor(bg)
        strokeColor = stroke
        strokeWidth = c.dp(1)
    }
    val inner = LinearLayout(c).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(c.dp(padDp), c.dp(padDp - 2), c.dp(padDp), c.dp(padDp - 2))
    }
    card.addView(inner, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
    addView(card, lp().apply { bottomMargin = c.dp(12) })
    return inner
}

enum class BtnKind { PRIMARY, OUTLINE, TONAL, DANGER }

fun LinearLayout.button(label: String, kind: BtnKind = BtnKind.PRIMARY, color: Int = Ui.TEAL, onClick: () -> Unit): MaterialButton {
    val c = context
    val b = if (kind == BtnKind.OUTLINE)
        MaterialButton(c, null, com.google.android.material.R.attr.materialButtonOutlinedStyle)
    else MaterialButton(c)
    b.text = label
    b.textSize = 17f
    b.isAllCaps = false
    b.cornerRadius = c.dp(28)
    b.insetTop = 0
    b.insetBottom = 0
    b.minHeight = c.dp(56)
    when (kind) {
        BtnKind.PRIMARY -> { b.backgroundTintList = ColorStateList.valueOf(color); b.setTextColor(Ui.WHITE) }
        BtnKind.DANGER -> { b.backgroundTintList = ColorStateList.valueOf(Ui.RED); b.setTextColor(Ui.WHITE) }
        BtnKind.TONAL -> { b.backgroundTintList = ColorStateList.valueOf(Ui.TEAL_L); b.setTextColor(Ui.TEAL) }
        BtnKind.OUTLINE -> {
            b.strokeColor = ColorStateList.valueOf(color)
            b.strokeWidth = c.dp(2)
            b.setTextColor(color)
        }
    }
    b.setOnClickListener { onClick() }
    addView(b, lp().apply { bottomMargin = c.dp(10) })
    return b
}

/** A small button for the end of a row. */
fun Context.smallButton(label: String, filled: Boolean = true, onClick: () -> Unit): MaterialButton {
    val b = if (filled) MaterialButton(this)
    else MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle)
    b.text = label
    b.textSize = 14f
    b.isAllCaps = false
    b.cornerRadius = dp(22)
    b.insetTop = 0
    b.insetBottom = 0
    b.minHeight = dp(44)
    b.setPadding(dp(14), 0, dp(14), 0)
    if (filled) {
        b.backgroundTintList = ColorStateList.valueOf(Ui.TEAL)
        b.setTextColor(Ui.WHITE)
    } else {
        b.strokeColor = ColorStateList.valueOf(Ui.TEAL)
        b.setTextColor(Ui.TEAL)
    }
    b.setOnClickListener { onClick() }
    return b
}

/** A row: emoji, title and subtitle, and an optional view at the far (left) end. */
fun LinearLayout.row(emoji: String?, title: CharSequence, sub: CharSequence? = null, end: View? = null, titleColor: Int = Ui.INK): LinearLayout {
    val c = context
    val r = LinearLayout(c).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(0, c.dp(8), 0, c.dp(8))
    }
    if (emoji != null) r.addView(c.tv(emoji, 24f), lp(c.dp(44)))
    val texts = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
    texts.addView(c.tv(title, 17f, bold = true, color = titleColor))
    if (sub != null) texts.addView(c.tv(sub, 14f, color = Ui.SUB))
    r.addView(texts, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
    if (end != null) r.addView(end, lp(ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginStart = c.dp(10) })
    addView(r, lp())
    return r
}

fun LinearLayout.divider() {
    val v = View(context).apply { setBackgroundColor(Ui.LINE) }
    addView(v, lp(h = context.dp(1)).apply { topMargin = context.dp(2); bottomMargin = context.dp(2) })
}

/** A rounded label, like a chip. */
fun Context.pill(text: String, bg: Int = 0xFFEBEEF2.toInt(), fg: Int = Ui.INK, sizeSp: Float = 14f): TextView =
    tv(text, sizeSp, color = fg).apply {
        background = GradientDrawable().apply { cornerRadius = dp(16).toFloat(); setColor(bg) }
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
