package com.sanatan.voicecalc

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.util.Locale

class KgGramActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    private var isRupeeToGram = true
    private var tts: TextToSpeech? = null
    private val VOICE_REQUEST_CODE = 200

    private lateinit var etRatePerKg: EditText
    private lateinit var etInputValue: EditText
    private lateinit var tvInputLabel: TextView
    private lateinit var tvKgResult: TextView
    private lateinit var btnModeRupeeToGram: Button
    private lateinit var btnModeGramToRupee: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_kg_gram)

        tts = TextToSpeech(this, this)

        val btnBack = findViewById<Button>(R.id.btnBack)
        btnModeRupeeToGram = findViewById(R.id.btnModeRupeeToGram)
        btnModeGramToRupee = findViewById(R.id.btnModeGramToRupee)
        etRatePerKg = findViewById(R.id.etRatePerKg)
        etInputValue = findViewById(R.id.etInputValue)
        tvInputLabel = findViewById(R.id.tvInputLabel)
        tvKgResult = findViewById(R.id.tvKgResult)
        val btnCalculateKg = findViewById<Button>(R.id.btnCalculateKg)
        val btnVoiceKg = findViewById<Button>(R.id.btnVoiceKg)

        btnBack.setOnClickListener {
            finish()
        }

        btnModeRupeeToGram.setOnClickListener {
            isRupeeToGram = true
            btnModeRupeeToGram.setBackgroundColor(0xFF26A69A.toInt())
            btnModeGramToRupee.setBackgroundColor(0xFF334155.toInt())
            tvInputLabel.text = "Kitne Rupaye (₹) ka lena hai:"
            etInputValue.hint = "Jaise: 50"
            tvKgResult.text = "0"
        }

        btnModeGramToRupee.setOnClickListener {
            isRupeeToGram = false
            btnModeGramToRupee.setBackgroundColor(0xFF26A69A.toInt())
            btnModeRupeeToGram.setBackgroundColor(0xFF334155.toInt())
            tvInputLabel.text = "Kitna Gram (g) chahiye:"
            etInputValue.hint = "Jaise: 250"
            tvKgResult.text = "0"
        }

        btnCalculateKg.setOnClickListener {
            calculateResult()
        }

        btnVoiceKg.setOnClickListener {
            startVoiceInput()
        }
    }

    private fun calculateResult() {
        val rateText = etRatePerKg.text.toString().trim()
        val inputText = etInputValue.text.toString().trim()

        if (rateText.isEmpty() || inputText.isEmpty()) {
            Toast.makeText(this, "Kripya rate aur value dono bharein", Toast.LENGTH_SHORT).show()
            return
        }

        val ratePerKg = rateText.toDoubleOrNull()
        val inputVal = inputText.toDoubleOrNull()

        if (ratePerKg == null || ratePerKg <= 0 || inputVal == null) {
            Toast.makeText(this, "Sahi number daalein", Toast.LENGTH_SHORT).show()
            return
        }

        if (isRupeeToGram) {
            val grams = (inputVal / ratePerKg) * 1000.0
            val resultStr = if (grams >= 1000) {
                val kg = grams / 1000.0
                String.format("%.2f KG (%.0f g)", kg, grams)
            } else {
                String.format("%.0f Gram", grams)
            }
            tvKgResult.text = resultStr
            speakOut("$inputVal rupaye mein $resultStr milega")
        } else {
            val rupees = (ratePerKg / 1000.0) * inputVal
            val resultStr = String.format("₹ %.2f", rupees)
            tvKgResult.text = resultStr
            speakOut("$inputVal gram ka daam ${String.format("%.2f", rupees)} rupaye hoga")
        }
    }

    private fun startVoiceInput() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Jaise: 400 rupaye kilo 50 rupaye ka")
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
            val numbers = Regex("\\d+(\\.\\d+)?").findAll(spokenText).map { it.value }.toList()
            if (numbers.size >= 2) {
                etRatePerKg.setText(numbers[0])
                etInputValue.setText(numbers[1])
                calculateResult()
            } else if (numbers.size == 1) {
                etInputValue.setText(numbers[0])
                calculateResult()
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
