package com.example.armariovirtual

import android.content.Context


enum class Tipo(val chaves: List<String>, private val arrayRes: Int) {

    CATEGORIA(
        listOf(
            "Camisetas", "Camisas", "Calças", "Bermudas", "Shorts", "Saias", "Vestidos",
            "Casacos", "Jaquetas", "Tênis", "Sapatos", "Acessórios", "Outros"
        ),
        R.array.categoria_rotulos
    ),

    COR(
        listOf(
            "Preto", "Branco", "Cinza", "Vermelho", "Azul", "Verde", "Amarelo", "Rosa",
            "Roxo", "Marrom", "Bege", "Laranja", "Multicolorido", "Outras"
        ),
        R.array.cor_rotulos
    ),

    ESTILO(
        listOf(
            "Casual", "Social", "Esportivo", "Elegante", "Streetwear", "Gótico",
            "Alternativo", "Formal", "Outros"
        ),
        R.array.estilo_rotulos
    ),

    OCASIAO(
        listOf("Faculdade", "Trabalho", "Encontro", "Festa", "Passeio", "Academia"),
        R.array.ocasiao_rotulos
    );

    /** Textos traduzidos para exibir, na mesma ordem de [chaves]. */
    fun rotulos(context: Context): List<String> =
        context.resources.getStringArray(arrayRes).toList()

    /** Texto traduzido de um valor salvo. Se o valor for desconhecido, devolve ele mesmo. */
    fun rotulo(context: Context, chave: String): String {
        val indice = chaves.indexOf(chave)
        val lista = rotulos(context)
        return if (indice in lista.indices) lista[indice] else chave
    }

    /** Posição do valor na lista (ignora maiúsculas/minúsculas), ou -1 se não existir. */
    fun indiceDe(texto: String): Int =
        chaves.indexOfFirst { it.equals(texto.trim(), ignoreCase = true) }
}
