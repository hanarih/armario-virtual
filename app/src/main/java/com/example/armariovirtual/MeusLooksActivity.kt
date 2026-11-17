
package com.example.armariovirtual

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.room.Room
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

import android.graphics.BitmapFactory
import android.widget.ImageView
import java.io.File

import androidx.core.content.ContextCompat
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class MeusLooksActivity : AppCompatActivity() {

    private lateinit var banco: ArmarioDatabase
    private lateinit var listaLooks: LinearLayout
    private lateinit var textoSemLooks: TextView

    private var mostrarApenasFavoritos = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_meus_looks)
        configurarToolbar()

        listaLooks = findViewById(R.id.listaLooks)
        textoSemLooks = findViewById(R.id.textoSemLooks)

        val btnTodos = findViewById<Button>(R.id.btnTodosLooks)
        val btnFavoritos = findViewById<Button>(R.id.btnFavoritosLooks)

        btnTodos.setOnClickListener {
            mostrarApenasFavoritos = false
            carregarLooks()
        }

        btnFavoritos.setOnClickListener {
            mostrarApenasFavoritos = true
            carregarLooks()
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


    }

    override fun onResume() {
        super.onResume()
        if (::listaLooks.isInitialized) {
            carregarLooks()
        }
    }

    private fun carregarLooks() {
        lifecycleScope.launch {
            val looks = withContext(Dispatchers.IO) {
                banco.lookDao().listarTodos()
            }

            val looksFiltrados = if (mostrarApenasFavoritos) {
                looks.filter { it.favorito }
            } else {
                looks
            }

            listaLooks.removeAllViews()

            if (looksFiltrados.isEmpty()) {
                textoSemLooks.text = if (mostrarApenasFavoritos) {
                    getString(R.string.my_looks_empty_fav)
                } else {
                    getString(R.string.my_looks_empty)
                }

                textoSemLooks.visibility = View.VISIBLE
                return@launch
            }

            textoSemLooks.visibility = View.GONE

            for (look in looksFiltrados) {

                // visual do card definido em res/layout/item_look.xml
                val card = layoutInflater.inflate(R.layout.item_look, listaLooks, false)

                card.setOnClickListener {
                    val intent = android.content.Intent(
                        this@MeusLooksActivity,
                        DetalhesLookActivity::class.java
                    )

                    intent.putExtra("look_id", look.id)

                    startActivity(intent)
                }

                val idsRoupas = look.roupas.split(",")
                    .mapNotNull { it.toIntOrNull() }

                val roupasDoLook = withContext(Dispatchers.IO) {
                    banco.roupaDao().listarTodas().filter {
                        it.id in idsRoupas
                    }
                }

                val linhaImagens = card.findViewById<LinearLayout>(R.id.linhaImagens)
                val maxMiniaturas = 4

                for (roupa in roupasDoLook.take(maxMiniaturas)) {

                    val imagem = layoutInflater.inflate(
                        R.layout.item_thumb,
                        linhaImagens,
                        false
                    ) as ImageView

                    imagem.carregarImagem(this@MeusLooksActivity, roupa.caminhoImagem, 64, 80)

                    imagem.contentDescription =
                        Tipo.CATEGORIA.rotulo(this@MeusLooksActivity, roupa.nome)

                    linhaImagens.addView(imagem)
                }

                if (roupasDoLook.size > maxMiniaturas) {
                    val mais = TextView(this@MeusLooksActivity)
                    mais.text = "+${roupasDoLook.size - maxMiniaturas}"
                    mais.textSize = 16f
                    mais.setTextColor(
                        ContextCompat.getColor(this@MeusLooksActivity, R.color.app_on_surface_variant)
                    )

                    linhaImagens.addView(mais)
                }

                card.findViewById<TextView>(R.id.nomeLookItem).text = look.nome
                card.findViewById<TextView>(R.id.dataLookItem).text =
                    getString(R.string.saved_on, look.dataCriacao)
                card.findViewById<TextView>(R.id.analiseLookItem).setMarkdown(look.analise)

                card.findViewById<Button>(R.id.btnExcluirLookItem).setOnClickListener {
                    MaterialAlertDialogBuilder(this@MeusLooksActivity)
                        .setTitle(getString(R.string.look_delete))
                        .setMessage(getString(R.string.delete_look_message))
                        .setNegativeButton(getString(R.string.action_cancel), null)
                        .setPositiveButton(getString(R.string.action_delete)) { _, _ ->
                            lifecycleScope.launch {
                                withContext(Dispatchers.IO) {
                                    banco.lookDao().excluir(look)
                                }

                                Toast.makeText(
                                    this@MeusLooksActivity,
                                    getString(R.string.look_deleted),
                                    Toast.LENGTH_SHORT
                                ).show()

                                carregarLooks()
                            }
                        }
                        .show()
                }

                listaLooks.addView(card)
            }
        }
    }
}
