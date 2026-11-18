package com.example.armariovirtual.ui

import com.example.armariovirtual.databinding.ActivityMainBinding
import com.example.armariovirtual.util.dp

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

/**
 * Tela inicial: apenas o painel de navegação.
 * O cadastro/edição de roupas fica em CadastroActivity.
 * O Firebase (Gemini + App Check) é inicializado em ArmarioApp.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        abrirAoClicar(binding.btnAdicionarRoupa, CadastroActivity::class.java)
        abrirAoClicar(binding.btnVerArmario, ArmarioActivity::class.java)
        abrirAoClicar(binding.btnMontarLook, MontarLookActivity::class.java)
        abrirAoClicar(binding.btnMeusLooks, MeusLooksActivity::class.java)
        abrirAoClicar(binding.btnLooksOcasion, LooksPorOcasionActivity::class.java)
        abrirAoClicar(binding.btnAvaliarLook, AvaliarLookActivity::class.java)

        // Mantém o respiro de 20dp do layout somando-o às barras do sistema
        val margem = dp(20)
        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(
                systemBars.left + margem,
                systemBars.top + margem,
                systemBars.right + margem,
                systemBars.bottom + margem
            )
            insets
        }
    }

    private fun abrirAoClicar(vista: View, destino: Class<*>) {
        vista.setOnClickListener {
            startActivity(Intent(this, destino))
        }
    }
}
