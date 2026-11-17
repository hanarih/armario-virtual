package com.example.armariovirtual.ui

import com.example.armariovirtual.R
import com.example.armariovirtual.data.ArmarioDatabase
import com.example.armariovirtual.data.GeminiService
import com.example.armariovirtual.model.Look
import com.example.armariovirtual.model.Roupa
import com.example.armariovirtual.model.Tipo
import com.example.armariovirtual.util.carregarImagem
import com.example.armariovirtual.util.configurarToolbar
import com.example.armariovirtual.util.dp
import com.example.armariovirtual.util.limitarTamanho
import com.example.armariovirtual.util.paraCaminhoDeArquivo
import com.example.armariovirtual.util.setMarkdown

import android.os.Bundle
import android.graphics.BitmapFactory
import android.view.View
import android.widget.CheckBox
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope

import com.google.android.material.dialog.MaterialAlertDialogBuilder

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MontarLookActivity : AppCompatActivity() {

    private lateinit var banco: ArmarioDatabase
    private lateinit var listaPecas: LinearLayout
    private lateinit var textoVazio: TextView
    private lateinit var btnAnalisar: Button
    private lateinit var resultadoLook: TextView

    private lateinit var btnSalvarLook: Button

    private var analiseAtual: String? = null

    private val roupasSelecionadas = mutableListOf<Roupa>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_montar_look)
        configurarToolbar()

        listaPecas = findViewById(R.id.listaPecasLook)
        textoVazio = findViewById(R.id.textoNenhumaPeca)
        btnAnalisar = findViewById(R.id.btnAnalisarLook)
        resultadoLook = findViewById(R.id.resultadoLook)

        btnSalvarLook = findViewById(R.id.btnSalvarLook)
        btnSalvarLook.visibility = View.GONE
        btnSalvarLook.setOnClickListener {
            salvarLook()
        }

        banco = ArmarioDatabase.getInstance(this)

        carregarRoupas()

        btnAnalisar.setOnClickListener {
            analisarLook()
        }
    }

    private fun carregarRoupas() {
        lifecycleScope.launch {
            val roupas = banco.roupaDao().listarTodas()

            listaPecas.removeAllViews()

            if (roupas.isEmpty()) {
                textoVazio.visibility = View.VISIBLE
                return@launch
            }

            textoVazio.visibility = View.GONE

            for (roupa in roupas) {

                // visual do item definido em res/layout/item_peca_look.xml
                val item = layoutInflater.inflate(R.layout.item_peca_look, listaPecas, false)

                item.findViewById<ImageView>(R.id.imagemPeca)
                    .carregarImagem(this@MontarLookActivity, roupa.caminhoImagem, 64, 80)
                item.findViewById<TextView>(R.id.nomePeca).text =
                    Tipo.CATEGORIA.rotulo(this@MontarLookActivity, roupa.nome)
                item.findViewById<TextView>(R.id.detalhesPeca).text =
                    "${Tipo.COR.rotulo(this@MontarLookActivity, roupa.cor)} • " +
                            Tipo.ESTILO.rotulo(this@MontarLookActivity, roupa.estilo)

                val checkBox = item.findViewById<CheckBox>(R.id.checkPeca)

                checkBox.setOnCheckedChangeListener { _, marcado ->

                    analiseAtual = null
                    btnSalvarLook.visibility = View.GONE
                    resultadoLook.text = ""

                    if (marcado) {
                        roupasSelecionadas.add(roupa)
                    } else {
                        roupasSelecionadas.removeAll {
                            it.id == roupa.id
                        }
                    }
                }

                // tocar em qualquer parte do card marca/desmarca a peça
                item.setOnClickListener { checkBox.toggle() }

                listaPecas.addView(item)
            }
        }
    }

    private fun analisarLook() {

        if (roupasSelecionadas.isEmpty()) {
            resultadoLook.text = getString(R.string.make_look_select_one)
            return
        }

        btnAnalisar.isEnabled = false
        resultadoLook.text = getString(R.string.analyzing_look)

        lifecycleScope.launch {
            try {
                val imagens = withContext(Dispatchers.IO) {

                    roupasSelecionadas.map { roupa ->

                        val bitmap = BitmapFactory.decodeFile(roupa.caminhoImagem.paraCaminhoDeArquivo()) ?: throw Exception(
                            getString(R.string.err_load_photo)
                        )

                        bitmap.limitarTamanho()
                    }
                }

                val texto = GeminiService.avaliarCombinacao(imagens)

                if (texto.isBlank()) {
                    resultadoLook.text = getString(R.string.gemini_no_analysis)
                    analiseAtual = null
                    btnSalvarLook.visibility = View.GONE
                } else {
                    resultadoLook.setMarkdown(texto)
                    analiseAtual = texto
                    btnSalvarLook.visibility = View.VISIBLE
                }

            } catch (e: Exception) {
                resultadoLook.text =
                    getString(R.string.make_look_err, e.message)
            } finally {
                btnAnalisar.isEnabled = true
            }
        }
    }

    private fun salvarLook() {
        val analise = analiseAtual ?: return

        val campoNome = android.widget.EditText(this)
        campoNome.hint = getString(R.string.make_look_name_hint)

        val container = android.widget.FrameLayout(this)
        container.setPadding(dp(24), dp(8), dp(24), 0)
        container.addView(campoNome)

        MaterialAlertDialogBuilder(this)
            .setTitle(getString(R.string.make_look_name_title))
            .setMessage(getString(R.string.make_look_name_message))
            .setView(container)
            .setNegativeButton(getString(R.string.action_cancel), null)
            .setPositiveButton(getString(R.string.action_save)) { _, _ ->

                val nome = campoNome.text.toString().trim()

                if (nome.isBlank()) {
                    android.widget.Toast.makeText(
                        this,
                        getString(R.string.make_look_name_empty),
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                    return@setPositiveButton
                }

                val data = java.text.DateFormat.getDateTimeInstance(
                    java.text.DateFormat.SHORT,
                    java.text.DateFormat.SHORT,
                    java.util.Locale.getDefault()
                ).format(java.util.Date())

                val look = Look(
                    nome = nome,
                    roupas = roupasSelecionadas.joinToString(",") {
                        it.id.toString()
                    },
                    analise = analise,
                    dataCriacao = data
                )

                lifecycleScope.launch {
                    try {
                        withContext(Dispatchers.IO) {
                            banco.lookDao().inserir(look)
                        }

                        android.widget.Toast.makeText(
                            this@MontarLookActivity,
                            getString(R.string.make_look_saved),
                            android.widget.Toast.LENGTH_SHORT
                        ).show()

                        btnSalvarLook.visibility = View.GONE
                        analiseAtual = null

                    } catch (e: Exception) {
                        android.widget.Toast.makeText(
                            this@MontarLookActivity,
                            getString(R.string.make_look_save_err, e.message),
                            android.widget.Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
            .show()
    }

}
