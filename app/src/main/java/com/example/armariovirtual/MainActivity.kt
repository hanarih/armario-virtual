
package com.example.armariovirtual

import android.os.Bundle
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import androidx.room.Room

import com.google.firebase.Firebase
import com.google.firebase.initialize
import com.google.firebase.appcheck.appCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.content

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

import java.io.File
import java.io.FileOutputStream

import android.content.Intent

import android.provider.MediaStore
import androidx.core.content.FileProvider


class MainActivity : AppCompatActivity() {

    private lateinit var banco: ArmarioDatabase

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        Firebase.initialize(context = this)

        Firebase.appCheck.installAppCheckProviderFactory(
            DebugAppCheckProviderFactory.getInstance()
        )

        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        val btnVerArmario = findViewById<Button>(R.id.btnVerArmario)

        btnVerArmario.setOnClickListener {
            val intent = Intent(this, ArmarioActivity::class.java)
            startActivity(intent)
        }


        val btnMontarLook = findViewById<Button>(R.id.btnMontarLook)

        btnMontarLook.setOnClickListener {
            val intent = Intent(this, MontarLookActivity::class.java)
            startActivity(intent)
        }

        findViewById<Button>(R.id.btnMeusLooks).setOnClickListener {
            startActivity(
                Intent(this, MeusLooksActivity::class.java)
            )
        }

        findViewById<Button>(R.id.btnLooksOcasion).setOnClickListener {
            startActivity(
                Intent(this, LooksPorOcasionActivity::class.java)
            )
        }

        findViewById<Button>(R.id.btnAvaliarLook).setOnClickListener {
            startActivity(
                Intent(this, AvaliarLookActivity::class.java)
            )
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

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(
                systemBars.left,
                systemBars.top,
                systemBars.right,
                systemBars.bottom
            )
            insets
        }

        val imagem = findViewById<ImageView>(R.id.imagemRoupa)
        val btnEscolher = findViewById<Button>(R.id.btnEscolherFoto)
        val btnTirarFoto = findViewById<Button>(R.id.btnTirarFoto)
        val btnAnalisar = findViewById<Button>(R.id.btnAnalisar)
        val btnSalvar = findViewById<Button>(R.id.btnSalvar)
        val resposta = findViewById<TextView>(R.id.resposta)

        var imagemSelecionada: Uri? = null
        var analiseAtual: String? = null

        val model = Firebase.ai(
            backend = GenerativeBackend.googleAI()
        ).generativeModel("gemini-3.5-flash-lite")

        val selecionarFoto = registerForActivityResult(
            ActivityResultContracts.GetContent()
        ) { uri ->
            if (uri != null) {
                imagemSelecionada = uri
                analiseAtual = null

                imagem.setImageURI(uri)
                btnSalvar.visibility = View.GONE

                resposta.text = "Foto selecionada! Agora clique em Analisar roupa."
            }
        }

        var fotoCameraUri: Uri? = null

        val tirarFoto = registerForActivityResult(
            ActivityResultContracts.TakePicture()
        ) { sucesso ->

            if (sucesso) {
                val uri = fotoCameraUri

                if (uri != null) {
                    imagemSelecionada = uri
                    analiseAtual = null

                    imagem.setImageURI(uri)
                    btnSalvar.visibility = View.GONE

                    resposta.text = "Foto tirada com sucesso! Agora clique em Analisar roupa."
                }
            } else {
                resposta.text = "A foto não foi tirada."
            }
        }

        btnEscolher.setOnClickListener {
            selecionarFoto.launch("image/*")
        }

        btnTirarFoto.setOnClickListener {
            try {
                val pasta = File(filesDir, "roupas")

                if (!pasta.exists()) {
                    pasta.mkdirs()
                }

                val arquivo = File(
                    pasta,
                    "camera_${System.currentTimeMillis()}.jpg"
                )

                val uri = FileProvider.getUriForFile(
                    this,
                    "$packageName.fileprovider",
                    arquivo
                )

                fotoCameraUri = uri
                tirarFoto.launch(uri)

            } catch (e: Exception) {
                resposta.text = "Erro ao abrir a câmera: ${e.message}"
            }
        }

        btnAnalisar.setOnClickListener {

            val uri = imagemSelecionada

            if (uri == null) {
                resposta.text = "Escolha uma foto primeiro."
                return@setOnClickListener
            }

            btnAnalisar.isEnabled = false
            btnSalvar.visibility = View.GONE
            analiseAtual = null
            resposta.text = "Analisando sua roupa..."

            lifecycleScope.launch {
                try {
                    val bitmap = withContext(Dispatchers.IO) {
                        contentResolver.openInputStream(uri)?.use {
                            BitmapFactory.decodeStream(it)
                        }
                    } ?: throw Exception("Não foi possível abrir a imagem.")

                    val bitmapFinal = if (maxOf(bitmap.width, bitmap.height) > 1024) {
                        val proporcao = 1024f / maxOf(bitmap.width, bitmap.height)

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
                        Analise a roupa da imagem e classifique usando as opções abaixo.
                    
                        Responda obrigatoriamente neste formato:
                    
                        Categoria: [uma opção da lista]
                        Cor: [uma opção da lista]
                        Estilo: [uma opção da lista]
                    
                        CATEGORIAS:
                        Camisetas, Camisas, Calças, Bermudas, Shorts,
                        Saias, Vestidos, Casacos, Jaquetas, Tênis,
                        Sapatos, Acessórios, Outros.
                    
                        CORES:
                        Preto, Branco, Cinza, Vermelho, Azul, Verde,
                        Amarelo, Rosa, Roxo, Marrom, Bege, Laranja,
                        Multicolorido, Outras.
                    
                        ESTILOS:
                        Casual, Social, Esportivo, Elegante, Streetwear,
                        Gótico, Alternativo, Formal, Outros.
                    
                        Escolha somente uma opção de cada lista.
                        Não invente novas categorias, cores ou estilos.
                    
                        Depois da classificação, apresente também:
                    
                        Sugestões de combinações:
                        [sugestões de roupas que combinam]
                    
                        Acessórios:
                        [acessórios que combinam com a peça]
                    
                        O que pode melhorar:
                        [sugestões para melhorar o visual]
                    """.trimIndent()


                    val resultado = model.generateContent(
                        content {
                            image(bitmapFinal)
                            text(prompt)
                        }
                    )
                    val texto = resultado.text.orEmpty()

                    if (texto.isBlank()) {
                        resposta.text = "O Gemini não retornou uma análise."
                    } else {
                        analiseAtual = texto
                        resposta.text = texto
                        btnSalvar.visibility = View.VISIBLE
                    }

                } catch (e: Exception) {
                    resposta.text = "Erro ao analisar a roupa: ${e.message}"
                } finally {
                    btnAnalisar.isEnabled = true
                }
            }
        }

        btnSalvar.setOnClickListener {

            val uri = imagemSelecionada
            val texto = analiseAtual

            if (uri == null || texto == null) {
                resposta.text = "Analise uma roupa antes de salvar."
                return@setOnClickListener
            }

            btnSalvar.isEnabled = false
            resposta.text = "Salvando roupa no armário..."

            lifecycleScope.launch {
                try {
                    val caminho = withContext(Dispatchers.IO) {

                        val pasta = File(filesDir, "roupas")

                        if (!pasta.exists()) {
                            pasta.mkdirs()
                        }

                        val arquivo = File(
                            pasta,
                            "roupa_${System.currentTimeMillis()}.img"
                        )

                        contentResolver.openInputStream(uri).use { entrada ->
                            if (entrada == null) {
                                throw Exception("Não foi possível abrir a foto.")
                            }

                            FileOutputStream(arquivo).use { saida ->
                                entrada.copyTo(saida)
                            }
                        }

                        arquivo.absolutePath
                    }

                    val nome = extrairCampo(texto, "Categoria")
                    val cor = extrairCampo(texto, "Cor")
                    val estilo = extrairCampo(texto, "Estilo")

                    val roupa = Roupa(
                        nome = nome.ifBlank { "Roupa" },
                        cor = cor.ifBlank { "Não identificada" },
                        estilo = estilo.ifBlank { "Não identificado" },
                        caminhoImagem = caminho,
                        analise = texto
                    )

                    banco.roupaDao().inserir(roupa)

                    resposta.text = "Roupa salva com sucesso no seu armário!\n\n$texto"
                    btnSalvar.visibility = View.GONE

                } catch (e: Exception) {
                    resposta.text = "Erro ao salvar a roupa: ${e.message}"
                } finally {
                    btnSalvar.isEnabled = true
                }
            }
        }
    }

    private fun extrairCampo(texto: String, campo: String): String {

        val linha = texto.lines().firstOrNull {
            it.contains(campo, ignoreCase = true) && it.contains(":")
        }

        return linha?.substringAfter(":")?.trim()?.trim('*')?.trim() ?: ""
    }
}
