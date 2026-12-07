package com.autoplayer.subway.controller

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityService.GestureResultCallback
import android.accessibilityservice.GestureDescription
import android.content.Context
import android.content.Intent
import android.graphics.Path
import android.os.Handler
import android.os.Looper
import android.util.DisplayMetrics
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import com.autoplayer.subway.config.EstadoAutomacao

enum class Gesto(val nome: String) {
    ESQUERDA("Esquerda"),
    DIREITA("Direita"),
    PULAR("Pular"),
    ABAIXAR("Abaixar")
}

object ControleEstado {
    @Volatile var estado: EstadoAutomacao = EstadoAutomacao.PARADO
    @Volatile var ultimoResultado: String = "Nenhum gesto executado ainda"
    @Volatile var gestosOk: Int = 0
}

class ControleGestosService : AccessibilityService() {

    companion object {
        private const val ERRO_DESABILITADO =
            "ERRO: serviço de acessibilidade desativado. Ative em Acessibilidade."

        @Volatile
        private var instancia: ControleGestosService? = null

        fun estaAtivo(): Boolean = instancia != null

        fun testarGesto(gesto: Gesto) {
            val servico = instancia
            if (servico == null) {
                ControleEstado.ultimoResultado = ERRO_DESABILITADO
                return
            }
            servico.agendar(listOf(gesto), 4000L, 0L)
        }

        fun testarSequencia() {
            val servico = instancia
            if (servico == null) {
                ControleEstado.ultimoResultado = ERRO_DESABILITADO
                return
            }
            servico.agendar(Gesto.values().toList(), 5000L, 3000L)
        }

        fun interromper() {
            val servico = instancia
            if (servico == null) {
                ControleEstado.ultimoResultado = ERRO_DESABILITADO
                return
            }
            servico.interromperAgendados()
        }
    }

    private val handler = Handler(Looper.getMainLooper())

    override fun onServiceConnected() {
        super.onServiceConnected()
        instancia = this
        ControleEstado.estado = EstadoAutomacao.PARADO
        ControleEstado.ultimoResultado = "Serviço conectado"
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // não usamos eventos
    }

    override fun onInterrupt() {
        handler.removeCallbacksAndMessages(null)
        ControleEstado.estado = EstadoAutomacao.PARADO
    }

    override fun onUnbind(intent: Intent?): Boolean {
        handler.removeCallbacksAndMessages(null)
        ControleEstado.estado = EstadoAutomacao.PARADO
        instancia = null
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        instancia = null
        super.onDestroy()
    }

    private fun agendar(gestos: List<Gesto>, atrasoInicial: Long, intervalo: Long) {
        handler.removeCallbacksAndMessages(null)
        ControleEstado.estado = EstadoAutomacao.PLAY
        ControleEstado.ultimoResultado =
            "Aguardando ${atrasoInicial / 1000}s. Volte para a tela inicial."

        gestos.forEachIndexed { indice, gesto ->
            val momento = atrasoInicial + indice * intervalo
            handler.postDelayed({
                executarGesto(gesto)
                if (indice == gestos.size - 1) {
                    ControleEstado.estado = EstadoAutomacao.PARADO
                }
            }, momento)
        }
    }

    private fun interromperAgendados() {
        handler.removeCallbacksAndMessages(null)
        ControleEstado.estado = EstadoAutomacao.PARADO
        ControleEstado.ultimoResultado = "Gestos interrompidos pelo usuário"
    }

    @Suppress("DEPRECATION")
    private fun executarGesto(gesto: Gesto) {
        val metricas = DisplayMetrics()
        val janela = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        janela.defaultDisplay.getRealMetrics(metricas)
        val largura = metricas.widthPixels.toFloat()
        val altura = metricas.heightPixels.toFloat()

        val caminho = Path()
        when (gesto) {
            Gesto.ESQUERDA -> {
                caminho.moveTo(largura * 0.7f, altura * 0.5f)
                caminho.lineTo(largura * 0.3f, altura * 0.5f)
            }
            Gesto.DIREITA -> {
                caminho.moveTo(largura * 0.3f, altura * 0.5f)
                caminho.lineTo(largura * 0.7f, altura * 0.5f)
            }
            Gesto.PULAR -> {
                caminho.moveTo(largura * 0.5f, altura * 0.65f)
                caminho.lineTo(largura * 0.5f, altura * 0.35f)
            }
            Gesto.ABAIXAR -> {
                caminho.moveTo(largura * 0.5f, altura * 0.35f)
                caminho.lineTo(largura * 0.5f, altura * 0.65f)
            }
        }

        val traco = GestureDescription.StrokeDescription(caminho, 0L, 80L)
        val descricao = GestureDescription.Builder().addStroke(traco).build()

        ControleEstado.ultimoResultado = "Enviando ${gesto.nome}..."
        val aceito = dispatchGesture(descricao, object : GestureResultCallback() {
            override fun onCompleted(gestureDescription: GestureDescription?) {
                ControleEstado.gestosOk = ControleEstado.gestosOk + 1
                ControleEstado.ultimoResultado =
                    "OK: ${gesto.nome} executado (total ${ControleEstado.gestosOk})"
            }

            override fun onCancelled(gestureDescription: GestureDescription?) {
                ControleEstado.ultimoResultado =
                    "ERRO: ${gesto.nome} foi cancelado pelo Android"
            }
        }, null)

        if (!aceito) {
            ControleEstado.ultimoResultado = "ERRO: o Android recusou o gesto ${gesto.nome}"
        }
    }
}
