package com.example.armariovirtual

import android.content.Context
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.appbar.MaterialToolbar
import java.util.Locale


fun AppCompatActivity.configurarToolbar() {
    findViewById<MaterialToolbar>(R.id.toolbar)?.setNavigationOnClickListener {
        finish()
    }
}


fun Context.dp(valor: Int): Int =
    (valor * resources.displayMetrics.density).toInt()


fun idiomaDaResposta(): String =
    if (Locale.getDefault().language == "pt") "português do Brasil" else "inglês (English)"
