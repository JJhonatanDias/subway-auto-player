package com.autoplayer.subway.vision

import android.graphics.Bitmap

class ResultadoEtapaA(
    val imagemMarcada: Bitmap,
    val resumo: String,
    val baseReduzida: Bitmap
)

object PreparoImagem {

    const val LARGURA_PADRAO = 270

    // largura fixa de 270; a altura mantém a proporção original
    fun normalizar(origem: Bitmap): Bitmap {
        val altura = (origem.height * LARGURA_PADRAO.toFloat() / origem.width).toInt()
        return Bitmap.createScaledBitmap(origem, LARGURA_PADRAO, altura, true)
    }
}

object AnalisadorVisual {

    fun rotulo(deslocamento: Float): String {
        val situacao = if (GeometriaFaixas.validada) {
            "FAIXAS: VALIDADAS"
        } else {
            "FAIXAS: CALIBRADAS - AGUARDA SUA CONFIRMAÇÃO"
        }
        return situacao + "\nCâmera: " + GeometriaFaixas.descricao(deslocamento)
    }

    fun redesenhar(base: Bitmap, deslocamento: Float): Bitmap {
        return DesenhoMarcacoes.desenharReferencia(base, rotulo(deslocamento), deslocamento)
    }

    fun analisarEtapaA(origem: Bitmap, deslocamento: Float = 0f): ResultadoEtapaA {
        val normalizada = PreparoImagem.normalizar(origem)
        val tamanhoNormalizado = "${normalizada.width} x ${normalizada.height}"
        if (normalizada !== origem) normalizada.recycle()

        val base = DesenhoMarcacoes.reduzir(origem)
        val marcada = redesenhar(base, deslocamento)

        val situacaoGeometria = if (GeometriaFaixas.validada) {
            "validada"
        } else {
            "calibrada, aguardando sua confirmação"
        }
        val resumo = "Original: ${origem.width} x ${origem.height}\n" +
            "Normalizada: $tamanhoNormalizado\n" +
            "Geometria das faixas: $situacaoGeometria"
        return ResultadoEtapaA(marcada, resumo, base)
    }
}
