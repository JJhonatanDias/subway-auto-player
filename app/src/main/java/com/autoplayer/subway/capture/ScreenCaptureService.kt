package com.autoplayer.subway.capture

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.Image
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.os.SystemClock
import android.util.DisplayMetrics
import android.view.WindowManager

class ScreenCaptureService : Service() {

    companion object {
        const val EXTRA_CODIGO = "codigo_resultado"
        const val EXTRA_DADOS = "dados_autorizacao"
        private const val CANAL_ID = "captura_tela"
        private const val ID_NOTIFICACAO = 1
    }

    private var projection: MediaProjection? = null
    private var leitor: ImageReader? = null
    private var display: VirtualDisplay? = null
    private var threadCaptura: HandlerThread? = null
    private var ultimaMiniatura: Long = 0
    private var liberado = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        criarCanalNotificacao()
        val notificacao = Notification.Builder(this, CANAL_ID)
            .setContentTitle("Subway Auto Player")
            .setContentText("Captura de tela ativa")
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .build()

        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(
                ID_NOTIFICACAO,
                notificacao,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
            )
        } else {
            startForeground(ID_NOTIFICACAO, notificacao)
        }

        if (projection != null) {
            return START_NOT_STICKY
        }

        val codigo = intent?.getIntExtra(EXTRA_CODIGO, 0) ?: 0
        @Suppress("DEPRECATION")
        val dados = intent?.getParcelableExtra<Intent>(EXTRA_DADOS)
        if (dados == null || codigo != Activity.RESULT_OK) {
            stopSelf()
            return START_NOT_STICKY
        }

        iniciarCaptura(codigo, dados)
        return START_NOT_STICKY
    }

    private fun criarCanalNotificacao() {
        val gerente = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val canal = NotificationChannel(
            CANAL_ID,
            "Captura de tela",
            NotificationManager.IMPORTANCE_LOW
        )
        gerente.createNotificationChannel(canal)
    }

    @Suppress("DEPRECATION")
    private fun iniciarCaptura(codigo: Int, dados: Intent) {
        val gerente = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        val proj = gerente.getMediaProjection(codigo, dados)
        projection = proj

        val thread = HandlerThread("captura-tela")
        thread.start()
        threadCaptura = thread
        val handler = Handler(thread.looper)

        proj.registerCallback(object : MediaProjection.Callback() {
            override fun onStop() {
                stopSelf()
            }
        }, handler)

        val metricas = DisplayMetrics()
        val janela = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        janela.defaultDisplay.getRealMetrics(metricas)

        val largura = metricas.widthPixels / 2
        val altura = metricas.heightPixels / 2

        val novoLeitor = ImageReader.newInstance(largura, altura, PixelFormat.RGBA_8888, 2)
        leitor = novoLeitor
        novoLeitor.setOnImageAvailableListener({ origem -> processarImagem(origem) }, handler)

        display = proj.createVirtualDisplay(
            "SubwayAutoPlayerCaptura",
            largura,
            altura,
            metricas.densityDpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            novoLeitor.surface,
            null,
            handler
        )

        CapturaEstado.iniciar()
    }

    private fun processarImagem(origem: ImageReader) {
        val imagem: Image? = try {
            origem.acquireLatestImage()
        } catch (e: Exception) {
            null
        }
        if (imagem == null) return

        try {
            CapturaEstado.registrarFrame(imagem.width, imagem.height)
            SolicitacaoFrame.atender(imagem)

            val agora = SystemClock.elapsedRealtime()
            if (agora - ultimaMiniatura >= 500) {
                ultimaMiniatura = agora
                val bitmap = imagemParaBitmap(imagem)
                CapturaEstado.conteudoVisivel = temConteudo(bitmap)
                CapturaEstado.miniatura = Bitmap.createScaledBitmap(
                    bitmap,
                    bitmap.width / 3,
                    bitmap.height / 3,
                    true
                )
                bitmap.recycle()
            }
        } finally {
            imagem.close()
        }
    }

    private fun imagemParaBitmap(imagem: Image): Bitmap {
        val plano = imagem.planes[0]
        val larguraComPadding = plano.rowStride / plano.pixelStride
        val bruto = Bitmap.createBitmap(larguraComPadding, imagem.height, Bitmap.Config.ARGB_8888)
        bruto.copyPixelsFromBuffer(plano.buffer)
        if (larguraComPadding == imagem.width) return bruto
        val recortado = Bitmap.createBitmap(bruto, 0, 0, imagem.width, imagem.height)
        bruto.recycle()
        return recortado
    }

    private fun temConteudo(bitmap: Bitmap): Boolean {
        for (i in 1..9) {
            for (j in 1..9) {
                val pixel = bitmap.getPixel(bitmap.width * i / 10, bitmap.height * j / 10)
                if ((pixel and 0x00FFFFFF) != 0) return true
            }
        }
        return false
    }

    private fun liberar() {
        if (liberado) return
        liberado = true
        try {
            leitor?.setOnImageAvailableListener(null, null)
            display?.release()
            leitor?.close()
            projection?.stop()
        } catch (e: Exception) {
            // ignora erros ao liberar
        }
        threadCaptura?.quitSafely()
        display = null
        leitor = null
        projection = null
        threadCaptura = null
    }

    override fun onDestroy() {
        liberar()
        CapturaEstado.encerrar()
        super.onDestroy()
    }
}
