package com.example.armariovirtual

import android.content.Context
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.appbar.MaterialToolbar

/** Faz a seta da toolbar (R.id.toolbar) voltar para a tela anterior. */
fun AppCompatActivity.configurarToolbar() {
    findViewById<MaterialToolbar>(R.id.toolbar)?.setNavigationOnClickListener {
        finish()
    }
}

/** Converte dp em pixels. */
fun Context.dp(valor: Int): Int =
    (valor * resources.displayMetrics.density).toInt()
