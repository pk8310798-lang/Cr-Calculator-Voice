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

    private lateinit var etRate1: EditText
    private lateinit var etRupeeInput: EditText
    private lateinit var btnCalcGram: Button
    private lateinit var tvGramResult: TextView

    private lateinit var etRate2: EditText
    private lateinit var etGramInput: EditText
    private lateinit var btnCalcRupee: Button
    private lateinit var tvRupeeResult: TextView

    private lateinit var btnBack: Button
    private lateinit var btnVoiceKg: Button

    private var tts: TextToSpeech? = null
    private val VOICE_REQUEST_CODE = 200

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_kg_gram)

        tts = TextToSpeech(this, this)

        etRate1 = findViewById(R.id.etRate1)
        etRupeeInput = findViewById(R.id.etRupeeInput)
        btnCalcGram = findViewById(R.id.btnCalcGram)
        tvGramResult = findViewById(R.id.tvGramResult)

        etRate2 = findViewById(R.id.etRate2)
        etGramInput = findViewById(R.id.etGramInput)
        btnCalcRupee = findViewById(R.id.btnCalcRupee)
        tvRupeeResult = findViewById(R.id.tvRupeeResult)

        btnBack = findViewById(R.id.btnBack)
        btnVoiceKg = findViewById(R.id.btnVoiceKg)

        btnBack.setOnClickListener {
            finish()
        }

        // Card 1: Rupaye Se Gram
        btnCalcGram.setOnClickListener {
            val rateStr = etRate1.text.toString().trim()
            val rupeeStr = etRupeeInput.text.toString().trim()

            if (rateStr.isEmpty() || rupeeStr.isEmpty()) {
                Toast.makeText(this, "1kg ka daam aur rupaye dono dalein", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val rate = rateStr.toDoubleOrNull() ?: 0.0
            val rupee = rupeeStr.toDoubleOrNull() ?: 0.0

            if (rate <= 0) {
                Toast.makeText(this, "Sahi rate dalein", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val grams = (rupee / rate) * 1000.0
            val resultText = String.format(Locale.US, "%.0f gram", grams)
            tvGramResult.text = resultText
            speak("$rupee rupaye mein $resultText milega")
        }

        // Card 2: Gram Se Rupaye
        btnCalcRupee.setOnClickListener {
            val rateStr = etRate2.text.toString().trim()
            val gramStr = etGramInput.text.toString().trim()

            if (rateStr.isEmpty() || gramStr.isEmpty()) {
                Toast.makeText(this, "1kg ka daam aur gram dono dalein", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val rate = rateStr.toDoubleOrNull() ?: 0.0
            val gram = gramStr.toDoubleOrNull() ?: 0.0

            if (rate <= 0) {
                Toast.makeText(this, "Sahi rate dalein", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val rupees = (rate / 1000.0) * gram
            val resultText = String.format(Locale.US, "%.2f ₹", rupees)
            tvRupeeResult.text = resultText
            speak("$gram gram ka daam ${String.format(Locale.US, "%.2f", rupees)} rupaye hoga")
        }

        btnVoiceKg.setOnClickListener {
            startVoiceInput()
        }
    }

    private fun startVoiceInput() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "Bolkar number batayein...")
        try {
            startActivityForResult(intent, VOICE_REQUEST_CODE)
        } catch (e: Exception) {
            Toast.makeText(this, "Voice input available nahi hai", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == VOICE_REQUEST_CODE && resultCode == Activity.RESULT_OK && data != null) {
            val results = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spokenText = results?.get(0) ?: ""
            val digits = spokenText.replace(Regex("[^0-9.]"), "")
            if (digits.isNotEmpty()) {
                when {
                    etRate1.hasFocus() -> etRate1.setText(digits)
                    etRupeeInput.hasFocus() -> etRupeeInput.setText(digits)
                    etRate2.hasFocus() -> etRate2.setText(digits)
                    etGramInput.hasFocus() -> etGramInput.setText(digits)
                    else -> etRate1.setText(digits)
                }
            }
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.language = Locale("hi", "IN")
        }
    }

    private fun speak(text: String) {
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, null)
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}
