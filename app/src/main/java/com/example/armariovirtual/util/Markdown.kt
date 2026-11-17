package com.example.armariovirtual.util

import com.example.armariovirtual.R

import android.graphics.Typeface
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import android.widget.TextView
import androidx.core.content.ContextCompat

// "## Título", "* item", "**negrito**", "*itálico*" e títulos em MAIÚSCULAS ("LOOK IDEAL:")
private val REGEX_CABECALHO = Regex("^\\s*#{1,6}\\s*(.*)$")
private val REGEX_MARCADOR = Regex("^(\\s*)[*\\-+•]\\s+(.*)$")
private val REGEX_TITULO = Regex("^[A-ZÀ-ÖØ-Ý0-9][A-ZÀ-ÖØ-Ý0-9 ,/()&\\-]{3,}:?$")
private val REGEX_INLINE = Regex("\\*\\*(.+?)\\*\\*|\\*(\\S(?:.*?\\S)?)\\*")

/**
 * Converte o Markdown devolvido pelo Gemini em texto formatado do Android
 * (negrito, itálico, títulos coloridos e marcadores), sem mostrar os "*" e "#".
 */
fun formatarMarkdown(texto: String, corTitulo: Int): CharSequence {
    val sb = SpannableStringBuilder()
    var ultimaVazia = true

    for (linhaBruta in texto.replace("\r\n", "\n").replace("`", "").lines()) {
        val linha = linhaBruta.trimEnd()

        if (linha.isBlank()) {
            if (!ultimaVazia) {
                sb.append("\n")
                ultimaVazia = true
            }
            continue
        }
        ultimaVazia = false

        val limpa = linha.trim().replace("**", "").trimStart('#', ' ').trim()
        val ehTitulo = REGEX_CABECALHO.matches(linha) || REGEX_TITULO.matches(limpa)

        if (ehTitulo) {
            if (sb.isNotEmpty() && !sb.endsWith("\n\n")) sb.append("\n")

            val inicio = sb.length
            sb.append(limpa)
            sb.setSpan(StyleSpan(Typeface.BOLD), inicio, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            sb.setSpan(RelativeSizeSpan(1.12f), inicio, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            sb.setSpan(ForegroundColorSpan(corTitulo), inicio, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        } else {
            val marcador = REGEX_MARCADOR.find(linha)

            if (marcador != null) {
                val nivel = marcador.groupValues[1].length / 2
                sb.append("    ".repeat(nivel))
                sb.append(if (nivel == 0) "•  " else "◦  ")
                adicionarComEstilo(sb, marcador.groupValues[2])
            } else {
                adicionarComEstilo(sb, linha.trim())
            }
        }

        sb.append("\n")
    }

    while (sb.isNotEmpty() && sb[sb.length - 1] == '\n') {
        sb.delete(sb.length - 1, sb.length)
    }

    return sb
}

private fun adicionarComEstilo(sb: SpannableStringBuilder, texto: String) {
    var posicao = 0

    for (m in REGEX_INLINE.findAll(texto)) {
        sb.append(texto.substring(posicao, m.range.first))

        val inicio = sb.length
        val negrito = m.groups[1]?.value

        if (negrito != null) {
            sb.append(negrito)
            sb.setSpan(StyleSpan(Typeface.BOLD), inicio, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        } else {
            sb.append(m.groups[2]!!.value)
            sb.setSpan(StyleSpan(Typeface.ITALIC), inicio, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }

        posicao = m.range.last + 1
    }

    sb.append(texto.substring(posicao))
}

/** Mostra o texto do Gemini já formatado, com títulos na cor de destaque do tema. */
fun TextView.setMarkdown(texto: String) {
    text = formatarMarkdown(texto, ContextCompat.getColor(context, R.color.app_accent))
}
