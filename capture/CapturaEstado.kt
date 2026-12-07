package com.autoplayer.subway.capture

import android.graphics.Bitmap

object CapturaEstado {
    @Volatile var ativa: Boolean = false
    @Volatile var frames: Long = 0
    @Volatile var largura: Int = 0
    @Volatile var altura: Int = 0
    @Volatile var conteudoVisivel: Boolean = false
    @Volatile var miniatura: Bitmap? = null

    fun iniciar() {
        frames = 0
        largura = 0
        altura = 0
        conteudoVisivel = false
        miniatura = null
        ativa = true
    }

    fun registrarFrame(larguraFrame: Int, alturaFrame: Int) {
        largura = larguraFrame
        altura = alturaFrame
        frames = frames + 1
    }

    fun encerrar() {
        ativa = false
    }
}
