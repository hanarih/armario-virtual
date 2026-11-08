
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

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
class MeusLooksActivity : AppCompatActivity() {

    private lateinit var banco: ArmarioDatabase
    private lateinit var listaLooks: LinearLayout
    private lateinit var textoSemLooks: TextView

    private var mostrarApenasFavoritos = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_meus_looks)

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
                    "Você ainda não favoritou nenhum look."
                } else {
                    "Você ainda não salvou nenhum look."
                }

                textoSemLooks.visibility = View.VISIBLE
                return@launch
            }

            textoSemLooks.visibility = View.GONE

            for (look in looksFiltrados) {

                val card = LinearLayout(this@MeusLooksActivity)
                card.orientation = LinearLayout.VERTICAL
                card.setPadding(24, 24, 24, 24)
                card.setOnClickListener {
                    val intent = android.content.Intent(
                        this@MeusLooksActivity,
                        DetalhesLookActivity::class.java
                    )

                    intent.putExtra("look_id", look.id)

                    startActivity(intent)
                }
                card.background = GradientDrawable().apply {
                    setColor(Color.WHITE)
                    cornerRadius = 24f
                    setStroke(1, Color.LTGRAY)
                }

                card.elevation = 6f

                val idsRoupas = look.roupas.split(",")
                    .mapNotNull { it.toIntOrNull() }

                val roupasDoLook = withContext(Dispatchers.IO) {
                    banco.roupaDao().listarTodas().filter {
                        it.id in idsRoupas
                    }
                }

                val linhaImagens = LinearLayout(this@MeusLooksActivity)
                linhaImagens.orientation = LinearLayout.HORIZONTAL

                for (roupa in roupasDoLook) {

                    val imagem = ImageView(this@MeusLooksActivity)

                    val arquivo = File(roupa.caminhoImagem)

                    if (arquivo.exists()) {
                        val bitmap = BitmapFactory.decodeFile(arquivo.absolutePath)
                        imagem.setImageBitmap(bitmap)
                    }

                    val parametrosImagem = LinearLayout.LayoutParams(
                        110,
                        130
                    )

                    parametrosImagem.setMargins(0, 10, 10, 10)

                    imagem.layoutParams = parametrosImagem
                    imagem.scaleType = ImageView.ScaleType.CENTER_CROP
                    imagem.contentDescription = roupa.nome

                    linhaImagens.addView(imagem)
                }

                card.addView(linhaImagens)

                val nome = TextView(this@MeusLooksActivity)
                nome.text = look.nome
                nome.textSize = 18f
                nome.setTextColor(0xFF222222.toInt())
                nome.setTypeface(null, android.graphics.Typeface.BOLD)

                val data = TextView(this@MeusLooksActivity)
                data.text = "Salvo em: ${look.dataCriacao}"
                data.textSize = 13f
                data.setTextColor(0xFF777777.toInt())

                val analise = TextView(this@MeusLooksActivity)
                analise.text = look.analise
                analise.textSize = 14f
                analise.setTextColor(0xFF333333.toInt())
                analise.setPadding(0, 12, 0, 12)

                val excluir = Button(this@MeusLooksActivity)
                excluir.text = "Excluir look"
                excluir.setTextColor(Color.WHITE)
                excluir.backgroundTintList =
                    android.content.res.ColorStateList.valueOf(
                        Color.rgb(180, 55, 55)
                    )

                excluir.setOnClickListener {
                    lifecycleScope.launch {
                        withContext(Dispatchers.IO) {
                            banco.lookDao().excluir(look)
                        }

                        Toast.makeText(
                            this@MeusLooksActivity,
                            "Look excluído!",
                            Toast.LENGTH_SHORT
                        ).show()

                        carregarLooks()
                    }
                }

                card.addView(nome)
                card.addView(data)
                card.addView(analise)
                card.addView(excluir)

                val parametros = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
                parametros.bottomMargin = 20

                listaLooks.addView(card, parametros)
            }
        }
    }
}
