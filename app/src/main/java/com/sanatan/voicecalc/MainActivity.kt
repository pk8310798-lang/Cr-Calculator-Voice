package com.sanatan.voicecalc

import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var tvExpression: TextView
    private lateinit var tvResult: TextView
    private lateinit var etInput: EditText

    private val speechLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            val spokenList = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spokenText = spokenList?.firstOrNull() ?: return@registerForActivityResult
            val cleaned = convertSpeechToMath(spokenText)
            etInput.setText(cleaned)
            calculateAndShow(cleaned)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvExpression = findViewById(R.id.tvExpression)
        tvResult = findViewById(R.id.tvResult)
        etInput = findViewById(R.id.etInput)

        findViewById<Button>(R.id.btnCalc).setOnClickListener {
            calculateAndShow(etInput.text.toString())
        }

        findViewById<Button>(R.id.btnVoice).setOnClickListener {
            startVoiceInput()
        }
    }

    private fun startVoiceInput() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale("hi", "IN"))
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Jaise bolein: 500 plus 250")
        }
        try {
            speechLauncher.launch(intent)
        } catch (e: Exception) {
            Toast.makeText(this, "Voice input support nahi hai is device par", Toast.LENGTH_SHORT).show()
        }
    }

    private fun convertSpeechToMath(input: String): String {
        return input.lowercase()
            .replace("plus", "+")
            .replace("jod", "+")
            .replace("aur", "+")
            .replace("minus", "-")
            .replace("ghata", "-")
            .replace("guna", "*")
            .replace("multiply", "*")
            .replace("into", "*")
            .replace("x", "*")
            .replace("bhag", "/")
            .replace("divide", "/")
            .replace("bata", "/")
            .replace(" ", "")
    }

    private fun calculateAndShow(expr: String) {
        tvExpression.text = expr
        try {
            val result = evalSimple(expr)
            tvResult.text = if (result % 1.0 == 0.0) {
                "= ${result.toLong()}"
            } else {
                "= %.2f".format(result)
            }
        } catch (e: Exception) {
            tvResult.text = "Error"
        }
    }

    private fun evalSimple(str: String): Double {
        return object : Any() {
            var pos = -1
            var ch = 0
            fun nextChar() { ch = if (++pos < str.length) str[pos].code else -1 }
            fun eat(charToEat: Int): Boolean {
                while (ch == ' '.code) nextChar()
                if (ch == charToEat) { nextChar(); return true }
                return false
            }
            fun parse(): Double {
                nextChar()
                val x = parseExpression()
                if (pos < str.length) throw RuntimeException("Unexpected")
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
                var x: Double
                val startPos = pos
                if (ch in '0'.code..'9'.code || ch == '.'.code) {
                    while (ch in '0'.code..'9'.code || ch == '.'.code) nextChar()
                    x = str.substring(startPos, pos).toDouble()
                } else {
                    throw RuntimeException("Unexpected")
                }
                return x
            }
        }.parse()
    }
}
