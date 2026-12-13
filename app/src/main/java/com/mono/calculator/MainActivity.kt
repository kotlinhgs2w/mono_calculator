package com.mono.calculator

import android.app.Activity
import android.os.Bundle
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.Drawable
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.View
import android.widget.*
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

class MainActivity : Activity() {
    private lateinit var exprView: TextView
    private lateinit var display: DotDisplay
    private var input = ""
    private var justSolved = false
    private var lastExpression = ""
    private val keys = listOf("AC", "⌫", "%", "÷", "7", "8", "9", "×", "4", "5", "6", "−", "1", "2", "3", "+", "±", "0", ",", "=")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.BLACK
        window.navigationBarColor = Color.BLACK
        window.decorView.systemUiVisibility = 0
        buildScreen()
        render()
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(13), dp(18), dp(13), dp(14))
            setBackgroundColor(Color.rgb(3, 3, 3))
        }

        val header = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; orientation = LinearLayout.HORIZONTAL }
        val logo = TextView(this).apply {
            text = "M"; textSize = 17f; gravity = Gravity.CENTER
            typeface = Typeface.create("monospace", Typeface.BOLD); setTextColor(Color.WHITE)
            background = glass(42, true)
        }
        header.addView(logo, LinearLayout.LayoutParams(dp(42), dp(42)))
        val brand = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(12), 0, 0, 0) }
        brand.addView(TextView(this).apply { text = "MONO"; textSize = 14f; letterSpacing = .22f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE) })
        brand.addView(TextView(this).apply { text = "CALCULATOR"; textSize = 9f; letterSpacing = .18f; setTextColor(0xff777777.toInt()) })
        header.addView(brand)
        header.addView(TextView(this).apply {
            text = "●  READY"; textSize = 9f; letterSpacing = .12f; setTextColor(0xff999999.toInt()); gravity = Gravity.RIGHT or Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(0, dp(40), 1f))
        root.addView(header, LinearLayout.LayoutParams(-1, dp(50)))

        val outer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(7), dp(7), dp(7), dp(7))
            background = glass(30, false)
        }
        val inner = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(17), dp(17), dp(17), dp(14))
            background = outline(0xffeeeeee.toInt(), 25)
        }
        inner.addView(TextView(this).apply {
            text = "⠿   В Ы Р А Ж Е Н И Е"; textSize = 10f; letterSpacing = .08f; setTextColor(0xff777777.toInt())
        })
        exprView = TextView(this).apply {
            textSize = 17f; typeface = Typeface.MONOSPACE; setTextColor(0xff999999.toInt())
            gravity = Gravity.RIGHT or Gravity.CENTER_VERTICAL; maxLines = 1
        }
        inner.addView(exprView, LinearLayout.LayoutParams(-1, dp(38)).apply { topMargin = dp(15) })
        display = DotDisplay(this)
        inner.addView(display, LinearLayout.LayoutParams(-1, 0, 1f))
        inner.addView(TextView(this).apply {
            text = "MONO / 01                                                    DEG"
            textSize = 8f; letterSpacing = .08f; setTextColor(0xff555555.toInt())
        })
        outer.addView(inner, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(outer, LinearLayout.LayoutParams(-1, 0, 1.08f).apply {
            topMargin = dp(19); bottomMargin = dp(17)
        })

        val grid = GridLayout(this).apply { columnCount = 4; rowCount = 5 }
        keys.forEachIndexed { index, label ->
            val round = index % 4 == 3 || index == 1 || index == 2
            val b = Button(this).apply {
                text = label; isAllCaps = false
                textSize = when (label) { "÷", "×", "−", "+" -> 35f; "=" -> 40f; "AC" -> 24f; else -> 29f }
                typeface = Typeface.create("sans-serif", Typeface.BOLD)
                setTextColor(if (label == "=") Color.BLACK else Color.WHITE)
                background = if (label == "=") solidWhite() else glass(if (round) 100 else 22, round)
                stateListAnimator = null; minHeight = 0; minimumHeight = 0
                setPadding(0, 0, 0, 0)
                setOnClickListener { it.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); onKey(label); render() }
            }
            grid.addView(b, GridLayout.LayoutParams(
                GridLayout.spec(index / 4, 1f), GridLayout.spec(index % 4, 1f)
            ).apply { width = 0; height = 0; setMargins(dp(4), dp(4), dp(4), dp(4)) })
        }
        root.addView(grid, LinearLayout.LayoutParams(-1, 0, 2.15f))
        root.addView(TextView(this).apply {
            text = "DESIGNED IN MONOCHROME                                  V 1.0"
            textSize = 8f; letterSpacing = .08f; setTextColor(0xff555555.toInt()); gravity = Gravity.CENTER
            setPadding(0, dp(10), 0, 0)
        })
        setContentView(root)
    }

    private fun onKey(k: String) {
        when (k) {
            "AC" -> { input = ""; lastExpression = ""; justSolved = false }
            "⌫" -> { if (justSolved) { input = ""; justSolved = false }; if (input.isNotEmpty()) input = input.dropLast(1) }
            "±" -> toggleSign()
            "%" -> applyPercent()
            "=" -> solve()
            "÷", "×", "+", "−" -> appendOperator(k)
            "," -> appendDecimal()
            else -> appendDigit(k)
        }
    }

    private fun appendDigit(d: String) {
        if (justSolved) { input = ""; lastExpression = ""; justSolved = false }
        if (input.length < 36) input += d
    }
    private fun appendDecimal() {
        if (justSolved) { input = ""; justSolved = false }
        val tail = input.takeLastWhile { it.isDigit() || it == '.' }
        if (!tail.contains('.')) input += if (tail.isEmpty()) "0." else "."
    }
    private fun appendOperator(op: String) {
        if (input.isEmpty()) {
            if (op == "−") input = "−"
            return
        }
        if (input.last() in "+−×÷.") input = input.dropLast(1)
        input += op
        justSolved = false
    }
    private fun toggleSign() {
        if (input.isEmpty()) { input = "−"; return }
        val start = input.indexOfLast { it in "+−×÷" } + 1
        val part = input.substring(start)
        input = if (part.startsWith("−")) input.removeRange(start, start + 1)
        else input.substring(0, start) + "−" + part
    }
    private fun applyPercent() {
        val match = Regex("−?\\d+(?:\\.\\d+)?$").find(input) ?: return
        val n = match.value.toBigDecimalOrNull() ?: return
        input = input.substring(0, match.range.first) + fmt(n.divide(BigDecimal("100"), MathContext.DECIMAL64))
    }
    private fun solve() {
        if (input.isBlank()) return
        try {
            val value = ExpressionParser(input).parse()
            lastExpression = input + " ="
            input = fmt(value)
            justSolved = true
        } catch (_: Exception) {
            Toast.makeText(this, "Проверь выражение", Toast.LENGTH_SHORT).show()
        }
    }
    private fun render() {
        exprView.text = if (justSolved) lastExpression else input.replace(".", ",")
        val shown = if (input.isBlank()) "0" else if (justSolved) input else {
            try {
                val preview = ExpressionParser(input).parse()
                if (input.lastOrNull()?.isDigit() == true || input.lastOrNull() == '.') fmt(preview) else input
            } catch (_: Exception) {
                input.substringAfterLast('÷').substringAfterLast('×').substringAfterLast('+').substringAfterLast('−').ifBlank { "0" }
            }
        }
        display.setValue(shown.replace(".", ","))
    }
    private fun fmt(v: BigDecimal): String {
        val x = v.round(MathContext(14, RoundingMode.HALF_UP)).stripTrailingZeros()
        return if (x.compareTo(BigDecimal.ZERO) == 0) "0" else x.toPlainString().take(30)
    }
    private fun glass(radius: Int, oval: Boolean): Drawable {
        val outer = GradientDrawable().apply {
            shape = if (oval) GradientDrawable.OVAL else GradientDrawable.RECTANGLE
            cornerRadius = if (oval) 1000f else dp(radius).toFloat()
            setColor(0xff080808.toInt())
            setStroke(dp(1), 0xff555555.toInt())
        }
        val inner = GradientDrawable(GradientDrawable.Orientation.TL_BR,
            intArrayOf(0xff303030.toInt(), 0xff151515.toInt(), 0xff070707.toInt())).apply {
            shape = if (oval) GradientDrawable.OVAL else GradientDrawable.RECTANGLE
            cornerRadius = if (oval) 1000f else dp(radius - 4).coerceAtLeast(8).toFloat()
            setStroke(dp(1), 0xffeeeeee.toInt())
        }
        return LayerDrawable(arrayOf(outer, inner)).apply {
            setLayerInset(1, dp(4), dp(4), dp(4), dp(4))
        }
    }
    private fun outline(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(0xff050505.toInt()); cornerRadius = dp(radius).toFloat(); setStroke(dp(1), color)
    }
    private fun solidWhite() = GradientDrawable().apply {
        shape = GradientDrawable.OVAL; setColor(Color.WHITE); setStroke(dp(2), Color.WHITE)
    }
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private inner class DotDisplay(context: Context) : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private var value = "0"
        private val offscreen = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; typeface = Typeface.create("monospace", Typeface.BOLD); textAlign = Paint.Align.RIGHT }
        fun setValue(v: String) { value = v; invalidate() }
        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val w = width.toFloat(); val h = height.toFloat()
            val size = minOf(70f, h * .72f)
            offscreen.textSize = size
            val bitmap = Bitmap.createBitmap(width.coerceAtLeast(1), height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
            val c = Canvas(bitmap)
            c.drawText(value, w - dp(2), h * .72f, offscreen)
            val pixels = IntArray(width * height)
            bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
            val step = dp(9).coerceAtLeast(6)
            val radius = dp(2.7f)
            for (y in step / 2 until height step step) {
                for (x in step / 2 until width step step) {
                    val alpha = Color.alpha(pixels[y * width + x])
                    paint.color = if (alpha > 45) Color.WHITE else 0xff171717.toInt()
                    canvas.drawCircle(x.toFloat(), y.toFloat(), if (alpha > 45) radius else dp(1.7f), paint)
                }
            }
            bitmap.recycle()
        }
        private fun dp(v: Float) = v * resources.displayMetrics.density
        private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    }

    private class ExpressionParser(private val source: String) {
        private var pos = 0
        fun parse(): BigDecimal {
            val result = expression()
            skip()
            if (pos != source.length) error("Unexpected input")
            return result
        }
        private fun expression(): BigDecimal {
            var v = term()
            while (true) {
                skip()
                if (take('+')) v = v.add(term())
                else if (take('−')) v = v.subtract(term())
                else return v
            }
        }
        private fun term(): BigDecimal {
            var v = factor()
            while (true) {
                skip()
                if (take('×')) v = v.multiply(factor())
                else if (take('÷')) {
                    val b = factor()
                    if (b.compareTo(BigDecimal.ZERO) == 0) error("Division by zero")
                    v = v.divide(b, MathContext(14, RoundingMode.HALF_UP))
                } else return v
            }
        }
        private fun factor(): BigDecimal {
            skip()
            if (take('−')) return factor().negate()
            if (take('+')) return factor()
            val start = pos
            var dots = 0
            while (pos < source.length && (source[pos].isDigit() || source[pos] == '.')) {
                if (source[pos] == '.') dots++
                pos++
            }
            if (start == pos || dots > 1) error("Number expected")
            return source.substring(start, pos).toBigDecimal()
        }
        private fun skip() { while (pos < source.length && source[pos].isWhitespace()) pos++ }
        private fun take(c: Char): Boolean {
            if (pos < source.length && source[pos] == c) { pos++; return true }
            return false
        }
    }
}
