package com.jubilant.studio

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private val black = Color.parseColor("#0A0A0A")
    private val gold = Color.parseColor("#C9A227")
    private val white = Color.WHITE
    private var curView: DesignView? = null
    private val palette = ArrayList<Int>()
    private var reopenColour: (() -> Unit)? = null

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        showStart()
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun box(fill: Int, stroke: Int): GradientDrawable {
        val g = GradientDrawable()
        g.setColor(fill)
        g.setStroke(dp(1), stroke)
        return g
    }

    private fun flat(text: String, size: Float = 13f, primary: Boolean = false): Button {
        val b = Button(this)
        b.text = text
        b.setAllCaps(false)
        b.textSize = size
        b.setTextColor(if (primary) black else white)
        b.minHeight = 0
        b.minimumHeight = 0
        b.minWidth = 0
        b.minimumWidth = 0
        b.stateListAnimator = null
        b.background = if (primary) box(gold, gold) else box(black, white)
        return b
    }

    private fun label(text: String): TextView {
        val t = TextView(this)
        t.text = text
        t.textSize = 12f
        t.setTextColor(white)
        t.setPadding(dp(10), dp(8), dp(8), 0)
        return t
    }

    private fun seek(max: Int, progress: Int, change: (Int) -> Unit, done: () -> Unit): SeekBar {
        val sb = SeekBar(this)
        sb.max = max
        sb.progress = progress
        sb.progressTintList = ColorStateList.valueOf(gold)
        sb.thumbTintList = ColorStateList.valueOf(gold)
        sb.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, p: Int, u: Boolean) {
                if (u) change(p)
            }

            override fun onStartTrackingTouch(s: SeekBar?) {}

            override fun onStopTrackingTouch(s: SeekBar?) {
                done()
            }
        })
        return sb
    }

    private fun toast(m: String) {
        Toast.makeText(this, m, Toast.LENGTH_SHORT).show()
    }

    private fun askText(title: String, initial: String, ok: (String) -> Unit) {
        val et = EditText(this)
        et.setText(initial)
        et.setSelection(et.text.length)
        AlertDialog.Builder(this)
            .setTitle(title)
            .setView(et)
            .setPositiveButton("OK") { _, _ ->
                val t = et.text.toString()
                if (t.isNotEmpty()) ok(t)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun pick(code: Int) {
        val i = Intent(Intent.ACTION_GET_CONTENT)
        i.type = "image/*"
        startActivityForResult(i, code)
    }

    private fun decode(uri: Uri, max: Int): Bitmap? {
        return try {
            val o = BitmapFactory.Options()
            o.inJustDecodeBounds = true
            contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, o) }
            var ss = 1
            while (o.outWidth / ss > max * 2 || o.outHeight / ss > max * 2) ss *= 2
            val o2 = BitmapFactory.Options()
            o2.inSampleSize = ss
            val b = contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, o2) }
            if (b != null && (b.width > max || b.height > max)) {
                val k = max.toFloat() / maxOf(b.width, b.height)
                Bitmap.createScaledBitmap(b, (b.width * k).toInt(), (b.height * k).toInt(), true)
            } else {
                b
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun extract(b: Bitmap): List<Int> {
        val small = Bitmap.createScaledBitmap(b, 48, 48, true)
        val counts = HashMap<Int, Int>()
        for (yy in 0 until 48) {
            for (xx in 0 until 48) {
                val p = small.getPixel(xx, yy)
                val key = ((Color.red(p) shr 5) shl 6) or ((Color.green(p) shr 5) shl 3) or (Color.blue(p) shr 5)
                counts[key] = (counts[key] ?: 0) + 1
            }
        }
        return counts.entries.sortedByDescending { it.value }.take(8).map { en ->
            val k = en.key
            Color.rgb(((k shr 6) and 7) * 32 + 16, ((k shr 3) and 7) * 32 + 16, (k and 7) * 32 + 16)
        }
    }

    override fun onActivityResult(req: Int, res: Int, data: Intent?) {
        super.onActivityResult(req, res, data)
        val uri = data?.data
        if (res != RESULT_OK || uri == null) return
        val b = decode(uri, if (req == 2) 256 else 1600)
        if (b == null) {
            toast("Could not read that image.")
            return
        }
        if (req == 1) {
            curView?.addImage(b)
        } else {
            palette.clear()
            palette.addAll(extract(b))
            reopenColour?.invoke()
        }
    }

    private fun showStart() {
        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.setPadding(dp(16), dp(24), dp(16), dp(16))
        col.setBackgroundColor(black)

        val title = TextView(this)
        title.text = "Jubilant Studio"
        title.textSize = 22f
        title.setTextColor(white)
        title.setTypeface(null, Typeface.BOLD)
        col.addView(title)

        val sub = TextView(this)
        sub.text = "NEW DESIGN"
        sub.textSize = 12f
        sub.setTextColor(gold)
        sub.setPadding(0, dp(16), 0, dp(8))
        col.addView(sub)

        val presets = listOf(
            Triple("Instagram post", 1080, 1080),
            Triple("Story", 1080, 1920),
            Triple("Thumbnail", 1280, 720),
            Triple("A4 page", 2480, 3508),
            Triple("Logo", 1000, 1000)
        )
        for (p in presets) {
            val b = flat(p.first + "   " + p.second + " x " + p.third)
            b.setOnClickListener { showEditor(p.second, p.third) }
            val lp = LinearLayout.LayoutParams(MATCH_PARENT, dp(48))
            lp.bottomMargin = dp(8)
            col.addView(b, lp)
        }

        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        val ew = EditText(this)
        ew.setText("1080")
        ew.setTextColor(white)
        ew.background = box(black, white)
        ew.setPadding(dp(8), 0, dp(8), 0)
        ew.inputType = InputType.TYPE_CLASS_NUMBER
        val eh = EditText(this)
        eh.setText("1080")
        eh.setTextColor(white)
        eh.background = box(black, white)
        eh.setPadding(dp(8), 0, dp(8), 0)
        eh.inputType = InputType.TYPE_CLASS_NUMBER
        val go = flat("Create", 13f, true)
        go.setOnClickListener {
            val w = (ew.text.toString().toIntOrNull() ?: 1080).coerceIn(16, 8000)
            val h = (eh.text.toString().toIntOrNull() ?: 1080).coerceIn(16, 8000)
            showEditor(w, h)
        }
        val m = LinearLayout.LayoutParams(0, dp(48), 1f)
        m.rightMargin = dp(8)
        row.addView(ew, m)
        val m2 = LinearLayout.LayoutParams(0, dp(48), 1f)
        m2.rightMargin = dp(8)
        row.addView(eh, m2)
        row.addView(go, LinearLayout.LayoutParams(WRAP_CONTENT, dp(48)))
        col.addView(row)

        val sv = ScrollView(this)
        sv.setBackgroundColor(black)
        sv.addView(col)
        setContentView(sv)
    }

    private fun showEditor(w: Int, h: Int) {
        val root = FrameLayout(this)
        root.setBackgroundColor(black)
        val view = DesignView(this, w, h)
        curView = view

        val bar = LinearLayout(this)
        bar.orientation = LinearLayout.VERTICAL
        bar.setBackgroundColor(black)

        val fly = LinearLayout(this)
        fly.orientation = LinearLayout.VERTICAL
        val flyScroll = ScrollView(this)
        flyScroll.addView(fly)
        flyScroll.background = box(black, gold)
        flyScroll.visibility = View.GONE

        fun closeFly() {
            flyScroll.visibility = View.GONE
        }

        val opBar = LinearLayout(this)
        opBar.orientation = LinearLayout.HORIZONTAL
        opBar.background = box(black, gold)
        opBar.visibility = View.GONE

        fun setOpBar(items: List<Triple<Int, String, () -> Unit>>) {
            opBar.removeAllViews()
            for (item in items) {
                val iv = IconView(this, item.first)
                iv.contentDescription = item.second
                iv.setOnClickListener { item.third.invoke() }
                iv.setOnLongClickListener {
                    toast(item.second)
                    true
                }
                opBar.addView(iv, LinearLayout.LayoutParams(dp(46), dp(46)))
            }
            opBar.visibility = if (items.isEmpty()) View.GONE else View.VISIBLE
        }

        fun finishBez(closed: Boolean) {
            if (view.bezierFinish(closed)) {
                view.bezierMode = false
                setOpBar(emptyList())
            }
        }

        fun row(iconKind: Int, text: String, action: () -> Unit) {
            val r = LinearLayout(this)
            r.orientation = LinearLayout.HORIZONTAL
            r.gravity = Gravity.CENTER_VERTICAL
            r.background = box(black, Color.parseColor("#3A3A3A"))
            if (iconKind >= 0) r.addView(IconView(this, iconKind), LinearLayout.LayoutParams(dp(44), dp(44)))
            val t = TextView(this)
            t.text = text
            t.textSize = 13f
            t.setTextColor(white)
            t.setPadding(if (iconKind >= 0) 0 else dp(14), 0, dp(8), 0)
            r.addView(t, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
            r.setOnClickListener { action() }
            fly.addView(r, LinearLayout.LayoutParams(MATCH_PARENT, dp(46)))
        }

        fun openFly(title: String) {
            fly.removeAllViews()
            row(17, title) { closeFly() }
            flyScroll.visibility = View.VISIBLE
        }

        fun colourPanel() {
            openFly("Colour")
            val cur = view.color()
            val prev = View(this)
            prev.background = box(cur, white)
            fly.addView(prev, LinearLayout.LayoutParams(MATCH_PARENT, dp(36)))

            val hexRow = LinearLayout(this)
            hexRow.orientation = LinearLayout.HORIZONTAL
            val hex = EditText(this)
            hex.setTextColor(white)
            hex.textSize = 13f
            hex.setSingleLine(true)
            hex.background = box(black, white)
            hex.setPadding(dp(8), 0, dp(8), 0)
            hex.setText(String.format("#%06X", cur and 0xFFFFFF))
            val ok = flat("Set", 12f, true)
            hexRow.addView(hex, LinearLayout.LayoutParams(0, dp(44), 1f))
            hexRow.addView(ok, LinearLayout.LayoutParams(dp(56), dp(44)))
            fly.addView(hexRow)

            val wheel = ColorWheelView(this)
            val hsv = FloatArray(3)
            Color.colorToHSV(cur, hsv)
            wheel.hue = hsv[0]
            wheel.sat = hsv[1]
            wheel.value = hsv[2]
            fly.addView(wheel, LinearLayout.LayoutParams(MATCH_PARENT, dp(190)))

            lateinit var refresh: (Int, Boolean) -> Unit
            lateinit var onRgb: () -> Unit

            fly.addView(label("Brightness"))
            val br = seek(100, (hsv[2] * 100).toInt(), { p ->
                wheel.value = p / 100f
                val c = Color.HSVToColor(floatArrayOf(wheel.hue, wheel.sat, wheel.value))
                view.setColorLive(c)
                refresh(c, false)
            }, { view.commit() })
            fly.addView(br)

            fly.addView(label("Red"))
            val rs = seek(255, Color.red(cur), { onRgb() }, { view.commit() })
            fly.addView(rs)
            fly.addView(label("Green"))
            val gs = seek(255, Color.green(cur), { onRgb() }, { view.commit() })
            fly.addView(gs)
            fly.addView(label("Blue"))
            val bs = seek(255, Color.blue(cur), { onRgb() }, { view.commit() })
            fly.addView(bs)

            onRgb = {
                val c = Color.rgb(rs.progress, gs.progress, bs.progress)
                view.setColorLive(c)
                refresh(c, true)
            }
            refresh = { c, setWheel ->
                prev.background = box(c, white)
                hex.setText(String.format("#%06X", c and 0xFFFFFF))
                rs.progress = Color.red(c)
                gs.progress = Color.green(c)
                bs.progress = Color.blue(c)
                if (setWheel) {
                    val t = FloatArray(3)
                    Color.colorToHSV(c, t)
                    wheel.hue = t[0]
                    wheel.sat = t[1]
                    wheel.value = t[2]
                    br.progress = (t[2] * 100).toInt()
                }
                wheel.invalidate()
            }
            wheel.onPick = { hu, sa ->
                val c = Color.HSVToColor(floatArrayOf(hu, sa, wheel.value))
                view.setColorLive(c)
                refresh(c, false)
            }
            wheel.onDone = { view.commit() }
            ok.setOnClickListener {
                try {
                    val c = Color.parseColor(hex.text.toString().trim()) or (0xFF shl 24)
                    view.setColorLive(c)
                    view.commit()
                    refresh(c, true)
                } catch (x: IllegalArgumentException) {
                    toast("Use a code like #C9A227")
                }
            }

            fly.addView(label("Opacity"))
            fly.addView(seek(90, maxOf(0, view.opacity() * 100 / 255 - 10), { p -> view.setOpacity((p + 10) * 255 / 100) }, { view.commit() }))

            fun swatches(list: List<Int>) {
                var line: LinearLayout? = null
                for (n in list.indices) {
                    if (n % 4 == 0) {
                        line = LinearLayout(this)
                        fly.addView(line, LinearLayout.LayoutParams(MATCH_PARENT, dp(40)))
                    }
                    val col = list[n]
                    val sw = View(this)
                    sw.background = box(col, white)
                    sw.setOnClickListener {
                        view.setColor(col)
                        refresh(col, true)
                    }
                    val lp = LinearLayout.LayoutParams(0, MATCH_PARENT, 1f)
                    lp.setMargins(dp(3), dp(3), dp(3), dp(3))
                    line?.addView(sw, lp)
                }
            }

            fly.addView(label("Quick colours"))
            val quick = listOf(
                "#0A0A0A", "#FFFFFF", "#C9A227", "#D64545", "#F08A24", "#F2D024",
                "#2E9E5B", "#1BA9A0", "#2F6FDE", "#7A4FD6", "#E05A9C", "#8A8A8A"
            )
            swatches(quick.map { Color.parseColor(it) })
            if (palette.isNotEmpty()) {
                fly.addView(label("Colours from your image"))
                swatches(palette)
            }
            row(-1, "Eyedropper") {
                closeFly()
                toast("Tap the board to pick a colour.")
                view.startEyedropper { c ->
                    view.setColor(c)
                    toast("Picked " + String.format("#%06X", c and 0xFFFFFF))
                    colourPanel()
                }
            }
            row(-1, "Palette from image") { pick(2) }
        }
        reopenColour = { colourPanel() }

        val names = listOf("Select", "Shapes", "3D shapes", "Shape tool", "Text", "Pen", "Colour", "AI", "Photo", "Advanced", "UI")
        val iconKinds = listOf(0, 1, 18, 2, 3, 4, 5, 6, 7, 8, 9)

        fun selectPanel() {
            openFly("Select")
            row(12, "Delete") { view.delete(); closeFly() }
            row(13, "Duplicate") { view.duplicate(); closeFly() }
            row(14, "Bring forward") { view.forward() }
            row(15, "Send backward") { view.backward() }
        }

        fun shapesPanel() {
            openFly("Shapes")
            val kinds = listOf(
                "Rectangle", "Circle", "Triangle", "Diamond", "Star",
                "Hexagon", "Arrow", "Heart", "Cross", "Semicircle"
            )
            for (k in kinds.indices) {
                row(20 + k, kinds[k]) { view.add(k); closeFly() }
            }
        }

        fun solidsPanel() {
            openFly("3D shapes")
            val solids = listOf("Cube", "Sphere", "Cylinder", "Cone", "Pyramid", "Torus", "Triangular prism")
            for (k in solids.indices) {
                row(30 + k, solids[k]) { view.add(20 + k); closeFly() }
            }
        }

        fun shapeToolPanel() {
            openFly("Shape tool")
            row(16, "Edge curves") {}
            fly.addView(label("Select a flat shape, then slide to round its corners."))
            fly.addView(seek(100, (view.curve() * 100).toInt(), { p -> view.setCurve(p / 100f) }, { view.commit() }))
            row(2, "Node editor") {
                view.bezierMode = false
                view.penMode = false
                if (view.enterNodeEdit()) {
                    closeFly()
                    toast("Tap a node, then drag it or its handles. Tools are at the bottom right.")
                    setOpBar(
                        listOf(
                            Triple(43, "Add node", { view.nodeAdd() }),
                            Triple(44, "Delete node", { view.nodeDelete() }),
                            Triple(45, "Smooth node (adds curves)", { view.nodeSmooth() }),
                            Triple(46, "Corner node", { view.nodeCorner() }),
                            Triple(47, "Open or close path", { view.nodeToggleClosed() })
                        )
                    )
                }
            }
            row(4, "Bezier pen") {
                view.editMode = false
                view.penMode = false
                view.bezierMode = true
                closeFly()
                toast("Tap to add points. Press and drag to bend the line.")
                setOpBar(
                    listOf(
                        Triple(10, "Undo point", { view.bezierUndo() }),
                        Triple(48, "Finish open path", { finishBez(false) }),
                        Triple(49, "Finish closed shape", { finishBez(true) })
                    )
                )
            }
            val ops = listOf(Triple("Merge", 1, 40), Triple("Subtract", 2, 41), Triple("Cut out", 3, 42))
            for (op in ops) {
                row(op.third, op.first) {
                    if (view.hasSel()) {
                        view.startOp(op.second)
                        closeFly()
                        toast("Now tap the second shape.")
                    } else {
                        toast("Select the first shape.")
                    }
                }
            }
            fly.addView(label("Merge joins two shapes. Subtract cuts the second shape out of the first. Cut out keeps only the overlap."))
        }

        fun textPanel() {
            openFly("Text")
            row(3, "Add text") {
                closeFly()
                askText("New text", "Text") { view.addText(it) }
            }
            row(3, "Edit text") {
                val t = view.selectedText()
                if (t == null) toast("Select a text first.") else askText("Edit text", t) { view.setText(it) }
            }
            row(-1, "Bold on or off") { view.toggleBold() }
            fly.addView(label("Size"))
            fly.addView(seek(300, view.fontSize().toInt(), { p -> view.setFontSize(maxOf(8, p).toFloat()) }, { view.commit() }))
            fly.addView(label("Fonts, spacing and curved text arrive in a later drop. Pick the colour in Colour."))
        }

        fun penPanel() {
            openFly("Pen")
            for (sz in listOf(2, 4, 8, 16, 32)) {
                row(4, "Size " + sz + " px") {
                    view.penW = sz.toFloat()
                    toast("Pen size " + sz + " px")
                }
            }
            fly.addView(label("Custom size (px)"))
            val line = LinearLayout(this)
            line.orientation = LinearLayout.HORIZONTAL
            val et = EditText(this)
            et.inputType = InputType.TYPE_CLASS_NUMBER
            et.setText(view.penW.toInt().toString())
            et.setTextColor(white)
            et.background = box(black, white)
            et.setPadding(dp(8), 0, dp(8), 0)
            val set = flat("Set", 12f, true)
            set.setOnClickListener {
                val v = et.text.toString().toIntOrNull()
                if (v != null) {
                    view.penW = v.coerceIn(1, 500).toFloat()
                    toast("Pen size " + view.penW.toInt() + " px")
                }
            }
            line.addView(et, LinearLayout.LayoutParams(0, dp(44), 1f))
            line.addView(set, LinearLayout.LayoutParams(dp(56), dp(44)))
            fly.addView(line)
            row(4, "Eraser") { toast("Eraser arrives in a later drop.") }
            fly.addView(label("Draw on the board with one finger. Use two fingers to move and zoom."))
        }

        fun photoPanel() {
            openFly("Photo")
            row(7, "Import image") {
                closeFly()
                pick(1)
            }
            fly.addView(label("More photo tools arrive in a later drop."))
        }

        fun handle(i: Int) {
            when (i) {
                0 -> selectPanel()
                1 -> shapesPanel()
                2 -> solidsPanel()
                3 -> shapeToolPanel()
                4 -> textPanel()
                5 -> penPanel()
                6 -> colourPanel()
                8 -> photoPanel()
                else -> toast(names[i] + " arrives in a later drop.")
            }
        }

        val undo = IconView(this, 10)
        undo.contentDescription = "Undo"
        undo.setOnClickListener { view.undo() }
        bar.addView(undo, LinearLayout.LayoutParams(MATCH_PARENT, dp(52)))
        val redo = IconView(this, 11)
        redo.contentDescription = "Redo"
        redo.setOnClickListener { view.redo() }
        bar.addView(redo, LinearLayout.LayoutParams(MATCH_PARENT, dp(52)))

        val icons = ArrayList<IconView>()
        for (i in names.indices) {
            val iv = IconView(this, iconKinds[i])
            iv.contentDescription = names[i]
            icons.add(iv)
            iv.setOnClickListener {
                for (j in icons.indices) icons[j].on = (j == i)
                view.penMode = (i == 5)
                view.bezierMode = false
                view.editMode = false
                setOpBar(emptyList())
                closeFly()
                handle(i)
            }
            iv.setOnLongClickListener {
                toast(names[i])
                true
            }
            bar.addView(iv, LinearLayout.LayoutParams(MATCH_PARENT, dp(52)))
        }

        val barScroll = ScrollView(this)
        barScroll.setBackgroundColor(black)
        barScroll.addView(bar)

        val lpView = FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT)
        lpView.leftMargin = dp(54)
        root.addView(view, lpView)
        root.addView(barScroll, FrameLayout.LayoutParams(dp(54), MATCH_PARENT))
        val divider = View(this)
        divider.setBackgroundColor(gold)
        val lpDiv = FrameLayout.LayoutParams(dp(1), MATCH_PARENT)
        lpDiv.leftMargin = dp(53)
        root.addView(divider, lpDiv)
        val lpFly = FrameLayout.LayoutParams(dp(220), MATCH_PARENT)
        lpFly.leftMargin = dp(54)
        root.addView(flyScroll, lpFly)
        val lpOp = FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT)
        lpOp.gravity = Gravity.BOTTOM or Gravity.END
        lpOp.rightMargin = dp(8)
        lpOp.bottomMargin = dp(8)
        root.addView(opBar, lpOp)
        view.msg = { toast(it) }

        setContentView(root)
    }
}
