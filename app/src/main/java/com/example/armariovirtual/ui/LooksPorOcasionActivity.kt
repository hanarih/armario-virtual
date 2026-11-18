package com.example.armariovirtual.ui

import com.example.armariovirtual.databinding.ActivityLooksPorOcasionBinding
import com.example.armariovirtual.R
import com.example.armariovirtual.data.ArmarioDatabase
import com.example.armariovirtual.data.GeminiService
import com.example.armariovirtual.model.Tipo
import com.example.armariovirtual.util.configurarToolbar
import com.example.armariovirtual.util.setMarkdown

import android.os.Bundle
import android.widget.ArrayAdapter
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope

import kotlinx.coroutines.launch

class LooksPorOcasionActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLooksPorOcasionBinding

    private lateinit var banco: ArmarioDatabase

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLooksPorOcasionBinding.inflate(layoutInflater)
        setContentView(binding.root)
        configurarToolbar(binding.toolbar)

        banco = ArmarioDatabase.getInstance(this)

        val btnGerar = binding.btnGerarLookOcasion
        val txtResultado = binding.txtResultadoOcasion

        btnGerar.setOnClickListener {

            val ocasiao = Tipo.OCASIAO.chaves[binding.spOcasion.selectedItemPosition]

            btnGerar.isEnabled = false
            txtResultado.text = getString(R.string.occasion_creating)

            lifecycleScope.launch {
                try {

                    val roupas = banco.roupaDao().listarTodas()

                    val texto = GeminiService.sugerirLookParaOcasiao(ocasiao, roupas)

                    txtResultado.setMarkdown(
                        texto.ifBlank { getString(R.string.gemini_no_suggestion) }
                    )

                } catch (e: Exception) {
                    txtResultado.text = getString(R.string.occasion_err, e.message)
                } finally {
                    btnGerar.isEnabled = true
                }
            }
        }

        val adapter = ArrayAdapter(
            this,
            R.layout.item_spinner,
            Tipo.OCASIAO.rotulos(this)
        )

        adapter.setDropDownViewResource(
            R.layout.item_spinner_dropdown
        )

        binding.spOcasion.adapter = adapter
    }
}
