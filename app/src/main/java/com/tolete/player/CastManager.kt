package com.tolete.player

import android.annotation.SuppressLint
import android.content.Context
import android.net.Uri
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.FileInputStream
import java.io.OutputStream
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.security.cert.X509Certificate
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLSocket
import javax.net.ssl.X509TrustManager
import kotlin.math.abs

/** [tv] = app "Lyron TV" instalado na televisão (sem passar pelo Cast do Google). */
data class CastDevice(val id: String, val name: String, val host: InetAddress, val port: Int, val tv: Boolean = false)

/**
 * Transmissão para Chromecast sem o SDK do Google: fala o protocolo Cast (CASTV2) direto e entrega o
 * arquivo ORIGINAL por um servidor HTTP na rede local, sem recodificar. O player local continua
 * mandando na fila, letras e controles, só que mudo; o Chromecast o acompanha.
 */
object CastManager {
    private const val TAG = "LyronCast"
    private const val NS_CONNECTION = "urn:x-cast:com.google.cast.tp.connection"
    private const val NS_HEARTBEAT = "urn:x-cast:com.google.cast.tp.heartbeat"
    private const val NS_RECEIVER = "urn:x-cast:com.google.cast.receiver"
    private const val NS_MEDIA = "urn:x-cast:com.google.cast.media"
    private const val SENDER = "sender-lyron"
    private const val RECEIVER = "receiver-0"
    /** Receptor de mídia padrão do Google. */
    private const val DEFAULT_APP_ID = "CC1AD845"
    private const val APP_NAME = "Lyron Music Player"
    private const val TV_SERVICE = "_lyrontv._tcp"
    private const val TV_APP_ID = "LYRONTV"
    private const val KEY_RECEIVER = "cast_receiver_id"

    /** ID do receptor próprio (lyron-receiver.html) cadastrado no Google; vazio = o padrão. */
    fun receiverId(context: Context): String =
        context.getSharedPreferences("tolete", Context.MODE_PRIVATE).getString(KEY_RECEIVER, "").orEmpty()

    fun setReceiverId(context: Context, value: String) {
        context.getSharedPreferences("tolete", Context.MODE_PRIVATE)
            .edit().putString(KEY_RECEIVER, value.trim().uppercase()).apply()
    }

    private class Technical(val text: String)

    /** Formato, taxa de amostragem, taxa de bits e tamanho do arquivo original. */
    private fun technical(context: Context, uri: Uri, type: String?, converted: Boolean): Technical {
        var rate = 0
        var durationUs = 0L
        var bytes = 0L
        try {
            context.contentResolver.openFileDescriptor(uri, "r")?.use { bytes = it.statSize }
        } catch (_: Exception) { }
        val extractor = android.media.MediaExtractor()
        try {
            extractor.setDataSource(context, uri, null)
            val format = extractor.getTrackFormat(0)
            if (format.containsKey(android.media.MediaFormat.KEY_SAMPLE_RATE)) {
                rate = format.getInteger(android.media.MediaFormat.KEY_SAMPLE_RATE)
            }
            if (format.containsKey(android.media.MediaFormat.KEY_DURATION)) {
                durationUs = format.getLong(android.media.MediaFormat.KEY_DURATION)
            }
        } catch (_: Exception) {
        } finally {
            extractor.release()
        }
        val name = if (converted) "" else when (type) {
            "audio/flac" -> "FLAC"
            "audio/mpeg" -> "MP3"
            "audio/mp4" -> "M4A"
            "audio/ogg" -> "OGG"
            "audio/wav" -> "WAV"
            else -> ""
        }
        val parts = ArrayList<String>()
        if (name.isNotEmpty()) parts.add(name)
        if (rate > 0) parts.add("%.1f kHz".format(rate / 1000f))
        if (bytes > 0L && durationUs > 0L) parts.add("${bytes * 8_000L / durationUs} kbps")
        if (bytes > 0L) parts.add("%.1f MB".format(bytes / 1_048_576f))
        if (converted) parts.add("convertido para WAV")
        return Technical(parts.joinToString(" · "))
    }

    /** A pílula "LYRON" dos cartões de letra, como imagem para a TV. */
    private fun brandPill(context: Context): String? = try {
        val bitmap = android.graphics.Bitmap.createBitmap(520, 120, android.graphics.Bitmap.Config.ARGB_8888)
        com.tolete.player.ui.LyricsShareHelper.drawBrandPill(android.graphics.Canvas(bitmap), context, 260f, 60f, 92f)
        val out = ByteArrayOutputStream()
        bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out)
        bitmap.recycle()
        "data:image/png;base64," + android.util.Base64.encodeToString(out.toByteArray(), android.util.Base64.NO_WRAP)
    } catch (e: Exception) {
        Log.w(TAG, "logo", e)
        null
    }

    /**
     * Empacota fontes e cores do player para o Lyron TV.
     * Sempre envia data-URL base64 quando possível (builtin via res/font + arquivos do usuário),
     * para o WebView aplicar com @font-face.
     */
    private fun stylePayload(context: Context): JSONObject {
        val prefs = context.getSharedPreferences("tolete", Context.MODE_PRIVATE)
        fun bytesToDataUrl(bytes: ByteArray): String =
            "data:font/ttf;base64," + android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)

        fun fontData(key: String): String? {
            val path = prefs.getString(key, null)?.trim().orEmpty()
            if (path.isBlank() || path == "system") return null
            return try {
                if (path.startsWith("builtin:")) {
                    val id = path.removePrefix("builtin:")
                    val emb = com.tolete.player.ui.BuiltInFonts.EMBEDDED.firstOrNull { it.id == id }
                        ?: return null
                    context.resources.openRawResource(emb.resId).use { stream ->
                        bytesToDataUrl(stream.readBytes())
                    }
                } else {
                    val f = java.io.File(path)
                    if (!f.isFile) return null
                    if (f.length() > 2_500_000L) {
                        Log.w(TAG, "fonte grande demais para enviar à TV: ${f.name}")
                        return null
                    }
                    bytesToDataUrl(f.readBytes())
                }
            } catch (e: Exception) {
                Log.w(TAG, "fonte $key", e)
                null
            }
        }
        // Cor ao vivo do tema (dinâmico/capa), não só o default fixo das prefs
        val live = try {
            com.tolete.player.ui.LiveThemeHolder.colors
        } catch (_: Exception) {
            null
        }
        val accentArgb = when {
            live != null -> live.accent.copy(alpha = 1f).let {
                android.graphics.Color.argb(
                    255,
                    (it.red * 255).toInt().coerceIn(0, 255),
                    (it.green * 255).toInt().coerceIn(0, 255),
                    (it.blue * 255).toInt().coerceIn(0, 255)
                )
            }
            else -> prefs.getInt("dynamic_default_color", 0xFF009889.toInt())
        }
        val textColor = String.format("#%06X", accentArgb and 0xFFFFFF)
        return JSONObject()
            .put("uiFont", fontData("ui_font_path") ?: JSONObject.NULL)
            .put("lyricsFont", fontData("lyrics_font_path") ?: JSONObject.NULL)
            .put("backingFont", fontData("lyrics_backing_font_path") ?: JSONObject.NULL)
            .put("translationFont", fontData("lyrics_translation_font_path") ?: JSONObject.NULL)
            .put("textColor", textColor)
            .put("progressColor", textColor)
            .put("accent", textColor)
    }

    /** Linhas simples da letra salva; a mensagem do Cast tem limite de tamanho. */
    private fun lyricsJson(context: Context, trackId: String, rich: Boolean): JSONArray {
        // [rich] = Lyron TV: com palavras (karaokê) e backing vocals. O Cast tem limite de mensagem.
        val limit = if (rich) 300_000 else 30_000
        val result = JSONArray()
        try {
            val track = kotlinx.coroutines.runBlocking {
                com.tolete.player.data.LibraryCache(context).load()
            }.orEmpty().firstOrNull { it.id == trackId } ?: return result
            val lines = com.tolete.player.data.LyricsAutoFetch.loadLocal(context, track)
                .filter { it.timeMs >= 0L && it.text.isNotBlank() }
                .sortedBy { it.timeMs }
            var size = 0
            var last: JSONObject? = null
            for (line in lines) {
                if (line.isTranslation) {
                    last?.put("r", line.text)
                    size += line.text.length
                    continue
                }
                if (line.isBackground && !rich) continue
                val entry = JSONObject().put("t", line.timeMs).put("x", line.text)
                if (rich) {
                    if (line.endMs > line.timeMs) entry.put("e", line.endMs)
                    if (line.isBackground) entry.put("bg", true)
                    val timed = line.words.filter { it.timeMs >= 0L }
                    if (timed.size >= 2) {
                        val words = JSONArray()
                        for (word in timed) {
                            val item = JSONObject().put("t", word.timeMs).put("x", word.text)
                            if (word.endMs > word.timeMs) item.put("e", word.endMs)
                            if (word.isSyllable) item.put("s", true)
                            words.put(item)
                            size += word.text.length + 36
                        }
                        entry.put("w", words)
                    }
                }
                result.put(entry)
                // A tradução fica com a linha principal, não com o backing do mesmo tempo.
                if (!line.isBackground) last = entry
                size += line.text.length + 24
                if (size > limit) break
            }
        } catch (e: Exception) {
            Log.w(TAG, "letra", e)
        }
        return result
    }

    val devices = mutableStateListOf<CastDevice>()
    var connected by mutableStateOf<CastDevice?>(null)
        private set
    var status by mutableStateOf("")
        private set
    var volume by mutableFloatStateOf(1f)
        private set

    /** true enquanto o som deve sair pelo Chromecast (o player local fica mudo). */
    @Volatile var active = false
        private set

    private val main = Handler(Looper.getMainLooper())
    private var appContext: Context? = null
    private var player: Player? = null
    private var nsd: NsdManager? = null
    private val discovery = ArrayList<NsdManager.DiscoveryListener>()
    private val toResolve = ArrayDeque<NsdServiceInfo>()
    private var resolving = false

    @Volatile private var session: Session? = null

    // ---- player ----

    private val listener = object : Player.Listener {
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            if (!active) return
            val repeat = reason == Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT
            if (repeat || mediaItem?.mediaId != session?.mediaId) loadCurrent()
        }

        override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
            if (active) session?.media(if (playWhenReady) "PLAY" else "PAUSE")
        }

        override fun onPositionDiscontinuity(
            oldPosition: Player.PositionInfo, newPosition: Player.PositionInfo, reason: Int
        ) {
            val s = session ?: return
            if (!active || reason != Player.DISCONTINUITY_REASON_SEEK) return
            if (oldPosition.mediaItemIndex != newPosition.mediaItemIndex) return
            // Ajuste feito por nós para alinhar com o Chromecast: não devolve o comando.
            if (s.aligning) { s.aligning = false; return }
            s.alignOnce = true
            s.media("SEEK", JSONObject().put("currentTime", newPosition.positionMs / 1000.0))
        }

        override fun onVolumeChanged(volume: Float) {
            if (active && volume != 0f) player?.volume = 0f
        }
    }

    fun attach(context: Context, target: Player) {
        appContext = context.applicationContext
        player?.removeListener(listener)
        player = target
        target.addListener(listener)
    }

    fun detach() {
        disconnect()
        player?.removeListener(listener)
        player = null
    }

    // ---- descoberta ----

    fun startDiscovery(context: Context) {
        if (discovery.isNotEmpty()) return
        val manager = context.applicationContext.getSystemService(Context.NSD_SERVICE) as NsdManager
        nsd = manager
        devices.clear()
        listOf("_googlecast._tcp", TV_SERVICE).forEach { type ->
            val found = object : NsdManager.DiscoveryListener {
                override fun onDiscoveryStarted(serviceType: String) {}
                override fun onDiscoveryStopped(serviceType: String) {}
                override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                    main.post { status = "Não foi possível procurar aparelhos (erro $errorCode)"; discovery.remove(this) }
                }
                override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {}
                override fun onServiceFound(info: NsdServiceInfo) {
                    main.post { toResolve.addLast(info); resolveNext() }
                }
                override fun onServiceLost(info: NsdServiceInfo) {
                    main.post { devices.removeAll { it.id == info.serviceName } }
                }
            }
            discovery.add(found)
            try {
                manager.discoverServices(type, NsdManager.PROTOCOL_DNS_SD, found)
            } catch (e: Exception) {
                Log.w(TAG, "discovery", e)
                discovery.remove(found)
            }
        }
    }

    fun stopDiscovery() {
        discovery.toList().forEach { try { nsd?.stopServiceDiscovery(it) } catch (_: Exception) { } }
        discovery.clear()
        toResolve.clear()
    }

    /** O Android só resolve um serviço por vez. */
    @Suppress("DEPRECATION")
    private fun resolveNext() {
        if (resolving) return
        val next = toResolve.removeFirstOrNull() ?: return
        resolving = true
        try {
            nsd?.resolveService(next, object : NsdManager.ResolveListener {
                override fun onResolveFailed(info: NsdServiceInfo, errorCode: Int) {
                    main.post { resolving = false; resolveNext() }
                }
                override fun onServiceResolved(info: NsdServiceInfo) {
                    main.post {
                        val name = info.attributes["fn"]?.let { String(it) } ?: info.serviceName
                        val host = info.host
                        if (host != null) {
                            devices.removeAll { it.id == info.serviceName }
                            devices.add(CastDevice(info.serviceName, name, host, info.port, tv = "_lyrontv" in info.serviceType))
                        }
                        resolving = false
                        resolveNext()
                    }
                }
            })
        } catch (e: Exception) {
            resolving = false
        }
    }

    // ---- conexão ----

    fun connect(device: CastDevice) {
        val context = appContext ?: return
        if (player == null) {
            status = "Toque uma música antes de transmitir"
            return
        }
        disconnect()
        connected = device
        status = "Conectando…"
        session = Session(context, device).also { it.start() }
    }

    fun disconnect() {
        val s = session ?: return
        session = null
        s.close(stopApp = true)
        finish("")
    }

    private fun finish(message: String) {
        val wasActive = active
        active = false
        connected = null
        status = message
        if (wasActive) {
            // Pausa antes de devolver o som, para não disparar no alto-falante do celular.
            player?.pause()
            player?.volume = 1f
        }
    }

    fun setDeviceVolume(level: Float) {
        volume = level.coerceIn(0f, 1f)
        session?.receiver(
            JSONObject().put("type", "SET_VOLUME").put("volume", JSONObject().put("level", volume.toDouble()))
        )
    }

    private fun loadCurrent() {
        session?.load()
    }

    private fun toast(message: String) {
        main.post { appContext?.let { Toast.makeText(it, message, Toast.LENGTH_LONG).show() } }
    }

    private class Session(private val context: Context, private val device: CastDevice) {
        private val io = Executors.newSingleThreadExecutor()
        /** Preparar o arquivo pode levar segundos: não pode segurar os heartbeats. */
        private val prep = Executors.newSingleThreadExecutor()
        /** Pausamos o player para converter; ele deve voltar a tocar depois. */
        private var resumeAfterPrep = false
        private var socket: Socket? = null
        private var out: OutputStream? = null
        private var server: MediaServer? = null
        @Volatile private var closed = false
        private var requestId = 1
        private var transportId: String? = null
        private var appSessionId: String? = null
        private var appId = if (device.tv) TV_APP_ID else receiverId(context).ifEmpty { DEFAULT_APP_ID }
        private var mediaSessionId: Int? = null
        private var wifiLock: WifiManager.WifiLock? = null
        @Volatile var mediaId: String? = null
        var aligning = false
        var alignOnce = false

        private val ticker = object : Runnable {
            override fun run() {
                if (closed) return
                send(RECEIVER, NS_HEARTBEAT, JSONObject().put("type", "PING"))
                if (mediaSessionId != null) media("GET_STATUS")
                main.postDelayed(this, 5_000L)
            }
        }

        fun start() {
            Thread({ run() }, "lyron-cast").start()
        }

        @SuppressLint("CustomX509TrustManager", "TrustAllX509TrustManager")
        private fun run() {
            try {
                val plain = Socket()
                plain.connect(InetSocketAddress(device.host, device.port), 8_000)
                val secure: Socket = if (device.tv) plain else secureCast(plain)
                secure.soTimeout = 30_000
                socket = secure
                out = secure.getOutputStream()
                server = MediaServer(context, secure.localAddress).also { it.start() }
                @Suppress("DEPRECATION")
                wifiLock = (context.getSystemService(Context.WIFI_SERVICE) as WifiManager)
                    .createWifiLock(WifiManager.WIFI_MODE_FULL_HIGH_PERF, "lyron:cast")
                    .also { try { it.acquire() } catch (_: Exception) { } }
                send(RECEIVER, NS_CONNECTION, JSONObject().put("type", "CONNECT"))
                receiver(JSONObject().put("type", "LAUNCH").put("appId", appId))
                main.post(ticker)
                val input = DataInputStream(secure.getInputStream())
                while (!closed) {
                    val length = input.readInt()
                    if (length <= 0 || length > 1_000_000) break
                    val frame = ByteArray(length)
                    input.readFully(frame)
                    val message = if (device.tv) {
                        try { "tv" to JSONObject(String(frame)) } catch (_: Exception) { null }
                    } else decode(frame)
                    if (message == null) continue
                    main.post { handle(message.first, message.second) }
                }
            } catch (e: Exception) {
                if (!closed) Log.w(TAG, "conexão", e)
            }
            main.post {
                if (!closed && session === this) {
                    session = null
                    close(stopApp = false)
                    finish("Conexão com ${device.name} perdida")
                    toast("Conexão com ${device.name} perdida")
                }
            }
        }

        @SuppressLint("CustomX509TrustManager", "TrustAllX509TrustManager")
        private fun secureCast(plain: Socket): Socket {
            // O Chromecast usa um certificado próprio do aparelho; a conexão fica só na rede local.
            val trust = object : X509TrustManager {
                override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) {}
                override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {}
                override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
            }
            val tls = SSLContext.getInstance("TLS").apply { init(null, arrayOf(trust), null) }
            val secure = tls.socketFactory.createSocket(plain, device.host.hostAddress, device.port, true) as SSLSocket
            secure.soTimeout = 15_000
            secure.startHandshake()
            return secure
        }

        /** Na thread principal. */
        private fun handle(source: String, json: JSONObject) {
            if (closed) return
            when (json.optString("type")) {
                "PING" -> send(source, NS_HEARTBEAT, JSONObject().put("type", "PONG"))
                "CLOSE" -> if (source == transportId) end("O Chromecast encerrou a transmissão")
                // Botões do controle remoto da TV: quem manda na fila é o celular.
                "REMOTE" -> if (device.tv) remote(json.optString("action"))
                "LAUNCH_ERROR" -> if (appId != DEFAULT_APP_ID) {
                    // ID errado ou aparelho não cadastrado: segue com o receptor padrão.
                    toast("Receptor do Lyron indisponível nesta TV; usando o padrão")
                    appId = DEFAULT_APP_ID
                    receiver(JSONObject().put("type", "LAUNCH").put("appId", appId))
                } else end("O Chromecast recusou abrir o receptor")
                "LOAD_FAILED" -> {
                    status = "O Chromecast não conseguiu tocar este arquivo"
                    toast(status)
                }
                "RECEIVER_STATUS" -> receiverStatus(json.optJSONObject("status") ?: return)
                "MEDIA_STATUS" -> mediaStatus(json.optJSONArray("status")?.optJSONObject(0) ?: return)
            }
        }

        /** O player local executa e o listener repassa o resultado para a TV. */
        private fun remote(action: String) {
            val local = player ?: return
            when (action) {
                "TOGGLE" -> if (local.playWhenReady) local.pause() else local.play()
                "FORWARD", "REWIND" -> {
                    val step = if (action == "FORWARD") 10_000L else -10_000L
                    val end = local.duration.takeIf { it > 0L } ?: Long.MAX_VALUE
                    local.seekTo((local.currentPosition + step).coerceIn(0L, end))
                }
                "NEXT" -> local.seekToNextMediaItem()
                "PREVIOUS" -> local.seekToPreviousMediaItem()
            }
        }

        private fun end(message: String) {
            if (session !== this) return
            session = null
            close(stopApp = false)
            finish(message)
        }

        private fun receiverStatus(state: JSONObject) {
            state.optJSONObject("volume")?.let { volume = it.optDouble("level", volume.toDouble()).toFloat() }
            val apps = state.optJSONArray("applications") ?: JSONArray()
            val app = (0 until apps.length()).map { apps.getJSONObject(it) }.firstOrNull { it.optString("appId") == appId }
            if (app == null) {
                // Outro app tomou o aparelho.
                if (transportId != null) end("Outra transmissão assumiu o Chromecast")
                return
            }
            if (transportId == null) {
                transportId = app.getString("transportId")
                appSessionId = app.optString("sessionId")
                send(transportId!!, NS_CONNECTION, JSONObject().put("type", "CONNECT"))
                active = true
                player?.volume = 0f
                load()
            }
        }

        private fun mediaStatus(state: JSONObject) {
            mediaSessionId = state.optInt("mediaSessionId")
            val remoteState = state.optString("playerState")
            val local = player ?: return
            status = when (remoteState) {
                "PLAYING" -> "Tocando"
                "PAUSED" -> "Pausado"
                "BUFFERING" -> "Carregando…"
                else -> status
            }
            if (remoteState != "PLAYING" || !local.isPlaying) return
            // A letra segue o player local: alinha ele ao que realmente está soando.
            val remote = (state.optDouble("currentTime", -1.0) * 1000).toLong()
            if (remote < 0L) return
            val drift = abs(remote - local.currentPosition)
            if (drift > (if (alignOnce) 500L else 1_500L)) {
                aligning = true
                local.seekTo(remote)
            }
            alignOnce = false
        }

        /** Na thread principal: envia a faixa atual do player. */
        fun load() {
            val target = transportId ?: return
            val local = player ?: return
            val item = local.currentMediaItem ?: return
            val uri = item.localConfiguration?.uri ?: return
            mediaId = item.mediaId
            mediaSessionId = null
            alignOnce = true
            val meta = item.mediaMetadata
            val wanted = item.mediaId
            fun stale() = closed || mediaId != wanted
            if (prep.isShutdown) return
            prep.execute {
                if (stale()) return@execute
                var source = uri
                var type = castType(uri)
                // Chromecast: converte DSF e >96 kHz.
                // Receptor próprio (TV): só DSF (MediaPlayer não toca DSD); PCM de alta taxa
                // segue no arquivo original quando o aparelho aguentar.
                val mustConvert = if (device.tv) {
                    CastTranscoder.needsConversion(context, uri) &&
                        // DSF sempre; PCM alto no TV tenta nativo
                        try {
                            context.contentResolver.openInputStream(uri)?.use { input ->
                                val magic = ByteArray(4)
                                input.read(magic) == 4 && String(magic) == "DSD "
                            } == true
                        } catch (_: Exception) { false }
                } else {
                    CastTranscoder.needsConversion(context, uri)
                }
                if (mustConvert) {
                    main.post {
                        if (stale()) return@post
                        status = if (device.tv) "Convertendo DSF…" else "Convertendo para até 96 kHz…"
                        if (local.playWhenReady) {
                            resumeAfterPrep = true
                            local.pause()
                        }
                    }
                    val converted = CastTranscoder.convert(context, uri) { stale() }
                    if (converted != null) {
                        source = Uri.fromFile(converted)
                        type = "audio/wav"
                    } else type = null
                }
                if (stale()) return@execute
                val media = server
                val finalType = type
                if (finalType == null || media == null) {
                    main.post { status = "Não foi possível tocar este arquivo no Chromecast" }
                    toast("Não foi possível tocar este arquivo no Chromecast")
                    return@execute
                }
                val url = media.publish(source, finalType)
                val custom = appId != DEFAULT_APP_ID // receptor próprio ou Lyron TV
                val tech = technical(context, uri, type, converted = source != uri).text
                val artist = meta.artist?.toString().orEmpty()
                val album = meta.albumTitle?.toString().orEmpty()
                // O receptor padrão só mostra título, artista e álbum: nome do app e dados técnicos vão neles.
                fun join(vararg parts: String) = parts.filter { it.isNotBlank() }.joinToString(" • ")
                val metadata = JSONObject().put("metadataType", 3)
                    .put("title", meta.title?.toString().orEmpty())
                    .put("artist", if (custom) artist else join(artist, tech))
                    .put("albumName", if (custom) album else join(APP_NAME, album))
                meta.artworkUri?.let {
                    metadata.put("images", JSONArray().put(JSONObject().put("url", media.publish(it, "image/jpeg"))))
                }
                val info = JSONObject().put("contentId", url).put("contentType", finalType)
                    .put("streamType", "BUFFERED").put("metadata", metadata)
                if (custom) {
                    info.put(
                        "customData",
                        JSONObject().put("tech", tech).put("album", album)
                            .put("lyrics", lyricsJson(context, wanted, rich = device.tv))
                            .apply {
                                if (device.tv) {
                                    brandPill(context)?.let { put("brand", it) }
                                    put("style", stylePayload(context))
                                }
                            }
                    )
                }
                main.post {
                    // Trocou de música enquanto preparava: a carga mais nova cuida disso.
                    if (stale()) return@post
                    val resume = resumeAfterPrep
                    resumeAfterPrep = false
                    send(
                        target, NS_MEDIA,
                        JSONObject().put("type", "LOAD").put("media", info)
                            .put("autoplay", resume || local.playWhenReady)
                            .put("currentTime", local.currentPosition / 1000.0).put("requestId", requestId++)
                    )
                    if (resume) local.play()
                }
            }
        }

        private fun castType(uri: Uri): String? {
            val name = uri.lastPathSegment.orEmpty().substringAfterLast('.', "").lowercase()
            val mime = context.contentResolver.getType(uri)?.lowercase() ?: when (name) {
                "flac" -> "audio/flac"
                "mp3" -> "audio/mpeg"
                "m4a", "mp4", "aac" -> "audio/mp4"
                "ogg", "opus", "oga" -> "audio/ogg"
                "wav" -> "audio/wav"
                else -> ""
            }
            return when (mime) {
                "audio/flac", "audio/x-flac" -> "audio/flac"
                "audio/mpeg", "audio/mp3" -> "audio/mpeg"
                "audio/mp4", "audio/x-m4a", "audio/m4a", "audio/aac", "audio/aac-adts" -> "audio/mp4"
                "audio/ogg", "audio/opus", "application/ogg", "audio/vorbis" -> "audio/ogg"
                "audio/wav", "audio/x-wav" -> "audio/wav"
                "audio/webm" -> "audio/webm"
                else -> null
            }
        }

        fun media(type: String, extra: JSONObject = JSONObject()) {
            val target = transportId ?: return
            val id = mediaSessionId ?: return
            send(target, NS_MEDIA, extra.put("type", type).put("mediaSessionId", id).put("requestId", requestId++))
        }

        fun receiver(json: JSONObject) {
            send(RECEIVER, NS_RECEIVER, json.put("requestId", requestId++))
        }

        private fun send(destination: String, namespace: String, json: JSONObject) {
            val payload = json.toString()
            if (io.isShutdown) return
            io.execute {
                try {
                    val body = if (device.tv) payload.toByteArray() else encode(destination, namespace, payload)
                    val stream = out ?: return@execute
                    val size = body.size
                    stream.write(byteArrayOf((size ushr 24).toByte(), (size ushr 16).toByte(), (size ushr 8).toByte(), size.toByte()))
                    stream.write(body)
                    stream.flush()
                } catch (e: Exception) {
                    Log.w(TAG, "envio", e)
                }
            }
        }

        fun close(stopApp: Boolean) {
            if (closed) return
            if (stopApp) appSessionId?.let { receiver(JSONObject().put("type", "STOP").put("sessionId", it)) }
            closed = true
            main.removeCallbacks(ticker)
            io.execute {
                try { socket?.close() } catch (_: Exception) { }
                server?.stop()
                try { wifiLock?.takeIf { it.isHeld }?.release() } catch (_: Exception) { }
            }
            io.shutdown()
            prep.shutdown()
        }
    }

    // ---- mensagens (protobuf do CastMessage, escrito à mão) ----

    private fun encode(destination: String, namespace: String, payload: String): ByteArray {
        val out = ByteArrayOutputStream()
        fun varint(value: Int) {
            var v = value
            while (v >= 0x80) { out.write((v and 0x7F) or 0x80); v = v ushr 7 }
            out.write(v)
        }
        fun text(field: Int, value: String) {
            val bytes = value.toByteArray()
            varint((field shl 3) or 2)
            varint(bytes.size)
            out.write(bytes)
        }
        varint(1 shl 3); varint(0)          // versão do protocolo
        text(2, SENDER)
        text(3, destination)
        text(4, namespace)
        varint(5 shl 3); varint(0)          // conteúdo em texto
        text(6, payload)
        return out.toByteArray()
    }

    /** Devolve (remetente, JSON). */
    private fun decode(frame: ByteArray): Pair<String, JSONObject>? = try {
        var i = 0
        fun varint(): Int {
            var result = 0
            var shift = 0
            while (true) {
                val b = frame[i++].toInt()
                result = result or ((b and 0x7F) shl shift)
                if (b and 0x80 == 0) return result
                shift += 7
            }
        }
        var source = ""
        var payload = ""
        while (i < frame.size) {
            val tag = varint()
            if (tag and 7 == 0) varint() else {
                val length = varint()
                val value = String(frame, i, length)
                i += length
                if (tag ushr 3 == 2) source = value
                if (tag ushr 3 == 6) payload = value
            }
        }
        source to JSONObject(payload)
    } catch (_: Exception) {
        null
    }

    // ---- servidor local ----

    /** Serve só o que foi publicado, por endereços aleatórios, com suporte a Range. */
    private class MediaServer(private val context: Context, private val address: InetAddress) {
        private val socket = ServerSocket(0)
        private val pool = Executors.newCachedThreadPool()
        private val files = ConcurrentHashMap<String, Pair<Uri, String>>()

        fun start() {
            pool.execute {
                while (!socket.isClosed) {
                    val client = try { socket.accept() } catch (_: Exception) { break }
                    try { pool.execute { serve(client) } } catch (_: Exception) { client.close() }
                }
            }
        }

        fun publish(uri: Uri, type: String): String {
            val key = UUID.randomUUID().toString()
            if (files.size > 12) files.clear()
            files[key] = uri to type
            val host = address.hostAddress.orEmpty().substringBefore('%')
            val wrapped = if (':' in host) "[$host]" else host
            return "http://$wrapped:${socket.localPort}/$key"
        }

        fun stop() {
            try { socket.close() } catch (_: Exception) { }
            pool.shutdownNow()
        }

        private fun serve(client: Socket) {
            try {
                client.use { c ->
                    c.soTimeout = 20_000
                    val reader = c.getInputStream().bufferedReader()
                    val request = reader.readLine()?.split(' ') ?: return
                    var range: String? = null
                    while (true) {
                        val line = reader.readLine() ?: break
                        if (line.isEmpty()) break
                        if (line.startsWith("Range:", ignoreCase = true)) range = line.substringAfter(':').trim()
                    }
                    val output = c.getOutputStream()
                    val entry = request.getOrNull(1)?.removePrefix("/")?.let { files[it] }
                    val descriptor = entry?.let { context.contentResolver.openFileDescriptor(it.first, "r") }
                    if (entry == null || descriptor == null) {
                        output.write("HTTP/1.1 404 Not Found\r\nContent-Length: 0\r\nConnection: close\r\n\r\n".toByteArray())
                        return
                    }
                    descriptor.use { pfd ->
                        val size = pfd.statSize
                        var from = 0L
                        var to = size - 1
                        val match = range?.let { Regex("""bytes=(\d*)-(\d*)""").find(it) }
                        if (match != null) {
                            val (a, b) = match.destructured
                            if (a.isNotEmpty()) {
                                from = a.toLong()
                                if (b.isNotEmpty()) to = minOf(b.toLong(), size - 1)
                            } else if (b.isNotEmpty()) from = maxOf(0L, size - b.toLong())
                        }
                        val length = (to - from + 1).coerceAtLeast(0L)
                        val head = StringBuilder()
                            .append(if (match != null) "HTTP/1.1 206 Partial Content\r\n" else "HTTP/1.1 200 OK\r\n")
                            .append("Content-Type: ${entry.second}\r\n")
                            .append("Content-Length: $length\r\n")
                            .append("Accept-Ranges: bytes\r\n")
                            .append("Access-Control-Allow-Origin: *\r\n")
                        if (match != null) head.append("Content-Range: bytes $from-$to/$size\r\n")
                        head.append("Connection: close\r\n\r\n")
                        output.write(head.toString().toByteArray())
                        if (request.firstOrNull() == "HEAD") return
                        FileInputStream(pfd.fileDescriptor).use { input ->
                            input.channel.position(from)
                            val buffer = ByteArray(64 * 1024)
                            var left = length
                            while (left > 0) {
                                val read = input.read(buffer, 0, minOf(left, buffer.size.toLong()).toInt())
                                if (read <= 0) break
                                output.write(buffer, 0, read)
                                left -= read
                            }
                        }
                        output.flush()
                    }
                }
            } catch (_: Exception) {
                // O Chromecast fecha conexões ao avançar na música; é normal.
            }
        }
    }
}
