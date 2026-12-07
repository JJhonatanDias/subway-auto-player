package com.autoplayer.subway.vision

object GeometriaFaixas {

    // Calibrada com 5 frames reais (câmera centrada na faixa do meio).
    // Continua NÃO validada até a confirmação visual do usuário.
    val validada: Boolean = false

    const val PONTO_FUGA_X = 0.46f
    const val HORIZONTE_Y = 0.22f
    const val PASSO_FAIXAS = 0.415f

    const val DESLOC_JOGADOR_ESQUERDA = 0.30f
    const val DESLOC_JOGADOR_DIREITA = -0.30f

    private const val Y_REFERENCIA = 0.75f
    private const val CENTRO_ESQUERDA_REF = 0.08f

    // posição de uma linha em y: parte do valor em y=0.75 e converge para o ponto de fuga
    private fun projetar(xRef: Float, y: Float): Float {
        val escala = (y - HORIZONTE_Y) / (Y_REFERENCIA - HORIZONTE_Y)
        return PONTO_FUGA_X + (xRef - PONTO_FUGA_X) * escala
    }

    // fronteira 0..3 (0 = borda esquerda, 3 = borda direita)
    fun fronteiraX(indice: Int, y: Float, deslocamento: Float = 0f): Float {
        val xRef = CENTRO_ESQUERDA_REF + (indice - 0.5f) * PASSO_FAIXAS + deslocamento
        return projetar(xRef, y)
    }

    // centro da faixa 0 (esquerda), 1 (centro) ou 2 (direita)
    fun centroFaixaX(faixa: Int, y: Float, deslocamento: Float = 0f): Float {
        val xRef = CENTRO_ESQUERDA_REF + faixa * PASSO_FAIXAS + deslocamento
        return projetar(xRef, y)
    }

    fun descricao(deslocamento: Float): String {
        return when {
            deslocamento > 0.1f -> "jogador na faixa da ESQUERDA"
            deslocamento < -0.1f -> "jogador na faixa da DIREITA"
            else -> "jogador na faixa do CENTRO"
        }
    }
}
