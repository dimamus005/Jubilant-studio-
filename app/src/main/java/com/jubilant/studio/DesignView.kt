package com.jubilant.studio

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View

class Shape(var kind: Int, var x: Float, var y: Float, var w: Float, var h: Float, var color: Int)

class DesignView(ctx: Context, private val bw: Int, private val bh: Int) : View(ctx) {
    private val shapes = ArrayList<Shape>()
    private var sel: Shape? = null
    private var s = 1f
    private var ox = 0f
    private var oy = 0f
    private var lx = 0f
    private var ly = 0f
    private var dragging: Shape? = null
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private val gold = Color.parseColor("#C9A227")
    private val black = Color.parseColor("#0A0A0A")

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
        val sh = Shape(kind, (bw - z) / 2f, (bh - z) / 2f, z, z, if (kind == 1) gold else black)
        shapes.add(sh)
        sel = sh
        invalidate()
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

    override fun onTouchEvent(e: MotionEvent): Boolean {
        scaler.onTouchEvent(e)
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lx = e.x
                ly = e.y
                dragging = hit(e.x, e.y)
                sel = dragging
                invalidate()
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                dragging = null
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
                    val d = dragging
                    if (d != null) {
                        d.x += (e.x - lx) / s
                        d.y += (e.y - ly) / s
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
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> dragging = null
        }
        return true
    }

    override fun onDraw(c: Canvas) {
        c.drawColor(Color.parseColor("#E6E6E6"))
        c.save()
        c.translate(ox, oy)
        c.scale(s, s)
        paint.style = Paint.Style.FILL
        paint.color = Color.WHITE
        c.drawRect(0f, 0f, bw.toFloat(), bh.toFloat(), paint)
        for (q in shapes) {
            paint.style = Paint.Style.FILL
            paint.color = q.color
            when (q.kind) {
                0 -> c.drawRect(q.x, q.y, q.x + q.w, q.y + q.h, paint)
                1 -> c.drawOval(q.x, q.y, q.x + q.w, q.y + q.h, paint)
                else -> {
                    path.reset()
                    path.moveTo(q.x + q.w / 2f, q.y)
                    path.lineTo(q.x + q.w, q.y + q.h)
                    path.lineTo(q.x, q.y + q.h)
                    path.close()
                    c.drawPath(path, paint)
                }
            }
        }
        val q = sel
        if (q != null) {
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 3f / s
            paint.color = gold
            c.drawRect(q.x, q.y, q.x + q.w, q.y + q.h, paint)
        }
        c.restore()
    }
}
