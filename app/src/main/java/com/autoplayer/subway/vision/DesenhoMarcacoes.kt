package com.autoplayer.subway.vision

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint

object DesenhoMarcacoes {

    private const val LARGURA_MAXIMA = 540

    // cópia reduzida (até 540 de largura), sempre independente da imagem original
    fun reduzir(origem: Bitmap): Bitmap {
        val largura = if (origem.width > LARGURA_MAXIMA) LARGURA_MAXIMA else origem.width
        val altura = (origem.height * largura.toFloat() / origem.width).toInt()
        val reduzida = Bitmap.createScaledBitmap(origem, largura, altura, true)
        if (reduzida === origem) {
            return origem.copy(Bitmap.Config.ARGB_8888, false)!!
        }
        return reduzida
    }

    fun desenharReferencia(origem: Bitmap, rotulo: String, deslocamento: Float = 0f): Bitmap {
        val largura = if (origem.width > LARGURA_MAXIMA) LARGURA_MAXIMA else origem.width
        val altura = (origem.height * largura.toFloat() / origem.width).toInt()
        val reduzida = Bitmap.createScaledBitmap(origem, largura, altura, true)
        val saida = reduzida.copy(Bitmap.Config.ARGB_8888, true)

        val canvas = Canvas(saida)
        val w = saida.width.toFloat()
        val h = saida.height.toFloat()
        val espessura = w / 180f
        val horizonte = GeometriaFaixas.HORIZONTE_Y
        val topo = horizonte + 0.04f

        val linha = Paint(Paint.ANTI_ALIAS_FLAG)
        linha.style = Paint.Style.STROKE
        linha.strokeWidth = espessura

        // grade de referência (25%, 50%, 75% da altura e centro)
        linha.color = Color.argb(140, 255, 255, 255)
        for (fracao in listOf(0.25f, 0.5f, 0.75f)) {
            canvas.drawLine(0f, h * fracao, w, h * fracao, linha)
        }
        canvas.drawLine(w * 0.5f, 0f, w * 0.5f, h, linha)

        // linha do horizonte
        linha.color = Color.CYAN
        canvas.drawLine(0f, h * horizonte, w, h * horizonte, linha)

        // fronteiras das três faixas
        linha.color = Color.MAGENTA
        linha.strokeWidth = espessura * 1.5f
        for (i in 0..3) {
            canvas.drawLine(
                GeometriaFaixas.fronteiraX(i, 1f, deslocamento) * w,
                h,
                GeometriaFaixas.fronteiraX(i, topo, deslocamento) * w,
                h * topo,
                linha
            )
        }

        // centro de cada faixa (linha fina amarela)
        linha.color = Color.YELLOW
        linha.strokeWidth = espessura * 0.6f
        for (faixa in 0..2) {
            canvas.drawLine(
                GeometriaFaixas.centroFaixaX(faixa, 1f, deslocamento) * w,
                h,
                GeometriaFaixas.centroFaixaX(faixa, topo, deslocamento) * w,
                h * topo,
                linha
            )
        }

        // letras das faixas
        val texto = Paint(Paint.ANTI_ALIAS_FLAG)
        texto.color = Color.WHITE
        texto.isFakeBoldText = true
        texto.setShadowLayer(4f, 0f, 0f, Color.BLACK)
        texto.textAlign = Paint.Align.CENTER
        texto.textSize = w / 14f
        val nomes = listOf("E", "C", "D")
        for (faixa in 0..2) {
            val x = GeometriaFaixas.centroFaixaX(faixa, 0.6f, deslocamento)
            if (x > 0.04f && x < 0.96f) {
                canvas.drawText(nomes[faixa], x * w, h * 0.6f, texto)
            }
        }

        // rótulos da grade
        texto.textAlign = Paint.Align.LEFT
        texto.textSize = w / 28f
        canvas.drawText("y=0.25", 4f, h * 0.25f + 22f, texto)
        canvas.drawText("y=0.50", 4f, h * 0.50f - 4f, texto)
        canvas.drawText("y=0.75", 4f, h * 0.75f - 4f, texto)
        canvas.drawText("horizonte y=0.22", 4f, h * horizonte - 4f, texto)

        // faixa de aviso no topo (aceita várias linhas separadas por quebra de linha)
        val trechos = rotulo.split("\n")
        val fundo = Paint()
        fundo.color = Color.argb(190, 0, 0, 0)
        canvas.drawRect(0f, 0f, w, h * (0.015f + 0.025f * trechos.size), fundo)
        texto.textAlign = Paint.Align.CENTER
        texto.color = Color.rgb(255, 100, 100)
        for ((indice, trecho) in trechos.withIndex()) {
            canvas.drawText(trecho, w / 2f, h * (0.028f + 0.025f * indice), texto)
        }

        return saida
    }
}
