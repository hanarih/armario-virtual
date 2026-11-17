package com.example.armariovirtual.util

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

/**
 * O banco guarda a foto como String no formato de URI ("file:///data/.../roupa_1.img").
 * Fotos salvas por versões antigas do app guardavam só o caminho ("/data/.../roupa_1.img");
 * esta função entende os dois formatos e devolve o caminho do arquivo.
 */
fun String.paraCaminhoDeArquivo(): String = Uri.parse(this).path ?: this

/** Converte um arquivo na String de URI que é gravada no banco. */
fun File.paraUriString(): String = Uri.fromFile(this).toString()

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

    /** Bloqueante: chame sempre fora da thread principal. Aceita URI em String ou caminho. */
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

/**
 * Carrega a foto no ImageView em segundo plano. Tamanho em dp (o da área onde ela aparece).
 * Seguro para RecyclerView: se a célula for reaproveitada antes da foto chegar, ela é descartada.
 */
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

/** Reduz a imagem para no máximo [maximo] px no lado maior (usado antes de enviar ao Gemini). */
fun Bitmap.limitarTamanho(maximo: Int = 1024): Bitmap {
    val maior = maxOf(width, height)

    if (maior <= maximo) return this

    val proporcao = maximo.toFloat() / maior

    return Bitmap.createScaledBitmap(
        this,
        (width * proporcao).toInt(),
        (height * proporcao).toInt(),
        true
    )
}
