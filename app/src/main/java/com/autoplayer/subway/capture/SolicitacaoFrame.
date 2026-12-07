package com.autoplayer.subway.capture

import android.graphics.Bitmap
import android.media.Image

object SolicitacaoFrame {

    @Volatile private var pedido: Boolean = false
    @Volatile private var frame: Bitmap? = null

    fun pedir() {
        frame = null
        pedido = true
    }

    fun cancelar() {
        pedido = false
    }

    fun retirar(): Bitmap? {
        val entregue = frame
        frame = null
        return entregue
    }

    fun atender(imagem: Image) {
        if (!pedido) return
        pedido = false
        frame = try {
            converter(imagem)
        } catch (e: Exception) {
            null
        }
    }

    private fun converter(imagem: Image): Bitmap {
        val plano = imagem.planes[0]
        val larguraComPadding = plano.rowStride / plano.pixelStride
        val bruto = Bitmap.createBitmap(larguraComPadding, imagem.height, Bitmap.Config.ARGB_8888)
        bruto.copyPixelsFromBuffer(plano.buffer)
        if (larguraComPadding == imagem.width) return bruto
        val recortado = Bitmap.createBitmap(bruto, 0, 0, imagem.width, imagem.height)
        bruto.recycle()
        return recortado
    }
}
