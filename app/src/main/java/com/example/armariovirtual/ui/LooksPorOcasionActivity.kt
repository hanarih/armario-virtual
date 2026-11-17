package com.example.armariovirtual.ui

import com.example.armariovirtual.R
import com.example.armariovirtual.data.ArmarioDatabase
import com.example.armariovirtual.data.GeminiService
import com.example.armariovirtual.model.Tipo
import com.example.armariovirtual.util.configurarToolbar
import com.example.armariovirtual.util.setMarkdown

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.Spinner
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope

import kotlinx.coroutines.launch

class LooksPorOcasionActivity : AppCompatActivity() {

    private lateinit var spOcasion: Spinner
    private lateinit var banco: ArmarioDatabase

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_looks_por_ocasion)
        configurarToolbar()

        banco = ArmarioDatabase.getInstance(this)

        val btnGerar = findViewById<Button>(R.id.btnGerarLookOcasion)
        val txtResultado = findViewById<TextView>(R.id.txtResultadoOcasion)

        btnGerar.setOnClickListener {

            val ocasiao = Tipo.OCASIAO.chaves[spOcasion.selectedItemPosition]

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

        spOcasion = findViewById(R.id.spOcasion)

        val adapter = ArrayAdapter(
            this,
            R.layout.item_spinner,
            Tipo.OCASIAO.rotulos(this)
        )

        adapter.setDropDownViewResource(
            R.layout.item_spinner_dropdown
        )

        spOcasion.adapter = adapter
    }
}
