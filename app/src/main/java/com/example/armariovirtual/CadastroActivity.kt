package com.example.armariovirtual

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ImageView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import androidx.room.Room
import com.google.android.material.appbar.MaterialToolbar

import com.google.firebase.Firebase
import com.google.firebase.initialize
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.content

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

import java.io.File
import java.io.FileOutputStream

/**
 * Cadastro de roupas.
 */
class CadastroActivity : AppCompatActivity() {

    private lateinit var banco: ArmarioDatabase

    private lateinit var imagem: ImageView
    private lateinit var btnAnalisar: Button
    private lateinit var btnSalvar: Button
    private lateinit var resposta: TextView
    private lateinit var blocoEdicao: View
    private lateinit var spCategoria: Spinner
    private lateinit var spCor: Spinner
    private lateinit var spEstilo: Spinner

    private var roupaId = 0                      // 0 = adicionando; diferente de 0 = editando
    private val editando: Boolean get() = roupaId != 0

    private var imagemSelecionada: Uri? = null   // foto escolhida agora
    private var fotoCameraUri: Uri? = null
    private var imagemSalva: String? = null      // foto que já estava salva (edição)
    private var analiseAtual: String? = null

    private val selecionarFoto = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) aoEscolherFoto(uri, R.string.register_photo_selected)
    }

    private val tirarFoto = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { sucesso ->
        if (sucesso) {
            fotoCameraUri?.let { aoEscolherFoto(it, R.string.register_photo_taken) }
        } else {
            resposta.text = getString(R.string.photo_not_taken)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_cadastro)
        configurarToolbar()

        Firebase.initialize(context = this)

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

        imagem = findViewById(R.id.imagemRoupa)
        btnAnalisar = findViewById(R.id.btnAnalisar)
        btnSalvar = findViewById(R.id.btnSalvar)
        resposta = findViewById(R.id.resposta)
        blocoEdicao = findViewById(R.id.blocoEdicao)
        spCategoria = findViewById(R.id.spCategoria)
        spCor = findViewById(R.id.spCor)
        spEstilo = findViewById(R.id.spEstilo)

        configurarSpinner(spCategoria, Tipo.CATEGORIA)
        configurarSpinner(spCor, Tipo.COR)
        configurarSpinner(spEstilo, Tipo.ESTILO)

        roupaId = intent.getIntExtra("roupa_id", 0)
        if (editando) prepararEdicao()

        findViewById<Button>(R.id.btnEscolherFoto).setOnClickListener {
            selecionarFoto.launch("image/*")
        }

        findViewById<Button>(R.id.btnTirarFoto).setOnClickListener {
            abrirCamera()
        }

        btnAnalisar.setOnClickListener { analisar() }

        btnSalvar.setOnClickListener {
            if (editando) salvarEdicao() else salvarNova()
        }
    }

    private fun configurarSpinner(spinner: Spinner, tipo: Tipo) {
        val adaptador = ArrayAdapter(this, R.layout.item_spinner, tipo.rotulos(this))
        adaptador.setDropDownViewResource(R.layout.item_spinner_dropdown)
        spinner.adapter = adaptador
    }

    private fun aoEscolherFoto(uri: Uri, mensagem: Int) {
        imagemSelecionada = uri
        imagem.setImageURI(uri)

        analiseAtual = null
        btnSalvar.visibility = View.GONE

        resposta.text = getString(mensagem)
    }

    private fun abrirCamera() {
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
            resposta.text = getString(R.string.err_open_camera, e.message)
        }
    }

    // ------------------------------------------------------------------ edição

    private fun prepararEdicao() {
        findViewById<MaterialToolbar>(R.id.toolbar).setTitle(R.string.register_title_edit)

        // a foto não pode ser trocada: a análise do Gemini pertence a ela
        findViewById<View>(R.id.linhaFotos).visibility = View.GONE

        blocoEdicao.visibility = View.VISIBLE
        btnSalvar.setText(R.string.register_save_changes)
        btnSalvar.visibility = View.VISIBLE

        lifecycleScope.launch {
            val roupa = banco.roupaDao().buscarPorId(roupaId)

            if (roupa == null) {
                Toast.makeText(
                    this@CadastroActivity, getString(R.string.detail_not_found), Toast.LENGTH_SHORT
                ).show()
                finish()
                return@launch
            }

            imagemSalva = roupa.caminhoImagem
            analiseAtual = roupa.analise

            selecionar(spCategoria, Tipo.CATEGORIA.indiceDe(roupa.nome))
            selecionar(spCor, Tipo.COR.indiceDe(roupa.cor))
            selecionar(spEstilo, Tipo.ESTILO.indiceDe(roupa.estilo))

            imagem.carregarImagem(this@CadastroActivity, roupa.caminhoImagem, 360, 260)

            if (roupa.analise.isNotBlank()) resposta.setMarkdown(roupa.analise)
        }
    }

    private fun selecionar(spinner: Spinner, indice: Int) {
        if (indice >= 0) spinner.setSelection(indice)
    }

    private fun salvarEdicao() {
        val caminho = imagemSalva ?: return

        btnSalvar.isEnabled = false
        resposta.text = getString(R.string.register_saving)

        lifecycleScope.launch {
            try {
                // a foto continua a mesma; só categoria, cor, estilo (e a análise) mudam
                val roupa = Roupa(
                    id = roupaId,
                    nome = Tipo.CATEGORIA.chaves[spCategoria.selectedItemPosition],
                    cor = Tipo.COR.chaves[spCor.selectedItemPosition],
                    estilo = Tipo.ESTILO.chaves[spEstilo.selectedItemPosition],
                    caminhoImagem = caminho,
                    analise = analiseAtual.orEmpty()
                )

                banco.roupaDao().atualizar(roupa)

                Toast.makeText(
                    this@CadastroActivity, getString(R.string.register_updated), Toast.LENGTH_SHORT
                ).show()

                finish()

            } catch (e: Exception) {
                resposta.text = getString(R.string.register_err_save, e.message)
                btnSalvar.isEnabled = true
            }
        }
    }

    // ------------------------------------------------------------------ analisar (Gemini)

    private fun analisar() {
        val uri = imagemSelecionada
        val salva = imagemSalva

        if (uri == null && salva == null) {
            resposta.text = getString(R.string.register_choose_photo_first)
            return
        }

        btnAnalisar.isEnabled = false

        if (!editando) {
            btnSalvar.visibility = View.GONE
            analiseAtual = null
        }

        resposta.text = getString(R.string.register_analyzing)

        lifecycleScope.launch {
            try {
                val bitmap = withContext(Dispatchers.IO) {
                    if (uri != null) {
                        contentResolver.openInputStream(uri)?.use {
                            BitmapFactory.decodeStream(it)
                        }
                    } else {
                        BitmapFactory.decodeFile(salva!!.paraCaminhoDeArquivo())
                    }
                } ?: throw Exception(getString(R.string.err_open_image))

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

                val model = Firebase.ai(
                    backend = GenerativeBackend.googleAI()
                ).generativeModel("gemini-3.5-flash-lite")

                val prompt = """
                    Analise a roupa da imagem e classifique usando as opções abaixo.

                    Responda obrigatoriamente neste formato:

                    Categoria: [uma opção da lista]
                    Cor: [uma opção da lista]
                    Estilo: [uma opção da lista]

                    CATEGORIAS:
                    ${Tipo.CATEGORIA.chaves.joinToString(", ")}.

                    CORES:
                    ${Tipo.COR.chaves.joinToString(", ")}.

                    ESTILOS:
                    ${Tipo.ESTILO.chaves.joinToString(", ")}.

                    Escolha somente uma opção de cada lista.
                    Não invente novas categorias, cores ou estilos.
                    Escreva as três linhas de classificação exatamente como acima, em português.

                    Depois da classificação, apresente também:

                    Sugestões de combinações:
                    [sugestões de roupas que combinam]

                    Acessórios:
                    [acessórios que combinam com a peça]

                    O que pode melhorar:
                    [sugestões para melhorar o visual]

                    Escreva essas três seções finais em ${idiomaDaResposta()}, traduzindo também os títulos delas.
                """.trimIndent()

                val resultado = model.generateContent(
                    content {
                        image(bitmapFinal)
                        text(prompt)
                    }
                )
                val texto = resultado.text.orEmpty()

                if (texto.isBlank()) {
                    resposta.text = getString(R.string.gemini_no_analysis)
                } else {
                    analiseAtual = texto
                    resposta.setMarkdown(texto)
                    btnSalvar.visibility = View.VISIBLE

                    if (editando) {
                        // atualiza os campos de edição com o que a IA identificou
                        selecionar(spCategoria, Tipo.CATEGORIA.indiceDe(extrairCampo(texto, "Categoria")))
                        selecionar(spCor, Tipo.COR.indiceDe(extrairCampo(texto, "Cor")))
                        selecionar(spEstilo, Tipo.ESTILO.indiceDe(extrairCampo(texto, "Estilo")))
                    }
                }

            } catch (e: Exception) {
                resposta.text = getString(R.string.register_err_analyze, e.message)
            } finally {
                btnAnalisar.isEnabled = true
            }
        }
    }

    // ------------------------------------------------------------------ salvar (novo)

    private fun salvarNova() {
        val uri = imagemSelecionada
        val texto = analiseAtual

        if (uri == null || texto == null) {
            resposta.text = getString(R.string.register_analyze_before_save)
            return
        }

        btnSalvar.isEnabled = false
        resposta.text = getString(R.string.register_saving)

        lifecycleScope.launch {
            try {
                // copia a foto para o armazenamento do app e guarda a URI (String) no banco
                val caminho = withContext(Dispatchers.IO) { copiarFoto(uri) }

                val roupa = Roupa(
                    nome = valorCanonico(Tipo.CATEGORIA, extrairCampo(texto, "Categoria"), "Outros"),
                    cor = valorCanonico(Tipo.COR, extrairCampo(texto, "Cor"), "Outras"),
                    estilo = valorCanonico(Tipo.ESTILO, extrairCampo(texto, "Estilo"), "Outros"),
                    caminhoImagem = caminho,
                    analise = texto
                )

                banco.roupaDao().inserir(roupa)

                resposta.setMarkdown("${getString(R.string.register_saved_msg)}\n\n$texto")
                btnSalvar.visibility = View.GONE

            } catch (e: Exception) {
                resposta.text = getString(R.string.register_err_save, e.message)
            } finally {
                btnSalvar.isEnabled = true
            }
        }
    }

    /** Copia a foto para filesDir/roupas e devolve a URI do arquivo copiado, como String. */
    private fun copiarFoto(uri: Uri): String {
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
                throw Exception(getString(R.string.err_open_image))
            }

            FileOutputStream(arquivo).use { saida ->
                entrada.copyTo(saida)
            }
        }

        return arquivo.paraUriString()
    }

    /** Usa o valor da lista oficial quando a IA acertou; senão guarda o que ela respondeu. */
    private fun valorCanonico(tipo: Tipo, texto: String, padrao: String): String {
        val indice = tipo.indiceDe(texto)
        return if (indice >= 0) tipo.chaves[indice] else texto.ifBlank { padrao }
    }

    private fun extrairCampo(texto: String, campo: String): String {

        val linha = texto.lines().firstOrNull {
            it.contains(campo, ignoreCase = true) && it.contains(":")
        }

        return linha?.substringAfter(":")?.trim()?.trim('*')?.trim()?.trimEnd('.') ?: ""
    }
}
