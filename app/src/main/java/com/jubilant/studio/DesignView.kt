package com.jubilant.studio

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

data class Shape(
    var kind: Int,
    var x: Float,
    var y: Float,
    var w: Float,
    var h: Float,
    var color: Int,
    var alpha: Int = 255
)

class DesignView(ctx: Context, private val bw: Int, private val bh: Int) : View(ctx) {
    private var shapes = ArrayList<Shape>()
    private val hist = ArrayList<List<Shape>>()
    private val redoList = ArrayList<List<Shape>>()
    private var sel: Shape? = null
    private var s = 1f
    private var ox = 0f
    private var oy = 0f
    private var lx = 0f
    private var ly = 0f
    private var mode = 0
    private var moved = false
    private val dens = resources.displayMetrics.density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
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
        val sh = Shape(kind, (bw - z) / 2f, (bh - z) / 2f, z, z, if (kind == 2) gold else black)
        shapes.add(sh)
        sel = sh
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

    fun setColor(c: Int) {
        val q = sel ?: return
        q.color = c
        snap()
        invalidate()
    }

    fun setOpacity(a: Int) {
        val q = sel ?: return
        q.alpha = a
        invalidate()
    }

    fun opacity(): Int = sel?.alpha ?: 255

    fun commit() {
        snap()
    }

    private fun hit(px: Float, py: Float): Shape? {
        val bx = (px - ox) / s
        val by = (py - oy) / s
        for (i in shapes.indices.reversed()) {
            val q = shapes[i]
            if (bx >= q.x && bx <= q.x + q.w && by >= q.y && by <= q.y + q.h) return q
        }
        return null
    }

    private fun nearHandle(q: Shape, px: Float, py: Float): Boolean {
        val sx = ox + (q.x + q.w) * s
        val sy = oy + (q.y + q.h) * s
        return hypot(px - sx, py - sy) < 28f * dens
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        scaler.onTouchEvent(e)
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
                        val dx = (e.x - lx) / s
                        val dy = (e.y - ly) / s
                        if (mode == 1) {
                            q.x += dx
                            q.y += dy
                        } else {
                            q.w = maxOf(10f, q.w + dx)
                            q.h = maxOf(10f, q.h + dy)
                        }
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

    private fun build(q: Shape) {
        path.reset()
        fun pts(vararg a: Float) {
            for (i in a.indices step 2) {
                val px = q.x + a[i] * q.w
                val py = q.y + a[i + 1] * q.h
                if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            path.close()
        }
        when (q.kind) {
            3 -> pts(.5f, 0f, 1f, 1f, 0f, 1f)
            4 -> pts(.5f, 0f, 1f, .5f, .5f, 1f, 0f, .5f)
            6 -> pts(.25f, 0f, .75f, 0f, 1f, .5f, .75f, 1f, .25f, 1f, 0f, .5f)
            7 -> pts(0f, .3f, .6f, .3f, .6f, 0f, 1f, .5f, .6f, 1f, .6f, .7f, 0f, .7f)
            9 -> pts(.35f, 0f, .65f, 0f, .65f, .35f, 1f, .35f, 1f, .65f, .65f, .65f, .65f, 1f, .35f, 1f, .35f, .65f, 0f, .65f, 0f, .35f, .35f, .35f)
            5 -> {
                for (i in 0 until 10) {
                    val a = Math.toRadians((-90 + i * 36).toDouble())
                    val r = if (i % 2 == 0) 0.5 else 0.2
                    val px = q.x + (0.5 + cos(a) * r).toFloat() * q.w
                    val py = q.y + (0.5 + sin(a) * r).toFloat() * q.h
                    if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                path.close()
            }
            10 -> {
                path.moveTo(q.x, q.y + q.h)
                path.arcTo(RectF(q.x, q.y, q.x + q.w, q.y + 2f * q.h), 180f, 180f)
                path.close()
            }
            8 -> {
                val x = q.x
                val y = q.y
                val w = q.w
                val h = q.h
                path.moveTo(x + .5f * w, y + .95f * h)
                path.cubicTo(x + .1f * w, y + .65f * h, x, y + .4f * h, x, y + .25f * h)
                path.cubicTo(x, y + .08f * h, x + .15f * w, y, x + .3f * w, y)
                path.cubicTo(x + .4f * w, y, x + .47f * w, y + .06f * h, x + .5f * w, y + .15f * h)
                path.cubicTo(x + .53f * w, y + .06f * h, x + .6f * w, y, x + .7f * w, y)
                path.cubicTo(x + .85f * w, y, x + w, y + .08f * h, x + w, y + .25f * h)
                path.cubicTo(x + w, y + .4f * h, x + .9f * w, y + .65f * h, x + .5f * w, y + .95f * h)
                path.close()
            }
        }
    }

    override fun onDraw(c: Canvas) {
        c.drawColor(Color.parseColor("#E6E6E6"))
        c.save()
        c.translate(ox, oy)
        c.scale(s, s)
        paint.style = Paint.Style.FILL
        paint.alpha = 255
        paint.color = Color.WHITE
        c.drawRect(0f, 0f, bw.toFloat(), bh.toFloat(), paint)
        for (q in shapes) {
            paint.style = Paint.Style.FILL
            paint.color = q.color
            paint.alpha = q.alpha
            when (q.kind) {
                0 -> c.drawRect(q.x, q.y, q.x + q.w, q.y + q.h, paint)
                1 -> {
                    val r = minOf(q.w, q.h) * 0.18f
                    c.drawRoundRect(q.x, q.y, q.x + q.w, q.y + q.h, r, r, paint)
                }
                2 -> c.drawOval(q.x, q.y, q.x + q.w, q.y + q.h, paint)
                else -> {
                    build(q)
                    c.drawPath(path, paint)
                }
            }
        }
        val q = sel
        if (q != null) {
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
        c.restore()
    }
}
