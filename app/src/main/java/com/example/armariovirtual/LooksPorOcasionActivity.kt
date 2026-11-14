package com.example.armariovirtual

import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.Spinner
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.room.Room

import com.google.firebase.Firebase
import com.google.firebase.initialize
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend

import kotlinx.coroutines.launch

class LooksPorOcasionActivity : AppCompatActivity() {

    private lateinit var spOcasion: Spinner
    private lateinit var banco: ArmarioDatabase

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_looks_por_ocasion)
        configurarToolbar()

        Firebase.initialize(context = this)

        banco = Room.databaseBuilder(
            applicationContext,
            ArmarioDatabase::class.java,
            "armario_db"
        )
            .addMigrations(
                ArmarioDatabase.MIGRATION_1_2,
                ArmarioDatabase.MIGRATION_2_3
            )
            .build()

        val model = Firebase.ai(
            backend = GenerativeBackend.googleAI()
        ).generativeModel("gemini-3.5-flash-lite")

        val btnGerar = findViewById<Button>(R.id.btnGerarLookOcasion)
        val txtResultado = findViewById<TextView>(R.id.txtResultadoOcasion)

        btnGerar.setOnClickListener {

            val ocasiao = spOcasion.selectedItem.toString()

            btnGerar.isEnabled = false
            txtResultado.text = "Criando seu look..."

            lifecycleScope.launch {
                try {

                    val roupas = banco.roupaDao().listarTodas()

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
""".trimIndent()

                    val resultado = model.generateContent(prompt)

                    txtResultado.setMarkdown(
                        resultado.text ?: "O Gemini não retornou uma sugestão."
                    )

                } catch (e: Exception) {
                    txtResultado.text = "Erro ao gerar look: ${e.message}"
                } finally {
                    btnGerar.isEnabled = true
                }
            }
        }

        spOcasion = findViewById(R.id.spOcasion)

        val ocasioes = arrayOf(
            "Faculdade",
            "Trabalho",
            "Encontro",
            "Festa",
            "Passeio",
            "Academia"
        )

        val adapter = ArrayAdapter(
            this,
            R.layout.item_spinner,
            ocasioes
        )

        adapter.setDropDownViewResource(
            R.layout.item_spinner_dropdown
        )

        spOcasion.adapter = adapter
    }
}