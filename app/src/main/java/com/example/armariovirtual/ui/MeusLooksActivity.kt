package com.example.armariovirtual.ui

import com.example.armariovirtual.databinding.ActivityMeusLooksBinding
import com.example.armariovirtual.databinding.ItemLookBinding
import com.example.armariovirtual.databinding.ItemThumbBinding
import com.example.armariovirtual.R
import com.example.armariovirtual.data.ArmarioDatabase
import com.example.armariovirtual.model.Tipo
import com.example.armariovirtual.util.carregarImagem
import com.example.armariovirtual.util.configurarToolbar
import com.example.armariovirtual.util.setMarkdown

import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

import androidx.core.content.ContextCompat
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class MeusLooksActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMeusLooksBinding

    private lateinit var banco: ArmarioDatabase

    private var mostrarApenasFavoritos = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMeusLooksBinding.inflate(layoutInflater)
        setContentView(binding.root)
        configurarToolbar(binding.toolbar)

        val btnTodos = binding.btnTodosLooks
        val btnFavoritos = binding.btnFavoritosLooks

        btnTodos.setOnClickListener {
            mostrarApenasFavoritos = false
            carregarLooks()
        }

        btnFavoritos.setOnClickListener {
            mostrarApenasFavoritos = true
            carregarLooks()
        }

        banco = ArmarioDatabase.getInstance(this)

    }

    override fun onResume() {
        super.onResume()
        carregarLooks()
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

            binding.listaLooks.removeAllViews()

            if (looksFiltrados.isEmpty()) {
                binding.textoSemLooks.text = if (mostrarApenasFavoritos) {
                    getString(R.string.my_looks_empty_fav)
                } else {
                    getString(R.string.my_looks_empty)
                }

                binding.textoSemLooks.visibility = View.VISIBLE
                return@launch
            }

            binding.textoSemLooks.visibility = View.GONE

            for (look in looksFiltrados) {

                // visual do card definido em res/layout/item_look.xml
                val card = ItemLookBinding.inflate(layoutInflater, binding.listaLooks, false)

                card.root.setOnClickListener {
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

                val linhaImagens = card.linhaImagens
                val maxMiniaturas = 4

                for (roupa in roupasDoLook.take(maxMiniaturas)) {

                    val imagem = ItemThumbBinding.inflate(layoutInflater, linhaImagens, false).root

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

                card.nomeLookItem.text = look.nome
                card.dataLookItem.text =
                    getString(R.string.saved_on, look.dataCriacao)
                card.analiseLookItem.setMarkdown(look.analise)

                card.btnExcluirLookItem.setOnClickListener {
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

                binding.listaLooks.addView(card.root)
            }
        }
    }
}
