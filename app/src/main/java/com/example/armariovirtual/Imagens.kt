package com.example.armariovirtual

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
import android.widget.ImageView
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

fun String.paraCaminhoDeArquivo(): String = Uri.parse(this).path ?: this


fun File.paraUriString(): String = Uri.fromFile(this).toString()

object Imagens {

    private val cache = object : LruCache<String, Bitmap>(
        (Runtime.getRuntime().maxMemory() / 1024 / 8).toInt()   // 1/8 da memória, em KB
    ) {
        override fun sizeOf(chave: String, bitmap: Bitmap): Int = bitmap.byteCount / 1024
    }


    fun decodificar(uriOuCaminho: String, larguraPx: Int, alturaPx: Int): Bitmap? {
        val caminho = uriOuCaminho.paraCaminhoDeArquivo()
        val chave = "$caminho|$larguraPx|$alturaPx"
        cache.get(chave)?.let { return it }

        if (!File(caminho).exists()) return null

        val limites = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(caminho, limites)

        var amostra = 1
        while (limites.outWidth / (amostra * 2) >= larguraPx &&
            limites.outHeight / (amostra * 2) >= alturaPx
        ) {
            amostra *= 2
        }

        val opcoes = BitmapFactory.Options().apply { inSampleSize = amostra }
        val bitmap = BitmapFactory.decodeFile(caminho, opcoes)

        if (bitmap != null) cache.put(chave, bitmap)
        return bitmap
    }
}


fun ImageView.carregarImagem(
    dono: LifecycleOwner,
    uriOuCaminho: String,
    larguraDp: Int,
    alturaDp: Int
) {
    val larguraPx = context.dp(larguraDp)
    val alturaPx = context.dp(alturaDp)

    tag = uriOuCaminho
    setImageDrawable(null)

    dono.lifecycleScope.launch {
        val bitmap = withContext(Dispatchers.IO) {
            Imagens.decodificar(uriOuCaminho, larguraPx, alturaPx)
        }

        if (bitmap != null && tag == uriOuCaminho) setImageBitmap(bitmap)
    }
}
