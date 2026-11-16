
package com.example.armariovirtual

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import android.graphics.BitmapFactory
import java.io.File
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.room.Room
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class DetalhesLookActivity : AppCompatActivity() {

    private lateinit var banco: ArmarioDatabase

    private var lookAtual: Look? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_detalhes_look)

        val nome = findViewById<TextView>(R.id.nomeLookDetalhes)
        val data = findViewById<TextView>(R.id.dataLookDetalhes)
        val analise = findViewById<TextView>(R.id.analiseLookDetalhes)
        val imagens = findViewById<LinearLayout>(R.id.imagensDetalhes)
        val btnVoltar = findViewById<Button>(R.id.btnVoltar)
        val btnEditarNome = findViewById<Button>(R.id.btnEditarNome)
        val btnFavorito = findViewById<Button>(R.id.btnFavorito)

        btnVoltar.setOnClickListener {
            finish()
        }

        btnEditarNome.setOnClickListener {
            val look = lookAtual ?: return@setOnClickListener

            val campo = android.widget.EditText(this)
            campo.setText(look.nome)
            campo.hint = "Digite o novo nome"

            android.app.AlertDialog.Builder(this)
                .setTitle("Editar nome do look")
                .setView(campo)
                .setPositiveButton("Salvar") { _, _ ->
                    val novoNome = campo.text.toString().trim()

                    if (novoNome.isNotEmpty()) {
                        lifecycleScope.launch {
                            withContext(Dispatchers.IO) {
                                banco.lookDao().atualizar(
                                    look.copy(nome = novoNome)
                                )
                            }

                            lookAtual = look.copy(nome = novoNome)
                            nome.text = novoNome

                            Toast.makeText(
                                this@DetalhesLookActivity,
                                "Nome atualizado!",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
                .setNegativeButton("Cancelar", null)
                .show()
        }

        btnFavorito.setOnClickListener {
            val look = lookAtual ?: return@setOnClickListener

            val novoFavorito = !look.favorito

            lifecycleScope.launch {
                withContext(Dispatchers.IO) {
                    banco.lookDao().alterarFavorito(
                        look.id,
                        novoFavorito
                    )
                }

                lookAtual = look.copy(favorito = novoFavorito)

                btnFavorito.text = if (novoFavorito) {
                    "Remover dos favoritos"
                } else {
                    "Adicionar aos favoritos"
                }

                Toast.makeText(
                    this@DetalhesLookActivity,
                    if (novoFavorito) "Look favoritado!" else "Look removido dos favoritos!",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        banco = Room.databaseBuilder(
            applicationContext,
            ArmarioDatabase::class.java,
            "armario_db"
        )
            .addMigrations(
                ArmarioDatabase.MIGRATION_1_2,
                ArmarioDatabase.MIGRATION_2_3
            )
            .build()

        val idLook = intent.getIntExtra("look_id", -1)

        if (idLook == -1) {
            Toast.makeText(this, "Look não encontrado.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        lifecycleScope.launch {
            try {
                val resultado = withContext(Dispatchers.IO) {
                    val look = banco.lookDao().buscarPorId(idLook)
                    val roupas = banco.roupaDao().listarTodas()

                    Pair(
                        look,
                        roupas
                    )
                }

                val look = resultado.first
                val roupas = resultado.second

                if (look == null) {
                    Toast.makeText(
                        this@DetalhesLookActivity,
                        "Look não encontrado.",
                        Toast.LENGTH_SHORT
                    ).show()
                    finish()
                    return@launch
                }

                lookAtual = look

                btnFavorito.text = if (look.favorito) {
                    "Remover dos favoritos"
                } else {
                    "Adicionar aos favoritos"
                }

                nome.text = look.nome
                data.text = "Salvo em: ${look.dataCriacao}"
                analise.text = look.analise

                val ids = look.roupas.split(",")
                    .mapNotNull { it.toIntOrNull() }

                val roupasDoLook = roupas.filter {
                    it.id in ids
                }

                for (roupa in roupasDoLook) {
                    val arquivo = File(roupa.caminhoImagem)

                    if (arquivo.exists()) {
                        val imagem = ImageView(this@DetalhesLookActivity)

                        imagem.setImageBitmap(
                            BitmapFactory.decodeFile(arquivo.absolutePath)
                        )

                        imagem.layoutParams = LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            280
                        )

                        imagem.scaleType = ImageView.ScaleType.FIT_CENTER
                        imagem.contentDescription = roupa.nome

                        imagens.addView(imagem)

                        val texto = TextView(this@DetalhesLookActivity)
                        texto.text = roupa.nome
                        texto.textSize = 16f
                        texto.setPadding(0, 8, 0, 16)

                        imagens.addView(texto)
                    }
                }

            } catch (e: Exception) {
                Toast.makeText(
                    this@DetalhesLookActivity,
                    "Erro ao carregar look: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }
}
