package com.sanatan.voicecalc

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.util.Locale

class MainActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    private lateinit var tvDisplay: TextView
    private lateinit var tvExpression: TextView
    private var tts: TextToSpeech? = null
    private val VOICE_REQUEST_CODE = 100

    private var currentInput = ""
    private var operator = ""
    private var firstNumber = 0.0
    private var isNewOp = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tts = TextToSpeech(this, this)

        tvDisplay = findViewById(R.id.tvDisplay)
        tvExpression = findViewById(R.id.tvExpression)

        // KG / Gram Page kholne wala button
        val btnKgGram = findViewById<Button>(R.id.btnKgGram)
        btnKgGram.setOnClickListener {
            val intent = Intent(this, KgGramActivity::class.java)
            startActivity(intent)
        }

        // Voice (Mic) Button
        val btnMic = findViewById<Button>(R.id.btnMic)
        btnMic.setOnClickListener {
            startVoiceInput()
        }

        // Number Buttons (0-9)
        val numberIds = listOf(
            R.id.btn0, R.id.btn1, R.id.btn2, R.id.btn3, R.id.btn4,
            R.id.btn5, R.id.btn6, R.id.btn7, R.id.btn8, R.id.btn9
        )
        for (id in numberIds) {
            findViewById<Button>(id)?.setOnClickListener { view ->
                val b = view as Button
                if (isNewOp) {
                    currentInput = ""
                    isNewOp = false
                }
                currentInput += b.text
                tvDisplay.text = currentInput
            }
        }

        // Dot Button
        findViewById<Button>(R.id.btnDot)?.setOnClickListener {
            if (isNewOp) {
                currentInput = "0."
                isNewOp = false
            } else if (!currentInput.contains(".")) {
                currentInput += "."
            }
            tvDisplay.text = currentInput
        }

        // Clear (AC) Button
        findViewById<Button>(R.id.btnClear)?.setOnClickListener {
            currentInput = ""
            operator = ""
            firstNumber = 0.0
            isNewOp = true
            tvDisplay.text = "0"
            tvExpression.text = ""
        }

        // Backspace Button
        findViewById<Button>(R.id.btnBackspace)?.setOnClickListener {
            if (currentInput.isNotEmpty()) {
                currentInput = currentInput.dropLast(1)
                tvDisplay.text = if (currentInput.isEmpty()) "0" else currentInput
            }
        }

        // Operator Buttons
        val opButtons = mapOf(
            R.id.btnAdd to "+",
            R.id.btnSub to "-",
            R.id.btnMul to "×",
            R.id.btnDiv to "÷"
        )
        for ((id, opSymbol) in opButtons) {
            findViewById<Button>(id)?.setOnClickListener {
                if (currentInput.isNotEmpty()) {
                    firstNumber = currentInput.toDoubleOrNull() ?: 0.0
                    operator = opSymbol
                    tvExpression.text = "$currentInput $operator"
                    isNewOp = true
                }
            }
        }

        // Equal (=) Button
        findViewById<Button>(R.id.btnEquals)?.setOnClickListener {
            if (operator.isNotEmpty() && currentInput.isNotEmpty()) {
                val secondNumber = currentInput.toDoubleOrNull() ?: 0.0
                val result = when (operator) {
                    "+" -> firstNumber + secondNumber
                    "-" -> firstNumber - secondNumber
                    "×" -> firstNumber * secondNumber
                    "÷" -> if (secondNumber != 0.0) firstNumber / secondNumber else 0.0
                    else -> secondNumber
                }
                val resultStr = if (result % 1.0 == 0.0) {
                    result.toLong().toString()
                } else {
                    String.format("%.2f", result)
                }
                tvExpression.text = "$firstNumber $operator $secondNumber ="
                tvDisplay.text = resultStr
                currentInput = resultStr
                operator = ""
                isNewOp = true
                speakOut("Jawab hai $resultStr")
            }
        }
    }

    private fun startVoiceInput() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Boliye, jaise: 50 plus 20")
        }
        try {
            startActivityForResult(intent, VOICE_REQUEST_CODE)
        } catch (e: Exception) {
            Toast.makeText(this, "Voice input support nahi hai", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == VOICE_REQUEST_CODE && resultCode == Activity.RESULT_OK && data != null) {
            val results = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spokenText = results?.get(0) ?: return
            tvExpression.text = spokenText

            val numbers = Regex("\\d+(\\.\\d+)?").findAll(spokenText).map { it.value.toDouble() }.toList()
            if (numbers.size >= 2) {
                val n1 = numbers[0]
                val n2 = numbers[1]
                val lower = spokenText.lowercase(Locale.ROOT)
                val res = when {
                    lower.contains("plus") || lower.contains("+") || lower.contains("jod") -> n1 + n2
                    lower.contains("minus") || lower.contains("-") || lower.contains("ghata") -> n1 - n2
                    lower.contains("multiply") || lower.contains("guna") || lower.contains("×") || lower.contains("x") -> n1 * n2
                    lower.contains("divide") || lower.contains("bhag") || lower.contains("÷") -> if (n2 != 0.0) n1 / n2 else 0.0
                    else -> n1 + n2
                }
                val resultStr = if (res % 1.0 == 0.0) res.toLong().toString() else String.format("%.2f", res)
                tvDisplay.text = resultStr
                currentInput = resultStr
                isNewOp = true
                speakOut("Jawab hai $resultStr")
            }
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.language = Locale("hi", "IN")
        }
    }

    private fun speakOut(text: String) {
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, null)
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}
