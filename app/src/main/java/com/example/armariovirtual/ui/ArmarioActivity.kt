package com.example.armariovirtual.ui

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
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** Lista das roupas do armário*/
class ArmarioActivity : AppCompatActivity() {

    private lateinit var banco: ArmarioDatabase
    private lateinit var adaptador: RoupaAdapter

    private lateinit var listaRoupas: RecyclerView
    private lateinit var textoVazio: TextView
    private lateinit var contadorRoupas: TextView
    private lateinit var filtroCategoria: Spinner
    private lateinit var filtroCor: Spinner
    private lateinit var filtroEstilo: Spinner

    private var todasRoupas: List<Roupa> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_armario)
        configurarToolbar()

        banco = ArmarioDatabase.getInstance(this)

        listaRoupas = findViewById(R.id.listaRoupas)
        textoVazio = findViewById(R.id.textoVazio)
        contadorRoupas = findViewById(R.id.contadorRoupas)
        filtroCategoria = findViewById(R.id.filtroCategoria)
        filtroCor = findViewById(R.id.filtroCor)
        filtroEstilo = findViewById(R.id.filtroEstilo)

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

        listaRoupas.layoutManager = GridLayoutManager(this, 2)
        listaRoupas.adapter = adaptador

        configurarFiltro(filtroCategoria, Tipo.CATEGORIA)
        configurarFiltro(filtroCor, Tipo.COR)
        configurarFiltro(filtroEstilo, Tipo.ESTILO)
    }

    /** Pergunta antes de apagar*/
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

    
    private fun valorDoFiltro(spinner: Spinner, tipo: Tipo): String? {
        val posicao = spinner.selectedItemPosition
        return if (posicao <= 0) null else tipo.chaves[posicao - 1]
    }

    private fun atualizarLista() {
        val categoria = valorDoFiltro(filtroCategoria, Tipo.CATEGORIA)
        val cor = valorDoFiltro(filtroCor, Tipo.COR)
        val estilo = valorDoFiltro(filtroEstilo, Tipo.ESTILO)

        val filtradas = todasRoupas.filter { roupa ->
            (categoria == null || roupa.nome == categoria) &&
                    (cor == null || roupa.cor == cor) &&
                    (estilo == null || roupa.estilo == estilo)
        }

        adaptador.submitList(filtradas)

        contadorRoupas.text =
            getString(R.string.wardrobe_count, filtradas.size, todasRoupas.size)

        if (filtradas.isEmpty()) {
            textoVazio.visibility = View.VISIBLE
            textoVazio.text = getString(
                if (todasRoupas.isEmpty()) R.string.wardrobe_empty else R.string.wardrobe_none_found
            )
        } else {
            textoVazio.visibility = View.GONE
        }
    }
}
