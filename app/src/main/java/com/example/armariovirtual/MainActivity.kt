package com.example.armariovirtual

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

import com.google.firebase.Firebase
import com.google.firebase.initialize
import com.google.firebase.appcheck.appCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        Firebase.initialize(context = this)

        Firebase.appCheck.installAppCheckProviderFactory(
            DebugAppCheckProviderFactory.getInstance()
        )

        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        abrirAoClicar(R.id.btnAdicionarRoupa, AdicionarRoupaActivity::class.java)
        abrirAoClicar(R.id.btnVerArmario, ArmarioActivity::class.java)
        abrirAoClicar(R.id.btnMontarLook, MontarLookActivity::class.java)
        abrirAoClicar(R.id.btnMeusLooks, MeusLooksActivity::class.java)
        abrirAoClicar(R.id.btnLooksOcasion, LooksPorOcasionActivity::class.java)
        abrirAoClicar(R.id.btnAvaliarLook, AvaliarLookActivity::class.java)

        // Mantém o respiro de 20dp do layout somando-o às barras do sistema
        val margem = dp(20)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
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

    private fun abrirAoClicar(idView: Int, destino: Class<*>) {
        findViewById<View>(idView).setOnClickListener {
            startActivity(Intent(this, destino))
        }
    }
}
