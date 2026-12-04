package com.tolete.player

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import com.tolete.player.scrobble.ScrobbleNotifier

/**
 * Atalho "Lyron Dashboard" no menu de apps. Não tem tela: só repassa para a [MainActivity] o mesmo
 * pedido que o toque na notificação do scrobbler já faz (abrir o dashboard de scrobbles) e fecha.
 * Com SINGLE_TOP + CLEAR_TOP, se o app já estiver aberto o dashboard abre na instância existente.
 */
class DashboardLauncherActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        startActivity(
            Intent(this, MainActivity::class.java).apply {
                action = ScrobbleNotifier.ACTION_OPEN_LASTFM_DASHBOARD
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP
                )
            }
        )
        finish()
    }
}
