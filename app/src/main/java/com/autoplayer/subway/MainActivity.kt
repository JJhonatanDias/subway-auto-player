package com.autoplayer.subway

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.autoplayer.subway.capture.CapturaEstado
import com.autoplayer.subway.capture.ScreenCaptureService
import com.autoplayer.subway.capture.SolicitacaoFrame
import com.autoplayer.subway.controller.ControleEstado
import com.autoplayer.subway.controller.ControleGestosService
import com.autoplayer.subway.controller.Gesto
import com.autoplayer.subway.vision.AnalisadorVisual
import com.autoplayer.subway.vision.GaleriaImagens
import com.autoplayer.subway.vision.GeometriaFaixas

class MainActivity : Activity() {

    private val codigoPedido = 100
    private val codigoGaleria = 101
    private val handler = Handler(Looper.getMainLooper())

    private lateinit var textoStatusCaptura: TextView
    private lateinit var textoStatusGestos: TextView
    private lateinit var textoStatusVisao: TextView
    private lateinit var botaoIniciar: Button
    private lateinit var botaoParar: Button
    private lateinit var imagemPrevia: ImageView
    private lateinit var imagemAnalise: ImageView

    private var tentativasFrame = 0
    private var baseReduzida: Bitmap? = null
    private var resumoBase: String = ""
    private var deslocamentoAtual: Float = 0f

    private val atualizador = object : Runnable {
        override fun run() {
            atualizarTela()
            handler.postDelayed(this, 500)
        }
    }

    private val tarefaBuscarFrame = object : Runnable {
        override fun run() {
            val frame = SolicitacaoFrame.retirar()
            if (frame != null) {
                tratarFrame(frame)
                return
            }
            tentativasFrame = tentativasFrame + 1
            if (tentativasFrame >= 15) {
                SolicitacaoFrame.cancelar()
                textoStatusVisao.text =
                    "Nenhum frame chegou. A tela estava parada? Tente de novo."
            } else {
                handler.postDelayed(this, 200)
            }
        }
    }

    private val tarefaPedirFrame = Runnable {
        tentativasFrame = 0
        SolicitacaoFrame.pedir()
        handler.postDelayed(tarefaBuscarFrame, 200)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val raiz = ScrollView(this)
        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.setPadding(48, 96, 48, 48)
        raiz.addView(layout)

        criarTexto(layout, "Subway Auto Player - versão 0.5", 20f)

        criarTexto(layout, "\nCAPTURA DE TELA", 16f)
        textoStatusCaptura = criarTexto(layout, "", 16f)
        botaoIniciar = criarBotao(layout, "Iniciar captura") { pedirCaptura() }
        botaoParar = criarBotao(layout, "Parar captura") {
            stopService(Intent(this, ScreenCaptureService::class.java))
        }
        imagemPrevia = ImageView(this)
        layout.addView(
            imagemPrevia,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 500)
        )

        criarTexto(layout, "\nGESTOS (teste)", 16f)
        textoStatusGestos = criarTexto(layout, "", 16f)
        criarBotao(layout, "Abrir configurações de acessibilidade") {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
        criarBotao(layout, "Testar ESQUERDA (em 4s)") {
            ControleGestosService.testarGesto(Gesto.ESQUERDA)
        }
        criarBotao(layout, "Testar DIREITA (em 4s)") {
            ControleGestosService.testarGesto(Gesto.DIREITA)
        }
        criarBotao(layout, "Testar PULAR - deslizar para cima (em 4s)") {
            ControleGestosService.testarGesto(Gesto.PULAR)
        }
        criarBotao(layout, "Testar ABAIXAR - deslizar para baixo (em 4s)") {
            ControleGestosService.testarGesto(Gesto.ABAIXAR)
        }
        criarBotao(layout, "Testar sequência dos 4 gestos (em 5s)") {
            ControleGestosService.testarSequencia()
        }
        criarBotao(layout, "PARAR gestos") {
            ControleGestosService.interromper()
        }

        criarTexto(layout, "\nVISÃO (Etapa A)", 16f)
        textoStatusVisao = criarTexto(layout, "Nenhuma imagem analisada ainda.", 14f)
        criarBotao(layout, "Salvar frame (em 5s)") { salvarFrameEm5s() }
        criarBotao(layout, "Analisar imagem da galeria") { escolherImagem() }

        criarTexto(layout, "Em que faixa o jogador está nesta imagem?", 14f)
        val linhaCamera = LinearLayout(this)
        linhaCamera.orientation = LinearLayout.HORIZONTAL
        criarBotaoCamera(linhaCamera, "ESQUERDA", GeometriaFaixas.DESLOC_JOGADOR_ESQUERDA)
        criarBotaoCamera(linhaCamera, "CENTRO", 0f)
        criarBotaoCamera(linhaCamera, "DIREITA", GeometriaFaixas.DESLOC_JOGADOR_DIREITA)
        layout.addView(linhaCamera)

        imagemAnalise = ImageView(this)
        imagemAnalise.adjustViewBounds = true
        layout.addView(
            imagemAnalise,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )

        setContentView(raiz)
        atualizarTela()
    }

    private fun criarTexto(layout: LinearLayout, texto: String, tamanho: Float): TextView {
        val view = TextView(this)
        view.text = texto
        view.textSize = tamanho
        layout.addView(view)
        return view
    }

    private fun criarBotao(layout: LinearLayout, texto: String, acao: () -> Unit): Button {
        val botao = Button(this)
        botao.text = texto
        botao.setOnClickListener { acao() }
        layout.addView(botao)
        return botao
    }

    private fun criarBotaoCamera(linha: LinearLayout, texto: String, deslocamento: Float) {
        val botao = Button(this)
        botao.text = texto
        botao.textSize = 12f
        botao.setOnClickListener { redesenhar(deslocamento) }
        linha.addView(
            botao,
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        )
    }

    override fun onResume() {
        super.onResume()
        handler.post(atualizador)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(atualizador)
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        SolicitacaoFrame.cancelar()
        super.onDestroy()
    }

    private fun pedirCaptura() {
        val gerente = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        startActivityForResult(gerente.createScreenCaptureIntent(), codigoPedido)
    }

    private fun salvarFrameEm5s() {
        if (!CapturaEstado.ativa) {
            textoStatusVisao.text = "Inicie a captura de tela primeiro (Iniciar captura)."
            return
        }
        handler.removeCallbacks(tarefaPedirFrame)
        handler.removeCallbacks(tarefaBuscarFrame)
        textoStatusVisao.text = "Salvando um frame em 5 segundos. Abra o jogo agora."
        handler.postDelayed(tarefaPedirFrame, 5000)
    }

    private fun escolherImagem() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT)
        intent.addCategory(Intent.CATEGORY_OPENABLE)
        intent.type = "image/*"
        startActivityForResult(intent, codigoGaleria)
    }

    private fun mostrarAnalise(origem: Bitmap): String {
        val resultado = AnalisadorVisual.analisarEtapaA(origem, deslocamentoAtual)
        baseReduzida?.recycle()
        baseReduzida = resultado.baseReduzida
        resumoBase = resultado.resumo
        imagemAnalise.setImageBitmap(resultado.imagemMarcada)
        return resumoBase + "\nCâmera: " + GeometriaFaixas.descricao(deslocamentoAtual)
    }

    private fun redesenhar(deslocamento: Float) {
        val base = baseReduzida
        if (base == null) {
            textoStatusVisao.text = "Analise uma imagem primeiro."
            return
        }
        deslocamentoAtual = deslocamento
        imagemAnalise.setImageBitmap(AnalisadorVisual.redesenhar(base, deslocamento))
        textoStatusVisao.text = resumoBase + "\nCâmera: " + GeometriaFaixas.descricao(deslocamento)
    }

    private fun tratarFrame(frame: Bitmap) {
        val nome = GaleriaImagens.salvarPng(this, frame, "frame")
        val resumo = mostrarAnalise(frame)
        frame.recycle()

        val situacao = if (nome != null) {
            "Frame salvo em Pictures/SubwayAutoPlayer/$nome"
        } else {
            "ERRO: não foi possível salvar o frame na galeria"
        }
        textoStatusVisao.text = situacao + "\n" + resumo
        val aviso = if (nome != null) "Frame salvo" else "Erro ao salvar o frame"
        Toast.makeText(this, aviso, Toast.LENGTH_SHORT).show()
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == codigoGaleria) {
            val uri = data?.data
            if (resultCode == RESULT_OK && uri != null) {
                val bitmap = GaleriaImagens.carregar(this, uri)
                if (bitmap == null) {
                    textoStatusVisao.text = "ERRO: não foi possível abrir a imagem escolhida."
                    return
                }
                val resumo = mostrarAnalise(bitmap)
                textoStatusVisao.text = "Imagem da galeria analisada.\n" + resumo
                bitmap.recycle()
            }
            return
        }

        if (requestCode != codigoPedido) return

        if (resultCode == RESULT_OK && data != null) {
            val intent = Intent(this, ScreenCaptureService::class.java)
            intent.putExtra(ScreenCaptureService.EXTRA_CODIGO, resultCode)
            intent.putExtra(ScreenCaptureService.EXTRA_DADOS, data)
            startForegroundService(intent)
        } else {
            textoStatusCaptura.text = "Autorização negada. Toque em Iniciar captura para tentar de novo."
        }
    }

    private fun atualizarTela() {
        val ativa = CapturaEstado.ativa
        botaoIniciar.isEnabled = !ativa
        botaoParar.isEnabled = ativa

        if (ativa) {
            val conteudo = if (CapturaEstado.conteudoVisivel) "imagem real" else "tela preta"
            textoStatusCaptura.text = "Captura ATIVA\n" +
                "Frames recebidos: ${CapturaEstado.frames}\n" +
                "Tamanho: ${CapturaEstado.largura} x ${CapturaEstado.altura}\n" +
                "Conteúdo: $conteudo"
            imagemPrevia.setImageBitmap(CapturaEstado.miniatura)
        } else {
            textoStatusCaptura.text = "Captura parada"
            imagemPrevia.setImageBitmap(null)
        }

        val servico = if (ControleGestosService.estaAtivo()) "ATIVO" else "DESATIVADO"
        textoStatusGestos.text = "Serviço de gestos: $servico\n" +
            "Estado: ${ControleEstado.estado.name}\n" +
            "Último resultado: ${ControleEstado.ultimoResultado}"
    }
}
