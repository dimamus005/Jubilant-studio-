package com.jubilant.studio

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.CornerPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.SweepGradient
import android.graphics.Typeface
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

// kinds: 0-9 flat shapes, 20-26 solids, 100 pen, 101 text, 102 image
data class Shape(
    var kind: Int,
    var x: Float,
    var y: Float,
    var w: Float,
    var h: Float,
    var color: Int,
    var alpha: Int = 255,
    var curve: Float = 0f,
    var pts: FloatArray? = null,
    var sw: Float = 8f,
    var text: String = "",
    var fs: Float = 60f,
    var bold: Boolean = true,
    var bmp: Bitmap? = null
)

object ShapePaths {
    fun build(kind: Int, x: Float, y: Float, w: Float, h: Float, path: Path) {
        path.reset()
        fun pts(vararg a: Float) {
            for (i in a.indices step 2) {
                val px = x + a[i] * w
                val py = y + a[i + 1] * h
                if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            path.close()
        }
        when (kind) {
            0 -> pts(0f, 0f, 1f, 0f, 1f, 1f, 0f, 1f)
            1 -> path.addOval(RectF(x, y, x + w, y + h), Path.Direction.CW)
            2 -> pts(.5f, 0f, 1f, 1f, 0f, 1f)
            3 -> pts(.5f, 0f, 1f, .5f, .5f, 1f, 0f, .5f)
            4 -> {
                for (i in 0 until 10) {
                    val a = Math.toRadians((-90 + i * 36).toDouble())
                    val r = if (i % 2 == 0) 0.5 else 0.2
                    val px = x + (0.5 + cos(a) * r).toFloat() * w
                    val py = y + (0.5 + sin(a) * r).toFloat() * h
                    if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                path.close()
            }
            5 -> pts(.25f, 0f, .75f, 0f, 1f, .5f, .75f, 1f, .25f, 1f, 0f, .5f)
            6 -> pts(0f, .3f, .6f, .3f, .6f, 0f, 1f, .5f, .6f, 1f, .6f, .7f, 0f, .7f)
            7 -> {
                path.moveTo(x + .5f * w, y + .95f * h)
                path.cubicTo(x + .1f * w, y + .65f * h, x, y + .4f * h, x, y + .25f * h)
                path.cubicTo(x, y + .08f * h, x + .15f * w, y, x + .3f * w, y)
                path.cubicTo(x + .4f * w, y, x + .47f * w, y + .06f * h, x + .5f * w, y + .15f * h)
                path.cubicTo(x + .53f * w, y + .06f * h, x + .6f * w, y, x + .7f * w, y)
                path.cubicTo(x + .85f * w, y, x + w, y + .08f * h, x + w, y + .25f * h)
                path.cubicTo(x + w, y + .4f * h, x + .9f * w, y + .65f * h, x + .5f * w, y + .95f * h)
                path.close()
            }
            8 -> pts(.35f, 0f, .65f, 0f, .65f, .35f, 1f, .35f, 1f, .65f, .65f, .65f, .65f, 1f, .35f, 1f, .35f, .65f, 0f, .65f, 0f, .35f, .35f, .35f)
            9 -> {
                path.moveTo(x, y + h)
                path.arcTo(RectF(x, y, x + w, y + 2f * h), 180f, 180f)
                path.close()
            }
        }
    }
}

// 3D solids: 0 cube, 1 sphere, 2 cylinder, 3 cone, 4 pyramid, 5 torus, 6 triangular prism
object Solids {
    private fun shade(c: Int, f: Float): Int {
        val r = Color.red(c)
        val g = Color.green(c)
        val b = Color.blue(c)
        return if (f <= 1f) {
            Color.rgb((r * f).toInt(), (g * f).toInt(), (b * f).toInt())
        } else {
            val t = f - 1f
            Color.rgb((r + (255 - r) * t).toInt(), (g + (255 - g) * t).toInt(), (b + (255 - b) * t).toInt())
        }
    }

    private fun poly(c: Canvas, p: Paint, col: Int, vararg a: Float) {
        val path = Path()
        for (i in a.indices step 2) {
            if (i == 0) path.moveTo(a[i], a[i + 1]) else path.lineTo(a[i], a[i + 1])
        }
        path.close()
        p.shader = null
        p.style = Paint.Style.FILL
        p.color = col
        c.drawPath(path, p)
    }

    fun draw(c: Canvas, k: Int, x: Float, y: Float, w: Float, h: Float, base: Int, p: Paint) {
        p.style = Paint.Style.FILL
        p.shader = null
        p.pathEffect = null
        when (k) {
            0 -> {
                val t = x + w / 2f
                val m = y + h * .5f
                poly(c, p, shade(base, 1.3f), t, y, x + w, y + h * .25f, t, m, x, y + h * .25f)
                poly(c, p, base, x, y + h * .25f, t, m, t, y + h, x, y + h * .75f)
                poly(c, p, shade(base, .65f), t, m, x + w, y + h * .25f, x + w, y + h * .75f, t, y + h)
            }
            1 -> {
                p.shader = RadialGradient(
                    x + w * .35f, y + h * .3f, maxOf(w, h) * .8f,
                    intArrayOf(shade(base, 1.5f), base, shade(base, .5f)),
                    floatArrayOf(0f, .5f, 1f), Shader.TileMode.CLAMP
                )
                c.drawOval(RectF(x, y, x + w, y + h), p)
                p.shader = null
            }
            2 -> {
                val e = h * .3f
                p.color = shade(base, .75f)
                c.drawOval(RectF(x, y + h - e, x + w, y + h), p)
                p.color = base
                c.drawRect(x, y + e / 2f, x + w, y + h - e / 2f, p)
                p.color = shade(base, 1.3f)
                c.drawOval(RectF(x, y, x + w, y + e), p)
            }
            3 -> {
                val e = h * .2f
                val my = y + h - e / 2f
                p.color = shade(base, .7f)
                c.drawOval(RectF(x, y + h - e, x + w, y + h), p)
                poly(c, p, base, x + w / 2f, y, x, my, x + w / 2f, my)
                poly(c, p, shade(base, .75f), x + w / 2f, y, x + w / 2f, my, x + w, my)
            }
            4 -> {
                poly(c, p, base, x + w / 2f, y, x, y + h * .85f, x + w * .4f, y + h)
                poly(c, p, shade(base, .65f), x + w / 2f, y, x + w * .4f, y + h, x + w, y + h * .8f)
            }
            5 -> {
                val path = Path()
                path.fillType = Path.FillType.EVEN_ODD
                path.addOval(RectF(x, y, x + w, y + h), Path.Direction.CW)
                path.addOval(RectF(x + w * .3f, y + h * .32f, x + w * .7f, y + h * .68f), Path.Direction.CW)
                p.shader = LinearGradient(x, y, x, y + h, shade(base, 1.4f), shade(base, .6f), Shader.TileMode.CLAMP)
                c.drawPath(path, p)
                p.shader = null
            }
            6 -> {
                poly(c, p, shade(base, 1.25f), x, y + h, x + w * .3f, y + h * .25f, x + w * .7f, y, x + w * .4f, y + h * .75f)
                poly(c, p, shade(base, .65f), x + w * .6f, y + h, x + w * .3f, y + h * .25f, x + w * .7f, y, x + w, y + h * .75f)
                poly(c, p, base, x, y + h, x + w * .6f, y + h, x + w * .3f, y + h * .25f)
            }
        }
    }
}

class DesignView(ctx: Context, private val bw: Int, private val bh: Int) : View(ctx) {
    var penMode = false
    var penW = 8f
    private var penColor = Color.parseColor("#0A0A0A")
    private var shapes = ArrayList<Shape>()
    private val hist = ArrayList<List<Shape>>()
    private val redoList = ArrayList<List<Shape>>()
    private val cur = ArrayList<Float>()
    private var sel: Shape? = null
    private var s = 1f
    private var ox = 0f
    private var oy = 0f
    private var lx = 0f
    private var ly = 0f
    private var mode = 0
    private var moved = false
    private var eyedrop: ((Int) -> Unit)? = null
    private var sampling = false
    private val dens = resources.displayMetrics.density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val tp = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private val gold = Color.parseColor("#C9A227")
    private val black = Color.parseColor("#0A0A0A")

    init {
        snap()
    }

    private val scaler = ScaleGestureDetector(ctx, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScale(d: ScaleGestureDetector): Boolean {
            val ns = (s * d.scaleFactor).coerceIn(0.05f, 20f)
            val f = ns / s
            ox = d.focusX - (d.focusX - ox) * f
            oy = d.focusY - (d.focusY - oy) * f
            s = ns
            invalidate()
            return true
        }
    })

    private fun snap() {
        hist.add(shapes.map { it.copy() })
        if (hist.size > 40) hist.removeAt(0)
        redoList.clear()
    }

    private fun restore(list: List<Shape>) {
        shapes = ArrayList(list.map { it.copy() })
        sel = null
        invalidate()
    }

    fun undo() {
        if (hist.size < 2) return
        redoList.add(hist.removeAt(hist.size - 1))
        restore(hist[hist.size - 1])
    }

    fun redo() {
        if (redoList.isEmpty()) return
        val r = redoList.removeAt(redoList.size - 1)
        hist.add(r)
        restore(r)
    }

    private fun idx(q: Shape): Int = shapes.indexOfFirst { it === q }

    private fun fit() {
        if (width == 0 || height == 0) return
        s = minOf(width / (bw * 1.12f), height / (bh * 1.12f))
        ox = (width - bw * s) / 2f
        oy = (height - bh * s) / 2f
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) {
        super.onSizeChanged(w, h, ow, oh)
        fit()
    }

    fun add(kind: Int) {
        val z = minOf(bw, bh) * 0.3f
        val c = if (kind == 1 || kind >= 20) gold else black
        val sh = Shape(kind, (bw - z) / 2f, (bh - z) / 2f, z, z, c)
        shapes.add(sh)
        sel = sh
        snap()
        invalidate()
    }

    fun addImage(b: Bitmap) {
        val k = minOf(bw * 0.6f / b.width, bh * 0.6f / b.height)
        val w = b.width * k
        val h = b.height * k
        val q = Shape(kind = 102, x = (bw - w) / 2f, y = (bh - h) / 2f, w = w, h = h, color = Color.WHITE, bmp = b)
        shapes.add(q)
        sel = q
        snap()
        invalidate()
    }

    private fun measureText(q: Shape) {
        tp.textSize = q.fs
        tp.typeface = if (q.bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        val lines = q.text.split("\n")
        var mw = 0f
        for (l in lines) mw = maxOf(mw, tp.measureText(l))
        q.w = maxOf(10f, mw)
        q.h = lines.size * q.fs * 1.2f
    }

    fun addText(t: String) {
        val q = Shape(kind = 101, x = bw * 0.2f, y = bh * 0.4f, w = 10f, h = 10f, color = penColor, text = t, fs = minOf(bw, bh) * 0.1f)
        measureText(q)
        shapes.add(q)
        sel = q
        snap()
        invalidate()
    }

    fun selectedText(): String? {
        val q = sel ?: return null
        return if (q.kind == 101) q.text else null
    }

    fun setText(t: String) {
        val q = sel ?: return
        if (q.kind != 101) return
        q.text = t
        measureText(q)
        snap()
        invalidate()
    }

    fun fontSize(): Float {
        val q = sel
        return if (q != null && q.kind == 101) q.fs else 60f
    }

    fun setFontSize(f: Float) {
        val q = sel ?: return
        if (q.kind != 101) return
        q.fs = f
        measureText(q)
        invalidate()
    }

    fun toggleBold() {
        val q = sel ?: return
        if (q.kind != 101) return
        q.bold = !q.bold
        measureText(q)
        snap()
        invalidate()
    }

    fun delete() {
        val q = sel ?: return
        val i = idx(q)
        if (i >= 0) shapes.removeAt(i)
        sel = null
        snap()
        invalidate()
    }

    fun duplicate() {
        val q = sel ?: return
        val c = q.copy(x = q.x + 30f, y = q.y + 30f)
        shapes.add(c)
        sel = c
        snap()
        invalidate()
    }

    fun forward() {
        val q = sel ?: return
        val i = idx(q)
        if (i >= 0 && i < shapes.size - 1) {
            shapes.removeAt(i)
            shapes.add(i + 1, q)
            snap()
            invalidate()
        }
    }

    fun backward() {
        val q = sel ?: return
        val i = idx(q)
        if (i > 0) {
            shapes.removeAt(i)
            shapes.add(i - 1, q)
            snap()
            invalidate()
        }
    }

    fun color(): Int = sel?.color ?: penColor

    fun setColorLive(c: Int) {
        penColor = c
        val q = sel ?: return
        q.color = c
        invalidate()
    }

    fun setColor(c: Int) {
        setColorLive(c)
        snap()
    }

    fun setOpacity(a: Int) {
        val q = sel ?: return
        q.alpha = a
        invalidate()
    }

    fun opacity(): Int = sel?.alpha ?: 255

    fun setCurve(v: Float) {
        val q = sel ?: return
        q.curve = v
        invalidate()
    }

    fun curve(): Float = sel?.curve ?: 0f

    fun commit() {
        snap()
    }

    fun startEyedropper(cb: (Int) -> Unit) {
        eyedrop = cb
    }

    private fun hit(px: Float, py: Float): Shape? {
        val bx = (px - ox) / s
        val by = (py - oy) / s
        for (i in shapes.indices.reversed()) {
            val q = shapes[i]
            val m = if (q.kind == 100) 20f * dens / s else 0f
            if (bx >= q.x - m && bx <= q.x + q.w + m && by >= q.y - m && by <= q.y + q.h + m) return q
        }
        return null
    }

    private fun nearHandle(q: Shape, px: Float, py: Float): Boolean {
        val sx = ox + (q.x + q.w) * s
        val sy = oy + (q.y + q.h) * s
        return hypot(px - sx, py - sy) < 28f * dens
    }

    private fun addPt(px: Float, py: Float) {
        val bx = (px - ox) / s
        val by = (py - oy) / s
        val n = cur.size
        if (n >= 2 && hypot(bx - cur[n - 2], by - cur[n - 1]) < 2f / s) return
        cur.add(bx)
        cur.add(by)
    }

    private fun finishStroke() {
        if (cur.size >= 6) {
            var minX = Float.MAX_VALUE
            var minY = Float.MAX_VALUE
            var maxX = -Float.MAX_VALUE
            var maxY = -Float.MAX_VALUE
            for (i in 0 until cur.size step 2) {
                minX = minOf(minX, cur[i])
                maxX = maxOf(maxX, cur[i])
                minY = minOf(minY, cur[i + 1])
                maxY = maxOf(maxY, cur[i + 1])
            }
            val w = maxOf(1f, maxX - minX)
            val h = maxOf(1f, maxY - minY)
            val arr = FloatArray(cur.size)
            for (i in 0 until cur.size step 2) {
                arr[i] = (cur[i] - minX) / w
                arr[i + 1] = (cur[i + 1] - minY) / h
            }
            val q = Shape(kind = 100, x = minX, y = minY, w = w, h = h, color = penColor, pts = arr, sw = penW)
            shapes.add(q)
            sel = q
            snap()
        }
        cur.clear()
    }

    private fun penPath(q: Shape): Path {
        val p = Path()
        val a = q.pts ?: return p
        val n = a.size / 2
        if (n < 2) return p
        fun px(i: Int): Float = q.x + a[2 * i] * q.w
        fun py(i: Int): Float = q.y + a[2 * i + 1] * q.h
        p.moveTo(px(0), py(0))
        for (i in 1 until n - 1) {
            p.quadTo(px(i), py(i), (px(i) + px(i + 1)) / 2f, (py(i) + py(i + 1)) / 2f)
        }
        p.lineTo(px(n - 1), py(n - 1))
        return p
    }

    private fun sampleAt(e: MotionEvent) {
        sampling = true
        val bm = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        draw(Canvas(bm))
        sampling = false
        val px = e.x.toInt().coerceIn(0, width - 1)
        val py = e.y.toInt().coerceIn(0, height - 1)
        val col = bm.getPixel(px, py) or (0xFF shl 24)
        bm.recycle()
        val cb = eyedrop
        eyedrop = null
        cb?.invoke(col)
        invalidate()
    }

    private fun penTouch(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                cur.clear()
                addPt(e.x, e.y)
                invalidate()
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (e.pointerCount == 1) {
                    addPt(e.x, e.y)
                    invalidate()
                    return true
                }
            }
            MotionEvent.ACTION_UP -> {
                finishStroke()
                invalidate()
                return true
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                cur.clear()
            }
        }
        return false
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        scaler.onTouchEvent(e)
        if (eyedrop != null) {
            if (e.actionMasked == MotionEvent.ACTION_UP) sampleAt(e)
            return true
        }
        if (penMode && penTouch(e)) return true
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lx = e.x
                ly = e.y
                moved = false
                val q = sel
                if (q != null && nearHandle(q, e.x, e.y)) {
                    mode = 2
                } else {
                    val h = hit(e.x, e.y)
                    sel = h
                    mode = if (h != null) 1 else 0
                }
                invalidate()
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                mode = 0
                lx = (e.getX(0) + e.getX(1)) / 2f
                ly = (e.getY(0) + e.getY(1)) / 2f
            }
            MotionEvent.ACTION_MOVE -> {
                if (e.pointerCount >= 2) {
                    val mx = (e.getX(0) + e.getX(1)) / 2f
                    val my = (e.getY(0) + e.getY(1)) / 2f
                    ox += mx - lx
                    oy += my - ly
                    lx = mx
                    ly = my
                    invalidate()
                } else {
                    val q = sel
                    if (q != null && mode != 0) {
                        dragSelected(q, (e.x - lx) / s, (e.y - ly) / s)
                        moved = true
                        lx = e.x
                        ly = e.y
                        invalidate()
                    }
                }
            }
            MotionEvent.ACTION_POINTER_UP -> {
                val i = if (e.actionIndex == 0) 1 else 0
                lx = e.getX(i)
                ly = e.getY(i)
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (moved && mode != 0) snap()
                mode = 0
                moved = false
            }
        }
        return true
    }

    private fun dragSelected(q: Shape, dx: Float, dy: Float) {
        if (mode == 1) {
            q.x += dx
            q.y += dy
            return
        }
        val b = q.bmp
        if (q.kind == 101) {
            q.fs = maxOf(8f, q.fs + dy)
            measureText(q)
        } else if (q.kind == 102 && b != null) {
            q.w = maxOf(10f, q.w + dx)
            q.h = q.w * b.height / b.width
        } else {
            q.w = maxOf(10f, q.w + dx)
            q.h = maxOf(10f, q.h + dy)
        }
    }

    private fun drawShape(c: Canvas, q: Shape) {
        if (q.kind < 10) {
            paint.style = Paint.Style.FILL
            paint.color = q.color
            paint.alpha = q.alpha
            ShapePaths.build(q.kind, q.x, q.y, q.w, q.h, path)
            val rounded = q.curve > 0f && q.kind != 1
            paint.pathEffect = if (rounded) CornerPathEffect(q.curve * minOf(q.w, q.h) / 2f) else null
            c.drawPath(path, paint)
            paint.pathEffect = null
        } else if (q.kind in 20..26) {
            val lv = c.saveLayerAlpha(q.x, q.y, q.x + q.w, q.y + q.h, q.alpha)
            Solids.draw(c, q.kind - 20, q.x, q.y, q.w, q.h, q.color, paint)
            c.restoreToCount(lv)
        } else if (q.kind == 100) {
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = q.sw
            paint.strokeCap = Paint.Cap.ROUND
            paint.strokeJoin = Paint.Join.ROUND
            paint.color = q.color
            paint.alpha = q.alpha
            c.drawPath(penPath(q), paint)
            paint.strokeCap = Paint.Cap.BUTT
        } else if (q.kind == 101) {
            tp.textSize = q.fs
            tp.typeface = if (q.bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            tp.color = q.color
            tp.alpha = q.alpha
            val lines = q.text.split("\n")
            for (i in lines.indices) {
                c.drawText(lines[i], q.x, q.y + q.fs * 0.9f + i * q.fs * 1.2f, tp)
            }
        } else if (q.kind == 102) {
            val b = q.bmp
            if (b != null) {
                paint.style = Paint.Style.FILL
                paint.alpha = q.alpha
                paint.isFilterBitmap = true
                c.drawBitmap(b, null, RectF(q.x, q.y, q.x + q.w, q.y + q.h), paint)
            }
        }
    }

    private fun drawSelection(c: Canvas, q: Shape) {
        paint.alpha = 255
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 3f / s
        paint.color = gold
        c.drawRect(q.x, q.y, q.x + q.w, q.y + q.h, paint)
        val hs = 7f * dens / s
        val cx = q.x + q.w
        val cy = q.y + q.h
        paint.style = Paint.Style.FILL
        paint.color = gold
        c.drawRect(cx - hs, cy - hs, cx + hs, cy + hs, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2f / s
        paint.color = black
        c.drawRect(cx - hs, cy - hs, cx + hs, cy + hs, paint)
    }

    override fun onDraw(c: Canvas) {
        c.drawColor(black)
        c.save()
        c.translate(ox, oy)
        c.scale(s, s)
        paint.style = Paint.Style.FILL
        paint.pathEffect = null
        paint.shader = null
        paint.alpha = 255
        paint.color = Color.WHITE
        c.drawRect(0f, 0f, bw.toFloat(), bh.toFloat(), paint)
        for (q in shapes) drawShape(c, q)
        if (cur.size >= 4) {
            path.reset()
            path.moveTo(cur[0], cur[1])
            for (i in 2 until cur.size step 2) path.lineTo(cur[i], cur[i + 1])
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = penW
            paint.strokeCap = Paint.Cap.ROUND
            paint.strokeJoin = Paint.Join.ROUND
            paint.color = penColor
            paint.alpha = 255
            c.drawPath(path, paint)
            paint.strokeCap = Paint.Cap.BUTT
        }
        val q = sel
        if (q != null && !sampling) drawSelection(c, q)
        c.restore()
    }
}

class ColorWheelView(ctx: Context) : View(ctx) {
    var hue = 0f
    var sat = 0f
    var value = 1f
    var onPick: ((Float, Float) -> Unit)? = null
    var onDone: (() -> Unit)? = null
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private var cx = 0f
    private var cy = 0f
    private var r = 0f
    private var sweep: Shader? = null
    private var radial: Shader? = null

    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) {
        cx = w / 2f
        cy = h / 2f
        r = minOf(w, h) / 2f - 8f * resources.displayMetrics.density
        val cols = IntArray(7) { Color.HSVToColor(floatArrayOf((it * 60f) % 360f, 1f, 1f)) }
        sweep = SweepGradient(cx, cy, cols, null)
        radial = RadialGradient(cx, cy, r, Color.WHITE, 0x00FFFFFF, Shader.TileMode.CLAMP)
    }

    override fun onDraw(c: Canvas) {
        p.style = Paint.Style.FILL
        p.shader = sweep
        c.drawCircle(cx, cy, r, p)
        p.shader = radial
        c.drawCircle(cx, cy, r, p)
        p.shader = null
        if (value < 1f) {
            p.color = Color.BLACK
            p.alpha = ((1f - value) * 255).toInt()
            c.drawCircle(cx, cy, r, p)
            p.alpha = 255
        }
        val a = Math.toRadians(hue.toDouble())
        val mx = cx + (cos(a) * sat * r).toFloat()
        val my = cy + (sin(a) * sat * r).toFloat()
        val d = resources.displayMetrics.density
        p.style = Paint.Style.STROKE
        p.strokeWidth = 3f * d
        p.color = Color.WHITE
        c.drawCircle(mx, my, 9f * d, p)
        p.strokeWidth = 1.5f * d
        p.color = Color.BLACK
        c.drawCircle(mx, my, 11f * d, p)
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.actionMasked == MotionEvent.ACTION_DOWN) parent.requestDisallowInterceptTouchEvent(true)
        if (e.actionMasked == MotionEvent.ACTION_UP || e.actionMasked == MotionEvent.ACTION_CANCEL) {
            onDone?.invoke()
            return true
        }
        val dx = e.x - cx
        val dy = e.y - cy
        hue = ((Math.toDegrees(atan2(dy, dx).toDouble()) + 360.0) % 360.0).toFloat()
        sat = minOf(1f, hypot(dx, dy) / r)
        onPick?.invoke(hue, sat)
        invalidate()
        return true
    }
}
