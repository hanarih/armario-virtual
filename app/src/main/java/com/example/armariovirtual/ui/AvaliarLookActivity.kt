package com.example.armariovirtual.ui

import com.example.armariovirtual.R
import com.example.armariovirtual.data.GeminiService
import com.example.armariovirtual.util.configurarToolbar
import com.example.armariovirtual.util.limitarTamanho
import com.example.armariovirtual.util.setMarkdown

import android.os.Bundle
import android.net.Uri
import android.widget.ImageView
import android.widget.Button
import android.widget.TextView
import android.graphics.BitmapFactory
import java.io.File
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope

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

                    val texto = GeminiService.avaliarLookCompleto(bitmap.limitarTamanho())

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
