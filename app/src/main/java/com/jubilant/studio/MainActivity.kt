package com.jubilant.studio

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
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

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        showStart()
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun flat(text: String, size: Float = 13f): Button {
        val b = Button(this)
        b.text = text
        b.setAllCaps(false)
        b.textSize = size
        b.setTextColor(black)
        b.minHeight = 0
        b.minimumHeight = 0
        b.minWidth = 0
        b.minimumWidth = 0
        b.stateListAnimator = null
        val g = GradientDrawable()
        g.setColor(Color.WHITE)
        g.setStroke(dp(1), black)
        b.background = g
        return b
    }

    private fun showStart() {
        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.setPadding(dp(16), dp(24), dp(16), dp(16))
        col.setBackgroundColor(Color.WHITE)

        val title = TextView(this)
        title.text = "Jubilant Studio"
        title.textSize = 22f
        title.setTextColor(black)
        title.setTypeface(null, Typeface.BOLD)
        col.addView(title)

        val sub = TextView(this)
        sub.text = "New design"
        sub.textSize = 12f
        sub.setTextColor(Color.parseColor("#595959"))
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
        ew.inputType = InputType.TYPE_CLASS_NUMBER
        val eh = EditText(this)
        eh.setText("1080")
        eh.inputType = InputType.TYPE_CLASS_NUMBER
        val go = flat("Create")
        go.setOnClickListener {
            val w = (ew.text.toString().toIntOrNull() ?: 1080).coerceIn(16, 8000)
            val h = (eh.text.toString().toIntOrNull() ?: 1080).coerceIn(16, 8000)
            showEditor(w, h)
        }
        row.addView(ew, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        row.addView(eh, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        row.addView(go, LinearLayout.LayoutParams(WRAP_CONTENT, dp(48)))
        col.addView(row)

        val sv = ScrollView(this)
        sv.addView(col)
        setContentView(sv)
    }

    private fun showEditor(w: Int, h: Int) {
        val root = FrameLayout(this)
        val view = DesignView(this, w, h)

        val bar = LinearLayout(this)
        bar.orientation = LinearLayout.VERTICAL
        bar.setBackgroundColor(Color.WHITE)

        val fly = LinearLayout(this)
        fly.orientation = LinearLayout.VERTICAL
        val flyScroll = ScrollView(this)
        flyScroll.addView(fly)
        val gb = GradientDrawable()
        gb.setColor(Color.WHITE)
        gb.setStroke(dp(1), black)
        flyScroll.background = gb
        flyScroll.visibility = View.GONE

        fun closeFly() {
            flyScroll.visibility = View.GONE
        }

        fun row(text: String, action: () -> Unit) {
            val b = flat(text)
            b.setOnClickListener { action() }
            fly.addView(b, LinearLayout.LayoutParams(MATCH_PARENT, dp(44)))
        }

        fun openFly(title: String) {
            fly.removeAllViews()
            row("<   " + title) { closeFly() }
            flyScroll.visibility = View.VISIBLE
        }

        val names = listOf("Select", "Shapes", "Shape tool", "Text", "Pen", "Colour", "AI", "Photo", "Advanced", "UI")

        fun handle(i: Int) {
            when (i) {
                0 -> {
                    openFly("Select")
                    row("Delete") { view.delete(); closeFly() }
                    row("Duplicate") { view.duplicate(); closeFly() }
                    row("Bring forward") { view.forward() }
                    row("Send backward") { view.backward() }
                }
                1 -> {
                    openFly("Shapes")
                    val kinds = listOf(
                        "Rectangle", "Rounded rectangle", "Circle", "Triangle", "Diamond", "Star",
                        "Hexagon", "Arrow", "Heart", "Cross", "Semicircle"
                    )
                    for (k in kinds.indices) {
                        row(kinds[k]) { view.add(k); closeFly() }
                    }
                }
                5 -> {
                    openFly("Colour")
                    val colors = listOf(
                        "#0A0A0A", "#FFFFFF", "#C9A227", "#D64545", "#F08A24", "#F2D024",
                        "#2E9E5B", "#1BA9A0", "#2F6FDE", "#7A4FD6", "#E05A9C", "#8A8A8A"
                    )
                    var line: LinearLayout? = null
                    for (n in colors.indices) {
                        if (n % 4 == 0) {
                            line = LinearLayout(this)
                            fly.addView(line, LinearLayout.LayoutParams(MATCH_PARENT, dp(44)))
                        }
                        val sw = View(this)
                        val g = GradientDrawable()
                        g.setColor(Color.parseColor(colors[n]))
                        g.setStroke(dp(1), black)
                        sw.background = g
                        sw.setOnClickListener { view.setColor(Color.parseColor(colors[n])) }
                        val lp = LinearLayout.LayoutParams(0, MATCH_PARENT, 1f)
                        lp.setMargins(dp(3), dp(3), dp(3), dp(3))
                        line?.addView(sw, lp)
                    }
                    val lbl = TextView(this)
                    lbl.text = "Opacity"
                    lbl.textSize = 12f
                    lbl.setTextColor(black)
                    lbl.setPadding(dp(8), dp(8), 0, 0)
                    fly.addView(lbl)
                    val sb = SeekBar(this)
                    sb.max = 90
                    sb.progress = maxOf(0, view.opacity() * 100 / 255 - 10)
                    sb.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                        override fun onProgressChanged(s: SeekBar?, p: Int, u: Boolean) {
                            view.setOpacity((p + 10) * 255 / 100)
                        }

                        override fun onStartTrackingTouch(s: SeekBar?) {}

                        override fun onStopTrackingTouch(s: SeekBar?) {
                            view.commit()
                        }
                    })
                    fly.addView(sb, LinearLayout.LayoutParams(MATCH_PARENT, dp(44)))
                }
                else -> Toast.makeText(this, names[i] + " arrives in a later drop.", Toast.LENGTH_SHORT).show()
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
            val iv = IconView(this, i)
            iv.contentDescription = names[i]
            icons.add(iv)
            iv.setOnClickListener {
                for (j in icons.indices) icons[j].on = (j == i)
                closeFly()
                handle(i)
            }
            iv.setOnLongClickListener {
                Toast.makeText(this, names[i], Toast.LENGTH_SHORT).show()
                true
            }
            bar.addView(iv, LinearLayout.LayoutParams(MATCH_PARENT, dp(52)))
        }

        val barScroll = ScrollView(this)
        barScroll.addView(bar)

        val lpView = FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT)
        lpView.leftMargin = dp(54)
        root.addView(view, lpView)
        root.addView(barScroll, FrameLayout.LayoutParams(dp(54), MATCH_PARENT))
        val lpFly = FrameLayout.LayoutParams(dp(190), MATCH_PARENT)
        lpFly.leftMargin = dp(54)
        root.addView(flyScroll, lpFly)

        setContentView(root)
    }
}
