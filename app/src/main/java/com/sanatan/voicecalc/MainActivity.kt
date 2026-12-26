package com.sanatan.voicecalc

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.RenderEffect
import android.graphics.Shader
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import java.util.Locale

class MainActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    private lateinit var tvExpression: TextView
    private lateinit var tvResult: TextView
    private lateinit var etKgRate: EditText
    private lateinit var etGrams: EditText
    private lateinit var ivBgPhoto: ImageView
    private lateinit var seekBrightness: SeekBar
    private lateinit var seekBlur: SeekBar

    private lateinit var tts: TextToSpeech
    private var isTtsReady = false

    private var currentExpression = ""
    private var colorIndex = 0
    private val buttonColors = listOf(
        "#263238", // Default Dark Blue-Grey
        "#1E88E5", // Royal Blue
        "#8E24AA", // Purple
        "#00897B", // Teal
        "#D81B60", // Pink
        "#5D4037"  // Brown
    )

    private val pickImageLauncher =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            if (uri != null) {
                ivBgPhoto.setImageURI(uri)
                ivBgPhoto.alpha = seekBrightness.progress / 100f
                applyBlur(seekBlur.progress)
                speak("Background photo set ho gaya")
            }
        }

    private val voiceLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                val spokenText = result.data
                    ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                    ?.firstOrNull()
                if (!spokenText.isNullOrBlank()) {
                    handleVoiceCommand(spokenText)
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tts = TextToSpeech(this, this)

        tvExpression = findViewById(R.id.tvExpression)
        tvResult = findViewById(R.id.tvResult)
        etKgRate = findViewById(R.id.etKgRate)
        etGrams = findViewById(R.id.etGrams)
        ivBgPhoto = findViewById(R.id.ivBgPhoto)
        seekBrightness = findViewById(R.id.seekBrightness)
        seekBlur = findViewById(R.id.seekBlur)

        val numberButtons = listOf(
            R.id.btn0, R.id.btn1, R.id.btn2, R.id.btn3, R.id.btn4,
            R.id.btn5, R.id.btn6, R.id.btn7, R.id.btn8, R.id.btn9
        )

        for (id in numberButtons) {
            val btn = findViewById<Button>(id)
            btn.setOnClickListener {
                currentExpression += btn.text.toString()
                tvExpression.text = currentExpression
            }
        }

        findViewById<Button>(R.id.btnDot).setOnClickListener {
            currentExpression += "."
            tvExpression.text = currentExpression
        }
        findViewById<Button>(R.id.btnAdd).setOnClickListener { appendOperator("+") }
        findViewById<Button>(R.id.btnSub).setOnClickListener { appendOperator("-") }
        findViewById<Button>(R.id.btnMul).setOnClickListener { appendOperator("*") }
        findViewById<Button>(R.id.btnDiv).setOnClickListener { appendOperator("/") }

        findViewById<Button>(R.id.btnClear).setOnClickListener {
            currentExpression = ""
            tvExpression.text = "0"
            tvResult.text = "0"
        }

        findViewById<Button>(R.id.btnBack).setOnClickListener {
            if (currentExpression.isNotEmpty()) {
                currentExpression = currentExpression.dropLast(1)
                tvExpression.text = if (currentExpression.isEmpty()) "0" else currentExpression
            }
        }

        findViewById<Button>(R.id.btnEqual).setOnClickListener {
            calculateAndShow()
        }

        findViewById<Button>(R.id.btnCalcWeight).setOnClickListener {
            val rate = etKgRate.text.toString().toDoubleOrNull()
            val grams = etGrams.text.toString().toDoubleOrNull()
            if (rate != null && grams != null) {
                val price = (rate / 1000.0) * grams
                val formatted = formatNumber(price)
                tvExpression.text = "${formatNumber(rate)}/kg × ${formatNumber(grams)}g"
                tvResult.text = "₹$formatted"
                speak("${formatNumber(grams)} gram ka $formatted rupaye hoga")
            } else {
                Toast.makeText(this, "Rate aur Grams daalein", Toast.LENGTH_SHORT).show()
            }
        }

        findViewById<Button>(R.id.btnChangeColor).setOnClickListener {
            colorIndex = (colorIndex + 1) % buttonColors.size
            val newColor = Color.parseColor(buttonColors[colorIndex])
            for (id in numberButtons) {
                findViewById<Button>(id).backgroundTintList = ColorStateList.valueOf(newColor)
            }
        }

        findViewById<Button>(R.id.btnPickPhoto).setOnClickListener {
            pickImageLauncher.launch("image/*")
        }

        seekBrightness.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                ivBgPhoto.alpha = progress / 100f
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        seekBlur.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                applyBlur(progress)
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        findViewById<Button>(R.id.btnVoice).setOnClickListener {
            startVoiceInput()
        }
    }

    private fun applyBlur(radius: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (radius > 0) {
                ivBgPhoto.setRenderEffect(
                    RenderEffect.createBlurEffect(
                        radius.toFloat(),
                        radius.toFloat(),
                        Shader.TileMode.CLAMP
                    )
                )
            } else {
                ivBgPhoto.setRenderEffect(null)
            }
        }
    }

    private fun appendOperator(op: String) {
        if (currentExpression.isNotEmpty()) {
            val last = currentExpression.last()
            if (last in listOf('+', '-', '*', '/')) {
                currentExpression = currentExpression.dropLast(1) + op
            } else {
                currentExpression += op
            }
            tvExpression.text = currentExpression
        }
    }

    private fun calculateAndShow() {
        try {
            val result = evalSimple(currentExpression)
            val formatted = formatNumber(result)
            tvResult.text = formatted
            speak("Total $formatted")
        } catch (e: Exception) {
            tvResult.text = "Error"
            speak("Kuch galat hai")
        }
    }

    private fun startVoiceInput() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Boliye...")
        }
        try {
            voiceLauncher.launch(intent)
        } catch (e: Exception) {
            Toast.makeText(this, "Voice input support nahi hai", Toast.LENGTH_SHORT).show()
        }
    }

    private fun handleVoiceCommand(spoken: String) {
        val lower = spoken.lowercase(Locale.getDefault())
        tvExpression.text = spoken

        val numbers = Regex("""\d+(\.\d+)?""").findAll(lower)
            .mapNotNull { it.value.toDoubleOrNull() }
            .toList()

        // Weight/Gram voice calculation: e.g. "300 kg hai 40 rupees ka kitna gram hoga"
        if (numbers.size >= 2 && (lower.contains("kg") || lower.contains("kilo") || lower.contains("gram"))) {
            val ratePerKg = numbers[0]
            val secondVal = numbers[1]

            if (lower.contains("kitna gram") || lower.contains("rupaye ka") || lower.contains("rupees ka") || lower.contains("rs ka")) {
                val grams = (secondVal / ratePerKg) * 1000.0
                val gText = formatNumber(grams)
                tvResult.text = "$gText g"
                speak("${formatNumber(secondVal)} rupaye ka $gText gram hoga")
                return
            } else if (lower.contains("kitna paisa") || lower.contains("kitne rupaye") || lower.contains("kitna rupaya") || lower.contains("ka kitna")) {
                val price = (ratePerKg / 1000.0) * secondVal
                val pText = formatNumber(price)
                tvResult.text = "₹$pText"
                speak("${formatNumber(secondVal)} gram ka $pText rupaye hoga")
                return
            }
        }

        // Normal voice arithmetic
        val expr = lower
            .replace("plus", "+")
            .replace("jod", "+")
            .replace("aur", "+")
            .replace("minus", "-")
            .replace("ghata", "-")
            .replace("into", "*")
            .replace("multiply", "*")
            .replace("guna", "*")
            .replace("divide", "/")
            .replace("bhaag", "/")
            .replace("by", "/")
            .replace("x", "*")
            .replace("×", "*")
            .replace("÷", "/")
            .replace(Regex("[^0-9.+\\-*/]"), "")

        if (expr.isNotEmpty()) {
            currentExpression = expr
            calculateAndShow()
        } else {
            speak("Samajh nahi aaya, dobara boliye")
        }
    }

    private fun evalSimple(str: String): Double {
        return object : Any() {
            var pos = -1
            var ch = 0

            fun nextChar() {
                ch = if (++pos < str.length) str[pos].code else -1
            }

            fun eat(charToEat: Int): Boolean {
                while (ch == ' '.code) nextChar()
                if (ch == charToEat) {
                    nextChar()
                    return true
                }
                return false
            }

            fun parse(): Double {
                nextChar()
                val x = parseExpression()
                if (pos < str.length) throw RuntimeException("Unexpected: " + ch.toChar())
                return x
            }

            fun parseExpression(): Double {
                var x = parseTerm()
                while (true) {
                    x = when {
                        eat('+'.code) -> x + parseTerm()
                        eat('-'.code) -> x - parseTerm()
                        else -> return x
                    }
                }
            }

            fun parseTerm(): Double {
                var x = parseFactor()
                while (true) {
                    x = when {
                        eat('*'.code) -> x * parseFactor()
                        eat('/'.code) -> x / parseFactor()
                        else -> return x
                    }
                }
            }

            fun parseFactor(): Double {
                if (eat('+'.code)) return parseFactor()
                if (eat('-'.code)) return -parseFactor()
                val startPos = pos
                while (ch in '0'.code..'9'.code || ch == '.'.code) nextChar()
                return str.substring(startPos, pos).toDouble()
            }
        }.parse()
    }

    private fun formatNumber(value: Double): String {
        return if (value % 1.0 == 0.0) {
            value.toLong().toString()
        } else {
            String.format(Locale.US, "%.2f", value)
        }
    }

    private fun speak(text: String) {
        if (isTtsReady) {
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, null)
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = tts.setLanguage(Locale("hi", "IN"))
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                tts.language = Locale.getDefault()
            }
            isTtsReady = true
        }
    }

    override fun onDestroy() {
        if (::tts.isInitialized) {
            tts.stop()
            tts.shutdown()
        }
        super.onDestroy()
    }
}
