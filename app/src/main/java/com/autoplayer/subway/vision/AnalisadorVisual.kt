package com.autoplayer.subway.vision

import android.graphics.Bitmap

class ResultadoEtapaA(val imagemMarcada: Bitmap, val resumo: String)

object PreparoImagem {

    const val LARGURA_PADRAO = 270

    // largura fixa de 270; a altura mantém a proporção original
    fun normalizar(origem: Bitmap): Bitmap {
        val altura = (origem.height * LARGURA_PADRAO.toFloat() / origem.width).toInt()
        return Bitmap.createScaledBitmap(origem, LARGURA_PADRAO, altura, true)
    }
}

object AnalisadorVisual {

    fun analisarEtapaA(origem: Bitmap): ResultadoEtapaA {
        val normalizada = PreparoImagem.normalizar(origem)
        val tamanhoNormalizado = "${normalizada.width} x ${normalizada.height}"
        if (normalizada !== origem) normalizada.recycle()

        val situacaoGeometria = if (GeometriaFaixas.validada) {
            "validada"
        } else {
            "PROVISÓRIA - NÃO VALIDADA"
        }
        val rotulo = "FAIXAS: " + situacaoGeometria
        val marcada = DesenhoMarcacoes.desenharReferencia(origem, rotulo)

        val resumo = "Original: ${origem.width} x ${origem.height}\n" +
            "Normalizada: $tamanhoNormalizado\n" +
            "Geometria das faixas: $situacaoGeometria"
        return ResultadoEtapaA(marcada, resumo)
    }
}
