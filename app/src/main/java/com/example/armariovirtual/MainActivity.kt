
package com.example.armariovirtual

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope

import com.google.firebase.Firebase
import com.google.firebase.initialize
import com.google.firebase.appcheck.appCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend

import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        Firebase.initialize(context = this)

        Firebase.appCheck.installAppCheckProviderFactory(
            DebugAppCheckProviderFactory.getInstance()
        )

        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(
                systemBars.left,
                systemBars.top,
                systemBars.right,
                systemBars.bottom
            )
            insets
        }

        val pergunta = findViewById<EditText>(R.id.pergunta)
        val resposta = findViewById<TextView>(R.id.resposta)
        val botao = findViewById<Button>(R.id.btnPerguntar)

        val model = Firebase.ai(
            backend = GenerativeBackend.googleAI()
        ).generativeModel("gemini-3.5-flash-lite")

        botao.setOnClickListener {

            val textoPergunta = pergunta.text.toString().trim()

            if (textoPergunta.isEmpty()) {
                pergunta.error = "Digite uma pergunta"
                return@setOnClickListener
            }

            botao.isEnabled = false
            resposta.text = "Consultando o Gemini..."

            lifecycleScope.launch {
                try {
                    val prompt = """
                        Você é um assistente especializado em moda e combinações de roupas.
                        Responda de forma clara e objetiva.

                        Pergunta do usuário: $textoPergunta
                    """.trimIndent()

                    val resultado = model.generateContent(prompt)

                    resposta.text = resultado.text
                        ?: "O Gemini não retornou uma resposta."

                } catch (e: Exception) {
                    resposta.text = "Erro ao consultar o Gemini: ${e.message}"
                } finally {
                    botao.isEnabled = true
                }
            }
        }
    }
}
