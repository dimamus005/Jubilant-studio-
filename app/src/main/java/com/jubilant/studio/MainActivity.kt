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
import android.os.Environment
import android.text.InputType
import android.util.Base64
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

class MainActivity : Activity() {
    private val black = Color.parseColor("#0A0A0A")
    private val gold = Color.parseColor("#C9A227")
    private val white = Color.WHITE
    private var curView: DesignView? = null
    private val palette = ArrayList<Int>()
    private var reopenColour: (() -> Unit)? = null
    private var openLayersPanel: (() -> Unit)? = null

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
        b.minHeight = 0; b.minimumHeight = 0; b.minWidth = 0; b.minimumWidth = 0
        b.stateListAnimator = null
        b.background = if (primary) box(gold, gold) else box(black, white)
        return b
    }

    private fun label(text: String): TextView {
        val t = TextView(this)
        t.text = text; t.textSize = 12f; t.setTextColor(white)
        t.setPadding(dp(10), dp(8), dp(8), 0)
        return t
    }

    private fun seek(max: Int, progress: Int, change: (Int) -> Unit, done: () -> Unit): SeekBar {
        val sb = SeekBar(this)
        sb.max = max; sb.progress = progress
        sb.progressTintList = ColorStateList.valueOf(gold)
        sb.thumbTintList = ColorStateList.valueOf(gold)
        sb.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, p: Int, u: Boolean) { if (u) change(p) }
            override fun onStartTrackingTouch(s: SeekBar?) {}
            override fun onStopTrackingTouch(s: SeekBar?) { done() }
        })
        return sb
    }

    private fun toast(m: String) = Toast.makeText(this, m, Toast.LENGTH_SHORT).show()

    private fun askText(title: String, initial: String, ok: (String) -> Unit) {
        val et = EditText(this)
        et.setText(initial); et.setSelection(et.text.length)
        AlertDialog.Builder(this)
            .setTitle(title).setView(et)
            .setPositiveButton("OK") { _, _ -> val t = et.text.toString(); if (t.isNotEmpty()) ok(t) }
            .setNegativeButton("Cancel", null).show()
    }

    private fun pick(code: Int) {
        val i = Intent(Intent.ACTION_GET_CONTENT)
        i.type = "image/*"
        startActivityForResult(i, code)
    }

    private fun decode(uri: Uri, max: Int): Bitmap? {
        return try {
            val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, o) }
            var ss = 1
            while (o.outWidth / ss > max * 2 || o.outHeight / ss > max * 2) ss *= 2
            val o2 = BitmapFactory.Options().apply { inSampleSize = ss }
            val b = contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, o2) }
            if (b != null && (b.width > max || b.height > max)) {
                val k = max.toFloat() / maxOf(b.width, b.height)
                Bitmap.createScaledBitmap(b, (b.width * k).toInt(), (b.height * k).toInt(), true)
            } else b
        } catch (_: Exception) { null }
    }

    private fun extract(b: Bitmap): List<Int> {
        val small = Bitmap.createScaledBitmap(b, 48, 48, true)
        val counts = HashMap<Int, Int>()
        for (yy in 0 until 48) for (xx in 0 until 48) {
            val p = small.getPixel(xx, yy)
            val key = ((Color.red(p) shr 5) shl 6) or ((Color.green(p) shr 5) shl 3) or (Color.blue(p) shr 5)
            counts[key] = (counts[key] ?: 0) + 1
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
        if (b == null) { toast("Could not read that image."); return }
        if (req == 1) curView?.addImage(b)
        else { palette.clear(); palette.addAll(extract(b)); reopenColour?.invoke() }
    }

    private fun exportDesign(view: DesignView) {
        val dir = getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS) ?: filesDir
        val outDir = File(dir, "JubilantExport_${System.currentTimeMillis()}").apply { mkdirs() }
        val bmp = view.renderBoardBitmap(1600)
        val pngFile = File(outDir, "design.png")
        FileOutputStream(pngFile).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }

        val buf = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.PNG, 90, buf)
        val b64 = Base64.encodeToString(buf.toByteArray(), Base64.NO_WRAP)
        val html = "<!doctype html><html><head><meta charset=\"utf-8\"><meta name=\"viewport\" content=\"width=device-width,initial-scale=1\"><title>Jubilant Studio Export</title><style>body{margin:0;background:#0A0A0A;display:flex;align-items:center;justify-content:center;min-height:100vh}img{max-width:100%;height:auto;border:1px solid #C9A227}</style></head><body><img src=\"data:image/png;base64," + b64 + "\" alt=\"Exported Design\"/></body></html>"
        File(outDir, "index.html").writeText(html)
        toast("Exported PNG + HTML to ${outDir.name}")
    }

    private fun showEyedropperPage(view: DesignView, onPicked: (Int) -> Unit) {
        val layers = view.layers()
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(black)
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(8), dp(12), dp(8))
            background = box(black, gold)
        }
        val backBtn = flat("Back", 12f).apply { setOnClickListener { showEditor(view.bw, view.bh) } }
        val title = TextView(this).apply {
            text = "Eyedropper"
            textSize = 15f
            setTextColor(gold)
            setTypeface(null, Typeface.BOLD)
            setPadding(dp(12), 0, 0, 0)
        }
        header.addView(backBtn, LinearLayout.LayoutParams(WRAP_CONTENT, dp(38)))
        header.addView(title, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        page.addView(header)

        val stripScroll = HorizontalScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#141414"))
            setPadding(dp(8), dp(8), dp(8), dp(8))
        }
        val stripRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        stripScroll.addView(stripRow)
        page.addView(stripScroll)

        var selectedColor = view.color()
        val swatch = View(this).apply { background = box(selectedColor, gold) }
        val hexLabel = TextView(this).apply {
            text = String.format("#%06X", selectedColor and 0xFFFFFF)
            setTextColor(white)
            textSize = 13f
            setPadding(dp(10), 0, 0, 0)
        }

        val initialBitmap = if (layers.isNotEmpty()) {
            val idx = layers.indexOfFirst { it.visible }.takeIf { it >= 0 } ?: 0
            view.renderShapePreview(layers[idx], 1080, 1080)
        } else {
            view.renderBoardBitmap(1200)
        }

        val stageHolder = FrameLayout(this).apply { setBackgroundColor(black) }
        val stageView = EyedropperStageView(this, initialBitmap) { c ->
            selectedColor = c
            swatch.background = box(c, gold)
            hexLabel.text = String.format("#%06X", c and 0xFFFFFF)
        }
        stageHolder.addView(stageView, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))

        val rectViews = ArrayList<LinearLayout>()
        fun highlightRect(activeIdx: Int) {
            rectViews.forEachIndexed { idx, boxView ->
                boxView.background = box(black, if (idx == activeIdx) gold else Color.parseColor("#444444"))
            }
        }

        val boardCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(4), dp(4), dp(4), dp(4))
            background = box(black, gold)
        }
        val boardThumb = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            setImageBitmap(view.renderBoardBitmap(240))
        }
        val boardTxt = TextView(this).apply {
            text = "Canvas"; textSize = 10f; setTextColor(gold); gravity = Gravity.CENTER
        }
        boardCard.addView(boardThumb, LinearLayout.LayoutParams(dp(72), dp(54)))
        boardCard.addView(boardTxt)
        boardCard.setOnClickListener {
            highlightRect(-1)
            stageHolder.removeAllViews()
            val next = EyedropperStageView(this, view.renderBoardBitmap(1200)) { c ->
                selectedColor = c
                swatch.background = box(c, gold)
                hexLabel.text = String.format("#%06X", c and 0xFFFFFF)
            }
            stageHolder.addView(next, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
        }
        stripRow.addView(boardCard, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply { rightMargin = dp(8) })

        layers.forEachIndexed { idx, shape ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(4), dp(4), dp(4), dp(4))
                background = box(black, Color.parseColor("#444444"))
            }
            val thumb = ImageView(this).apply {
                scaleType = ImageView.ScaleType.CENTER_CROP
                setImageBitmap(view.renderShapePreview(shape, 160, 160))
                alpha = if (shape.visible) 1f else 0.45f
            }
            val tag = TextView(this).apply {
                val base = shape.label.ifEmpty { "Item ${idx + 1}" }
                text = if (shape.visible) base else "$base (hidden)"
                textSize = 10f
                setTextColor(if (shape.visible) white else gold)
                gravity = Gravity.CENTER
            }
            card.addView(thumb, LinearLayout.LayoutParams(dp(72), dp(54)))
            card.addView(tag)
            card.setOnClickListener {
                highlightRect(idx)
                stageHolder.removeAllViews()
                val next = EyedropperStageView(this, view.renderShapePreview(shape, 1080, 1080)) { c ->
                    selectedColor = c
                    swatch.background = box(c, gold)
                    hexLabel.text = String.format("#%06X", c and 0xFFFFFF)
                }
                stageHolder.addView(next, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
            }
            rectViews.add(card)
            stripRow.addView(card, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply { rightMargin = dp(8) })
        }

        page.addView(stageHolder, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))

        val footer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = box(black, gold)
        }
        footer.addView(swatch, LinearLayout.LayoutParams(dp(42), dp(42)))
        footer.addView(hexLabel, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        val apply = flat("Use Colour", 13f, true).apply {
            setOnClickListener {
                onPicked(selectedColor)
                showEditor(view.bw, view.bh)
            }
        }
        footer.addView(apply, LinearLayout.LayoutParams(WRAP_CONTENT, dp(42)))
        page.addView(footer)

        setContentView(page)
    }

    private fun showStart() {
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(24), dp(16), dp(16))
            setBackgroundColor(black)
        }
        val title = TextView(this).apply {
            text = "Jubilant Studio"; textSize = 22f; setTextColor(white); setTypeface(null, Typeface.BOLD)
        }
        col.addView(title)
        val sub = TextView(this).apply {
            text = "NEW DESIGN"; textSize = 12f; setTextColor(gold); setPadding(0, dp(16), 0, dp(8))
        }
        col.addView(sub)

        val presets = listOf(
            Triple("Instagram post", 1080, 1080),
            Triple("Story", 1080, 1920),
            Triple("Thumbnail", 1280, 720),
            Triple("A4 page", 2480, 3508),
            Triple("Logo", 1000, 1000)
        )
        for (p in presets) {
            val b = flat("${p.first}   ${p.second} x ${p.third}")
            b.setOnClickListener { showEditor(p.second, p.third) }
            col.addView(b, LinearLayout.LayoutParams(MATCH_PARENT, dp(48)).apply { bottomMargin = dp(8) })
        }

        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val ew = EditText(this).apply {
            setText("1080"); setTextColor(white); background = box(black, white)
            setPadding(dp(8), 0, dp(8), 0); inputType = InputType.TYPE_CLASS_NUMBER
        }
        val eh = EditText(this).apply {
            setText("1080"); setTextColor(white); background = box(black, white)
            setPadding(dp(8), 0, dp(8), 0); inputType = InputType.TYPE_CLASS_NUMBER
        }
        val go = flat("Create", 13f, true).apply {
            setOnClickListener {
                val w = (ew.text.toString().toIntOrNull() ?: 1080).coerceIn(16, 8000)
                val h = (eh.text.toString().toIntOrNull() ?: 1080).coerceIn(16, 8000)
                showEditor(w, h)
            }
        }
        row.addView(ew, LinearLayout.LayoutParams(0, dp(48), 1f).apply { rightMargin = dp(8) })
        row.addView(eh, LinearLayout.LayoutParams(0, dp(48), 1f).apply { rightMargin = dp(8) })
        row.addView(go, LinearLayout.LayoutParams(WRAP_CONTENT, dp(48)))
        col.addView(row)

        val sv = ScrollView(this).apply { setBackgroundColor(black); addView(col) }
        setContentView(sv)
    }

    private fun showEditor(w: Int, h: Int) {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(black)
        }
        val view = DesignView(this, w, h)
        curView = view

        val fly = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val flyScroll = ScrollView(this).apply {
            addView(fly)
            background = box(black, gold)
            visibility = View.GONE
        }
        fun closeFly() { flyScroll.visibility = View.GONE }

        fun row(iconKind: Int, text: String, action: () -> Unit) {
            val r = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = box(black, Color.parseColor("#3A3A3A"))
            }
            if (iconKind >= 0) r.addView(IconView(this, iconKind), LinearLayout.LayoutParams(dp(44), dp(44)))
            val t = TextView(this).apply {
                this.text = text; textSize = 13f; setTextColor(white)
                setPadding(if (iconKind >= 0) 0 else dp(14), 0, dp(8), 0)
            }
            r.addView(t, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
            r.setOnClickListener { action() }
            fly.addView(r, LinearLayout.LayoutParams(MATCH_PARENT, dp(46)))
        }

        fun openFly(title: String) {
            fly.removeAllViews()
            row(17, title) { closeFly() }
            flyScroll.visibility = View.VISIBLE
        }

        fun layersPanel() {
            openFly("Layers")
            val list = view.layers()
            if (list.isEmpty()) {
                fly.addView(label("No layers yet."))
                return
            }
            for (i in list.indices.reversed()) {
                val item = list[i]
                val title = item.label.ifEmpty { "Layer ${i + 1}" }
                val eye = if (item.visible) "Show" else "Hidden"
                row(-1, "$title  [$eye]") {
                    view.selectLayer(i)
                    closeFly()
                }
                val toggle = flat("Toggle $title visibility", 11f).apply {
                    setOnClickListener {
                        view.toggleLayerVisible(i)
                        layersPanel()
                    }
                }
                fly.addView(toggle, LinearLayout.LayoutParams(MATCH_PARENT, dp(34)).apply { bottomMargin = dp(4) })
            }
        }
        openLayersPanel = { layersPanel() }

        val topBar = HorizontalScrollView(this).apply {
            setBackgroundColor(black)
            background = box(black, gold)
            setPadding(dp(6), dp(4), dp(6), dp(4))
        }
        val topRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        fun topBtn(text: String, primary: Boolean = false, onClick: () -> Unit) {
            val b = flat(text, 12f, primary).apply {
                setPadding(dp(10), 0, dp(10), 0)
                setOnClickListener { onClick() }
            }
            topRow.addView(b, LinearLayout.LayoutParams(WRAP_CONTENT, dp(36)).apply { rightMargin = dp(6) })
        }
        topBtn("Layers") { layersPanel() }
        topBtn("Undo") { view.undo() }
        topBtn("Redo") { view.redo() }
        topBtn("Import") { pick(1) }
        topBtn("Export", true) { exportDesign(view) }
        topBar.addView(topRow)
        root.addView(topBar, LinearLayout.LayoutParams(MATCH_PARENT, dp(46)))

        val workspace = FrameLayout(this).apply { setBackgroundColor(black) }
        val bar = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(black) }

        val opBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            background = box(black, gold)
            visibility = View.GONE
        }
        fun setOpBar(items: List<Triple<Int, String, () -> Unit>>) {
            opBar.removeAllViews()
            for (item in items) {
                val iv = IconView(this, item.first).apply {
                    contentDescription = item.second
                    setOnClickListener { item.third.invoke() }
                    setOnLongClickListener { toast(item.second); true }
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

        fun colourPanel() {
            openFly("Colour")
            val cur = view.color()
            val prev = View(this).apply { background = box(cur, white) }
            fly.addView(prev, LinearLayout.LayoutParams(MATCH_PARENT, dp(36)))

            val hexRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            val hex = EditText(this).apply {
                setTextColor(white); textSize = 13f; setSingleLine(true)
                background = box(black, white); setPadding(dp(8), 0, dp(8), 0)
                setText(String.format("#%06X", cur and 0xFFFFFF))
            }
            val ok = flat("Set", 12f, true)
            hexRow.addView(hex, LinearLayout.LayoutParams(0, dp(44), 1f))
            hexRow.addView(ok, LinearLayout.LayoutParams(dp(56), dp(44)))
            fly.addView(hexRow)

            val wheel = ColorWheelView(this)
            val hsv = FloatArray(3)
            Color.colorToHSV(cur, hsv)
            wheel.hue = hsv[0]; wheel.sat = hsv[1]; wheel.value = hsv[2]
            fly.addView(wheel, LinearLayout.LayoutParams(MATCH_PARENT, dp(190)))

            lateinit var refresh: (Int, Boolean) -> Unit
            lateinit var onRgb: () -> Unit

            fly.addView(label("Brightness"))
            val br = seek(100, (hsv[2] * 100).toInt(), { p ->
                wheel.value = p / 100f
                val c = Color.HSVToColor(floatArrayOf(wheel.hue, wheel.sat, wheel.value))
                view.setColorLive(c); refresh(c, false)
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
                view.setColorLive(c); refresh(c, true)
            }
            refresh = { c, setWheel ->
                prev.background = box(c, white)
                hex.setText(String.format("#%06X", c and 0xFFFFFF))
                rs.progress = Color.red(c); gs.progress = Color.green(c); bs.progress = Color.blue(c)
                if (setWheel) {
                    val t = FloatArray(3); Color.colorToHSV(c, t)
                    wheel.hue = t[0]; wheel.sat = t[1]; wheel.value = t[2]
                    br.progress = (t[2] * 100).toInt()
                }
                wheel.invalidate()
            }
            wheel.onPick = { hu, sa ->
                val c = Color.HSVToColor(floatArrayOf(hu, sa, wheel.value))
                view.setColorLive(c); refresh(c, false)
            }
            wheel.onDone = { view.commit() }
            ok.setOnClickListener {
                try {
                    val c = Color.parseColor(hex.text.toString().trim()) or (0xFF shl 24)
                    view.setColorLive(c); view.commit(); refresh(c, true)
                } catch (_: IllegalArgumentException) { toast("Use a code like #C9A227") }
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
                    val sw = View(this).apply {
                        background = box(col, white)
                        setOnClickListener { view.setColor(col); refresh(col, true) }
                    }
                    line?.addView(sw, LinearLayout.LayoutParams(0, MATCH_PARENT, 1f).apply { setMargins(dp(3), dp(3), dp(3), dp(3)) })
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
                showEyedropperPage(view) { c ->
                    view.setColor(c)
                    toast("Picked ${String.format("#%06X", c and 0xFFFFFF)}")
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
            val kinds = listOf("Rectangle", "Circle", "Triangle", "Diamond", "Star", "Hexagon", "Arrow", "Heart", "Cross", "Semicircle")
            for (k in kinds.indices) row(20 + k, kinds[k]) { view.add(k); closeFly() }
        }

        fun solidsPanel() {
            openFly("3D shapes")
            val solids = listOf("Cube", "Sphere", "Cylinder", "Cone", "Pyramid", "Torus", "Triangular prism")
            for (k in solids.indices) row(30 + k, solids[k]) { view.add(20 + k); closeFly() }
        }

        fun shapeToolPanel() {
            openFly("Shape tool")
            row(16, "Edge curves") {}
            fly.addView(label("Select a flat shape, then slide to round its corners."))
            fly.addView(seek(100, (view.curve() * 100).toInt(), { p -> view.setCurve(p / 100f) }, { view.commit() }))
            row(2, "Node editor") {
                view.bezierMode = false; view.penMode = false
                if (view.enterNodeEdit()) {
                    closeFly()
                    setOpBar(listOf(
                        Triple(43, "Add node") { view.nodeAdd() },
                        Triple(44, "Delete node") { view.nodeDelete() },
                        Triple(45, "Smooth node") { view.nodeSmooth() },
                        Triple(46, "Corner node") { view.nodeCorner() },
                        Triple(47, "Open or close path") { view.nodeToggleClosed() }
                    ))
                }
            }
            row(4, "Bezier pen") {
                view.editMode = false; view.penMode = false; view.bezierMode = true
                closeFly()
                setOpBar(listOf(
                    Triple(10, "Undo point") { view.bezierUndo() },
                    Triple(48, "Finish open path") { finishBez(false) },
                    Triple(49, "Finish closed shape") { finishBez(true) }
                ))
            }
            val ops = listOf(Triple("Merge", 1, 40), Triple("Subtract", 2, 41), Triple("Cut out", 3, 42))
            for (op in ops) {
                row(op.third, op.first) {
                    if (view.hasSel()) { view.startOp(op.second); closeFly(); toast("Now tap the second shape.") }
                    else toast("Select the first shape.")
                }
            }
        }

        fun textPanel() {
            openFly("Text")
            row(3, "Add text") { closeFly(); askText("New text", "Text") { view.addText(it) } }
            row(3, "Edit text") {
                val t = view.selectedText()
                if (t == null) toast("Select a text first.") else askText("Edit text", t) { view.setText(it) }
            }
            row(-1, "Bold on or off") { view.toggleBold() }
            fly.addView(label("Size"))
            fly.addView(seek(300, view.fontSize().toInt(), { p -> view.setFontSize(maxOf(8, p).toFloat()) }, { view.commit() }))
        }

        fun penPanel() {
            openFly("Pen")
            for (sz in listOf(2, 4, 8, 16, 32)) row(4, "Size $sz px") { view.penW = sz.toFloat(); toast("Pen size $sz px") }
            fly.addView(label("Custom size (px)"))
            val line = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            val et = EditText(this).apply {
                inputType = InputType.TYPE_CLASS_NUMBER; setText(view.penW.toInt().toString())
                setTextColor(white); background = box(black, white); setPadding(dp(8), 0, dp(8), 0)
            }
            val set = flat("Set", 12f, true).apply {
                setOnClickListener {
                    val v = et.text.toString().toIntOrNull()
                    if (v != null) { view.penW = v.coerceIn(1, 500).toFloat(); toast("Pen size ${view.penW.toInt()} px") }
                }
            }
            line.addView(et, LinearLayout.LayoutParams(0, dp(44), 1f))
            line.addView(set, LinearLayout.LayoutParams(dp(56), dp(44)))
            fly.addView(line)
        }

        fun photoPanel() {
            openFly("Photo")
            row(7, "Import image") { closeFly(); pick(1) }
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
                else -> toast("${names[i]} arrives in a later drop.")
            }
        }

        val icons = ArrayList<IconView>()
        for (i in names.indices) {
            val iv = IconView(this, iconKinds[i]).apply {
                contentDescription = names[i]
                setOnClickListener {
                    for (j in icons.indices) icons[j].on = (j == i)
                    view.penMode = (i == 5); view.bezierMode = false; view.editMode = false
                    setOpBar(emptyList()); closeFly(); handle(i)
                }
                setOnLongClickListener { toast(names[i]); true }
            }
            icons.add(iv)
            bar.addView(iv, LinearLayout.LayoutParams(MATCH_PARENT, dp(52)))
        }

        val barScroll = ScrollView(this).apply { setBackgroundColor(black); addView(bar) }

        workspace.addView(view, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT).apply { leftMargin = dp(54) })
        workspace.addView(barScroll, FrameLayout.LayoutParams(dp(54), MATCH_PARENT))
        workspace.addView(View(this).apply { setBackgroundColor(gold) }, FrameLayout.LayoutParams(dp(1), MATCH_PARENT).apply { leftMargin = dp(53) })
        workspace.addView(flyScroll, FrameLayout.LayoutParams(dp(220), MATCH_PARENT).apply { leftMargin = dp(54) })
        workspace.addView(opBar, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply {
            gravity = Gravity.BOTTOM or Gravity.END; rightMargin = dp(8); bottomMargin = dp(8)
        })
        view.msg = { toast(it) }

        root.addView(workspace, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))
        setContentView(root)
    }
}
