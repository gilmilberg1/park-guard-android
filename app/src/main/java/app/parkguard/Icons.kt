package app.parkguard

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.view.View
import kotlin.math.min

/** Simple drawn icons, so the app doesn't depend on emoji. None of them uses a cross shape. */
class IconView(context: Context, private val kind: Kind, var color: Int, private val bg: Int = Ui.SURF) : View(context) {
    enum class Kind { LOGO, CAR, PIN, GAUGE, BT, BELL, CLOCK, CHECK, EYE, BATTERY, POWER, SLIDERS, DISTANCE, OPEN, NOTE, P }

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val path = Path()
    private val r = RectF()

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val s = min(width, height).toFloat()
        val cx = width / 2f
        val cy = height / 2f
        fill.color = color
        stroke.color = color
        stroke.strokeWidth = s * 0.085f
        when (kind) {
            Kind.LOGO -> {
                path.reset()
                path.moveTo(cx, cy - s * .5f)
                path.lineTo(cx + s * .42f, cy - s * .34f)
                path.lineTo(cx + s * .42f, cy + s * .02f)
                path.lineTo(cx + s * .3f, cy + s * .3f)
                path.lineTo(cx, cy + s * .5f)
                path.lineTo(cx - s * .3f, cy + s * .3f)
                path.lineTo(cx - s * .42f, cy + s * .02f)
                path.lineTo(cx - s * .42f, cy - s * .34f)
                path.close()
                canvas.drawPath(path, fill)
                letter(canvas, "P", cx, cy + s * .02f, s * .62f, bg)
            }
            Kind.P -> letter(canvas, "P", cx, cy, s * .9f, color)
            Kind.CAR -> {
                r.set(cx - s * .46f, cy - s * .05f, cx + s * .46f, cy + s * .26f)
                canvas.drawRoundRect(r, s * .1f, s * .1f, fill)
                path.reset()
                path.moveTo(cx - s * .3f, cy - s * .05f); path.lineTo(cx - s * .18f, cy - s * .3f)
                path.lineTo(cx + s * .18f, cy - s * .3f); path.lineTo(cx + s * .3f, cy - s * .05f); path.close()
                canvas.drawPath(path, fill)
                fill.color = bg
                path.reset()
                path.moveTo(cx - s * .2f, cy - s * .07f); path.lineTo(cx - s * .13f, cy - s * .22f)
                path.lineTo(cx + s * .13f, cy - s * .22f); path.lineTo(cx + s * .2f, cy - s * .07f); path.close()
                canvas.drawPath(path, fill)
                for (dx in floatArrayOf(-.27f, .27f)) {
                    fill.color = bg
                    canvas.drawCircle(cx + s * dx, cy + s * .25f, s * .14f, fill)
                    fill.color = color
                    canvas.drawCircle(cx + s * dx, cy + s * .25f, s * .1f, fill)
                }
            }
            Kind.PIN -> {
                val rr = s * .3f
                canvas.drawCircle(cx, cy - s * .45f + rr, rr, fill)
                path.reset()
                path.moveTo(cx - rr * .82f, cy - s * .45f + rr * 1.45f)
                path.lineTo(cx + rr * .82f, cy - s * .45f + rr * 1.45f)
                path.lineTo(cx, cy + s * .45f); path.close()
                canvas.drawPath(path, fill)
                fill.color = bg
                canvas.drawCircle(cx, cy - s * .45f + rr, rr * .4f, fill)
            }
            Kind.GAUGE -> {
                val rr = s * .4f
                r.set(cx - rr, cy - rr + s * .12f, cx + rr, cy + rr + s * .12f)
                canvas.drawArc(r, 180f, 180f, false, stroke)
                canvas.drawLine(cx, cy + s * .12f, cx + rr * .55f, cy - rr * .35f, stroke)
                canvas.drawCircle(cx, cy + s * .12f, s * .08f, fill)
            }
            Kind.BT -> {
                val top = cy - s * .42f; val bot = cy + s * .42f
                canvas.drawLine(cx, top, cx, bot, stroke)
                path.reset()
                path.moveTo(cx - s * .2f, cy + s * .2f); path.lineTo(cx + s * .22f, cy - s * .21f); path.lineTo(cx, top)
                canvas.drawPath(path, stroke)
                path.reset()
                path.moveTo(cx - s * .2f, cy - s * .2f); path.lineTo(cx + s * .22f, cy + s * .21f); path.lineTo(cx, bot)
                canvas.drawPath(path, stroke)
            }
            Kind.BELL -> {
                r.set(cx - s * .32f, cy - s * .4f, cx + s * .32f, cy + s * .2f)
                canvas.drawArc(r, 180f, 180f, true, fill)
                canvas.drawRect(cx - s * .32f, cy - s * .1f, cx + s * .32f, cy + s * .18f, fill)
                path.reset()
                path.moveTo(cx - s * .42f, cy + s * .26f); path.lineTo(cx + s * .42f, cy + s * .26f)
                path.lineTo(cx + s * .32f, cy + s * .12f); path.lineTo(cx - s * .32f, cy + s * .12f); path.close()
                canvas.drawPath(path, fill)
                canvas.drawCircle(cx, cy + s * .35f, s * .09f, fill)
            }
            Kind.CLOCK -> {
                canvas.drawCircle(cx, cy, s * .4f, stroke)
                canvas.drawLine(cx, cy, cx, cy - s * .25f, stroke)
                canvas.drawLine(cx, cy, cx + s * .18f, cy + s * .06f, stroke)
            }
            Kind.CHECK -> {
                canvas.drawCircle(cx, cy, s * .45f, fill)
                stroke.color = bg
                stroke.strokeWidth = s * .1f
                path.reset()
                path.moveTo(cx - s * .2f, cy + s * .01f); path.lineTo(cx - s * .05f, cy + s * .16f); path.lineTo(cx + s * .22f, cy - s * .16f)
                canvas.drawPath(path, stroke)
            }
            Kind.EYE -> {
                r.set(cx - s * .45f, cy - s * .25f, cx + s * .45f, cy + s * .25f)
                canvas.drawOval(r, stroke)
                canvas.drawCircle(cx, cy, s * .13f, fill)
            }
            Kind.BATTERY -> {
                r.set(cx - s * .22f, cy - s * .36f, cx + s * .22f, cy + s * .42f)
                canvas.drawRoundRect(r, s * .07f, s * .07f, stroke)
                canvas.drawRect(cx - s * .09f, cy - s * .47f, cx + s * .09f, cy - s * .38f, fill)
                canvas.drawRect(cx - s * .1f, cy + s * .05f, cx + s * .1f, cy + s * .3f, fill)
            }
            Kind.POWER -> {
                val rr = s * .36f
                r.set(cx - rr, cy - rr + s * .05f, cx + rr, cy + rr + s * .05f)
                canvas.drawArc(r, -60f, 300f, false, stroke)
                canvas.drawLine(cx, cy - s * .42f, cx, cy - s * .02f, stroke)
            }
            Kind.SLIDERS -> {
                val ks = floatArrayOf(.2f, -.18f, .08f)
                for ((i, k) in floatArrayOf(-.25f, 0f, .25f).withIndex()) {
                    val y = cy + s * k
                    stroke.strokeWidth = s * .07f
                    canvas.drawLine(cx - s * .4f, y, cx + s * .4f, y, stroke)
                    canvas.drawCircle(cx + s * ks[i], y, s * .1f, fill)
                }
            }
            Kind.DISTANCE -> {
                canvas.drawCircle(cx - s * .37f, cy, s * .09f, fill)
                canvas.drawCircle(cx + s * .37f, cy, s * .09f, fill)
                stroke.strokeWidth = s * .07f
                for (i in 0 until 4) {
                    val x = cx - s * .2f + i * s * .13f
                    canvas.drawLine(x, cy, x + s * .05f, cy, stroke)
                }
            }
            Kind.OPEN -> {
                r.set(cx - s * .38f, cy - s * .2f, cx + s * .2f, cy + s * .38f)
                canvas.drawRoundRect(r, s * .08f, s * .08f, stroke)
                canvas.drawLine(cx - s * .05f, cy + s * .05f, cx + s * .4f, cy - s * .4f, stroke)
                path.reset()
                path.moveTo(cx + s * .12f, cy - s * .4f); path.lineTo(cx + s * .4f, cy - s * .4f); path.lineTo(cx + s * .4f, cy - s * .12f)
                canvas.drawPath(path, stroke)
            }
            Kind.NOTE -> {
                r.set(cx - s * .32f, cy - s * .4f, cx + s * .32f, cy + s * .4f)
                canvas.drawRoundRect(r, s * .07f, s * .07f, stroke)
                stroke.strokeWidth = s * .06f
                for (k in floatArrayOf(-.18f, 0f, .18f)) canvas.drawLine(cx - s * .17f, cy + s * k, cx + s * .17f, cy + s * k, stroke)
            }
        }
    }

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }

    private fun letter(canvas: Canvas, t: String, cx: Float, cy: Float, size: Float, col: Int) {
        textPaint.textSize = size
        textPaint.color = col
        val fm = textPaint.fontMetrics
        canvas.drawText(t, cx, cy - (fm.ascent + fm.descent) / 2f, textPaint)
    }
}

/** An icon inside a circle: a plain track, or a full ring when the signal is "on". */
class RingIconView(context: Context, kind: IconView.Kind, iconColor: Int, private val ringOn: Boolean) : android.widget.FrameLayout(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }

    init {
        setWillNotDraw(false)
        val icon = IconView(context, kind, iconColor, Ui.BG)
        val pad = context.dp(26)
        addView(icon, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT).apply { setMargins(pad, pad, pad, pad) })
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = context.dp(4).toFloat()
        paint.strokeWidth = w
        paint.color = if (ringOn) Ui.MINT else Ui.SURF2
        canvas.drawCircle(width / 2f, height / 2f, min(width, height) / 2f - w, paint)
    }
}

/** A thin bar from parking start to Pango's end time, filling from the right. */
class TimelineView(context: Context, var fraction: Float) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val r = RectF()

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val h = height.toFloat()
        paint.color = Ui.SURF2
        r.set(0f, 0f, width.toFloat(), h)
        canvas.drawRoundRect(r, h / 2, h / 2, paint)
        val f = fraction.coerceIn(0f, 1f)
        if (f > 0f) {
            paint.color = Ui.MINT
            r.set(width - width * f, 0f, width.toFloat(), h)
            canvas.drawRoundRect(r, h / 2, h / 2, paint)
        }
    }
}

/** Expanding red rings behind the car on the full-screen alert. */
class PulseView(context: Context) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private var phase = 0f
    private val animator = android.animation.ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 1800
        repeatCount = android.animation.ValueAnimator.INFINITE
        interpolator = android.view.animation.LinearInterpolator()
        addUpdateListener { phase = it.animatedValue as Float; invalidate() }
    }

    override fun onAttachedToWindow() { super.onAttachedToWindow(); animator.start() }
    override fun onDetachedFromWindow() { animator.cancel(); super.onDetachedFromWindow() }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val maxR = min(width, height) / 2f
        val minR = maxR * 0.45f
        paint.strokeWidth = context.dp(4).toFloat()
        for (i in 0 until 3) {
            val p = (phase + i / 3f) % 1f
            paint.color = Ui.RED
            paint.alpha = ((1f - p) * 170).toInt()
            canvas.drawCircle(width / 2f, height / 2f, minR + (maxR - minR) * p, paint)
        }
    }
}
