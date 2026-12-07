
package com.halaalradio.app.marriage

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import java.text.NumberFormat
import java.util.Locale

class MahrCalculatorActivity : Activity() {

    private lateinit var quantityInput: EditText
    private lateinit var priceInput: EditText
    private lateinit var resultText: TextView

    private val gold = Color.rgb(225, 190, 105)
    private val green = Color.rgb(13, 59, 42)
    private val white = Color.WHITE

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        createUI()
    }

    private fun createUI() {

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(36, 36, 36, 36)
            setBackgroundColor(green)
        }

        val title = TextView(this).apply {
            text = "💍 HERREGA MEHERII"
            textSize = 26f
            setTypeface(null, Typeface.BOLD)
            setTextColor(gold)
            gravity = Gravity.CENTER
        }

        val subtitle = TextView(this).apply {
            text = "MAHR CALCULATOR"
            textSize = 18f
            setTextColor(white)
            gravity = Gravity.CENTER
        }

        val quantityLabel = TextView(this).apply {
            text = "Baay'ina / Quantity"
            textSize = 16f
            setTextColor(white)
        }

        quantityInput = EditText(this).apply {
            hint = "Baay'ina galchi"
            inputType = 8194
            setTextColor(white)
            setHintTextColor(Color.LTGRAY)
        }

        val priceLabel = TextView(this).apply {
            text = "Gatii tokkoo (Birr)"
            textSize = 16f
            setTextColor(white)
        }

        priceInput = EditText(this).apply {
            hint = "Gatii tokkoo galchi"
            inputType = 8194
            setTextColor(white)
            setHintTextColor(Color.LTGRAY)
        }

        val calculateButton = Button(this).apply {
            text = "🧮 HERREGI"
            setTextColor(Color.BLACK)
            setBackgroundColor(gold)

            setOnClickListener {
                calculate()
            }
        }

        resultText = TextView(this).apply {
            text = "Bu'aan herregaa asitti mul'ata."
            textSize = 22f
            setTypeface(null, Typeface.BOLD)
            setTextColor(gold)
            gravity = Gravity.CENTER
            setPadding(0, 35, 0, 35)
        }

        val resetButton = Button(this).apply {
            text = "↻ HAAROMSI"
            setOnClickListener {
                quantityInput.text.clear()
                priceInput.text.clear()
                resultText.text = "Bu'aan herregaa asitti mul'ata."
            }
        }

        val backButton = Button(this).apply {
            text = "← DEEBI"
            setOnClickListener {
                finish()
            }
        }

        root.addView(title)
        root.addView(subtitle)

        root.addView(quantityLabel)
        root.addView(quantityInput)

        root.addView(priceLabel)
        root.addView(priceInput)

        root.addView(calculateButton)
        root.addView(resultText)
        root.addView(resetButton)
        root.addView(backButton)

        setContentView(root)
    }

    private fun calculate() {

        val quantity = quantityInput.text.toString().toDoubleOrNull()
        val price = priceInput.text.toString().toDoubleOrNull()

        if (quantity == null || price == null) {

            Toast.makeText(
                this,
                "Baay'ina fi gatii sirriitti galchi!",
                Toast.LENGTH_LONG
            ).show()

            return
        }

        if (quantity <= 0 || price < 0) {

            Toast.makeText(
                this,
                "Lakkoofsa sirrii galchi.",
                Toast.LENGTH_LONG
            ).show()

            return
        }

        val total = quantity * price

        val formatter = NumberFormat.getNumberInstance(Locale.US)

        resultText.text =
            "💍 MEHERII WALIIGALAA\n\n" +
            "${formatter.format(total)} Birr"
    }
}
