
package com.example.armariovirtual

import android.os.Bundle
import android.graphics.BitmapFactory
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class DetalhesRoupaActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_detalhes_roupa)

        val imagem = findViewById<ImageView>(R.id.imagemDetalhes)
        val nome = findViewById<TextView>(R.id.nomeDetalhes)
        val cor = findViewById<TextView>(R.id.corDetalhes)
        val estilo = findViewById<TextView>(R.id.estiloDetalhes)
        val analise = findViewById<TextView>(R.id.analiseDetalhes)

        val caminhoImagem = intent.getStringExtra("caminhoImagem")
        val categoria = intent.getStringExtra("categoria")
        val corRoupa = intent.getStringExtra("cor")
        val estiloRoupa = intent.getStringExtra("estilo")
        val analiseGemini = intent.getStringExtra("analise")

        if (caminhoImagem != null) {
            val bitmap = BitmapFactory.decodeFile(caminhoImagem)
            imagem.setImageBitmap(bitmap)
        }

        nome.text = categoria ?: "Roupa"
        cor.text = "Cor: ${corRoupa ?: "Não identificada"}"
        estilo.text = "Estilo: ${estiloRoupa ?: "Não identificado"}"
        analise.text = analiseGemini ?: "Análise não disponível."
    }
}
