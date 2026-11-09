
package com.example.armariovirtual

import android.os.Bundle
import android.net.Uri
import android.widget.ImageView
import android.widget.Button
import android.widget.TextView
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Typeface
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.StyleSpan
import android.text.style.RelativeSizeSpan
import android.text.style.ForegroundColorSpan
import android.graphics.Color
import java.io.File
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope

import com.google.firebase.Firebase
import com.google.firebase.initialize
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.content

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AvaliarLookActivity : AppCompatActivity() {

    private lateinit var imgLook: ImageView
    private lateinit var btnEscolher: Button
    private lateinit var txtResultado: TextView

    private var imagemSelecionada: Uri? = null
    private var fotoCameraUri: Uri? = null

    private val tirarFoto = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { sucesso ->

        if (sucesso) {
            val uri = fotoCameraUri

            if (uri != null) {
                imagemSelecionada = uri
                imgLook.setImageURI(uri)
                txtResultado.text =
                    "Foto tirada com sucesso! Agora você pode avaliar seu look."
            }
        } else {
            txtResultado.text = "A foto não foi tirada."
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_avaliar_look)

        Firebase.initialize(context = this)

        val model = Firebase.ai(
            backend = GenerativeBackend.googleAI()
        ).generativeModel("gemini-3.5-flash-lite")

        imgLook = findViewById(R.id.imgLookCompleto)
        btnEscolher = findViewById(R.id.btnEscolherFotoLook)
        txtResultado = findViewById(R.id.txtResultadoAvaliacao)

        val btnAnalisar = findViewById<Button>(R.id.btnAnalisarLook)

        val selecionarFoto = registerForActivityResult(
            ActivityResultContracts.GetContent()
        ) { uri ->

            if (uri != null) {
                imagemSelecionada = uri
                imgLook.setImageURI(uri)
                txtResultado.text =
                    "Foto selecionada! Agora você pode avaliar seu look."
            }
        }

        btnEscolher.setOnClickListener {
            selecionarFoto.launch("image/*")
        }

        findViewById<Button>(R.id.btnTirarFotoLook).setOnClickListener {

            try {
                val pasta = File(filesDir, "looks")

                if (!pasta.exists()) {
                    pasta.mkdirs()
                }

                val arquivo = File(
                    pasta,
                    "look_${System.currentTimeMillis()}.jpg"
                )

                val uri = FileProvider.getUriForFile(
                    this,
                    "$packageName.fileprovider",
                    arquivo
                )

                fotoCameraUri = uri
                tirarFoto.launch(uri)

            } catch (e: Exception) {
                txtResultado.text =
                    "Erro ao abrir a câmera: ${e.message}"
            }
        }

        btnAnalisar.setOnClickListener {

            val uri = imagemSelecionada

            if (uri == null) {
                txtResultado.text =
                    "Escolha ou tire uma foto do seu look primeiro."
                return@setOnClickListener
            }

            btnAnalisar.isEnabled = false
            txtResultado.text = "Analisando seu look..."

            lifecycleScope.launch {
                try {

                    val bitmap = withContext(Dispatchers.IO) {
                        contentResolver.openInputStream(uri)?.use {
                            BitmapFactory.decodeStream(it)
                        }
                    } ?: throw Exception("Não foi possível abrir a imagem.")

                    val bitmapFinal =
                        if (maxOf(bitmap.width, bitmap.height) > 1024) {

                            val proporcao =
                                1024f / maxOf(bitmap.width, bitmap.height)

                            Bitmap.createScaledBitmap(
                                bitmap,
                                (bitmap.width * proporcao).toInt(),
                                (bitmap.height * proporcao).toInt(),
                                true
                            )

                        } else {
                            bitmap
                        }

                    val prompt = """
                        Você é um consultor de moda especializado em avaliar looks.

                        Analise o visual completo apresentado na imagem.

                        Organize sua resposta obrigatoriamente nestas seis seções,
                        utilizando exatamente os títulos abaixo:

                        ESTILO IDENTIFICADO
                        Identifique o estilo predominante do visual e explique
                        se as peças mantêm uma identidade coerente.

                        HARMONIA DAS CORES
                        Analise se as cores das peças combinam entre si.

                        COMBINAÇÃO DAS PEÇAS
                        Avalie se as roupas funcionam bem juntas.

                        PONTOS POSITIVOS
                        Destaque os aspectos que funcionaram bem no visual.

                        O QUE PODE MELHORAR
                        Apresente sugestões práticas para melhorar o look,
                        sem desconsiderar a proposta original.

                        ACESSÓRIOS RECOMENDADOS
                        Sugira acessórios que poderiam complementar o visual.

                        REGRAS:
                        - Explique cada avaliação de maneira clara.
                        - Seja sincero, construtivo e específico.
                        - Não invente detalhes que não consiga identificar.
                        - Não considere que existe apenas uma maneira correta
                          de se vestir.
                        - Não misture as informações entre as seções.
                        - Não escreva tudo em um único parágrafo.
                    """.trimIndent()

                    val resultado = model.generateContent(
                        content {
                            image(bitmapFinal)
                            text(prompt)
                        }
                    )

                    val texto = resultado.text

                    if (texto.isNullOrBlank()) {
                        txtResultado.text =
                            "O Gemini não retornou uma avaliação."
                    } else {
                        txtResultado.text = formatarAnalise(texto)
                    }

                } catch (e: Exception) {
                    txtResultado.text =
                        "Erro ao avaliar o look: ${e.message}"
                } finally {
                    btnAnalisar.isEnabled = true
                }
            }
        }
    }

    private fun formatarAnalise(texto: String): SpannableStringBuilder {

        val resultado = SpannableStringBuilder()

        val titulos = listOf(
            "ESTILO IDENTIFICADO",
            "HARMONIA DAS CORES",
            "COMBINAÇÃO DAS PEÇAS",
            "PONTOS POSITIVOS",
            "O QUE PODE MELHORAR",
            "ACESSÓRIOS RECOMENDADOS"
        )

        val linhas = texto.lines()

        for (linhaOriginal in linhas) {

            val linha = linhaOriginal
                .trim()
                .replace("**", "")
                .replace("##", "")
                .replace("#", "")

            if (linha.isBlank()) {
                resultado.append("\n")
                continue
            }

            val inicio = resultado.length
            resultado.append(linha)
            val fim = resultado.length

            val titulo = titulos.any { nome ->
                linha.uppercase()
                    .trim()
                    .removePrefix(Regex("^[0-9]+[.)\\-:]?").find(linha)?.value ?: "")
                    .trim()
                    .startsWith(nome)
            }

            if (titulo) {
                resultado.setSpan(
                    StyleSpan(Typeface.BOLD),
                    inicio,
                    fim,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )

                resultado.setSpan(
                    RelativeSizeSpan(1.15f),
                    inicio,
                    fim,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )

                resultado.setSpan(
                    ForegroundColorSpan(Color.rgb(40, 122, 85)),
                    inicio,
                    fim,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
            }

            resultado.append("\n\n")
        }

        return resultado
    }
}
