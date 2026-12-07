package com.autoplayer.subway.vision

object GeometriaFaixas {

    // PROVISÓRIO: valores estimados, ainda NÃO validados com imagens reais do jogo
    val validada: Boolean = false

    const val HORIZONTE_Y = 0.30f
    const val CENTRO_X = 0.50f
    const val LARGURA_BASE = 0.80f
    const val LARGURA_HORIZONTE = 0.18f

    // posição horizontal (fração 0 a 1) da fronteira 0..3 na altura y (fração 0 a 1)
    fun fronteiraX(indice: Int, y: Float): Float {
        val t = ((y - HORIZONTE_Y) / (1f - HORIZONTE_Y)).coerceIn(0f, 1f)
        val largura = LARGURA_HORIZONTE + (LARGURA_BASE - LARGURA_HORIZONTE) * t
        return CENTRO_X - largura / 2f + largura * indice / 3f
    }

    // centro da faixa 0 (esquerda), 1 (centro) ou 2 (direita)
    fun centroFaixaX(faixa: Int, y: Float): Float {
        return (fronteiraX(faixa, y) + fronteiraX(faixa + 1, y)) / 2f
    }
}
