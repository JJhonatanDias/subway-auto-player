package com.autoplayer.subway

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.autoplayer.subway.capture.CapturaEstado
import com.autoplayer.subway.capture.ScreenCaptureService

class MainActivity : Activity() {

    private val codigoPedido = 100
    private val handler = Handler(Looper.getMainLooper())

    private lateinit var textoStatus: TextView
    private lateinit var botaoIniciar: Button
    private lateinit var botaoParar: Button
    private lateinit var imagemPrevia: ImageView

    private val atualizador = object : Runnable {
        override fun run() {
            atualizarTela()
            handler.postDelayed(this, 500)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.setPadding(48, 96, 48, 48)

        val titulo = TextView(this)
        titulo.text = "Subway Auto Player - versão 0.2"
        titulo.textSize = 20f
        layout.addView(titulo)

        textoStatus = TextView(this)
        textoStatus.textSize = 16f
        textoStatus.setPadding(0, 32, 0, 32)
        layout.addView(textoStatus)

        botaoIniciar = Button(this)
        botaoIniciar.text = "Iniciar captura"
        botaoIniciar.setOnClickListener { pedirCaptura() }
        layout.addView(botaoIniciar)

        botaoParar = Button(this)
        botaoParar.text = "Parar captura"
        botaoParar.setOnClickListener {
            stopService(Intent(this, ScreenCaptureService::class.java))
        }
        layout.addView(botaoParar)

        imagemPrevia = ImageView(this)
        layout.addView(
            imagemPrevia,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )

        setContentView(layout)
        atualizarTela()
    }

    override fun onResume() {
        super.onResume()
        handler.post(atualizador)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(atualizador)
    }

    private fun pedirCaptura() {
        val gerente = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        startActivityForResult(gerente.createScreenCaptureIntent(), codigoPedido)
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != codigoPedido) return

        if (resultCode == RESULT_OK && data != null) {
            val intent = Intent(this, ScreenCaptureService::class.java)
            intent.putExtra(ScreenCaptureService.EXTRA_CODIGO, resultCode)
            intent.putExtra(ScreenCaptureService.EXTRA_DADOS, data)
            startForegroundService(intent)
        } else {
            textoStatus.text = "Autorização negada. Toque em Iniciar captura para tentar de novo."
        }
    }

    private fun atualizarTela() {
        val ativa = CapturaEstado.ativa
        botaoIniciar.isEnabled = !ativa
        botaoParar.isEnabled = ativa

        if (ativa) {
            val conteudo = if (CapturaEstado.conteudoVisivel) "imagem real" else "tela preta"
            textoStatus.text = "Captura ATIVA\n" +
                "Frames recebidos: ${CapturaEstado.frames}\n" +
                "Tamanho: ${CapturaEstado.largura} x ${CapturaEstado.altura}\n" +
                "Conteúdo: $conteudo"
            imagemPrevia.setImageBitmap(CapturaEstado.miniatura)
        } else {
            textoStatus.text = "Captura parada"
            imagemPrevia.setImageBitmap(null)
        }
    }
}
