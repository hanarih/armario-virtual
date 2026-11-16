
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
            android.R.layout.simple_spinner_item,
            categorias
        )

        val adapterCor = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            cores
        )

        val adapterEstilo = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            estilos
        )

        adapterCategoria.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        adapterCor.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        adapterEstilo.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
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
            textoVazio.text = "Nenhuma roupa encontrada."
            return
        }

        textoVazio.visibility = View.GONE

        var linha: LinearLayout? = null

        for ((indice, roupa) in roupasFiltradas.withIndex()) {

            if (indice % 2 == 0) {
                linha = LinearLayout(this)
                linha.orientation = LinearLayout.HORIZONTAL

                val parametrosLinha = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )

                parametrosLinha.bottomMargin = 16
                listaRoupas.addView(linha, parametrosLinha)
            }

            val card = LinearLayout(this)
            card.orientation = LinearLayout.VERTICAL
            card.setPadding(10, 10, 10, 10)
            card.setBackgroundColor(0xFFFFFFFF.toInt())

            val imagem = ImageView(this)

            imagem.layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                180
            )

            imagem.scaleType = ImageView.ScaleType.CENTER_CROP

            val bitmap = BitmapFactory.decodeFile(roupa.caminhoImagem)

            if (bitmap != null) {
                imagem.setImageBitmap(bitmap)
            }

            card.addView(imagem)

            val nome = TextView(this)
            nome.text = roupa.nome
            nome.textSize = 16f
            nome.setTextColor(0xFF222222.toInt())
            nome.setPadding(0, 10, 0, 4)
            card.addView(nome)

            val corTexto = TextView(this)
            corTexto.text = "Cor: ${roupa.cor}"
            corTexto.textSize = 13f
            corTexto.setTextColor(0xFF777777.toInt())
            card.addView(corTexto)

            val estiloTexto = TextView(this)
            estiloTexto.text = "Estilo: ${roupa.estilo}"
            estiloTexto.textSize = 13f
            estiloTexto.setTextColor(0xFF777777.toInt())
            card.addView(estiloTexto)

            card.setOnClickListener {
                val intent = Intent(this, DetalhesRoupaActivity::class.java)

                intent.putExtra("caminhoImagem", roupa.caminhoImagem)
                intent.putExtra("categoria", roupa.nome)
                intent.putExtra("cor", roupa.cor)
                intent.putExtra("estilo", roupa.estilo)
                intent.putExtra("analise", roupa.analise)

                startActivity(intent)
            }

            val excluir = Button(this)
            excluir.text = "Excluir"

            excluir.setOnClickListener {
                lifecycleScope.launch {
                    banco.roupaDao().excluir(roupa)
                    carregarRoupas()
                }
            }

            card.addView(excluir)

            val parametrosCard = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            )

            parametrosCard.marginEnd = 8

            linha?.addView(card, parametrosCard)
        }

        if (roupasFiltradas.size % 2 != 0) {
            val espaco = View(this)

            linha?.addView(
                espaco,
                LinearLayout.LayoutParams(0, 1, 1f)
            )
        }
    }
}
