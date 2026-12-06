package com.tolete.player

import android.app.Activity
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Bundle

/**
 * Trampolim invisível para botões de notificação.
 *
 * O Android só fecha a barra de notificações quando o botão dispara um PendingIntent de ACTIVITY;
 * com um de broadcast a barra continua aberta. Então o botão abre esta activity (sem tela, também
 * funciona com a tela bloqueada), que reenvia exatamente o mesmo broadcast para o receiver de sempre
 * e termina na hora. O resultado é o mesmo, só que a barra fecha — como em outros apps.
 */
class NotificationActionActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            val receiver = intent.getStringExtra(EXTRA_RECEIVER)
            if (receiver != null) {
                val forward = Intent().setClassName(packageName, receiver)
                intent.getStringExtra(EXTRA_ACTION)?.let { forward.action = it }
                sendBroadcast(forward)
            }
        } catch (_: Exception) {
            // ação de notificação nunca deve derrubar o app
        }
        finish()
        @Suppress("DEPRECATION")
        overridePendingTransition(0, 0)
    }

    companion object {
        private const val EXTRA_RECEIVER = "lyron.notif.receiver"
        private const val EXTRA_ACTION = "lyron.notif.action"

        private val FLAGS = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

        /**
         * Botão de notificação que executa o broadcast [action] do [receiver] e FECHA a barra de
         * notificações. Substitui `PendingIntent.getBroadcast` nos botões.
         */
        fun broadcastAndCollapse(
            ctx: Context,
            requestCode: Int,
            receiver: Class<*>,
            action: String
        ): PendingIntent {
            val i = Intent(ctx, NotificationActionActivity::class.java)
                // action própria só para o PendingIntent de cada botão ser distinto
                .setAction("lyron.notification.$action")
                .putExtra(EXTRA_RECEIVER, receiver.name)
                .putExtra(EXTRA_ACTION, action)
                .addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_NO_ANIMATION or
                        Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
                )
            return PendingIntent.getActivity(ctx, requestCode, i, FLAGS)
        }

        /** Botão que abre uma tela direto (a barra fecha sozinha por ser PendingIntent de activity). */
        fun openActivity(ctx: Context, requestCode: Int, intent: Intent): PendingIntent =
            PendingIntent.getActivity(ctx, requestCode, intent, FLAGS)
    }
}
