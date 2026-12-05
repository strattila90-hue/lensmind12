package hu.lensmind

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.media.AudioManager
import android.graphics.ColorFilter
import android.graphics.PixelFormat
import android.graphics.RadialGradient
import android.graphics.drawable.Drawable
import android.graphics.Color
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.animation.LinearInterpolator
import android.widget.ScrollView
import kotlin.random.Random
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** FLUX KONDENZÁTOR – a Y alakú, pulzáló fény. Küldéskor és kereséskor felgyullad. */
/**
 * Valódi „klikk”: erős rövid rezgés + kattanó hang, a rendszer érintéshang-beállításától függetlenül.
 */
@Suppress("DEPRECATION")
fun View.click() {
    performHapticFeedback(
        HapticFeedbackConstants.KEYBOARD_TAP,
        HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING or HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING
    )
    runCatching {
        (context.getSystemService(Context.AUDIO_SERVICE) as AudioManager)
            .playSoundEffect(AudioManager.FX_KEY_CLICK, 0.6f)
    }
}

/** Képregény (cartoon) stílus közös elemei: vastag fekete kontúr, egyszínű kitöltés, kemény árnyék. */
object Toon {
    const val INK = 0xFF15121A.toInt()
    const val CREAM = 0xFFFFF3D1.toInt()
    const val YELLOW = 0xFFFFD23F.toInt()

    /** Gombtest: kemény fekete árnyék jobbra-le; lenyomva a gomb „belecsúszik” az árnyékába. */
    fun body(c: Canvas, p: Paint, r: RectF, cr: Float, fill: Int, d: Float, pressed: Boolean, shadow: Float) {
        val off = if (pressed) shadow else 0f
        p.shader = null
        p.style = Paint.Style.FILL
        if (!pressed) {
            p.color = INK
            r.offset(shadow, shadow); c.drawRoundRect(r, cr, cr, p); r.offset(-shadow, -shadow)
        }
        r.offset(off, off)
        p.color = fill
        c.drawRoundRect(r, cr, cr, p)
        // fehér csillanás bal-felül
        p.style = Paint.Style.STROKE
        p.strokeCap = Paint.Cap.ROUND
        p.strokeWidth = 3.5f * d
        p.color = 0xD9FFFFFF.toInt()
        val hx = r.left + cr * 0.6f + 6f * d
        val hy = r.top + 7.5f * d
        val len = min(r.width() * 0.22f, 34f * d)
        c.drawLine(hx, hy, hx + len, hy, p)
        c.drawLine(hx + len + 7f * d, hy, hx + len + 8f * d, hy, p)
        // vastag kontúr
        p.strokeWidth = 3.5f * d
        p.color = INK
        c.drawRoundRect(r, cr, cr, p)
        r.offset(-off, -off)
    }

    /** Akcióvonalak egy pont körül (lenyomáskor). */
    fun burst(c: Canvas, p: Paint, x: Float, y: Float, d: Float, from: Float = -100f, to: Float = 10f) {
        p.shader = null
        p.style = Paint.Style.STROKE
        p.strokeCap = Paint.Cap.ROUND
        p.strokeWidth = 3f * d
        p.color = INK
        var a = from
        while (a <= to) {
            val rad = Math.toRadians(a.toDouble())
            val cs = cos(rad).toFloat(); val sn = sin(rad).toFloat()
            c.drawLine(x + cs * 6f * d, y + sn * 6f * d, x + cs * 15f * d, y + sn * 15f * d, p)
            a += 36f
        }
    }

    /** Fekete körvonalas felirat. */
    fun text(c: Canvas, p: Paint, t: String, x: Float, y: Float, size: Float, fill: Int, d: Float) {
        p.shader = null
        p.textAlign = Paint.Align.CENTER
        p.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD_ITALIC)
        p.textSize = size
        p.style = Paint.Style.STROKE
        p.strokeJoin = Paint.Join.ROUND
        p.strokeWidth = max(2.5f * d, size * 0.2f)
        p.color = INK
        c.drawText(t, x, y, p)
        p.style = Paint.Style.FILL
        p.color = fill
        c.drawText(t, x, y, p)
    }
}

class FluxView(c: Context) : View(c) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private var phase = 0f
    private var energy = 0.3f
    var active = false

    private val anim = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 1100
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener {
            phase = it.animatedFraction
            val base = if (active) 0.85f else 0.3f
            energy += (base - energy) * 0.06f
            invalidate()
        }
    }

    fun pulse() { energy = 1f }

    override fun onAttachedToWindow() { super.onAttachedToWindow(); anim.start() }
    override fun onDetachedFromWindow() { anim.cancel(); super.onDetachedFromWindow() }

    override fun onDraw(canvas: Canvas) {
        val cx = width / 2f
        val cy = height / 2f
        val r = min(width, height) / 2f * 0.82f
        val angles = floatArrayOf(-150f, -30f, 90f)
        val glow = 0xFF4DD2FF.toInt()
        val a = (110 + 145 * energy).toInt().coerceIn(0, 255)

        p.color = (glow and 0x00FFFFFF) or ((a / 3) shl 24)
        p.strokeWidth = r * 0.34f
        for (ang in angles) drawArm(canvas, cx, cy, r, ang)
        p.color = (glow and 0x00FFFFFF) or ((a / 2) shl 24)
        p.strokeWidth = r * 0.18f
        for (ang in angles) drawArm(canvas, cx, cy, r, ang)
        p.color = (0x00FFFFFF) or (a shl 24)
        p.strokeWidth = r * 0.07f
        for (ang in angles) drawArm(canvas, cx, cy, r, ang)

        // végigfutó fénypontok
        dot.color = 0x00FFFFFF or (a shl 24)
        angles.forEachIndexed { i, ang ->
            val t = (phase + i / 3f) % 1f
            val rad = Math.toRadians(ang.toDouble())
            canvas.drawCircle(
                cx + (cos(rad) * r * t).toFloat(), cy + (sin(rad) * r * t).toFloat(),
                r * 0.09f, dot
            )
        }
    }

    private fun drawArm(canvas: Canvas, cx: Float, cy: Float, r: Float, ang: Float) {
        val rad = Math.toRadians(ang.toDouble())
        canvas.drawLine(cx, cy, cx + (cos(rad) * r).toFloat(), cy + (sin(rad) * r).toFloat(), p)
    }
}

/** A "Vissza a jövőbe" logó három csíkja: piros, narancs, sárga. */
class StripesView(c: Context) : View(c) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val colors = intArrayOf(0xFFFF2D2D.toInt(), 0xFFFF7A00.toInt(), 0xFFFFC400.toInt())

    override fun onDraw(canvas: Canvas) {
        val h = height / 5f
        colors.forEachIndexed { i, col ->
            p.shader = LinearGradient(0f, 0f, width.toFloat(), 0f, 0x00000000, col, Shader.TileMode.CLAMP)
            val top = h * (i * 2)
            canvas.drawRect(0f, top, width.toFloat(), top + h, p)
        }
    }
}

/** ScrollView maximális magassággal – kis kijelzőn görgethető, nagyon nem nő túl. */
class MaxHeightScroll(c: Context) : ScrollView(c) {
    var maxH: Int = Int.MAX_VALUE

    override fun onMeasure(w: Int, h: Int) {
        val mode = MeasureSpec.getMode(h)
        val size = MeasureSpec.getSize(h)
        val spec = if (mode == MeasureSpec.EXACTLY) h
        else MeasureSpec.makeMeasureSpec(if (size == 0) maxH else min(size, maxH), MeasureSpec.AT_MOST)
        super.onMeasure(w, spec)
    }
}

/**
 * "Kis kurzor": koppints egy nyílra (fel/le/balra/jobbra) vagy a közepén az OK-ra,
 * illetve húzd az ujjad – minden ~52 dp elmozdulás egy lépés.
 */
class PadView(c: Context, private val accent: Int, private val onKey: (Key) -> Unit) : View(c) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private val rect = RectF()
    private val step = 52f * resources.displayMetrics.density
    private var lastX = 0f
    private var lastY = 0f
    private var moved = false
    private var pressed: Key? = null

    private fun fire(k: Key) {
        click()
        onKey(k)
        pressed = k
        invalidate()
        postDelayed({ pressed = null; invalidate() }, 140)
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                parent?.requestDisallowInterceptTouchEvent(true)
                lastX = e.x; lastY = e.y; moved = false
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = e.x - lastX
                val dy = e.y - lastY
                if (abs(dx) >= step || abs(dy) >= step) {
                    moved = true
                    if (abs(dx) > abs(dy)) fire(if (dx > 0) Key.RIGHT else Key.LEFT)
                    else fire(if (dy > 0) Key.DOWN else Key.UP)
                    lastX = e.x; lastY = e.y
                }
            }
            MotionEvent.ACTION_UP -> {
                if (!moved) {
                    val dx = e.x - width / 2f
                    val dy = e.y - height / 2f
                    val r = min(width, height) / 2f
                    when {
                        hypot(dx, dy) < r * 0.3f -> fire(Key.OK)
                        abs(dx) > abs(dy) -> fire(if (dx > 0) Key.RIGHT else Key.LEFT)
                        else -> fire(if (dy > 0) Key.DOWN else Key.UP)
                    }
                }
            }
        }
        return true
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val d = resources.displayMetrics.density
        val sh = 6f * d
        val cx = (w - sh) / 2f
        val cy = (h - sh) / 2f
        val r = min(w, h) / 2f - 6f * d - sh / 2f
        p.shader = null

        // kemény árnyék + krémszínű tárcsa + vastag kontúr
        p.style = Paint.Style.FILL
        p.color = Toon.INK
        canvas.drawCircle(cx + sh, cy + sh, r, p)
        p.color = Toon.CREAM
        canvas.drawCircle(cx, cy, r, p)
        p.style = Paint.Style.STROKE
        p.strokeCap = Paint.Cap.ROUND
        p.strokeWidth = 4f * d
        p.color = Toon.INK
        canvas.drawCircle(cx, cy, r, p)
        // csillanás
        p.strokeWidth = 4f * d
        p.color = Color.WHITE
        rect.set(cx - r * 0.82f, cy - r * 0.82f, cx + r * 0.82f, cy + r * 0.82f)
        canvas.drawArc(rect, 200f, 45f, false, p)

        val keys = arrayOf(Key.UP, Key.RIGHT, Key.DOWN, Key.LEFT)
        for (i in 0..3) {
            canvas.save()
            canvas.rotate(90f * i, cx, cy)
            path.reset()
            path.moveTo(cx, cy - r * 0.8f)
            path.lineTo(cx - r * 0.2f, cy - r * 0.52f)
            path.lineTo(cx + r * 0.2f, cy - r * 0.52f)
            path.close()
            val on = pressed == keys[i]
            p.style = Paint.Style.FILL
            p.color = if (on) Toon.YELLOW else accent
            canvas.drawPath(path, p)
            p.style = Paint.Style.STROKE
            p.strokeJoin = Paint.Join.ROUND
            p.strokeWidth = 3.5f * d
            p.color = Toon.INK
            canvas.drawPath(path, p)
            if (on) Toon.burst(canvas, p, cx, cy - r * 0.88f, d, -150f, -30f)
            canvas.restore()
        }

        // OK: lenyomva belecsúszik az árnyékába
        val okR = r * 0.32f
        val okOn = pressed == Key.OK
        val o = if (okOn) 4f * d else 0f
        p.style = Paint.Style.FILL
        if (!okOn) { p.color = Toon.INK; canvas.drawCircle(cx + 4f * d, cy + 4f * d, okR, p) }
        p.color = if (okOn) Toon.YELLOW else accent
        canvas.drawCircle(cx + o, cy + o, okR, p)
        p.style = Paint.Style.STROKE
        p.strokeWidth = 3.5f * d
        p.color = Toon.INK
        canvas.drawCircle(cx + o, cy + o, okR, p)
        Toon.text(canvas, p, "OK", cx + o, cy + o + okR * 0.25f, okR * 0.7f, Color.WHITE, d)
    }
}

enum class KeyIcon { POWER, VOL_UP, VOL_DOWN, MUTE, CH_UP, CH_DOWN, BACK, HOME, BULB, SUN_UP, SUN_DOWN, SWATCH }

/**
 * Univerzális távirányító-gomb: domború gumi gomb fényes peremmel, háttérvilágítású ikonnal és LED-csíkkal.
 * Lenyomáskor összehúzódik és felizzik. A `repeat` gombok nyomva tartva ismétlődnek (hangerő, fényerő, csatorna).
 */
class RemoteKey(
    c: Context,
    private val icon: KeyIcon,
    private val label: String,
    private val accent: Int,
    private val repeat: Boolean = false,
    private val onPress: () -> Unit
) : View(c) {
    private val d = resources.displayMetrics.density
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val path = Path()
    private val rect = RectF()
    private val oval = RectF()
    private var down = false
    private var repeating = false

    private val startRepeat = object : Runnable {
        override fun run() {
            repeating = true
            fire()
            postDelayed(this, 180)
        }
    }

    private fun fire() {
        click()
        onPress()
    }

    private fun withA(c: Int, a: Int) = (c and 0x00FFFFFF) or (a.coerceIn(0, 255) shl 24)

    override fun onMeasure(ws: Int, hs: Int) {
        val w = MeasureSpec.getSize(ws)
        val h = if (MeasureSpec.getMode(hs) == MeasureSpec.EXACTLY) MeasureSpec.getSize(hs)
        else (w * 1.0f).coerceIn(88f * d, 124f * d).toInt()
        setMeasuredDimension(w, h)
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                down = true; repeating = false; invalidate()
                if (repeat) {
                    // A görgethető panel ne vegye el a nyomva tartott gombot (ez szakította meg a hangerőt).
                    parent?.requestDisallowInterceptTouchEvent(true)
                    repeating = true
                    fire()
                    postDelayed(startRepeat, 400)
                }
            }
            MotionEvent.ACTION_UP -> {
                removeCallbacks(startRepeat)
                val inside = e.x in 0f..width.toFloat() && e.y in 0f..height.toFloat()
                if (down && !repeating && inside) fire()
                down = false; repeating = false; invalidate()
            }
            MotionEvent.ACTION_CANCEL -> {
                removeCallbacks(startRepeat)
                down = false; repeating = false; invalidate()
            }
        }
        return true
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val sh = 6f * d
        val m = 4f * d
        // enyhe, gombonként eltérő dőlés – kézzel rajzolt hatás
        val tilt = (Math.floorMod(label.hashCode(), 3) - 1) * 1.6f
        canvas.save()
        canvas.rotate(if (down) 0f else tilt, w / 2f, h / 2f)
        rect.set(m, m, w - m - sh, h - m - sh)
        val cr = min(rect.width(), rect.height()) * 0.3f
        Toon.body(canvas, p, rect, cr, if (icon == KeyIcon.SWATCH) Toon.CREAM else accent, d, down, sh)
        val off = if (down) sh else 0f
        val cx = rect.centerX() + off
        val hasLabel = label.isNotEmpty()
        val iy = rect.top + off + rect.height() * (if (hasLabel) 0.40f else 0.5f)
        val isz = min(rect.width(), rect.height()) * 0.22f
        if (icon == KeyIcon.SWATCH) {
            drawIcon(canvas, cx, iy, isz, Toon.INK, 1f)
            p.style = Paint.Style.STROKE
            p.strokeWidth = 3f * d
            p.color = Toon.INK
            canvas.drawCircle(cx, iy, isz * 0.85f, p)
        } else {
            drawIcon(canvas, cx, iy, isz, Toon.INK, 2.3f)
            drawIcon(canvas, cx, iy, isz, Color.WHITE, 1f)
        }
        if (hasLabel) {
            p.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD_ITALIC)
            var ts = min(rect.width(), rect.height()) * 0.17f
            p.textSize = ts
            while (p.measureText(label) > rect.width() * 0.82f && ts > 8f * d) { ts -= 1f; p.textSize = ts }
            Toon.text(canvas, p, label, cx, rect.top + off + rect.height() * 0.84f, ts,
                if (icon == KeyIcon.SWATCH) Toon.INK else Color.WHITE, d)
        }
        if (down) Toon.burst(canvas, p, rect.right + off, rect.top + off, d)
        canvas.restore()
    }

    private fun drawIcon(canvas: Canvas, cx: Float, cy: Float, s: Float, ink: Int, widthMul: Float) {
        p.style = Paint.Style.STROKE
        p.strokeWidth = max(2.5f * d, s * 0.2f) * widthMul
        p.color = ink
        when (icon) {
            KeyIcon.POWER -> {
                oval.set(cx - s, cy - s, cx + s, cy + s)
                canvas.drawArc(oval, -60f, 300f, false, p)
                canvas.drawLine(cx, cy - s * 1.15f, cx, cy - s * 0.1f, p)
            }
            KeyIcon.VOL_UP, KeyIcon.VOL_DOWN, KeyIcon.MUTE -> {
                val sx = cx - s * 0.4f
                path.reset()
                path.moveTo(sx - s * 0.6f, cy - s * 0.35f)
                path.lineTo(sx - s * 0.2f, cy - s * 0.35f)
                path.lineTo(sx + s * 0.35f, cy - s * 0.8f)
                path.lineTo(sx + s * 0.35f, cy + s * 0.8f)
                path.lineTo(sx - s * 0.2f, cy + s * 0.35f)
                path.lineTo(sx - s * 0.6f, cy + s * 0.35f)
                path.close()
                canvas.drawPath(path, p)
                val ax = sx + s * 0.35f
                if (icon == KeyIcon.MUTE) {
                    canvas.drawLine(ax + s * 0.3f, cy - s * 0.45f, ax + s * 0.95f, cy + s * 0.45f, p)
                    canvas.drawLine(ax + s * 0.3f, cy + s * 0.45f, ax + s * 0.95f, cy - s * 0.45f, p)
                } else {
                    oval.set(ax - s * 0.5f, cy - s * 0.5f, ax + s * 0.5f, cy + s * 0.5f)
                    canvas.drawArc(oval, -45f, 90f, false, p)
                    if (icon == KeyIcon.VOL_UP) {
                        oval.set(ax - s * 0.95f, cy - s * 0.95f, ax + s * 0.95f, cy + s * 0.95f)
                        canvas.drawArc(oval, -45f, 90f, false, p)
                    }
                }
            }
            KeyIcon.CH_UP, KeyIcon.CH_DOWN -> {
                val dir = if (icon == KeyIcon.CH_UP) -1f else 1f
                for (y in floatArrayOf(cy - s * 0.45f, cy + s * 0.3f)) {
                    path.reset()
                    path.moveTo(cx - s * 0.8f, y - dir * s * 0.3f)
                    path.lineTo(cx, y + dir * s * 0.4f)
                    path.lineTo(cx + s * 0.8f, y - dir * s * 0.3f)
                    canvas.drawPath(path, p)
                }
            }
            KeyIcon.BACK -> {
                canvas.drawLine(cx + s * 0.9f, cy, cx - s * 0.8f, cy, p)
                path.reset()
                path.moveTo(cx - s * 0.2f, cy - s * 0.6f)
                path.lineTo(cx - s * 0.8f, cy)
                path.lineTo(cx - s * 0.2f, cy + s * 0.6f)
                canvas.drawPath(path, p)
            }
            KeyIcon.HOME -> {
                path.reset()
                path.moveTo(cx - s, cy - s * 0.05f)
                path.lineTo(cx, cy - s * 0.95f)
                path.lineTo(cx + s, cy - s * 0.05f)
                canvas.drawPath(path, p)
                path.reset()
                path.moveTo(cx - s * 0.7f, cy - s * 0.1f)
                path.lineTo(cx - s * 0.7f, cy + s * 0.85f)
                path.lineTo(cx + s * 0.7f, cy + s * 0.85f)
                path.lineTo(cx + s * 0.7f, cy - s * 0.1f)
                canvas.drawPath(path, p)
            }
            KeyIcon.BULB -> {
                oval.set(cx - s * 0.62f, cy - s * 0.95f, cx + s * 0.62f, cy + s * 0.29f)
                p.style = Paint.Style.FILL
                p.color = withA(accent, 110)
                canvas.drawOval(oval, p)
                p.style = Paint.Style.STROKE
                p.color = ink
                canvas.drawOval(oval, p)
                canvas.drawLine(cx - s * 0.32f, cy + s * 0.6f, cx + s * 0.32f, cy + s * 0.6f, p)
                canvas.drawLine(cx - s * 0.22f, cy + s * 0.92f, cx + s * 0.22f, cy + s * 0.92f, p)
            }
            KeyIcon.SUN_UP, KeyIcon.SUN_DOWN -> {
                if (icon == KeyIcon.SUN_DOWN) p.color = withA(ink, (ink ushr 24) * 2 / 3)
                canvas.drawCircle(cx, cy, s * 0.4f, p)
                val inner = s * 0.68f
                val outer = if (icon == KeyIcon.SUN_UP) s * 1.0f else s * 0.85f
                for (i in 0 until 8) {
                    val a = Math.toRadians(i * 45.0)
                    canvas.drawLine(
                        cx + (cos(a) * inner).toFloat(), cy + (sin(a) * inner).toFloat(),
                        cx + (cos(a) * outer).toFloat(), cy + (sin(a) * outer).toFloat(), p
                    )
                }
            }
            KeyIcon.SWATCH -> {
                p.style = Paint.Style.FILL
                p.color = accent
                canvas.drawCircle(cx, cy, s * 0.85f, p)
                p.style = Paint.Style.STROKE
                p.strokeWidth = 2f * d
                p.color = 0xCCE6EAF0.toInt()
                canvas.drawCircle(cx, cy, s * 0.85f, p)
            }
        }
    }
}

/**
 * A távirányító beépített kijelzője: kék háttérvilágítású LCD, pásztázó sorokkal.
 * Felül: üzemmód + óra, középen nagy betűvel az utolsó parancs, alul a kamera által látott tárgy és az IR jelző.
 */
class LcdView(c: Context) : View(c) {
    private val d = resources.displayMetrics.density
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()
    private val ink = 0xFF9FF6FF.toInt()
    private var tx = 0f

    var mode = ""; set(v) { field = v; invalidate() }
    var clock = ""; set(v) { field = v; invalidate() }
    var main = ""; set(v) { field = v; invalidate() }
    var caption = ""; set(v) { field = v; invalidate() }
    var sub = ""; set(v) { field = v; invalidate() }

    /** 0..1 – az IR jelző és a térerő-csíkok fényessége, küldéskor 1-re ugrik és elhalványul. */
    private var signal = 0f
    private val fade = ValueAnimator.ofFloat(1f, 0f).apply {
        duration = 700
        addUpdateListener { signal = it.animatedValue as Float; invalidate() }
    }
    private val marquee = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 4000
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener { tx = it.animatedFraction; if (scrolling) invalidate() }
    }
    private var scrolling = false

    fun flash() { fade.cancel(); fade.start() }

    override fun onAttachedToWindow() { super.onAttachedToWindow(); marquee.start() }
    override fun onDetachedFromWindow() { marquee.cancel(); fade.cancel(); super.onDetachedFromWindow() }

    override fun onMeasure(ws: Int, hs: Int) {
        val w = MeasureSpec.getSize(ws)
        val h = if (MeasureSpec.getMode(hs) == MeasureSpec.EXACTLY) MeasureSpec.getSize(hs)
        else (w * 0.36f).coerceIn(104f * d, 140f * d).toInt()
        setMeasuredDimension(w, h)
    }

    private fun glowText(canvas: Canvas, t: String, x: Float, y: Float, size: Float, align: Paint.Align, color: Int = ink) {
        p.textAlign = align
        p.textSize = size
        p.style = Paint.Style.FILL
        p.color = (color and 0x00FFFFFF) or 0x55000000
        p.style = Paint.Style.STROKE
        p.strokeWidth = size * 0.16f
        canvas.drawText(t, x, y, p)
        p.style = Paint.Style.FILL
        p.color = color
        canvas.drawText(t, x, y, p)
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()

        // króm keret
        rect.set(0f, 0f, w, h)
        p.style = Paint.Style.FILL
        p.shader = LinearGradient(
            0f, 0f, 0f, h,
            intArrayOf(0xFFF4F6F8.toInt(), 0xFF9AA1AA.toInt(), 0xFF5E646C.toInt(), 0xFFCED3D9.toInt()),
            floatArrayOf(0f, 0.4f, 0.6f, 1f), Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(rect, 18f * d, 18f * d, p)

        // fekete üveg
        rect.inset(4f * d, 4f * d)
        p.shader = null
        p.color = 0xFF050708.toInt()
        canvas.drawRoundRect(rect, 14f * d, 14f * d, p)

        // háttérvilágított képernyő
        rect.inset(6f * d, 6f * d)
        val cr = 8f * d
        p.shader = RadialGradient(
            rect.centerX(), rect.centerY(), rect.width() * 0.7f,
            0xFF0E4D63.toInt(), 0xFF041A24.toInt(), Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(rect, cr, cr, p)
        p.shader = null

        canvas.save()
        canvas.clipRect(rect)

        // LCD rács / pásztázó sorok
        p.color = 0x26000000
        p.strokeWidth = 1f
        var y = rect.top
        while (y < rect.bottom) { canvas.drawLine(rect.left, y, rect.right, y, p); y += 3f * d }

        p.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        val pad = 10f * d
        val small = (rect.height() * 0.14f).coerceAtMost(13f * d)

        // felső sor: üzemmód + óra
        glowText(canvas, mode, rect.left + pad, rect.top + pad + small * 0.8f, small, Paint.Align.LEFT)
        glowText(canvas, clock, rect.right - pad, rect.top + pad + small * 0.8f, small, Paint.Align.RIGHT)

        // vékony elválasztó
        p.color = 0x449FF6FF
        p.strokeWidth = 1f * d
        val sepTop = rect.top + pad + small * 1.35f
        canvas.drawLine(rect.left + pad, sepTop, rect.right - pad, sepTop, p)

        // fő sor: nagy betűs parancs (ha túl hosszú, futófény)
        var big = rect.height() * 0.30f
        p.textSize = big
        val maxW = rect.width() - pad * 2
        while (p.measureText(main) > maxW && big > rect.height() * 0.2f) { big -= 1f; p.textSize = big }
        val mw = p.measureText(main)
        val mainY = rect.centerY() + big * 0.30f
        scrolling = mw > maxW
        if (scrolling) {
            val span = mw + maxW * 0.4f
            val x = rect.left + pad - tx * span
            glowText(canvas, main, x, mainY, big, Paint.Align.LEFT)
            glowText(canvas, main, x + span, mainY, big, Paint.Align.LEFT)
        } else glowText(canvas, main, rect.centerX(), mainY, big, Paint.Align.CENTER)

        // felirat a fő sor alatt
        if (caption.isNotEmpty()) {
            glowText(canvas, caption, rect.centerX(), mainY + small * 1.2f, small * 0.85f, Paint.Align.CENTER, 0xFF6FD3E6.toInt())
        }

        // alsó sor: kamera + IR jelző és térerő-csíkok
        val by = rect.bottom - pad * 0.8f
        glowText(canvas, sub, rect.left + pad, by, small, Paint.Align.LEFT)
        val barsW = 22f * d
        val bx = rect.right - pad - barsW
        for (i in 0 until 4) {
            val bh = small * (0.35f + i * 0.22f)
            val lit = signal > i * 0.2f
            p.style = Paint.Style.FILL
            p.color = if (lit) ink else 0x339FF6FF
            canvas.drawRect(bx + i * 6f * d, by - bh, bx + i * 6f * d + 4f * d, by, p)
        }
        glowText(
            canvas, "IR", bx - 6f * d, by, small, Paint.Align.RIGHT,
            if (signal > 0.05f) 0xFFFF5A5A.toInt() else 0x559FF6FF
        )
        canvas.restore()

        // üveg csillanás
        p.shader = LinearGradient(
            0f, rect.top, 0f, rect.top + rect.height() * 0.5f,
            0x22FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(rect, cr, cr, p)
        p.shader = null
    }
}

/**
 * A távirányító háza: csiszolt ezüst keret, benne sötét grafit előlap, a tetején infravörös ablakkal
 * és kék háttérvilágítású szegéllyel.
 */
class RemoteShellDrawable(private val density: Float) : Drawable() {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val r = RectF()
    private val lines = Random(7).let { rnd -> FloatArray(160) { rnd.nextFloat() } }
    private val glow = 0xFF4DD2FF.toInt()

    override fun draw(canvas: Canvas) {
        val b = bounds
        val dd = density
        val outerR = 44f * dd
        r.set(b.left.toFloat(), b.top.toFloat(), b.right.toFloat(), b.bottom.toFloat())

        // csiszolt ezüst test
        p.style = Paint.Style.FILL
        p.shader = LinearGradient(
            r.left, 0f, r.right, 0f,
            intArrayOf(
                0xFF7D848D.toInt(), 0xFFD3D8DE.toInt(), 0xFFF5F7F9.toInt(),
                0xFFC2C8CF.toInt(), 0xFFE4E8EC.toInt(), 0xFF757C85.toInt()
            ),
            floatArrayOf(0f, 0.12f, 0.35f, 0.6f, 0.85f, 1f), Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(r, outerR, outerR, p)
        p.shader = null

        // csiszolás-csíkok
        canvas.save()
        canvas.clipRect(r)
        p.strokeWidth = 1f
        for (i in lines.indices step 2) {
            val x = r.left + lines[i] * r.width()
            p.color = if (lines[i + 1] > 0.5f) 0x18FFFFFF else 0x14000000
            canvas.drawLine(x, r.top, x, r.bottom, p)
        }
        canvas.restore()

        // perem: felül világos, alul sötét
        p.style = Paint.Style.STROKE
        p.strokeWidth = 2f * dd
        p.shader = LinearGradient(0f, r.top, 0f, r.bottom, 0xCCFFFFFF.toInt(), 0x88000000.toInt(), Shader.TileMode.CLAMP)
        r.inset(dd, dd)
        canvas.drawRoundRect(r, outerR, outerR, p)
        p.shader = null

        // IR ablak a tetején
        val irW = 54f * dd
        val irH = 9f * dd
        val cx = r.centerX()
        val irTop = r.top + 5f * dd
        p.style = Paint.Style.FILL
        p.shader = LinearGradient(0f, irTop, 0f, irTop + irH, 0xFF5A0C10.toInt(), 0xFF1A0204.toInt(), Shader.TileMode.CLAMP)
        canvas.drawRoundRect(cx - irW / 2, irTop, cx + irW / 2, irTop + irH, irH / 2, irH / 2, p)
        p.shader = null
        p.color = 0x55FFFFFF
        canvas.drawRoundRect(cx - irW / 2 + 6 * dd, irTop + 1.5f * dd, cx + irW / 2 - 6 * dd, irTop + 3f * dd, dd, dd, p)

        // grafit előlap
        val bezel = 9f * dd
        r.set(b.left + bezel, b.top + bezel + 10f * dd, b.right - bezel, b.bottom - bezel)
        val innerR = outerR - bezel
        p.shader = LinearGradient(0f, r.top, 0f, r.bottom, 0xFF262A31.toInt(), 0xFF101215.toInt(), Shader.TileMode.CLAMP)
        canvas.drawRoundRect(r, innerR, innerR, p)
        p.shader = null

        // kék háttérvilágítású szegély
        p.style = Paint.Style.STROKE
        p.strokeWidth = 5f * dd
        p.color = (glow and 0x00FFFFFF) or 0x2A000000
        canvas.drawRoundRect(r, innerR, innerR, p)
        p.strokeWidth = 1.5f * dd
        p.color = (glow and 0x00FFFFFF) or 0xAA000000.toInt()
        canvas.drawRoundRect(r, innerR, innerR, p)
    }

    override fun setAlpha(alpha: Int) { p.alpha = alpha }
    override fun setColorFilter(cf: ColorFilter?) { p.colorFilter = cf }
    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.TRANSLUCENT
}

/**
 * HANGERŐ / CSATORNA billenőgomb – a valódi távirányítók függőleges „rocker” gombja.
 * Felső fele = +, alsó fele = −. Lenyomásra AZONNAL küld, nyomva tartva egyenletesen ismétel,
 * az ujj a két fél között átcsúsztatható. A görgethető panel nem tudja elvenni az érintést.
 */
class RockerKey(
    c: Context,
    private val title: String,
    private val accent: Int,
    private val onUp: () -> Unit,
    private val onDown: () -> Unit
) : View(c) {
    private val d = resources.displayMetrics.density
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val rect = RectF()
    private val path = Path()
    /** 1 = felső (+), -1 = alsó (−), 0 = nincs lenyomva */
    private var half = 0
    private var level = 0f   // a „hullám” jelző animációja lenyomáskor

    private val repeater = object : Runnable {
        override fun run() {
            if (half == 0) return
            fire()
            postDelayed(this, 180)
        }
    }

    private fun fire() {
        click()
        level = 1f
        if (half > 0) onUp() else onDown()
        invalidate()
    }

    private fun withA(c: Int, a: Int) = (c and 0x00FFFFFF) or (a.coerceIn(0, 255) shl 24)

    override fun onMeasure(ws: Int, hs: Int) {
        val w = MeasureSpec.getSize(ws)
        val h = if (MeasureSpec.getMode(hs) == MeasureSpec.EXACTLY) MeasureSpec.getSize(hs)
        else (190f * d).toInt()
        setMeasuredDimension(w, h)
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                parent?.requestDisallowInterceptTouchEvent(true)
                half = if (e.y < height / 2f) 1 else -1
                fire()
                postDelayed(repeater, 400)
            }
            MotionEvent.ACTION_MOVE -> {
                if (half != 0) {
                    val nh = if (e.y < height / 2f) 1 else -1
                    if (nh != half) {
                        half = nh
                        removeCallbacks(repeater)
                        fire()
                        postDelayed(repeater, 400)
                    }
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                removeCallbacks(repeater)
                half = 0
                invalidate()
            }
        }
        return true
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(repeater)
        half = 0
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val sh = 6f * d
        val m = 4f * d
        rect.set(m, m, w - m - sh, h - m - sh)
        val cr = rect.width() / 2f
        val mid = rect.centerY()
        Toon.body(canvas, p, rect, cr, Toon.CREAM, d, false, sh)

        // lenyomott fél: élénk színnel kitöltve
        if (half != 0) {
            canvas.save()
            if (half > 0) canvas.clipRect(rect.left, rect.top, rect.right, mid)
            else canvas.clipRect(rect.left, mid, rect.right, rect.bottom)
            p.style = Paint.Style.FILL
            p.color = accent
            canvas.drawRoundRect(rect, cr, cr, p)
            canvas.restore()
            p.style = Paint.Style.STROKE
            p.strokeWidth = 3.5f * d
            p.color = Toon.INK
            canvas.drawRoundRect(rect, cr, cr, p)
        }
        // középvonal
        p.style = Paint.Style.STROKE
        p.strokeWidth = 3.5f * d
        p.color = Toon.INK
        canvas.drawLine(rect.left, mid, rect.right, mid, p)

        // + / −
        val cx = rect.centerX()
        val ts = min(rect.width() * 0.55f, 44f * d)
        val yUp = rect.top + (mid - rect.top) * 0.5f + ts * 0.35f
        val yDn = mid + (rect.bottom - mid) * 0.5f + ts * 0.35f
        Toon.text(canvas, p, "+", cx, yUp, ts, if (half > 0) Color.WHITE else accent, d)
        Toon.text(canvas, p, "−", cx, yDn, ts, if (half < 0) Color.WHITE else accent, d)

        // felirat-címke a középvonalon
        p.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD_ITALIC)
        var ls = 10f * d
        p.textSize = ls
        while (p.measureText(title) > rect.width() * 0.8f && ls > 7f * d) { ls -= 0.5f; p.textSize = ls }
        val tw = p.measureText(title) / 2f + 6f * d
        val tag = RectF(cx - tw, mid - ls * 0.85f, cx + tw, mid + ls * 0.75f)
        p.style = Paint.Style.FILL
        p.color = Toon.YELLOW
        canvas.drawRoundRect(tag, 4f * d, 4f * d, p)
        p.style = Paint.Style.STROKE
        p.strokeWidth = 2.5f * d
        p.color = Toon.INK
        canvas.drawRoundRect(tag, 4f * d, 4f * d, p)
        p.style = Paint.Style.FILL
        p.textAlign = Paint.Align.CENTER
        canvas.drawText(title, cx, mid + ls * 0.35f, p)

        if (half != 0 && level > 0f) {
            Toon.burst(canvas, p, rect.right, if (half > 0) rect.top + cr * 0.5f else rect.bottom - cr * 0.5f, d,
                if (half > 0) -100f else -10f, if (half > 0) 10f else 100f)
        }
        if (level > 0f) {
            level -= 0.25f
            postInvalidateDelayed(40)
        }
    }
}

/**
 * Hangerő-csúszka. Alaphelyzetben a gomb KÖZÉPEN áll.
 * Felfelé húzva hangosít, lefelé húzva halkít; minél messzebb húzod, annál gyorsabban.
 * Elengedésre visszaugrik középre. Koppintás a felső/alsó félre = egy lépés.
 */
class VolumeSlider(
    c: Context,
    private val title: String,
    private val accent: Int,
    private val onUp: () -> Unit,
    private val onDown: () -> Unit
) : View(c) {
    private val d = resources.displayMetrics.density
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND }
    private val rect = RectF()
    /** -1..1: 1 = teljesen fent (+), -1 = teljesen lent (−), 0 = közép */
    private var pos = 0f
    private var dir = 0
    private var flash = 0f
    private var anim: ValueAnimator? = null
    private val dead = 0.12f

    private fun range() = (height / 2f - 38f * d).coerceAtLeast(1f)

    private val repeater = object : Runnable {
        override fun run() {
            if (dir == 0) return
            fire()
            // közel a középhez lassan, a szélén gyorsan ismétel
            val t = ((abs(pos) - dead) / (1f - dead)).coerceIn(0f, 1f)
            postDelayed(this, (380 - 250 * t).toLong())
        }
    }

    private fun fire() {
        click()
        flash = 1f
        if (dir > 0) onUp() else onDown()
        invalidate()
    }

    private fun setPos(y: Float) {
        pos = ((height / 2f - y) / range()).coerceIn(-1f, 1f)
        val nd = if (pos > dead) 1 else if (pos < -dead) -1 else 0
        if (nd != dir) {
            dir = nd
            removeCallbacks(repeater)
            if (dir != 0) { fire(); postDelayed(repeater, 380) }
        }
        invalidate()
    }

    private fun withA(c: Int, a: Int) = (c and 0x00FFFFFF) or (a.coerceIn(0, 255) shl 24)

    override fun onMeasure(ws: Int, hs: Int) {
        val w = MeasureSpec.getSize(ws)
        val h = if (MeasureSpec.getMode(hs) == MeasureSpec.EXACTLY) MeasureSpec.getSize(hs)
        else (190f * d).toInt()
        setMeasuredDimension(w, h)
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                parent?.requestDisallowInterceptTouchEvent(true)
                anim?.cancel()
                setPos(e.y)
            }
            MotionEvent.ACTION_MOVE -> setPos(e.y)
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> release()
        }
        return true
    }

    private fun release() {
        removeCallbacks(repeater)
        dir = 0
        anim?.cancel()
        anim = ValueAnimator.ofFloat(pos, 0f).apply {
            duration = 180
            addUpdateListener { pos = it.animatedValue as Float; invalidate() }
            start()
        }
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(repeater)
        anim?.cancel()
        dir = 0; pos = 0f
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val sh = 6f * d
        val m = 4f * d
        rect.set(m, m, w - m - sh, h - m - sh)
        val cr = min(rect.width(), rect.height()) / 2f
        val cx = w / 2f - sh / 2f
        val mid = h / 2f
        Toon.body(canvas, p, rect, cr, Toon.CREAM, d, false, sh)

        // sín: fekete cső fehér belsővel
        val top = mid - range()
        val bot = mid + range()
        p.style = Paint.Style.STROKE
        p.strokeCap = Paint.Cap.ROUND
        p.strokeWidth = 12f * d
        p.color = Toon.INK
        canvas.drawLine(cx, top, cx, bot, p)
        p.strokeWidth = 6f * d
        p.color = Color.WHITE
        canvas.drawLine(cx, top, cx, bot, p)
        // kitöltés a középtől a gombig
        val ty = mid - pos * range()
        p.color = accent
        canvas.drawLine(cx, mid, cx, ty, p)
        // középjel
        p.strokeWidth = 3.5f * d
        p.color = Toon.INK
        canvas.drawLine(cx - 18f * d, mid, cx + 18f * d, mid, p)

        // + / −
        val ts = 26f * d
        Toon.text(canvas, p, "+", cx, rect.top + 28f * d, ts, if (dir > 0) accent else Color.WHITE, d)
        Toon.text(canvas, p, "−", cx, rect.bottom - 10f * d, ts, if (dir < 0) accent else Color.WHITE, d)

        // gomb: kemény árnyék, élénk szín, vastag kontúr, csillanás
        val r = 21f * d
        p.style = Paint.Style.FILL
        p.color = Toon.INK
        canvas.drawCircle(cx + 4f * d, ty + 4f * d, r, p)
        p.color = if (dir != 0) Toon.YELLOW else accent
        canvas.drawCircle(cx, ty, r, p)
        p.style = Paint.Style.STROKE
        p.strokeWidth = 3.5f * d
        p.color = Toon.INK
        canvas.drawCircle(cx, ty, r, p)
        p.strokeWidth = 3.5f * d
        p.color = 0xE6FFFFFF.toInt()
        rect.set(cx - r * 0.6f, ty - r * 0.6f, cx + r * 0.6f, ty + r * 0.6f)
        canvas.drawArc(rect, 200f, 60f, false, p)

        // felirat oldalt, elforgatva
        canvas.save()
        val lx = m + 14f * d
        canvas.rotate(-90f, lx, mid)
        Toon.text(canvas, p, title, lx, mid + 4f * d, 11f * d, Toon.YELLOW, d)
        canvas.restore()

        if (flash > 0f) {
            Toon.burst(canvas, p, cx + r * 0.7f, ty - r * 0.7f, d)
            flash = max(0f, flash - 0.1f)
            postInvalidateOnAnimation()
        }
    }
}
