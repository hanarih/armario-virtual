package com.example.armariovirtual.ui

import com.example.armariovirtual.databinding.ActivityDetalhesRoupaBinding
import com.example.armariovirtual.R
import com.example.armariovirtual.data.ArmarioDatabase
import com.example.armariovirtual.model.Roupa
import com.example.armariovirtual.model.Tipo
import com.example.armariovirtual.util.carregarImagem
import com.example.armariovirtual.util.configurarToolbar
import com.example.armariovirtual.util.formatarMarkdown
import com.example.armariovirtual.util.paraCaminhoDeArquivo
import com.example.armariovirtual.util.setMarkdown

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** Detalhes de uma peça: editar, compartilhar (Intent implícita) e excluir. */
class DetalhesRoupaActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDetalhesRoupaBinding

    private lateinit var banco: ArmarioDatabase

    private var roupaId = -1
    private var roupaAtual: Roupa? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDetalhesRoupaBinding.inflate(layoutInflater)
        setContentView(binding.root)
        configurarToolbar(binding.toolbar)

        banco = ArmarioDatabase.getInstance(this)

        roupaId = intent.getIntExtra("roupa_id", -1)

        if (roupaId == -1) {
            finish()
            return
        }

        // Intent explícita: abre o CadastroActivity em modo edição
        binding.btnEditarRoupa.setOnClickListener {
            val intent = Intent(this, CadastroActivity::class.java)
            intent.putExtra("roupa_id", roupaId)
            startActivity(intent)
        }

        binding.btnCompartilharRoupa.setOnClickListener {
            roupaAtual?.let { compartilhar(it) }
        }

        binding.btnExcluirRoupa.setOnClickListener {
            roupaAtual?.let { confirmarExclusao(it) }
        }
    }

    // recarrega ao voltar da edição
    override fun onResume() {
        super.onResume()
        carregar()
    }

    private fun carregar() {
        lifecycleScope.launch {
            val roupa = banco.roupaDao().buscarPorId(roupaId)

            if (roupa == null) {
                // foi excluída: não há mais o que mostrar
                finish()
                return@launch
            }

            roupaAtual = roupa

            binding.nomeDetalhes.text =
                Tipo.CATEGORIA.rotulo(this@DetalhesRoupaActivity, roupa.nome)

            binding.corDetalhes.text = getString(
                R.string.item_color, Tipo.COR.rotulo(this@DetalhesRoupaActivity, roupa.cor)
            )

            binding.estiloDetalhes.text = getString(
                R.string.item_style, Tipo.ESTILO.rotulo(this@DetalhesRoupaActivity, roupa.estilo)
            )

            binding.analiseDetalhes.setMarkdown(
                roupa.analise.ifBlank { getString(R.string.detail_analysis_unavailable) }
            )

            binding.imagemDetalhes
                .carregarImagem(this@DetalhesRoupaActivity, roupa.caminhoImagem, 360, 320)
        }
    }

    /**
     * Intent IMPLÍCITA: ACTION_SEND + tipo text/plain.
     * O Android mostra os apps que sabem receber texto (WhatsApp, e-mail, etc.).
     */
    private fun compartilhar(roupa: Roupa) {
        val analise = formatarMarkdown(roupa.analise, 0).toString()

        var texto = getString(
            R.string.share_item_text,
            Tipo.CATEGORIA.rotulo(this, roupa.nome),
            Tipo.COR.rotulo(this, roupa.cor),
            Tipo.ESTILO.rotulo(this, roupa.estilo)
        )

        if (analise.isNotBlank()) texto += "\n\n$analise"

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, getString(R.string.share_item_subject))
            putExtra(Intent.EXTRA_TEXT, texto)
        }

        startActivity(Intent.createChooser(intent, getString(R.string.share_chooser)))
    }

    private fun confirmarExclusao(roupa: Roupa) {
        MaterialAlertDialogBuilder(this)
            .setTitle(getString(R.string.delete_item_title))
            .setMessage(getString(R.string.delete_item_message))
            .setNegativeButton(getString(R.string.action_cancel), null)
            .setPositiveButton(getString(R.string.action_delete)) { _, _ ->
                lifecycleScope.launch {
                    banco.roupaDao().excluir(roupa)

                    // apaga também o arquivo da foto
                    withContext(Dispatchers.IO) {
                        File(roupa.caminhoImagem.paraCaminhoDeArquivo()).delete()
                    }

                    Toast.makeText(
                        this@DetalhesRoupaActivity,
                        getString(R.string.item_deleted),
                        Toast.LENGTH_SHORT
                    ).show()

                    finish()
                }
            }
            .show()
    }
}
