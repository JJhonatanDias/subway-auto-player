package com.autoplayer.subway

import android.app.Activity
import android.os.Bundle
import android.widget.TextView

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val texto = TextView(this)
        texto.text = "Subway Auto Player\nVersão 0.1 - app iniciado com sucesso"
        texto.textSize = 20f
        texto.setPadding(48, 96, 48, 48)
        setContentView(texto)
    }
}
