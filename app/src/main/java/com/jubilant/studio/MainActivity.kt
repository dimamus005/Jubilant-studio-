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
        fly.setBackgroundColor(Color.WHITE)
        fly.visibility = View.GONE

        val names = listOf("Select", "Shapes", "Shape tool", "Text", "Pen", "Colour", "AI", "Photo", "Advanced", "UI")
        for (n in names) {
            val b = flat(n, 10f)
            b.setOnClickListener {
                if (n == "Shapes") {
                    fly.visibility = if (fly.visibility == View.VISIBLE) View.GONE else View.VISIBLE
                } else {
                    fly.visibility = View.GONE
                    Toast.makeText(this, n + " arrives in a later milestone.", Toast.LENGTH_SHORT).show()
                }
            }
            bar.addView(b, LinearLayout.LayoutParams(MATCH_PARENT, dp(52)))
        }

        val back = flat("<  Close")
        back.setOnClickListener { fly.visibility = View.GONE }
        fly.addView(back, LinearLayout.LayoutParams(MATCH_PARENT, dp(44)))
        val kinds = listOf("Rectangle", "Circle", "Triangle")
        for (i in kinds.indices) {
            val b = flat(kinds[i])
            b.setOnClickListener {
                view.add(i)
                fly.visibility = View.GONE
            }
            fly.addView(b, LinearLayout.LayoutParams(MATCH_PARENT, dp(44)))
        }

        val barScroll = ScrollView(this)
        barScroll.addView(bar)

        val lpView = FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT)
        lpView.leftMargin = dp(54)
        root.addView(view, lpView)
        root.addView(barScroll, FrameLayout.LayoutParams(dp(54), MATCH_PARENT))
        val lpFly = FrameLayout.LayoutParams(dp(190), WRAP_CONTENT)
        lpFly.leftMargin = dp(54)
        root.addView(fly, lpFly)

        setContentView(root)
    }
}
