package com.example.armariovirtual.ui

import com.example.armariovirtual.databinding.ActivityAvaliarLookBinding
import com.example.armariovirtual.R
import com.example.armariovirtual.data.GeminiService
import com.example.armariovirtual.util.configurarToolbar
import com.example.armariovirtual.util.limitarTamanho
import com.example.armariovirtual.util.setMarkdown

import android.os.Bundle
import android.net.Uri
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

    private lateinit var binding: ActivityAvaliarLookBinding

    private var imagemSelecionada: Uri? = null
    private var fotoCameraUri: Uri? = null

    private val tirarFoto = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { sucesso ->

        if (sucesso) {
            val uri = fotoCameraUri

            if (uri != null) {
                imagemSelecionada = uri
                binding.imgLookCompleto.setImageURI(uri)
                binding.txtResultadoAvaliacao.text =
                    getString(R.string.rate_photo_taken)
            }
        } else {
            binding.txtResultadoAvaliacao.text = getString(R.string.photo_not_taken)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAvaliarLookBinding.inflate(layoutInflater)
        setContentView(binding.root)
        configurarToolbar(binding.toolbar)

        val btnAnalisar = binding.btnAnalisarLook

        val selecionarFoto = registerForActivityResult(
            ActivityResultContracts.GetContent()
        ) { uri ->

            if (uri != null) {
                imagemSelecionada = uri
                binding.imgLookCompleto.setImageURI(uri)
                binding.txtResultadoAvaliacao.text =
                    getString(R.string.rate_photo_selected)
            }
        }

        binding.btnEscolherFotoLook.setOnClickListener {
            selecionarFoto.launch("image/*")
        }

        binding.btnTirarFotoLook.setOnClickListener {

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
                binding.txtResultadoAvaliacao.text =
                    getString(R.string.err_open_camera, e.message)
            }
        }

        btnAnalisar.setOnClickListener {

            val uri = imagemSelecionada

            if (uri == null) {
                binding.txtResultadoAvaliacao.text =
                    getString(R.string.rate_choose_first)
                return@setOnClickListener
            }

            btnAnalisar.isEnabled = false
            binding.txtResultadoAvaliacao.text = getString(R.string.analyzing_look)

            lifecycleScope.launch {
                try {

                    val bitmap = withContext(Dispatchers.IO) {
                        contentResolver.openInputStream(uri)?.use {
                            BitmapFactory.decodeStream(it)
                        }
                    } ?: throw Exception(getString(R.string.err_open_image))

                    val texto = GeminiService.avaliarLookCompleto(bitmap.limitarTamanho())

                    if (texto.isNullOrBlank()) {
                        binding.txtResultadoAvaliacao.text =
                            getString(R.string.gemini_no_evaluation)
                    } else {
                        binding.txtResultadoAvaliacao.setMarkdown(texto)
                    }

                } catch (e: Exception) {
                    binding.txtResultadoAvaliacao.text =
                        getString(R.string.rate_err, e.message)
                } finally {
                    btnAnalisar.isEnabled = true
                }
            }
        }
    }
}
