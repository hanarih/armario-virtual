
package com.example.armariovirtual

import android.os.Bundle
import android.graphics.BitmapFactory
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Spinner
import android.widget.ArrayAdapter
import android.widget.AdapterView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.room.Room
import kotlinx.coroutines.launch

import android.content.Intent

class ArmarioActivity : AppCompatActivity() {

    private lateinit var banco: ArmarioDatabase
    private lateinit var listaRoupas: LinearLayout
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

        listaRoupas = findViewById(R.id.listaRoupas)
        textoVazio = findViewById(R.id.textoVazio)
        contadorRoupas = findViewById(R.id.contadorRoupas)

        filtroCategoria = findViewById(R.id.filtroCategoria)
        filtroCor = findViewById(R.id.filtroCor)
        filtroEstilo = findViewById(R.id.filtroEstilo)

        carregarRoupas()
    }

    private fun carregarRoupas() {
        lifecycleScope.launch {

            todasRoupas = banco.roupaDao().listarTodas()

            configurarFiltros()
            atualizarLista()
        }
    }

    private fun configurarFiltros() {

        val categorias = listOf(
            "Todas", "Camisetas", "Camisas", "Calças", "Bermudas", "Shorts",
            "Saias", "Vestidos", "Casacos", "Jaquetas", "Tênis",
            "Sapatos", "Acessórios", "Outros"
        )

        val cores = listOf(
            "Todas", "Preto", "Branco", "Cinza", "Vermelho", "Azul", "Verde",
            "Amarelo", "Rosa", "Roxo", "Marrom", "Bege", "Laranja",
            "Multicolorido", "Outras"
        )

        val estilos = listOf(
            "Todas", "Casual", "Social", "Esportivo", "Elegante",
            "Streetwear", "Gótico", "Alternativo", "Formal", "Outros"
        )

        val adapterCategoria = ArrayAdapter(
            this,
            R.layout.item_spinner,
            categorias
        )

        val adapterCor = ArrayAdapter(
            this,
            R.layout.item_spinner,
            cores
        )

        val adapterEstilo = ArrayAdapter(
            this,
            R.layout.item_spinner,
            estilos
        )

        adapterCategoria.setDropDownViewResource(
            R.layout.item_spinner_dropdown
        )

        adapterCor.setDropDownViewResource(
            R.layout.item_spinner_dropdown
        )

        adapterEstilo.setDropDownViewResource(
            R.layout.item_spinner_dropdown
        )

        filtroCategoria.adapter = adapterCategoria
        filtroCor.adapter = adapterCor
        filtroEstilo.adapter = adapterEstilo

        val listener = object : AdapterView.OnItemSelectedListener {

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

        filtroCategoria.onItemSelectedListener = listener
        filtroCor.onItemSelectedListener = listener
        filtroEstilo.onItemSelectedListener = listener
    }

    private fun atualizarLista() {

        val categoria = filtroCategoria.selectedItem?.toString() ?: "Todas"
        val cor = filtroCor.selectedItem?.toString() ?: "Todas"
        val estilo = filtroEstilo.selectedItem?.toString() ?: "Todas"

        val roupasFiltradas = todasRoupas.filter { roupa ->

            (categoria == "Todas" || roupa.nome == categoria) &&
                    (cor == "Todas" || roupa.cor == cor) &&
                    (estilo == "Todas" || roupa.estilo == estilo)
        }

        listaRoupas.removeAllViews()

        contadorRoupas.text =
            "${roupasFiltradas.size} de ${todasRoupas.size} peças"

        if (roupasFiltradas.isEmpty()) {
            textoVazio.visibility = View.VISIBLE
            textoVazio.text = if (todasRoupas.isEmpty()) {
                "Seu armário ainda está vazio."
            } else {
                "Nenhuma roupa encontrada."
            }
            return
        }

        textoVazio.visibility = View.GONE

        var linha: LinearLayout? = null

        for ((indice, roupa) in roupasFiltradas.withIndex()) {

            // duas peças por linha
            if (indice % 2 == 0) {
                linha = LinearLayout(this)
                linha.orientation = LinearLayout.HORIZONTAL

                listaRoupas.addView(
                    linha,
                    LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    )
                )
            }

            // visual do card definido em res/layout/item_roupa.xml
            val card = layoutInflater.inflate(R.layout.item_roupa, linha, false)

            // foto reduzida e carregada em segundo plano (não trava a rolagem)
            card.findViewById<ImageView>(R.id.imagemItem)
                .carregarImagem(this, roupa.caminhoImagem, 180, 170)

            card.findViewById<TextView>(R.id.nomeItem).text = roupa.nome
            card.findViewById<TextView>(R.id.corItem).text = "Cor: ${roupa.cor}"
            card.findViewById<TextView>(R.id.estiloItem).text = "Estilo: ${roupa.estilo}"

            card.setOnClickListener {
                val intent = Intent(this, DetalhesRoupaActivity::class.java)

                intent.putExtra("caminhoImagem", roupa.caminhoImagem)
                intent.putExtra("categoria", roupa.nome)
                intent.putExtra("cor", roupa.cor)
                intent.putExtra("estilo", roupa.estilo)
                intent.putExtra("analise", roupa.analise)

                startActivity(intent)
            }

            card.findViewById<Button>(R.id.btnExcluirItem).setOnClickListener {
                lifecycleScope.launch {
                    banco.roupaDao().excluir(roupa)
                    carregarRoupas()
                }
            }

            linha?.addView(card)
        }

        // linha com número ímpar de peças: reserva o espaço da segunda coluna
        if (roupasFiltradas.size % 2 != 0) {
            val espaco = View(this)
            val parametros = LinearLayout.LayoutParams(0, 1, 1f)
            parametros.setMargins(dp(6), 0, dp(6), 0)

            linha?.addView(espaco, parametros)
        }
    }
}
