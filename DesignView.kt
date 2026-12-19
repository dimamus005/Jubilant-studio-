package com.jubilant.studio

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.CornerPathEffect
import android.graphics.LinearGradient
import android.graphics.Matrix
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

// kinds: 0-9 flat shapes, 20-26 solids, 100 pen, 101 text, 102 image, 103 node path, 104 combined shape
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
    var bmp: Bitmap? = null,
    var nodes: ArrayList<Node>? = null,
    var closed: Boolean = true,
    var raw: Path? = null,
    var ow: Float = 1f,
    var oh: Float = 1f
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
    var bezierMode = false
    var editMode = false
    var msg: ((String) -> Unit)? = null
    private var pendingOp = 0
    private var selNode = -1
    private var nodeDrag = 0
    private val bez = ArrayList<Node>()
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
        hist.add(shapes.map { it.dup() })
        if (hist.size > 40) hist.removeAt(0)
        redoList.clear()
    }

    private fun restore(list: List<Shape>) {
        shapes = ArrayList(list.map { it.dup() })
        sel = null
        selNode = -1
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
        val c = q.dup()
        c.x += 30f
        c.y += 30f
        c.nodes?.forEach { n ->
            n.x += 30f
            n.y += 30f
        }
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

    private fun hitExcept(px: Float, py: Float, ex: Shape?): Shape? {
        val bx = (px - ox) / s
        val by = (py - oy) / s
        for (i in shapes.indices.reversed()) {
            val q = shapes[i]
            if (q === ex) continue
            val m = if (q.kind == 100 || (q.kind == 103 && !q.closed)) 20f * dens / s else 0f
            if (bx >= q.x - m && bx <= q.x + q.w + m && by >= q.y - m && by <= q.y + q.h + m) return q
        }
        return null
    }

    private fun hit(px: Float, py: Float): Shape? = hitExcept(px, py, null)

    fun hasSel(): Boolean = sel != null

    fun startOp(op: Int) {
        if (sel == null) {
            msg?.invoke("Select the first shape.")
            return
        }
        pendingOp = op
    }

    private fun absPath(q: Shape): Path? {
        val p = Path()
        if (q.kind < 10) {
            ShapePaths.build(q.kind, q.x, q.y, q.w, q.h, p)
            return p
        }
        if (q.kind == 103 && q.closed) return NodeKit.path(q)
        if (q.kind == 104) {
            val r = q.raw ?: return null
            val m = Matrix()
            m.postScale(q.w / q.ow, q.h / q.oh)
            m.postTranslate(q.x, q.y)
            r.transform(m, p)
            return p
        }
        return null
    }

    private fun finishOp(e: MotionEvent) {
        val a = sel
        val op = pendingOp
        pendingOp = 0
        val b = hitExcept(e.x, e.y, a)
        if (a == null || b == null) {
            msg?.invoke("Tap a second shape that overlaps the first.")
            return
        }
        val pa = absPath(a)
        val pb = absPath(b)
        if (pa == null || pb == null) {
            msg?.invoke("Only flat and node shapes can be combined.")
            return
        }
        val r = Path(pa)
        val kind = if (op == 1) Path.Op.UNION else if (op == 2) Path.Op.DIFFERENCE else Path.Op.INTERSECT
        val ok = r.op(pb, kind)
        val bd = RectF()
        r.computeBounds(bd, true)
        if (!ok || bd.width() < 1f || bd.height() < 1f) {
            msg?.invoke("Nothing left. Do the shapes overlap?")
            return
        }
        r.offset(-bd.left, -bd.top)
        val res = Shape(kind = 104, x = bd.left, y = bd.top, w = bd.width(), h = bd.height(), color = a.color, alpha = a.alpha, raw = r, ow = bd.width(), oh = bd.height())
        val ia = idx(a)
        val ib = idx(b)
        shapes.removeAt(maxOf(ia, ib))
        shapes.removeAt(minOf(ia, ib))
        shapes.add(minOf(ia, ib), res)
        sel = res
        snap()
        invalidate()
    }

    fun enterNodeEdit(): Boolean {
        val q = sel
        if (q == null) {
            msg?.invoke("Select a shape first.")
            return false
        }
        if (q.kind != 103) {
            val wasPen = q.kind == 100
            val ns = NodeKit.toNodes(q)
            if (ns == null) {
                msg?.invoke("This item can't be edited as nodes.")
                return false
            }
            q.nodes = ns
            q.closed = !wasPen
            q.kind = 103
            q.curve = 0f
            NodeKit.bounds(q)
            snap()
        }
        editMode = true
        selNode = -1
        invalidate()
        return true
    }

    private fun nodeShape(): Shape? {
        val q = sel
        val ns = q?.nodes
        if (q == null || ns == null || q.kind != 103) {
            msg?.invoke("Open the Node editor on a shape first.")
            return null
        }
        if (selNode < 0 || selNode >= ns.size) {
            msg?.invoke("Tap a node first.")
            return null
        }
        return q
    }

    fun nodeAdd() {
        val q = nodeShape() ?: return
        val ns = q.nodes ?: return
        if (NodeKit.split(ns, selNode, q.closed)) {
            selNode += 1
            NodeKit.bounds(q)
            snap()
            invalidate()
        } else {
            msg?.invoke("This node has no next segment.")
        }
    }

    fun nodeDelete() {
        val q = nodeShape() ?: return
        val ns = q.nodes ?: return
        if (ns.size <= (if (q.closed) 3 else 2)) {
            msg?.invoke("Not enough nodes left to delete one.")
            return
        }
        ns.removeAt(selNode)
        selNode = -1
        NodeKit.bounds(q)
        snap()
        invalidate()
    }

    fun nodeSmooth() {
        val q = nodeShape() ?: return
        val ns = q.nodes ?: return
        NodeKit.smooth(ns, selNode, q.closed)
        snap()
        invalidate()
    }

    fun nodeCorner() {
        val q = nodeShape() ?: return
        val ns = q.nodes ?: return
        val n = ns[selNode]
        n.ix = 0f
        n.iy = 0f
        n.ox = 0f
        n.oy = 0f
        snap()
        invalidate()
    }

    fun nodeToggleClosed() {
        val q = sel
        val ns = q?.nodes
        if (q == null || ns == null || q.kind != 103) {
            msg?.invoke("Open the Node editor on a shape first.")
            return
        }
        if (!q.closed && ns.size < 3) {
            msg?.invoke("Add at least 3 nodes to close a path.")
            return
        }
        q.closed = !q.closed
        snap()
        invalidate()
    }

    fun bezierUndo() {
        if (bez.isNotEmpty()) bez.removeAt(bez.size - 1)
        invalidate()
    }

    fun bezierFinish(closed: Boolean): Boolean {
        if (bez.size < (if (closed) 3 else 2)) {
            msg?.invoke("Add more points first.")
            return false
        }
        val q = Shape(kind = 103, x = 0f, y = 0f, w = 1f, h = 1f, color = penColor, sw = penW, nodes = ArrayList(bez), closed = closed)
        NodeKit.bounds(q)
        bez.clear()
        shapes.add(q)
        sel = q
        snap()
        invalidate()
        return true
    }

    private fun bezierTouch(e: MotionEvent): Boolean {
        if (e.pointerCount > 1) return false
        val bx = (e.x - ox) / s
        val by = (e.y - oy) / s
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                bez.add(Node(bx, by))
                invalidate()
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val n = bez.lastOrNull() ?: return true
                val dx = bx - n.x
                val dy = by - n.y
                if (hypot(dx, dy) > 8f * dens / s) {
                    n.ox = dx
                    n.oy = dy
                    n.ix = -dx
                    n.iy = -dy
                }
                invalidate()
                return true
            }
            MotionEvent.ACTION_UP -> return true
        }
        return false
    }

    private fun editTouch(e: MotionEvent): Boolean {
        val q = sel
        val ns = q?.nodes
        if (q == null || ns == null || q.kind != 103 || e.pointerCount > 1) return false
        val bx = (e.x - ox) / s
        val by = (e.y - oy) / s
        val r = 24f * dens / s
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                nodeDrag = 0
                if (selNode >= 0 && selNode < ns.size && ns[selNode].hasHandle()) {
                    val n = ns[selNode]
                    if (hypot(bx - (n.x + n.ix), by - (n.y + n.iy)) < r) {
                        nodeDrag = 2
                    } else if (hypot(bx - (n.x + n.ox), by - (n.y + n.oy)) < r) {
                        nodeDrag = 3
                    }
                }
                if (nodeDrag == 0) {
                    val i = ns.indexOfFirst { hypot(bx - it.x, by - it.y) < r }
                    if (i >= 0) {
                        selNode = i
                        nodeDrag = 1
                    }
                }
                moved = false
                invalidate()
                return nodeDrag != 0
            }
            MotionEvent.ACTION_MOVE -> {
                if (nodeDrag == 0 || selNode < 0 || selNode >= ns.size) return false
                val n = ns[selNode]
                if (nodeDrag == 1) {
                    n.x = bx
                    n.y = by
                } else if (nodeDrag == 2) {
                    n.ix = bx - n.x
                    n.iy = by - n.y
                    n.ox = -n.ix
                    n.oy = -n.iy
                } else {
                    n.ox = bx - n.x
                    n.oy = by - n.y
                    n.ix = -n.ox
                    n.iy = -n.oy
                }
                NodeKit.bounds(q)
                moved = true
                invalidate()
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (nodeDrag == 0) return false
                if (moved) snap()
                nodeDrag = 0
                moved = false
                return true
            }
        }
        return false
    }

    private fun scaleNodes(q: Shape, dx: Float, dy: Float) {
        val ns = q.nodes ?: return
        val nw = maxOf(10f, q.w + dx)
        val nh = maxOf(10f, q.h + dy)
        val sx = nw / q.w
        val sy = nh / q.h
        for (n in ns) {
            n.x = q.x + (n.x - q.x) * sx
            n.y = q.y + (n.y - q.y) * sy
            n.ix *= sx
            n.ox *= sx
            n.iy *= sy
            n.oy *= sy
        }
        q.w = nw
        q.h = nh
    }

    private fun drawNodeShape(c: Canvas, q: Shape) {
        val pth = NodeKit.path(q)
        paint.color = q.color
        paint.alpha = q.alpha
        if (q.closed) {
            paint.style = Paint.Style.FILL
            c.drawPath(pth, paint)
        } else {
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = q.sw
            paint.strokeCap = Paint.Cap.ROUND
            paint.strokeJoin = Paint.Join.ROUND
            c.drawPath(pth, paint)
            paint.strokeCap = Paint.Cap.BUTT
        }
    }

    private fun drawRaw(c: Canvas, q: Shape) {
        val r = q.raw ?: return
        c.save()
        c.translate(q.x, q.y)
        c.scale(q.w / q.ow, q.h / q.oh)
        paint.style = Paint.Style.FILL
        paint.color = q.color
        paint.alpha = q.alpha
        c.drawPath(r, paint)
        c.restore()
    }

    private fun drawNodes(c: Canvas, ns: List<Node>, closed: Boolean, hi: Int) {
        val k = 1f / s
        paint.alpha = 255
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1.5f * k * dens
        paint.color = gold
        c.drawPath(NodeKit.pathOf(ns, closed), paint)
        for (i in ns.indices) {
            val n = ns[i]
            val smooth = n.hasHandle()
            if (i == hi && smooth) {
                paint.style = Paint.Style.STROKE
                paint.color = gold
                c.drawLine(n.x + n.ix, n.y + n.iy, n.x + n.ox, n.y + n.oy, paint)
                paint.style = Paint.Style.FILL
                c.drawCircle(n.x + n.ix, n.y + n.iy, 5f * dens * k, paint)
                c.drawCircle(n.x + n.ox, n.y + n.oy, 5f * dens * k, paint)
            }
            val r = 6f * dens * k
            paint.style = Paint.Style.FILL
            paint.color = if (i == hi) gold else Color.WHITE
            if (smooth) c.drawCircle(n.x, n.y, r, paint) else c.drawRect(n.x - r, n.y - r, n.x + r, n.y + r, paint)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 1.5f * k * dens
            paint.color = black
            if (smooth) c.drawCircle(n.x, n.y, r, paint) else c.drawRect(n.x - r, n.y - r, n.x + r, n.y + r, paint)
        }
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
        if (pendingOp != 0) {
            if (e.actionMasked == MotionEvent.ACTION_UP) finishOp(e)
            return true
        }
        if (penMode && penTouch(e)) return true
        if (bezierMode && bezierTouch(e)) return true
        if (editMode && editTouch(e)) return true
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lx = e.x
                ly = e.y
                moved = false
                val q = sel
                if (q != null && !editMode && nearHandle(q, e.x, e.y)) {
                    mode = 2
                } else {
                    val h = hit(e.x, e.y)
                    if (h !== q) selNode = -1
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
            q.nodes?.forEach { n ->
                n.x += dx
                n.y += dy
            }
            return
        }
        val b = q.bmp
        if (q.kind == 103) {
            scaleNodes(q, dx, dy)
        } else if (q.kind == 101) {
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
        } else if (q.kind == 103) {
            drawNodeShape(c, q)
        } else if (q.kind == 104) {
            drawRaw(c, q)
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
        if (bezierMode && bez.isNotEmpty()) drawNodes(c, bez, false, bez.size - 1)
        val q = sel
        if (q != null && !sampling) {
            val ns = q.nodes
            if (editMode && q.kind == 103 && ns != null) drawNodes(c, ns, q.closed, selNode) else drawSelection(c, q)
        }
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
