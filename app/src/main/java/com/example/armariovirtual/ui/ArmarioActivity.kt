package com.example.armariovirtual.ui

import com.example.armariovirtual.databinding.ActivityArmarioBinding
import com.example.armariovirtual.R
import com.example.armariovirtual.adapter.RoupaAdapter
import com.example.armariovirtual.data.ArmarioDatabase
import com.example.armariovirtual.model.Roupa
import com.example.armariovirtual.model.Tipo
import com.example.armariovirtual.util.configurarToolbar
import com.example.armariovirtual.util.paraCaminhoDeArquivo

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Spinner
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** Lista das roupas do armário (RecyclerView em grade, 2 colunas) com filtros. */
class ArmarioActivity : AppCompatActivity() {

    private lateinit var binding: ActivityArmarioBinding

    private lateinit var banco: ArmarioDatabase
    private lateinit var adaptador: RoupaAdapter

    private var todasRoupas: List<Roupa> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityArmarioBinding.inflate(layoutInflater)
        setContentView(binding.root)
        configurarToolbar(binding.toolbar)

        banco = ArmarioDatabase.getInstance(this)

        // tocar em um item abre os detalhes (Intent explícita)
        adaptador = RoupaAdapter(
            this,
            aoClicar = { roupa ->
                val intent = Intent(this, DetalhesRoupaActivity::class.java)
                intent.putExtra("roupa_id", roupa.id)
                startActivity(intent)
            },
            aoExcluir = { roupa -> confirmarExclusao(roupa) }
        )

        binding.listaRoupas.layoutManager = GridLayoutManager(this, 2)
        binding.listaRoupas.adapter = adaptador

        configurarFiltro(binding.filtroCategoria, Tipo.CATEGORIA)
        configurarFiltro(binding.filtroCor, Tipo.COR)
        configurarFiltro(binding.filtroEstilo, Tipo.ESTILO)
        configuracaoOrdenar()

        // toda vez que o texto mudar, chama o atualizar lista
        binding.campoBusca.doAfterTextChanged { atualizarLista() }

    }

    /** Pergunta antes de apagar a peça (mesma confirmação da tela de detalhes). */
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
                        this@ArmarioActivity,
                        getString(R.string.item_deleted),
                        Toast.LENGTH_SHORT
                    ).show()

                    carregarRoupas()
                }
            }
            .show()
    }

    // recarrega ao voltar do cadastro, da edição ou da exclusão
    override fun onResume() {
        super.onResume()
        carregarRoupas()
    }

    private fun carregarRoupas() {
        lifecycleScope.launch {
            todasRoupas = banco.roupaDao().listarTodas()
            atualizarLista()
        }
    }

    /** Filtro: posição 0 = "Todas"; as demais seguem a ordem de Tipo.chaves. */
    private fun configurarFiltro(spinner: Spinner, tipo: Tipo) {
        val opcoes = listOf(getString(R.string.filter_all)) + tipo.rotulos(this)

        val adaptadorSpinner = ArrayAdapter(this, R.layout.item_spinner, opcoes)
        adaptadorSpinner.setDropDownViewResource(R.layout.item_spinner_dropdown)
        spinner.adapter = adaptadorSpinner

        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(
                parent: AdapterView<*>?, view: View?, position: Int, id: Long
            ) {
                atualizarLista()
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }

    /** Valor salvo escolhido no filtro, ou null quando está em "Todas". */
    private fun valorDoFiltro(spinner: Spinner, tipo: Tipo): String? {
        val posicao = spinner.selectedItemPosition
        return if (posicao <= 0) null else tipo.chaves[posicao - 1]
    }

    private fun atualizarLista() {
        val categoria = valorDoFiltro(binding.filtroCategoria, Tipo.CATEGORIA)
        val cor = valorDoFiltro(binding.filtroCor, Tipo.COR)
        val estilo = valorDoFiltro(binding.filtroEstilo, Tipo.ESTILO)

        val busca = binding.campoBusca.text.toString().trim()

        val filtradas = todasRoupas.filter { roupa ->

            val rotuloCategoria = Tipo.CATEGORIA.rotulo(this, roupa.nome)
            val rotuloCor = Tipo.COR.rotulo(this, roupa.cor)
            val rotuloEstilo = Tipo.ESTILO.rotulo(this, roupa.estilo)

            val igualABusca = busca.isEmpty() ||
                    rotuloCategoria.contains(busca, ignoreCase = true) ||
                    rotuloCor.contains(busca, ignoreCase = true) ||
                    rotuloEstilo.contains(busca, ignoreCase = true)
            (categoria == null || roupa.nome == categoria) &&
                    (cor == null || roupa.cor == cor) &&
                    (estilo == null || roupa.estilo == estilo) &&
                    igualABusca
        }

        val ordenadas = when (binding.ordenar.selectedItemPosition) {
            0 -> filtradas.sortedByDescending { it.id }
            1 -> filtradas.sortedBy { it.id }
            else -> filtradas.sortedBy { Tipo.CATEGORIA.rotulo(this, it.nome) }
        }

        adaptador.submitList(ordenadas)

        binding.contadorRoupas.text =
            getString(R.string.wardrobe_count, filtradas.size, todasRoupas.size)

        if (filtradas.isEmpty()) {
            binding.textoVazio.visibility = View.VISIBLE
            binding.textoVazio.text = getString(
                if (todasRoupas.isEmpty()) R.string.wardrobe_empty else R.string.wardrobe_none_found
            )
        } else {
            binding.textoVazio.visibility = View.GONE
        }
    }

    private fun configuracaoOrdenar(){

        val opcoes = resources.getStringArray(R.array.ordenar_opcoes).toList()

        val adaptadorSpinner = ArrayAdapter(this, R.layout.item_spinner, opcoes)
        adaptadorSpinner.setDropDownViewResource(R.layout.item_spinner_dropdown)
        binding.ordenar.adapter = adaptadorSpinner

        binding.ordenar.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(
                parent: AdapterView<*>?,
                view: View?,
                position: Int,
                id: Long
            ) {
                atualizarLista()
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {

            }
        }
    }
}
