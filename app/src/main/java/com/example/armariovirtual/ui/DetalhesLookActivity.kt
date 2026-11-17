package com.example.armariovirtual.ui

import com.example.armariovirtual.R
import com.example.armariovirtual.data.ArmarioDatabase
import com.example.armariovirtual.model.Look
import com.example.armariovirtual.model.Tipo
import com.example.armariovirtual.util.carregarImagem
import com.example.armariovirtual.util.configurarToolbar
import com.example.armariovirtual.util.dp
import com.example.armariovirtual.util.formatarMarkdown
import com.example.armariovirtual.util.paraCaminhoDeArquivo
import com.example.armariovirtual.util.setMarkdown

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import java.io.File
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import androidx.lifecycle.lifecycleScope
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

        // Intent IMPLÍCITA: ACTION_SEND + text/plain abre o seletor de apps (WhatsApp, e-mail...)
        findViewById<Button>(R.id.btnCompartilharLook).setOnClickListener {
            val look = lookAtual ?: return@setOnClickListener

            val texto = getString(
                R.string.share_look_text,
                look.nome,
                look.dataCriacao,
                formatarMarkdown(look.analise, 0).toString()
            )

            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, look.nome)
                putExtra(Intent.EXTRA_TEXT, texto)
            }

            startActivity(Intent.createChooser(intent, getString(R.string.share_chooser)))
        }

        btnEditarNome.setOnClickListener {
            val look = lookAtual ?: return@setOnClickListener

            val campo = android.widget.EditText(this)
            campo.setText(look.nome)
            campo.hint = getString(R.string.look_new_name_hint)

            val container = android.widget.FrameLayout(this)
            container.setPadding(dp(24), dp(8), dp(24), 0)
            container.addView(campo)

            MaterialAlertDialogBuilder(this)
                .setTitle(getString(R.string.look_edit_name_title))
                .setView(container)
                .setPositiveButton(getString(R.string.action_save)) { _, _ ->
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
                                getString(R.string.look_name_updated),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
                .setNegativeButton(getString(R.string.action_cancel), null)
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
                    getString(R.string.look_remove_favorite)
                } else {
                    getString(R.string.look_add_favorite)
                }

                Toast.makeText(
                    this@DetalhesLookActivity,
                    if (novoFavorito) getString(R.string.look_favorited) else getString(R.string.look_unfavorited),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        banco = ArmarioDatabase.getInstance(this)

        val idLook = intent.getIntExtra("look_id", -1)

        if (idLook == -1) {
            Toast.makeText(this, getString(R.string.look_not_found), Toast.LENGTH_SHORT).show()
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
                        getString(R.string.look_not_found),
                        Toast.LENGTH_SHORT
                    ).show()
                    finish()
                    return@launch
                }

                lookAtual = look

                btnFavorito.text = if (look.favorito) {
                    getString(R.string.look_remove_favorite)
                } else {
                    getString(R.string.look_add_favorite)
                }

                nome.text = look.nome
                data.text = getString(R.string.saved_on, look.dataCriacao)
                analise.setMarkdown(look.analise)

                val ids = look.roupas.split(",")
                    .mapNotNull { it.toIntOrNull() }

                val roupasDoLook = roupas.filter {
                    it.id in ids
                }

                for (roupa in roupasDoLook) {
                    val arquivo = File(roupa.caminhoImagem.paraCaminhoDeArquivo())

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
                        imagem.contentDescription =
                            Tipo.CATEGORIA.rotulo(this@DetalhesLookActivity, roupa.nome)

                        item.findViewById<TextView>(R.id.nomePecaDetalhe).text =
                            Tipo.CATEGORIA.rotulo(this@DetalhesLookActivity, roupa.nome)

                        imagens.addView(item)
                    }
                }

            } catch (e: Exception) {
                Toast.makeText(
                    this@DetalhesLookActivity,
                    getString(R.string.err_load_look, e.message),
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }
}
