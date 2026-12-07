package com.autoplayer.subway.vision

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object GaleriaImagens {

    private const val PASTA = "SubwayAutoPlayer"

    // devolve o nome do arquivo salvo, ou null se falhar
    fun salvarPng(context: Context, bitmap: Bitmap, prefixo: String): String? {
        if (Build.VERSION.SDK_INT < 29) return null

        val data = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val nome = prefixo + "_" + data + ".png"

        val valores = ContentValues()
        valores.put(MediaStore.Images.Media.DISPLAY_NAME, nome)
        valores.put(MediaStore.Images.Media.MIME_TYPE, "image/png")
        valores.put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/" + PASTA)
        valores.put(MediaStore.Images.Media.IS_PENDING, 1)

        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, valores)
            ?: return null

        try {
            val fluxo = resolver.openOutputStream(uri)
            if (fluxo == null) {
                resolver.delete(uri, null, null)
                return null
            }
            fluxo.use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }

            val liberar = ContentValues()
            liberar.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, liberar, null, null)
            return nome
        } catch (e: Exception) {
            resolver.delete(uri, null, null)
            return null
        }
    }

    fun carregar(context: Context, uri: Uri): Bitmap? {
        return try {
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
        } catch (e: Exception) {
            null
        }
    }
}
