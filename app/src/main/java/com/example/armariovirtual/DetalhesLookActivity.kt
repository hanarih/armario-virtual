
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
import com.google.android.material.dialog.MaterialAlertDialogBuilder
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
        configurarToolbar()

        val nome = findViewById<TextView>(R.id.nomeLookDetalhes)
        val data = findViewById<TextView>(R.id.dataLookDetalhes)
        val analise = findViewById<TextView>(R.id.analiseLookDetalhes)
        val imagens = findViewById<LinearLayout>(R.id.imagensDetalhes)
        val btnEditarNome = findViewById<Button>(R.id.btnEditarNome)
        val btnFavorito = findViewById<Button>(R.id.btnFavorito)

        btnEditarNome.setOnClickListener {
            val look = lookAtual ?: return@setOnClickListener

            val campo = android.widget.EditText(this)
            campo.setText(look.nome)
            campo.hint = "Digite o novo nome"

            val container = android.widget.FrameLayout(this)
            container.setPadding(dp(24), dp(8), dp(24), 0)
            container.addView(campo)

            MaterialAlertDialogBuilder(this)
                .setTitle("Editar nome do look")
                .setView(container)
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
                analise.setMarkdown(look.analise)

                val ids = look.roupas.split(",")
                    .mapNotNull { it.toIntOrNull() }

                val roupasDoLook = roupas.filter {
                    it.id in ids
                }

                for (roupa in roupasDoLook) {
                    val arquivo = File(roupa.caminhoImagem)

                    if (arquivo.exists()) {
                        // visual definido em res/layout/item_peca_detalhe.xml
                        val item = layoutInflater.inflate(
                            R.layout.item_peca_detalhe,
                            imagens,
                            false
                        )

                        val imagem = item.findViewById<ImageView>(R.id.imagemPecaDetalhe)
                        imagem.carregarImagem(
                            this@DetalhesLookActivity,
                            arquivo.absolutePath,
                            360,
                            240
                        )
                        imagem.contentDescription = roupa.nome

                        item.findViewById<TextView>(R.id.nomePecaDetalhe).text = roupa.nome

                        imagens.addView(item)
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
