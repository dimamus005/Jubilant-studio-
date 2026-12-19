package com.jubilant.studio

import android.graphics.Path
import android.graphics.PathMeasure
import kotlin.math.cos
import kotlin.math.sin

class Node(
    var x: Float,
    var y: Float,
    var ix: Float = 0f,
    var iy: Float = 0f,
    var ox: Float = 0f,
    var oy: Float = 0f
) {
    fun hasHandle(): Boolean = ix != 0f || iy != 0f || ox != 0f || oy != 0f
}

fun Shape.dup(): Shape = copy(nodes = nodes?.let { l -> ArrayList(l.map { Node(it.x, it.y, it.ix, it.iy, it.ox, it.oy) }) })

object NodeKit {
    fun pathOf(ns: List<Node>, closed: Boolean): Path {
        val p = Path()
        if (ns.isEmpty()) return p
        p.moveTo(ns[0].x, ns[0].y)
        val last = if (closed) ns.size else ns.size - 1
        for (i in 0 until last) {
            val a = ns[i]
            val b = ns[(i + 1) % ns.size]
            p.cubicTo(a.x + a.ox, a.y + a.oy, b.x + b.ix, b.y + b.iy, b.x, b.y)
        }
        if (closed) p.close()
        return p
    }

    fun path(q: Shape): Path = pathOf(q.nodes ?: emptyList(), q.closed)

    fun bounds(q: Shape) {
        val ns = q.nodes ?: return
        if (ns.isEmpty()) return
        var minX = Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var maxX = -Float.MAX_VALUE
        var maxY = -Float.MAX_VALUE
        for (n in ns) {
            minX = minOf(minX, n.x)
            maxX = maxOf(maxX, n.x)
            minY = minOf(minY, n.y)
            maxY = maxOf(maxY, n.y)
        }
        q.x = minX
        q.y = minY
        q.w = maxOf(1f, maxX - minX)
        q.h = maxOf(1f, maxY - minY)
    }

    private fun poly(kind: Int): FloatArray? = when (kind) {
        0 -> floatArrayOf(0f, 0f, 1f, 0f, 1f, 1f, 0f, 1f)
        2 -> floatArrayOf(.5f, 0f, 1f, 1f, 0f, 1f)
        3 -> floatArrayOf(.5f, 0f, 1f, .5f, .5f, 1f, 0f, .5f)
        5 -> floatArrayOf(.25f, 0f, .75f, 0f, 1f, .5f, .75f, 1f, .25f, 1f, 0f, .5f)
        6 -> floatArrayOf(0f, .3f, .6f, .3f, .6f, 0f, 1f, .5f, .6f, 1f, .6f, .7f, 0f, .7f)
        8 -> floatArrayOf(.35f, 0f, .65f, 0f, .65f, .35f, 1f, .35f, 1f, .65f, .65f, .65f, .65f, 1f, .35f, 1f, .35f, .65f, 0f, .65f, 0f, .35f, .35f, .35f)
        else -> null
    }

    fun toNodes(q: Shape): ArrayList<Node>? {
        val out = ArrayList<Node>()
        val pl = poly(q.kind)
        if (pl != null) {
            for (i in pl.indices step 2) out.add(Node(q.x + pl[i] * q.w, q.y + pl[i + 1] * q.h))
            return out
        }
        if (q.kind == 4) {
            for (i in 0 until 10) {
                val a = Math.toRadians((-90 + i * 36).toDouble())
                val r = if (i % 2 == 0) 0.5 else 0.2
                out.add(Node(q.x + (0.5 + cos(a) * r).toFloat() * q.w, q.y + (0.5 + sin(a) * r).toFloat() * q.h))
            }
            return out
        }
        if (q.kind == 1) {
            val cx = q.x + q.w / 2f
            val cy = q.y + q.h / 2f
            val kx = q.w / 2f * 0.5523f
            val ky = q.h / 2f * 0.5523f
            out.add(Node(cx, q.y, -kx, 0f, kx, 0f))
            out.add(Node(q.x + q.w, cy, 0f, -ky, 0f, ky))
            out.add(Node(cx, q.y + q.h, kx, 0f, -kx, 0f))
            out.add(Node(q.x, cy, 0f, ky, 0f, -ky))
            return out
        }
        if (q.kind == 7 || q.kind == 9) {
            val path = Path()
            ShapePaths.build(q.kind, q.x, q.y, q.w, q.h, path)
            val pm = PathMeasure(path, true)
            val len = pm.length
            val pos = FloatArray(2)
            for (i in 0 until 32) {
                pm.getPosTan(len * i / 32f, pos, null)
                out.add(Node(pos[0], pos[1]))
            }
            return out
        }
        if (q.kind == 100) {
            val a = q.pts ?: return null
            val n = a.size / 2
            if (n < 2) return null
            val step = maxOf(1, n / 40)
            var i = 0
            while (i < n) {
                out.add(Node(q.x + a[2 * i] * q.w, q.y + a[2 * i + 1] * q.h))
                i += step
            }
            if ((n - 1) % step != 0) out.add(Node(q.x + a[2 * (n - 1)] * q.w, q.y + a[2 * (n - 1) + 1] * q.h))
            return out
        }
        return null
    }

    fun smooth(ns: List<Node>, i: Int, closed: Boolean) {
        val n = ns[i]
        val p = if (i == 0 && !closed) n else ns[(i - 1 + ns.size) % ns.size]
        val q = if (i == ns.size - 1 && !closed) n else ns[(i + 1) % ns.size]
        n.ox = (q.x - p.x) * 0.18f
        n.oy = (q.y - p.y) * 0.18f
        n.ix = -n.ox
        n.iy = -n.oy
    }

    fun split(ns: ArrayList<Node>, i: Int, closed: Boolean): Boolean {
        if (i < 0 || i >= ns.size) return false
        val j = if (i + 1 < ns.size) i + 1 else if (closed) 0 else return false
        val a = ns[i]
        val b = ns[j]
        val p1x = a.x + a.ox
        val p1y = a.y + a.oy
        val p2x = b.x + b.ix
        val p2y = b.y + b.iy
        val p01x = (a.x + p1x) / 2f
        val p01y = (a.y + p1y) / 2f
        val p12x = (p1x + p2x) / 2f
        val p12y = (p1y + p2y) / 2f
        val p23x = (p2x + b.x) / 2f
        val p23y = (p2y + b.y) / 2f
        val p012x = (p01x + p12x) / 2f
        val p012y = (p01y + p12y) / 2f
        val p123x = (p12x + p23x) / 2f
        val p123y = (p12y + p23y) / 2f
        val mx = (p012x + p123x) / 2f
        val my = (p012y + p123y) / 2f
        val m = Node(mx, my, p012x - mx, p012y - my, p123x - mx, p123y - my)
        a.ox = p01x - a.x
        a.oy = p01y - a.y
        b.ix = p23x - b.x
        b.iy = p23y - b.y
        ns.add(i + 1, m)
        return true
    }
}
