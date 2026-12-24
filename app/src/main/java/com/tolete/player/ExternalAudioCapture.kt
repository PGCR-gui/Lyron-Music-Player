package com.tolete.player

import android.Manifest
import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioPlaybackCaptureConfiguration
import android.media.AudioRecord
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionConfig
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Process
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.tolete.player.visualizer.AudioTap
import java.util.concurrent.atomic.AtomicInteger

/**
 * Estado e atalhos da captura de áudio de OUTROS aplicativos para o papel de parede animado.
 *
 * Como funciona (ver MEDIA_CAPTURE_RESEARCH.md):
 *  - Android 10+ (API 29): [android.media.AudioPlaybackCaptureConfiguration] via MediaProjection.
 *  - Exige RECORD_AUDIO + consentimento do diálogo de captura de tela (só o áudio é lido; nenhuma
 *    imagem é capturada) + serviço em primeiro plano do tipo mediaProjection.
 *  - O app emissor pode bloquear a captura (DRM / allowAudioPlaybackCapture=false) e só usos
 *    MEDIA, GAME e UNKNOWN entram. Chamadas e áudio do próprio Lyron ficam de fora de propósito:
 *    o Lyron já alimenta o visualizador direto do player.
 */
object ExternalAudioCapture {

    private const val PREFS = "lyron_wallpaper"
    private const val K_ENABLED = "external_audio_enabled"

    /** O serviço em primeiro plano está vivo e com o token de projeção válido. */
    @Volatile var serviceRunning = false
        internal set

    /** Última falha (para a tela de configurações explicar o que aconteceu). */
    @Volatile var lastError: String? = null
        internal set

    private val visibleEngines = AtomicInteger(0)

    fun isSupported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q

    fun isEnabled(context: Context): Boolean =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(K_ENABLED, false)

    internal fun setEnabled(context: Context, enabled: Boolean) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(K_ENABLED, enabled).apply()
    }

    fun hasMicPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    /** Chamado pelo papel de parede: contamos engines visíveis (a prévia e a tela inicial podem coexistir). */
    fun onWallpaperVisibility(visible: Boolean) {
        if (visible) visibleEngines.incrementAndGet() else visibleEngines.updateAndGet { (it - 1).coerceAtLeast(0) }
    }

    /**
     * A thread de captura só lê o áudio quando alguém precisa: papel de parede visível e o player do
     * Lyron calado. Fora disso o AudioRecord fica parado (zero custo de CPU).
     */
    internal fun captureWanted(context: Context): Boolean {
        val popupWantsExternalAudio = runCatching {
            val prefs = context.applicationContext.getSharedPreferences("tolete", Context.MODE_PRIVATE)
            prefs.getBoolean("pcm_wave_popup_enabled", false) &&
                prefs.getString("pcm_wave_source", "PLAYER") != "PLAYER"
        }.getOrDefault(false)
        return (visibleEngines.get() > 0 || popupWantsExternalAudio) && !PlaybackService.isPlayingNow
    }

    /** Abre o fluxo de permissões (microfone -> consentimento do sistema) e liga o serviço. */
    fun requestEnable(context: Context) {
        if (!isSupported()) {
            Toast.makeText(context, "Requer Android 10 ou superior.", Toast.LENGTH_LONG).show()
            return
        }
        context.startActivity(
            Intent(context, ExternalAudioConsentActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    fun disable(context: Context) {
        setEnabled(context, false)
        stop(context)
    }

    internal fun stop(context: Context) {
        context.startService(Intent(context, ExternalAudioCaptureService::class.java).setAction(ExternalAudioCaptureService.ACTION_STOP))
    }
}

/**
 * Activity transparente que pede, na ordem: permissão de microfone (RECORD_AUDIO) e o consentimento
 * de captura do sistema. Com o resultado, entrega o token ao [ExternalAudioCaptureService].
 */
class ExternalAudioConsentActivity : ComponentActivity() {

    private val micLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) askProjection() else fail("Sem a permissão de microfone o Android não deixa capturar o áudio de outros apps.")
    }

    private val projectionLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val data = result.data
        if (result.resultCode == Activity.RESULT_OK && data != null) {
            ExternalAudioCapture.setEnabled(this, true)
            ExternalAudioCapture.lastError = null
            val intent = Intent(this, ExternalAudioCaptureService::class.java)
                .setAction(ExternalAudioCaptureService.ACTION_START)
                .putExtra(ExternalAudioCaptureService.EXTRA_RESULT_CODE, result.resultCode)
                .putExtra(ExternalAudioCaptureService.EXTRA_DATA, data)
            ContextCompat.startForegroundService(this, intent)
            finish()
        } else {
            fail("Captura não autorizada.")
        }
    }

    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        super.onCreate(savedInstanceState)
        if (!ExternalAudioCapture.isSupported()) {
            fail("Requer Android 10 ou superior.")
            return
        }
        if (savedInstanceState != null) return // o launcher restaura o resultado sozinho
        if (ExternalAudioCapture.hasMicPermission(this)) askProjection() else micLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }

    private fun askProjection() {
        val manager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        val intent = if (Build.VERSION.SDK_INT >= 34) {
            // "Tela inteira": a captura de um único app não pegaria o áudio de todos os apps.
            manager.createScreenCaptureIntent(MediaProjectionConfig.createConfigForDefaultDisplay())
        } else {
            manager.createScreenCaptureIntent()
        }
        projectionLauncher.launch(intent)
    }

    private fun fail(message: String) {
        ExternalAudioCapture.setEnabled(this, false)
        ExternalAudioCapture.lastError = message
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
        finish()
    }
}

/**
 * Serviço em primeiro plano (tipo mediaProjection) que segura o token de projeção e lê o áudio
 * dos outros apps, empurrando o PCM para o [AudioTap] — o mesmo caminho do player do Lyron, então
 * o projectM do papel de parede não precisa saber de onde o som vem.
 */
class ExternalAudioCaptureService : Service() {

    companion object {
        const val ACTION_START = "lyron.external.start"
        const val ACTION_STOP = "lyron.external.stop"
        const val EXTRA_RESULT_CODE = "resultCode"
        const val EXTRA_DATA = "data"
        private const val CHANNEL_ID = "external_audio_capture"
        private const val NOTIF_ID = 7342
        private const val TAG = "ExternalAudio"
        private const val RATE = 48_000
    }

    private var projection: MediaProjection? = null
    private var record: AudioRecord? = null
    @Volatile private var captureThread: Thread? = null
    @Volatile private var running = false
    private var pcmTapHeld = false
    /** true enquanto NÓS paramos a projeção: o onStop() dela não deve parecer uma revogação do sistema. */
    @Volatile private var stoppingByUs = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            ExternalAudioCapture.setEnabled(this, false)
            shutdown()
            stopSelf()
            return START_NOT_STICKY
        }
        if (intent?.action != ACTION_START || Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            stopSelf()
            return START_NOT_STICKY
        }
        val code = intent.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED)
        @Suppress("DEPRECATION")
        val data: Intent? = intent.getParcelableExtra(EXTRA_DATA)
        if (code != Activity.RESULT_OK || data == null) {
            stopSelf()
            return START_NOT_STICKY
        }
        // Android 14+: startForeground (tipo mediaProjection) TEM que vir antes de getMediaProjection.
        try {
            ServiceCompat.startForeground(
                this, NOTIF_ID, buildNotification(),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
            )
        } catch (t: Throwable) {
            Log.e(TAG, "startForeground falhou", t)
            ExternalAudioCapture.lastError = "O Android não permitiu iniciar o serviço de captura."
            ExternalAudioCapture.setEnabled(this, false)
            stopSelf()
            return START_NOT_STICKY
        }
        shutdownCapture()
        startCapture(code, data)
        return START_NOT_STICKY // o token da projeção não sobrevive a reinícios: sem START_STICKY
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun startCapture(code: Int, data: Intent) {
        try {
            stoppingByUs = false
            val manager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            val proj = manager.getMediaProjection(code, data)
                ?: throw IllegalStateException("token de projeção nulo")
            // Obrigatório no Android 14+; também avisa quando o usuário revoga pela barra de status.
            proj.registerCallback(object : MediaProjection.Callback() {
                override fun onStop() {
                    if (stoppingByUs) return
                    ExternalAudioCapture.lastError = "A captura foi interrompida pelo sistema. Ative de novo para continuar."
                    ExternalAudioCapture.setEnabled(this@ExternalAudioCaptureService, false)
                    shutdown()
                    stopSelf()
                }
            }, Handler(Looper.getMainLooper()))
            projection = proj

            val capturePrefs = getSharedPreferences("tolete", Context.MODE_PRIVATE)
            val source = capturePrefs.getString("pcm_wave_source", "PLAYER") ?: "PLAYER"
            val activeMediaUid = if (source == "MEDIA_SESSION") ExternalMediaArtwork.currentPlayingUid(this) else null
            if (source == "MEDIA_SESSION" && activeMediaUid == null) {
                throw IllegalStateException("Nenhuma sessão de mídia externa em reprodução foi encontrada; confirme o acesso às notificações e tente novamente.")
            }
            val configBuilder = AudioPlaybackCaptureConfiguration.Builder(proj)
                .addMatchingUsage(AudioAttributes.USAGE_MEDIA)
                .addMatchingUsage(AudioAttributes.USAGE_GAME)
                .addMatchingUsage(AudioAttributes.USAGE_UNKNOWN)
                .excludeUid(Process.myUid()) // o som do próprio Lyron já vem direto do player
            if (source == "MEDIA_SESSION") configBuilder.addMatchingUid(activeMediaUid!!)
            val config = configBuilder.build()
            val format = AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(RATE)
                .setChannelMask(AudioFormat.CHANNEL_IN_STEREO)
                .build()
            val minBytes = AudioRecord.getMinBufferSize(RATE, AudioFormat.CHANNEL_IN_STEREO, AudioFormat.ENCODING_PCM_16BIT)
            val rec = AudioRecord.Builder()
                .setAudioFormat(format)
                .setBufferSizeInBytes(maxOf(minBytes * 2, 16_384))
                .setAudioPlaybackCaptureConfig(config)
                .build()
            if (rec.state != AudioRecord.STATE_INITIALIZED) {
                rec.release()
                throw IllegalStateException("AudioRecord não inicializou")
            }
            record = rec
            val appPrefs = getSharedPreferences("tolete", Context.MODE_PRIVATE)
            if (appPrefs.getBoolean("pcm_wave_popup_enabled", false) &&
                appPrefs.getString("pcm_wave_source", "PLAYER") != "PLAYER") {
                AudioTap.acquire()
                pcmTapHeld = true
            }
            running = true
            ExternalAudioCapture.serviceRunning = true
            ExternalAudioCapture.lastError = null
            captureThread = Thread({ captureLoop(rec) }, "LyronExternalAudio").also {
                it.priority = Thread.NORM_PRIORITY + 1
                it.start()
            }
        } catch (t: Throwable) {
            Log.e(TAG, "falha ao iniciar a captura", t)
            ExternalAudioCapture.lastError = "Não foi possível iniciar a captura (${t.javaClass.simpleName})."
            ExternalAudioCapture.setEnabled(this, false)
            shutdown()
            stopSelf()
        }
    }

    /** Lê só enquanto o papel de parede está visível e o Lyron calado; senão deixa o AudioRecord parado. */
    private fun captureLoop(rec: AudioRecord) {
        val buffer = ShortArray(RATE / 50 * 2) // 20 ms estéreo
        var recording = false
        try {
            while (running) {
                if (!ExternalAudioCapture.captureWanted(this@ExternalAudioCaptureService)) {
                    if (recording) {
                        try { rec.stop() } catch (_: Throwable) { }
                        recording = false
                        AudioTap.externalReset()
                    }
                    try { Thread.sleep(300) } catch (_: InterruptedException) { }
                    continue
                }
                if (!recording) {
                    rec.startRecording()
                    recording = true
                }
                val n = rec.read(buffer, 0, buffer.size) // bloqueante
                if (n > 0) {
                    AudioTap.onExternalPcm(buffer, n / 2)
                    updatePcmPopupIfSelected()
                }
                else if (n < 0) {
                    Log.w(TAG, "AudioRecord.read = $n")
                    try { Thread.sleep(200) } catch (_: InterruptedException) { }
                }
            }
        } catch (t: Throwable) {
            Log.e(TAG, "loop de captura falhou", t)
        } finally {
            try { if (recording) rec.stop() } catch (_: Throwable) { }
            AudioTap.externalReset()
        }
    }

    private fun shutdownCapture() {
        running = false
        captureThread?.let { try { it.join(1_000) } catch (_: InterruptedException) { } }
        captureThread = null
        try { record?.release() } catch (_: Throwable) { }
        record = null
        if (pcmTapHeld) {
            AudioTap.release()
            pcmTapHeld = false
        }
        stoppingByUs = true
        try { projection?.stop() } catch (_: Throwable) { }
        projection = null
    }

    private fun shutdown() {
        shutdownCapture()
        ExternalAudioCapture.serviceRunning = false
        val prefs = getSharedPreferences("tolete", Context.MODE_PRIVATE)
        if (prefs.getString("pcm_wave_source", "PLAYER") != "PLAYER") {
            Handler(Looper.getMainLooper()).post { PcmWaveformOverlay.hide() }
        }
        try { stopForeground(STOP_FOREGROUND_REMOVE) } catch (_: Throwable) { }
    }

    private fun updatePcmPopupIfSelected() {
        val prefs = getSharedPreferences("tolete", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("pcm_wave_popup_enabled", false)) {
            Handler(Looper.getMainLooper()).post { PcmWaveformOverlay.hide() }
            return
        }
        if (prefs.getString("pcm_wave_source", "PLAYER") == "PLAYER") return
        val samples = FloatArray(2048 * 2)
        val count = AudioTap.snapshotRecent(samples, 2048)
        val bands = PcmWaveformOverlay.spectrum(samples, count, AudioTap.effectiveSampleRate())
        // O PlaybackService mantém a cor atualizada; isto cobre a captura sem ele.
        if (!PcmWaveformOverlay.hasAccent) PcmWaveformOverlay.refreshAccent(applicationContext, null)
        val theme = prefs.getString("pcm_waveform_theme", "BARS") ?: "BARS"
        Handler(Looper.getMainLooper()).post {
            if (!running) return@post
            PcmWaveformOverlay.show(applicationContext)
            PcmWaveformOverlay.update(bands, theme)
        }
    }

    override fun onDestroy() {
        shutdown()
        super.onDestroy()
    }

    private fun buildNotification(): Notification {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(CHANNEL_ID) == null) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Áudio de outros apps (papel de parede)", NotificationManager.IMPORTANCE_LOW)
            )
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val stop = PendingIntent.getService(
            this, 1,
            Intent(this, ExternalAudioCaptureService::class.java).setAction(ACTION_STOP), flags
        )
        val open = PendingIntent.getActivity(
            this, 2,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            flags
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notif_lyre)
            .setContentTitle("Papel de parede reagindo a outros apps")
            .setContentText("O Lyron lê o áudio que toca no aparelho só para animar o visual.")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(open)
            .addAction(0, "Parar", stop)
            .build()
    }
}
