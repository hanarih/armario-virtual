package com.example.armariovirtual

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import android.widget.ImageView
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Carregamento de fotos do armário sem travar a rolagem:
 *  - decodifica já reduzida (inSampleSize) em vez do tamanho original da câmera;
 *  - decodifica em segundo plano (Dispatchers.IO);
 *  - guarda em cache, então voltar para a tela ou filtrar é instantâneo.
 */
object Imagens {

    private val cache = object : LruCache<String, Bitmap>(
        (Runtime.getRuntime().maxMemory() / 1024 / 8).toInt()   // 1/8 da memória, em KB
    ) {
        override fun sizeOf(chave: String, bitmap: Bitmap): Int = bitmap.byteCount / 1024
    }

    /** Bloqueante: chame sempre fora da thread principal. */
    fun decodificar(caminho: String, larguraPx: Int, alturaPx: Int): Bitmap? {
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

/** Carrega a foto no ImageView em segundo plano. Tamanho em dp (o da área onde ela aparece). */
fun ImageView.carregarImagem(
    dono: LifecycleOwner,
    caminho: String,
    larguraDp: Int,
    alturaDp: Int
) {
    val larguraPx = context.dp(larguraDp)
    val alturaPx = context.dp(alturaDp)

    dono.lifecycleScope.launch {
        val bitmap = withContext(Dispatchers.IO) {
            Imagens.decodificar(caminho, larguraPx, alturaPx)
        }

        if (bitmap != null) setImageBitmap(bitmap)
    }
}
