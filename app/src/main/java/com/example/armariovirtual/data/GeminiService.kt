package com.example.armariovirtual.data

import com.example.armariovirtual.model.Roupa
import com.example.armariovirtual.model.Tipo
import com.example.armariovirtual.util.idiomaDaResposta

import android.graphics.Bitmap
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.content

object GeminiService {

    private const val MODELO = "gemini-3.5-flash-lite"

    private val modelo by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(MODELO)
    }

    /** Classifica uma peça*/
    suspend fun classificarRoupa(foto: Bitmap): String {
        val prompt = """
            Analise a roupa da imagem e classifique usando as opções abaixo.

            Responda obrigatoriamente neste formato:

            Categoria: [uma opção da lista]
            Cor: [uma opção da lista]
            Estilo: [uma opção da lista]

            CATEGORIAS:
            ${Tipo.CATEGORIA.chaves.joinToString(", ")}.

            CORES:
            ${Tipo.COR.chaves.joinToString(", ")}.

            ESTILOS:
            ${Tipo.ESTILO.chaves.joinToString(", ")}.

            Escolha somente uma opção de cada lista.
            Não invente novas categorias, cores ou estilos.
            Escreva as três linhas de classificação exatamente como acima, em português.

            Depois da classificação, apresente também:

            Sugestões de combinações:
            [sugestões de roupas que combinam]

            Acessórios:
            [acessórios que combinam com a peça]

            O que pode melhorar:
            [sugestões para melhorar o visual]

            Escreva essas três seções finais em ${idiomaDaResposta()}, traduzindo também os títulos delas.
        """.trimIndent()

        return modelo.generateContent(
            content {
                image(foto)
                text(prompt)
            }
        ).text.orEmpty()
    }

    /** Avalia várias peças do armário*/
    suspend fun avaliarCombinacao(fotos: List<Bitmap>): String {
        val prompt = """
            Você é um consultor de moda.

            Analise todas as peças de roupa enviadas nas imagens
            como se fossem partes de um único look.

            Avalie os seguintes pontos:

            1. Harmonia das cores.
            2. Combinação entre as peças.
            3. Coerência dos estilos.
            4. Se as peças combinam entre si.
            5. Sugestões de acessórios.
            6. O que poderia melhorar no visual.

            Organize sua resposta neste formato:

            AVALIAÇÃO DO LOOK:
            [avaliação geral]

            HARMONIA DAS CORES:
            [análise das cores]

            COMBINAÇÃO DAS PEÇAS:
            [análise da combinação]

            PONTOS POSITIVOS:
            [o que ficou bom]

            O QUE PODE MELHORAR:
            [sugestões de melhoria]

            ACESSÓRIOS RECOMENDADOS:
            [sugestões de acessórios]

            NOTA DO LOOK:
            [nota de 0 a 10 e justificativa]

            Seja sincero, detalhado e construtivo.
            Não invente características que não aparecem nas fotos.
            Responda em ${idiomaDaResposta()}, traduzindo também os títulos das seções.
        """.trimIndent()

        return modelo.generateContent(
            content {
                fotos.forEach { image(it) }
                text(prompt)
            }
        ).text.orEmpty()
    }

    /** Monta um look para a ocasião*/
    suspend fun sugerirLookParaOcasiao(ocasiao: String, roupas: List<Roupa>): String {
        val listaRoupas = if (roupas.isEmpty()) {
            "O usuário ainda não possui roupas cadastradas."
        } else {
            roupas.joinToString("\n") {
                "ID: ${it.id} | Peça: ${it.nome} | Cor: ${it.cor} | Estilo: ${it.estilo}"
            }
        }

        val prompt = """
            Você é um consultor de moda especializado em montar looks.

            O usuário escolheu a seguinte ocasião: $ocasiao.

            Roupas cadastradas no armário:
            $listaRoupas

            Sua tarefa é criar uma combinação bonita, coerente e adequada
            para essa ocasião.

            REGRAS IMPORTANTES:

            1. Crie primeiro um look ideal, considerando a ocasião.
            2. Analise individualmente as roupas do armário.
            3. Selecione SOMENTE as peças que realmente combinam entre si
               e com o look proposto.
            4. Não tente utilizar todas as roupas disponíveis.
            5. Não inclua peças incompatíveis apenas para aumentar a quantidade.
            6. Se nenhuma peça combinar, informe isso claramente.
            7. Nunca invente roupas que o usuário possui.
            8. Não mostre IDs. Utilize apenas o nome e a cor das peças.
            9. Diferencie claramente roupas existentes de sugestões de compra.

            Organize a resposta neste formato:

            LOOK IDEAL
            Descreva a combinação completa que você recomenda.

            PEÇAS DO MEU ARMÁRIO QUE COMBINAM
            Mostre somente as peças selecionadas.
            Explique brevemente por que cada uma combina.

            O QUE ESTÁ FALTANDO
            Mostre apenas as peças necessárias para completar o look
            que não foram encontradas no armário.

            DICA DE ESTILO
            Dê uma dica para melhorar o visual.

            Seja objetivo, evite repetir informações e priorize a qualidade
            da combinação em vez da quantidade de peças.
            Responda em ${idiomaDaResposta()}, traduzindo também os títulos das seções.
        """.trimIndent()

        return modelo.generateContent(prompt).text.orEmpty()
    }

    /** Avalia o visual completo*/
    suspend fun avaliarLookCompleto(foto: Bitmap): String {
        val prompt = """
            Você é um consultor de moda especializado em avaliar looks.

            Analise o visual completo apresentado na imagem.

            Organize sua resposta obrigatoriamente nestas seis seções,
            utilizando exatamente os títulos abaixo:

            ESTILO IDENTIFICADO
            Identifique o estilo predominante do visual e explique
            se as peças mantêm uma identidade coerente.

            HARMONIA DAS CORES
            Analise se as cores das peças combinam entre si.

            COMBINAÇÃO DAS PEÇAS
            Avalie se as roupas funcionam bem juntas.

            PONTOS POSITIVOS
            Destaque os aspectos que funcionaram bem no visual.

            O QUE PODE MELHORAR
            Apresente sugestões práticas para melhorar o look,
            sem desconsiderar a proposta original.

            ACESSÓRIOS RECOMENDADOS
            Sugira acessórios que poderiam complementar o visual.

            NOTA DO LOOK:
            [nota de 0 a 10 e justificativa]

            REGRAS:
            - Explique cada avaliação de maneira clara.
            - Seja sincero, construtivo e específico.
            - Não invente detalhes que não consiga identificar.
            - Não considere que existe apenas uma maneira correta
              de se vestir.
            - Não misture as informações entre as seções.
            - Não escreva tudo em um único parágrafo.
            - Responda em ${idiomaDaResposta()}, traduzindo também os títulos das seções.
        """.trimIndent()

        return modelo.generateContent(
            content {
                image(foto)
                text(prompt)
            }
        ).text.orEmpty()
    }
}
