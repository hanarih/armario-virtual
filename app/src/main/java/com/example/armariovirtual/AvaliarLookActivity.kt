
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
import androidx.core.content.ContextCompat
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
                    getString(R.string.rate_photo_taken)
            }
        } else {
            txtResultado.text = getString(R.string.photo_not_taken)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_avaliar_look)
        configurarToolbar()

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
                    getString(R.string.rate_photo_selected)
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
                    getString(R.string.err_open_camera, e.message)
            }
        }

        btnAnalisar.setOnClickListener {

            val uri = imagemSelecionada

            if (uri == null) {
                txtResultado.text =
                    getString(R.string.rate_choose_first)
                return@setOnClickListener
            }

            btnAnalisar.isEnabled = false
            txtResultado.text = getString(R.string.analyzing_look)

            lifecycleScope.launch {
                try {

                    val bitmap = withContext(Dispatchers.IO) {
                        contentResolver.openInputStream(uri)?.use {
                            BitmapFactory.decodeStream(it)
                        }
                    } ?: throw Exception(getString(R.string.err_open_image))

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
                        
                        NOTA DO LOOK:
                        [nota de 0 a 10 e justificativa]

                        REGRAS:
                        - Explique cada avaliação de maneira clara.
                        - Seja sincero, construtivo e específico.
                        - Não invente detalhes que não consiga identificar.
                        - Não considere que existe apenas uma maneira correta
                          de se vestir.
                        - Não misture as informações entre as seções.
                        - Não escreva tudo em um único parágrafo.
                        - Responda em ${idiomaDaResposta()}, traduzindo também os títulos das seções.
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
                            getString(R.string.gemini_no_evaluation)
                    } else {
                        txtResultado.setMarkdown(texto)
                    }

                } catch (e: Exception) {
                    txtResultado.text =
                        getString(R.string.rate_err, e.message)
                } finally {
                    btnAnalisar.isEnabled = true
                }
            }
        }
    }
}
