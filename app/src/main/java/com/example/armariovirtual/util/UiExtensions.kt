package com.example.armariovirtual.util

import com.example.armariovirtual.R

import android.content.Context
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.appbar.MaterialToolbar
import java.util.Locale

/** Faz a seta da toolbar (R.id.toolbar) voltar para a tela anterior. */
fun AppCompatActivity.configurarToolbar() {
    findViewById<MaterialToolbar>(R.id.toolbar)?.setNavigationOnClickListener {
        finish()
    }
}

/** Converte dp em pixels. */
fun Context.dp(valor: Int): Int =
    (valor * resources.displayMetrics.density).toInt()

/** Idioma em que o Gemini deve escrever, de acordo com o idioma do sistema. */
fun idiomaDaResposta(): String =
    if (Locale.getDefault().language == "pt") "português do Brasil" else "inglês (English)"
