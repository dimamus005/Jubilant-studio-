package com.jubilant.studio

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.view.View

class IconView(ctx: Context, private val kind: Int) : View(ctx) {
    var on = false
        set(v) {
            field = v
            invalidate()
        }
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private val gold = Color.parseColor("#C9A227")
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)

    private fun poly(vararg a: Float, close: Boolean = true) {
        path.reset()
        for (i in a.indices step 2) {
            if (i == 0) path.moveTo(a[i], a[i + 1]) else path.lineTo(a[i], a[i + 1])
        }
        if (close) path.close()
    }

    override fun onDraw(c: Canvas) {
        val d = resources.displayMetrics.density
        if (on) {
            p.style = Paint.Style.FILL
            p.color = gold
            c.drawRect(0f, 0f, 3f * d, height.toFloat(), p)
        }
        val s = minOf(width, height) * 0.58f
        c.save()
        c.translate((width - s) / 2f, (height - s) / 2f)
        c.scale(s / 24f, s / 24f)
        p.style = Paint.Style.STROKE
        p.strokeWidth = 2f
        p.strokeCap = Paint.Cap.ROUND
        p.strokeJoin = Paint.Join.ROUND
        p.color = if (on || kind == 17) gold else Color.WHITE
        var k = kind
        if (k == 11) {
            c.translate(24f, 0f)
            c.scale(-1f, 1f)
            k = 10
        }
        when (k) {
            0 -> {
                poly(5f, 3f, 5f, 19f, 9.5f, 14.5f, 13f, 21f, 15.5f, 20f, 12f, 13.5f, 18f, 13.5f)
                c.drawPath(path, p)
            }
            1 -> {
                c.drawRect(3f, 11f, 12f, 20f, p)
                c.drawCircle(15f, 9f, 5.5f, p)
            }
            2 -> {
                path.reset()
                path.moveTo(4f, 18f)
                path.cubicTo(8f, 2f, 16f, 2f, 20f, 18f)
                c.drawPath(path, p)
                c.drawRect(2.5f, 16.5f, 5.5f, 19.5f, p)
                c.drawRect(18.5f, 16.5f, 21.5f, 19.5f, p)
            }
            3 -> {
                c.drawLine(5f, 5f, 19f, 5f, p)
                c.drawLine(12f, 5f, 12f, 20f, p)
            }
            4 -> {
                poly(4f, 20f, 5f, 15f, 16f, 4f, 20f, 8f, 9f, 19f)
                c.drawPath(path, p)
            }
            5 -> {
                c.drawCircle(12f, 12f, 8f, p)
                p.style = Paint.Style.FILL
                c.drawCircle(12f, 12f, 3.5f, p)
            }
            6 -> {
                poly(12f, 2f, 14f, 10f, 22f, 12f, 14f, 14f, 12f, 22f, 10f, 14f, 2f, 12f, 10f, 10f)
                c.drawPath(path, p)
            }
            7 -> {
                c.drawRect(3f, 5f, 21f, 19f, p)
                poly(3f, 17f, 9f, 11f, 14f, 16f, 17f, 13f, 21f, 17f, close = false)
                c.drawPath(path, p)
                c.drawCircle(16f, 9f, 1.5f, p)
            }
            8 -> {
                c.drawLine(4f, 20f, 15f, 9f, p)
                poly(18f, 3f, 19f, 6f, 22f, 7f, 19f, 8f, 18f, 11f, 17f, 8f, 14f, 7f, 17f, 6f)
                c.drawPath(path, p)
            }
            9 -> {
                c.drawRect(7f, 2f, 17f, 22f, p)
                c.drawLine(10f, 19f, 14f, 19f, p)
            }
            10 -> {
                poly(9f, 5f, 4f, 10f, 9f, 15f, close = false)
                c.drawPath(path, p)
                path.reset()
                path.moveTo(4f, 10f)
                path.lineTo(14f, 10f)
                path.cubicTo(20f, 10f, 20f, 19f, 14f, 19f)
                c.drawPath(path, p)
            }
            12 -> {
                c.drawRect(6f, 8f, 18f, 21f, p)
                c.drawLine(4f, 6f, 20f, 6f, p)
                c.drawLine(9f, 3f, 15f, 3f, p)
                c.drawLine(9f, 3f, 9f, 6f, p)
                c.drawLine(15f, 3f, 15f, 6f, p)
            }
            13 -> {
                c.drawRect(8f, 8f, 20f, 20f, p)
                poly(4f, 16f, 4f, 4f, 16f, 4f, close = false)
                c.drawPath(path, p)
            }
            14 -> {
                c.drawLine(12f, 20f, 12f, 5f, p)
                poly(6f, 11f, 12f, 5f, 18f, 11f, close = false)
                c.drawPath(path, p)
            }
            15 -> {
                c.drawLine(12f, 4f, 12f, 19f, p)
                poly(6f, 13f, 12f, 19f, 18f, 13f, close = false)
                c.drawPath(path, p)
            }
            16 -> {
                path.reset()
                path.moveTo(4f, 20f)
                path.lineTo(4f, 12f)
                path.quadTo(4f, 4f, 12f, 4f)
                path.lineTo(20f, 4f)
                c.drawPath(path, p)
            }
            17 -> {
                poly(15f, 5f, 8f, 12f, 15f, 19f, close = false)
                c.drawPath(path, p)
            }
            18 -> {
                poly(12f, 2f, 21f, 7f, 21f, 17f, 12f, 22f, 3f, 17f, 3f, 7f)
                c.drawPath(path, p)
                c.drawLine(12f, 12f, 12f, 22f, p)
                c.drawLine(12f, 12f, 3f, 7f, p)
                c.drawLine(12f, 12f, 21f, 7f, p)
            }
            40 -> {
                c.drawCircle(9f, 12f, 6f, p)
                c.drawCircle(15f, 12f, 6f, p)
            }
            41 -> {
                c.drawCircle(10f, 12f, 7f, p)
                c.drawCircle(16f, 12f, 4f, p)
            }
            42 -> {
                c.drawCircle(9f, 12f, 6f, p)
                c.drawCircle(15f, 12f, 6f, p)
                p.style = Paint.Style.FILL
                c.drawCircle(12f, 12f, 2f, p)
            }
            43 -> {
                c.drawLine(12f, 5f, 12f, 19f, p)
                c.drawLine(5f, 12f, 19f, 12f, p)
            }
            44 -> {
                c.drawLine(5f, 12f, 19f, 12f, p)
            }
            45 -> {
                path.reset()
                path.moveTo(3f, 19f)
                path.cubicTo(8f, 3f, 16f, 3f, 21f, 19f)
                c.drawPath(path, p)
                c.drawCircle(12f, 8f, 1.8f, p)
            }
            46 -> {
                poly(4f, 19f, 12f, 5f, 20f, 19f, close = false)
                c.drawPath(path, p)
                c.drawCircle(12f, 5f, 1.8f, p)
            }
            47 -> {
                poly(5f, 6f, 19f, 6f, 19f, 18f, 5f, 18f, close = false)
                c.drawPath(path, p)
            }
            48 -> {
                poly(5f, 13f, 10f, 18f, 19f, 7f, close = false)
                c.drawPath(path, p)
            }
            49 -> {
                c.drawRect(4f, 4f, 20f, 20f, p)
                poly(8f, 12f, 11f, 15f, 16f, 9f, close = false)
                c.drawPath(path, p)
            }
            in 30..36 -> {
                fill.style = Paint.Style.FILL
                Solids.draw(c, k - 30, 3f, 3f, 18f, 18f, Color.WHITE, fill)
            }
            in 20..29 -> {
                ShapePaths.build(k - 20, 4f, 4f, 16f, 16f, path)
                c.drawPath(path, p)
            }
        }
        c.restore()
    }
}
