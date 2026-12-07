package com.autoplayer.subway

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.autoplayer.subway.capture.CapturaEstado
import com.autoplayer.subway.capture.ScreenCaptureService
import com.autoplayer.subway.controller.ControleEstado
import com.autoplayer.subway.controller.ControleGestosService
import com.autoplayer.subway.controller.Gesto

class MainActivity : Activity() {

    private val codigoPedido = 100
    private val handler = Handler(Looper.getMainLooper())

    private lateinit var textoStatusCaptura: TextView
    private lateinit var textoStatusGestos: TextView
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

        val raiz = ScrollView(this)
        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.setPadding(48, 96, 48, 48)
        raiz.addView(layout)

        criarTexto(layout, "Subway Auto Player - versão 0.3", 20f)

        criarTexto(layout, "\nCAPTURA DE TELA", 16f)
        textoStatusCaptura = criarTexto(layout, "", 16f)
        botaoIniciar = criarBotao(layout, "Iniciar captura") { pedirCaptura() }
        botaoParar = criarBotao(layout, "Parar captura") {
            stopService(Intent(this, ScreenCaptureService::class.java))
        }
        imagemPrevia = ImageView(this)
        layout.addView(
            imagemPrevia,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 500)
        )

        criarTexto(layout, "\nGESTOS (teste)", 16f)
        textoStatusGestos = criarTexto(layout, "", 16f)
        criarBotao(layout, "Abrir configurações de acessibilidade") {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
        criarBotao(layout, "Testar ESQUERDA (em 4s)") {
            ControleGestosService.testarGesto(Gesto.ESQUERDA)
        }
        criarBotao(layout, "Testar DIREITA (em 4s)") {
            ControleGestosService.testarGesto(Gesto.DIREITA)
        }
        criarBotao(layout, "Testar PULAR - deslizar para cima (em 4s)") {
            ControleGestosService.testarGesto(Gesto.PULAR)
        }
        criarBotao(layout, "Testar ABAIXAR - deslizar para baixo (em 4s)") {
            ControleGestosService.testarGesto(Gesto.ABAIXAR)
        }
        criarBotao(layout, "Testar sequência dos 4 gestos (em 5s)") {
            ControleGestosService.testarSequencia()
        }
        criarBotao(layout, "PARAR gestos") {
            ControleGestosService.interromper()
        }

        setContentView(raiz)
        atualizarTela()
    }

    private fun criarTexto(layout: LinearLayout, texto: String, tamanho: Float): TextView {
        val view = TextView(this)
        view.text = texto
        view.textSize = tamanho
        layout.addView(view)
        return view
    }

    private fun criarBotao(layout: LinearLayout, texto: String, acao: () -> Unit): Button {
        val botao = Button(this)
        botao.text = texto
        botao.setOnClickListener { acao() }
        layout.addView(botao)
        return botao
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
            textoStatusCaptura.text = "Autorização negada. Toque em Iniciar captura para tentar de novo."
        }
    }

    private fun atualizarTela() {
        val ativa = CapturaEstado.ativa
        botaoIniciar.isEnabled = !ativa
        botaoParar.isEnabled = ativa

        if (ativa) {
            val conteudo = if (CapturaEstado.conteudoVisivel) "imagem real" else "tela preta"
            textoStatusCaptura.text = "Captura ATIVA\n" +
                "Frames recebidos: ${CapturaEstado.frames}\n" +
                "Tamanho: ${CapturaEstado.largura} x ${CapturaEstado.altura}\n" +
                "Conteúdo: $conteudo"
            imagemPrevia.setImageBitmap(CapturaEstado.miniatura)
        } else {
            textoStatusCaptura.text = "Captura parada"
            imagemPrevia.setImageBitmap(null)
        }

        val servico = if (ControleGestosService.estaAtivo()) "ATIVO" else "DESATIVADO"
        textoStatusGestos.text = "Serviço de gestos: $servico\n" +
            "Estado: ${ControleEstado.estado.name}\n" +
            "Último resultado: ${ControleEstado.ultimoResultado}"
    }
}
