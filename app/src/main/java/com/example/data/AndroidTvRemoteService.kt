package com.example.data

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import android.util.Base64
import com.example.util.NetworkErrorFormatter
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.EOFException
import java.io.InputStream
import java.io.OutputStream
import java.math.BigInteger
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.MessageDigest
import java.security.PrivateKey
import java.security.SecureRandom
import java.security.Signature
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.security.interfaces.RSAPublicKey
import java.security.spec.PKCS8EncodedKeySpec
import javax.net.ssl.KeyManagerFactory
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLSocket
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

/**
 * Full pure-Kotlin Android TV Remote Protocol v2 client:
 * - Discovers Android TV / Google TV / Mi TV devices on the same Wi-Fi using NsdManager (`_androidtvremote2._tcp.`)
 * - Generates & persists a self-signed RSA-2048 X.509 mTLS certificate
 * - Executes pairing on TCP port 6467 with 6-character hex PIN SHA-256 verification
 * - Opens persistent remote control session on TCP port 6466 with heartbeat ping handling
 * - Supports Power, Volume Up/Down, Mute, D-Pad, Home, Back, Play/Pause, and Deep-Link App Launch
 */
class AndroidTvRemoteService(
    private val context: Context,
    private val preferences: JarvisPreferences
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _state = MutableStateFlow(
        TvRemoteState(
            discoveredTvs = loadSavedTvAsList(),
            activeTv = loadSavedTvOrNull()
        )
    )
    val state: StateFlow<TvRemoteState> = _state.asStateFlow()

    private val nsdManager = context.getSystemService(Context.NSD_SERVICE) as? NsdManager
    private val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager

    private var activeDiscoveryListener: NsdManager.DiscoveryListener? = null
    private var multicastLock: WifiManager.MulticastLock? = null

    private var remoteSocket: SSLSocket? = null
    private var remoteOut: OutputStream? = null
    private var readerJob: Job? = null

    // Active pairing session waiting for PIN entry from UI
    private var pendingPairingSocket: SSLSocket? = null
    private var pendingPairingOut: OutputStream? = null
    private var pendingPairingServerCert: X509Certificate? = null
    private var pendingPairingHost: String = ""
    private var pendingPairingName: String = ""
    private var pendingPairingPort: Int = REMOTE_PORT

    private val clientCreds: Pair<X509Certificate, PrivateKey> by lazy { loadOrCreateClientCert() }

    private fun loadSavedTvOrNull(): DiscoveredTvDevice? {
        val host = preferences.tvSavedHost
        if (host.isBlank()) return null
        return DiscoveredTvDevice(
            name = preferences.tvSavedName.ifBlank { "Android TV" },
            host = host,
            port = preferences.tvSavedPort,
            isPaired = isHostPaired(host)
        )
    }

    private fun loadSavedTvAsList(): List<DiscoveredTvDevice> {
        return loadSavedTvOrNull()?.let { listOf(it) } ?: emptyList()
    }

    private fun isHostPaired(host: String): Boolean {
        val paired = preferences.tvPairedHostsCsv.split(",").filter { it.isNotBlank() }
        return host in paired
    }

    private fun markHostPaired(host: String) {
        val set = preferences.tvPairedHostsCsv.split(",").filter { it.isNotBlank() }.toMutableSet()
        set.add(host)
        preferences.tvPairedHostsCsv = set.joinToString(",")
    }

    /**
     * Scans the current Wi-Fi network via mDNS/NSD for `_androidtvremote2._tcp.` TVs.
     */
    fun startTvDiscovery(durationMs: Long = 8000L) {
        stopDiscovery()
        if (nsdManager == null) {
            _state.value = _state.value.copy(
                status = TvConnectionStatus.ERROR,
                errorMessage = "Network discovery is not available on this device. Enter your TV's IP address manually."
            )
            return
        }

        _state.value = _state.value.copy(
            status = TvConnectionStatus.SCANNING,
            errorMessage = null,
            lastActionMessage = "Scanning Wi-Fi for Android TV / Mi TV..."
        )

        val discovered = linkedMapOf<String, DiscoveredTvDevice>()
        loadSavedTvOrNull()?.let { discovered[it.host] = it }

        try {
            multicastLock = wifiManager?.createMulticastLock("jarvis_tv_nsd")?.apply {
                setReferenceCounted(false)
                acquire()
            }
        } catch (_: Exception) {
        }

        val listener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(serviceType: String) {}

            override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                try {
                    @Suppress("DEPRECATION")
                    nsdManager.resolveService(serviceInfo, object : NsdManager.ResolveListener {
                        override fun onResolveFailed(info: NsdServiceInfo, errorCode: Int) {}

                        @Suppress("DEPRECATION")
                        override fun onServiceResolved(resolved: NsdServiceInfo) {
                            val hostAddr = resolved.hostAddresses
                                .firstOrNull { it is Inet4Address }?.hostAddress
                                ?: resolved.host?.hostAddress
                                ?: return
                            val cleanName = resolved.serviceName
                                ?.replace("\\032", " ")
                                ?.ifBlank { "Android TV" }
                                ?: "Android TV"
                            val port = if (resolved.port > 0) resolved.port else REMOTE_PORT
                            val device = DiscoveredTvDevice(
                                name = cleanName,
                                host = hostAddr,
                                port = port,
                                isPaired = isHostPaired(hostAddr)
                            )
                            discovered[hostAddr] = device
                            _state.value = _state.value.copy(
                                discoveredTvs = discovered.values.toList(),
                                lastActionMessage = "Found ${discovered.size} TV(s) on Wi-Fi."
                            )
                        }
                    })
                } catch (_: Exception) {
                }
            }

            override fun onServiceLost(serviceInfo: NsdServiceInfo) {}
            override fun onDiscoveryStopped(serviceType: String) {}

            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                _state.value = _state.value.copy(
                    status = TvConnectionStatus.ERROR,
                    errorMessage = "Wi-Fi TV scan could not start. Make sure Wi-Fi is on, or enter your TV's IP address below."
                )
            }

            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {}
        }

        activeDiscoveryListener = listener
        try {
            nsdManager.discoverServices(NSD_SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, listener)
        } catch (e: Exception) {
            _state.value = _state.value.copy(
                status = TvConnectionStatus.ERROR,
                errorMessage = NetworkErrorFormatter.formatTvError(e)
            )
            return
        }

        scope.launch {
            delay(durationMs)
            stopDiscovery()
            val cur = _state.value
            if (cur.status == TvConnectionStatus.SCANNING) {
                if (cur.discoveredTvs.isEmpty()) {
                    _state.value = cur.copy(
                        status = TvConnectionStatus.DISCONNECTED,
                        lastActionMessage = "No TV found automatically. Enter your TV's IP address from TV Settings → Network."
                    )
                } else {
                    _state.value = cur.copy(
                        status = TvConnectionStatus.DISCONNECTED,
                        lastActionMessage = "Found ${cur.discoveredTvs.size} TV(s). Tap one to pair or connect."
                    )
                }
            }
        }
    }

    fun stopDiscovery() {
        activeDiscoveryListener?.let { listener ->
            runCatching { nsdManager?.stopServiceDiscovery(listener) }
        }
        activeDiscoveryListener = null
        runCatching {
            if (multicastLock?.isHeld == true) {
                multicastLock?.release()
            }
        }
        multicastLock = null
    }

    /**
     * Connects directly if already paired, or starts PIN pairing flow on port 6467 if not yet paired.
     */
    fun connectOrPairTv(host: String, tvName: String = "Android TV", port: Int = REMOTE_PORT) {
        val cleanHost = host.trim()
        if (cleanHost.isBlank()) {
            _state.value = _state.value.copy(
                status = TvConnectionStatus.ERROR,
                errorMessage = "Enter your TV's IP address first (found in TV Settings → Network)."
            )
            return
        }

        stopDiscovery()
        scope.launch {
            if (isHostPaired(cleanHost)) {
                val connected = connectRemoteChannel(cleanHost, tvName, port)
                if (!connected) {
                    // Fallback to re-pairing if TV forgot our cert
                    startPairingChannel(cleanHost, tvName, port)
                }
            } else {
                startPairingChannel(cleanHost, tvName, port)
            }
        }
    }

    private suspend fun startPairingChannel(host: String, tvName: String, remotePort: Int) =
        withContext(Dispatchers.IO) {
            closePendingPairing()
            _state.value = _state.value.copy(
                status = TvConnectionStatus.CONNECTING,
                errorMessage = null,
                lastActionMessage = "Starting pairing handshake with $tvName ($host)..."
            )

            try {
                val (socket, serverCert) = openMtlsSocket(host, PAIRING_PORT)
                val input = socket.inputStream
                val output = socket.outputStream

                // 1. Send PairingRequest (msg field 10)
                val reqPayload = ProtoCodec.buildMessage {
                    writeVarintField(1, 2) // protocol_version = 2
                    writeVarintField(2, STATUS_OK)
                    writeMessageField(10) {
                        writeStringField(1, NSD_CLIENT_SERVICE_NAME)
                        writeStringField(2, "JARVIS HUD")
                    }
                }
                writeFramedMessage(output, reqPayload)
                val ack1 = readFramedMessage(input)
                val status1 = ProtoCodec.readTopLevelVarint(ack1, 2)
                if (status1 != STATUS_OK) {
                    throw IllegalStateException("TV rejected pairing start (status $status1).")
                }

                // 2. Send PairingOption (msg field 20)
                val optionPayload = ProtoCodec.buildMessage {
                    writeVarintField(1, 2)
                    writeVarintField(2, STATUS_OK)
                    writeMessageField(20) {
                        writeMessageField(1) { // input_encodings
                            writeVarintField(1, ENCODING_HEXADECIMAL)
                            writeVarintField(2, 6)
                        }
                        writeVarintField(3, ROLE_TYPE_INPUT)
                    }
                }
                writeFramedMessage(output, optionPayload)
                readFramedMessage(input) // Server pairing_option

                // 3. Send PairingConfiguration (msg field 30) -> triggers PIN overlay on TV!
                val configPayload = ProtoCodec.buildMessage {
                    writeVarintField(1, 2)
                    writeVarintField(2, STATUS_OK)
                    writeMessageField(30) {
                        writeMessageField(1) {
                            writeVarintField(1, ENCODING_HEXADECIMAL)
                            writeVarintField(2, 6)
                        }
                        writeVarintField(2, ROLE_TYPE_INPUT)
                    }
                }
                writeFramedMessage(output, configPayload)
                val ack3 = readFramedMessage(input)
                val status3 = ProtoCodec.readTopLevelVarint(ack3, 2)
                if (status3 != STATUS_OK) {
                    throw IllegalStateException("TV declined pairing options (status $status3).")
                }

                pendingPairingSocket = socket
                pendingPairingOut = output
                pendingPairingServerCert = serverCert
                pendingPairingHost = host
                pendingPairingName = tvName
                pendingPairingPort = remotePort

                _state.value = _state.value.copy(
                    status = TvConnectionStatus.PAIRING_PIN_REQUIRED,
                    errorMessage = null,
                    lastActionMessage = "Check your TV screen for the 6-character pairing PIN."
                )
            } catch (e: Exception) {
                closePendingPairing()
                _state.value = _state.value.copy(
                    status = TvConnectionStatus.ERROR,
                    errorMessage = NetworkErrorFormatter.formatTvError(e, host)
                )
            }
        }

    /**
     * Completes TV pairing by verifying the 6-character hex PIN displayed on the TV screen.
     */
    fun submitPairingPin(pinInput: String) {
        val cleanPin = pinInput.trim().uppercase().replace(" ", "")
        if (cleanPin.length < 4 || !cleanPin.all { it in '0'..'9' || it in 'A'..'F' }) {
            _state.value = _state.value.copy(
                errorMessage = "Enter the 6-character hex PIN shown on your TV (letters A-F and numbers 0-9)."
            )
            return
        }

        scope.launch {
            val socket = pendingPairingSocket
            val out = pendingPairingOut
            val serverCert = pendingPairingServerCert
            if (socket == null || out == null || serverCert == null) {
                _state.value = _state.value.copy(
                    status = TvConnectionStatus.ERROR,
                    errorMessage = "Pairing session expired. Tap Connect TV to request a new PIN."
                )
                return@launch
            }

            try {
                val (clientCert, _) = clientCreds
                val clientPub = clientCert.publicKey as RSAPublicKey
                val serverPub = serverCert.publicKey as RSAPublicKey

                val pinBytes = hexToBytes(cleanPin)
                if (pinBytes.size < 2) {
                    throw IllegalArgumentException("PIN is too short.")
                }
                val nonceSuffix = pinBytes.copyOfRange(1, pinBytes.size)
                val secretHash = computePairingSecret(clientPub, serverPub, nonceSuffix)

                if (secretHash[0] != pinBytes[0]) {
                    _state.value = _state.value.copy(
                        errorMessage = "That PIN doesn't match the code on the TV. Check all 6 characters and try again."
                    )
                    return@launch
                }

                // 4. Send PairingSecret (msg field 40)
                val secretPayload = ProtoCodec.buildMessage {
                    writeVarintField(1, 2)
                    writeVarintField(2, STATUS_OK)
                    writeMessageField(40) {
                        writeBytesField(1, secretHash)
                    }
                }
                writeFramedMessage(out, secretPayload)
                val ack4 = readFramedMessage(socket.inputStream)
                val status4 = ProtoCodec.readTopLevelVarint(ack4, 2)
                if (status4 != STATUS_OK) {
                    throw IllegalStateException("TV rejected the pairing secret (status $status4).")
                }

                val host = pendingPairingHost
                val name = pendingPairingName
                val port = pendingPairingPort
                closePendingPairing()

                markHostPaired(host)
                preferences.tvSavedHost = host
                preferences.tvSavedName = name
                preferences.tvSavedPort = port

                val pairedDevice = DiscoveredTvDevice(name = name, host = host, port = port, isPaired = true)
                val updatedList = (_state.value.discoveredTvs.filterNot { it.host == host } + pairedDevice)
                _state.value = _state.value.copy(
                    discoveredTvs = updatedList,
                    activeTv = pairedDevice
                )

                connectRemoteChannel(host, name, port)
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    status = TvConnectionStatus.ERROR,
                    errorMessage = NetworkErrorFormatter.formatTvError(e, pendingPairingHost)
                )
            }
        }
    }

    fun cancelPairing() {
        closePendingPairing()
        _state.value = _state.value.copy(
            status = TvConnectionStatus.DISCONNECTED,
            errorMessage = null,
            lastActionMessage = "TV pairing canceled."
        )
    }

    private suspend fun connectRemoteChannel(host: String, tvName: String, port: Int): Boolean =
        withContext(Dispatchers.IO) {
            disconnectRemoteOnly()
            _state.value = _state.value.copy(
                status = TvConnectionStatus.CONNECTING,
                errorMessage = null,
                lastActionMessage = "Connecting to $tvName..."
            )

            try {
                val (socket, _) = openMtlsSocket(host, port)
                val input = socket.inputStream
                val output = socket.outputStream

                remoteSocket = socket
                remoteOut = output

                // Handshake wait flags
                val readySignal = CompletableDeferred<Unit>()

                readerJob = scope.launch {
                    try {
                        while (isActive && !socket.isClosed) {
                            val packet = readFramedMessage(input)
                            val fields = ProtoCodec.parseTopLevelFields(packet)

                            // 1: remote_configure from TV -> reply with our RemoteConfigure & feature bitmask
                            if (fields.containsKey(1)) {
                                val cfg = ProtoCodec.buildMessage {
                                    writeMessageField(1) {
                                        writeVarintField(1, FEATURE_ACTIVE_MASK)
                                        writeMessageField(2) {
                                            writeStringField(1, android.os.Build.MODEL ?: "Android")
                                            writeStringField(2, android.os.Build.MANUFACTURER ?: "Stark")
                                            writeVarintField(3, 1)
                                            writeStringField(4, "11")
                                            writeStringField(5, context.packageName)
                                            writeStringField(6, "1.0")
                                        }
                                    }
                                }
                                writeFramedMessage(output, cfg)
                            }

                            // 2: remote_set_active from TV -> reply RemoteSetActive(active = FEATURE_ACTIVE_MASK)
                            if (fields.containsKey(2)) {
                                val activeMsg = ProtoCodec.buildMessage {
                                    writeMessageField(2) {
                                        writeVarintField(1, FEATURE_ACTIVE_MASK)
                                    }
                                }
                                writeFramedMessage(output, activeMsg)
                                if (!readySignal.isCompleted) readySignal.complete(Unit)
                            }

                            // 8: remote_ping_request -> reply 9: remote_ping_response with val1
                            val pingReq = fields[8]
                            if (pingReq != null) {
                                val pingVal = ProtoCodec.readTopLevelVarint(pingReq, 1) ?: 0
                                val pong = ProtoCodec.buildMessage {
                                    writeMessageField(9) {
                                        writeVarintField(1, pingVal)
                                    }
                                }
                                writeFramedMessage(output, pong)
                            }

                            // 40: remote_start (power/start status)
                            val startBytes = fields[40]
                            if (startBytes != null) {
                                val started = ProtoCodec.readTopLevelVarint(startBytes, 1) == 1
                                _state.value = _state.value.copy(isPoweredOn = started)
                                if (!readySignal.isCompleted) readySignal.complete(Unit)
                            }

                            // 50: remote_set_volume_level
                            val volBytes = fields[50]
                            if (volBytes != null) {
                                val vmax = ProtoCodec.readTopLevelVarint(volBytes, 6) ?: 100
                                val vcur = ProtoCodec.readTopLevelVarint(volBytes, 7) ?: 0
                                val vmuted = ProtoCodec.readTopLevelVarint(volBytes, 8) == 1
                                _state.value = _state.value.copy(
                                    volumeMax = vmax.coerceAtLeast(1),
                                    volumeLevel = vcur,
                                    isMuted = vmuted
                                )
                            }
                        }
                    } catch (_: Exception) {
                        if (!readySignal.isCompleted) {
                            readySignal.completeExceptionally(IllegalStateException("Disconnected from TV"))
                        }
                        if (_state.value.status == TvConnectionStatus.CONNECTED) {
                            _state.value = _state.value.copy(
                                status = TvConnectionStatus.DISCONNECTED,
                                errorMessage = "Lost Wi-Fi connection to $tvName. Tap Connect to reconnect."
                            )
                        }
                    }
                }

                // Wait briefly for handshake completion (some TVs accept commands immediately after socket open)
                withTimeoutOrNull(4500L) { readySignal.await() }

                preferences.tvSavedHost = host
                preferences.tvSavedName = tvName
                preferences.tvSavedPort = port

                val device = DiscoveredTvDevice(name = tvName, host = host, port = port, isPaired = true)
                _state.value = _state.value.copy(
                    status = TvConnectionStatus.CONNECTED,
                    activeTv = device,
                    errorMessage = null,
                    lastActionMessage = "Connected to $tvName ($host)"
                )
                true
            } catch (e: Exception) {
                disconnectRemoteOnly()
                _state.value = _state.value.copy(
                    status = TvConnectionStatus.ERROR,
                    errorMessage = NetworkErrorFormatter.formatTvError(e, host)
                )
                false
            }
        }

    fun sendKey(keyCode: Int, label: String): Boolean {
        val out = remoteOut
        if (out == null || _state.value.status != TvConnectionStatus.CONNECTED) {
            _state.value = _state.value.copy(
                errorMessage = "No TV is connected yet. Tap Connect TV on Wi-Fi first."
            )
            return false
        }

        scope.launch {
            try {
                val payload = ProtoCodec.buildMessage {
                    writeMessageField(10) { // remote_key_inject: key_code=1, direction=2
                        writeVarintField(1, keyCode)
                        writeVarintField(2, DIRECTION_SHORT)
                    }
                }
                synchronized(this@AndroidTvRemoteService) {
                    writeFramedMessage(out, payload)
                }
                val updatedMuted = if (keyCode == KEYCODE_VOLUME_MUTE) !_state.value.isMuted else _state.value.isMuted
                _state.value = _state.value.copy(
                    isMuted = updatedMuted,
                    lastActionMessage = "Sent $label to ${_state.value.activeTv?.name ?: "TV"}",
                    errorMessage = null
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    status = TvConnectionStatus.ERROR,
                    errorMessage = NetworkErrorFormatter.formatTvError(e, _state.value.activeTv?.host)
                )
            }
        }
        return true
    }

    fun launchApp(appLink: String, appLabel: String): Boolean {
        val out = remoteOut
        if (out == null || _state.value.status != TvConnectionStatus.CONNECTED) {
            _state.value = _state.value.copy(
                errorMessage = "Connect your TV first before launching $appLabel."
            )
            return false
        }

        scope.launch {
            try {
                val payload = ProtoCodec.buildMessage {
                    writeMessageField(90) { // remote_app_link_launch_request
                        writeStringField(1, appLink)
                    }
                }
                synchronized(this@AndroidTvRemoteService) {
                    writeFramedMessage(out, payload)
                }
                _state.value = _state.value.copy(
                    lastActionMessage = "Opening $appLabel on ${_state.value.activeTv?.name ?: "TV"}",
                    errorMessage = null
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    errorMessage = NetworkErrorFormatter.formatTvError(e, _state.value.activeTv?.host)
                )
            }
        }
        return true
    }

    fun disconnect() {
        stopDiscovery()
        closePendingPairing()
        disconnectRemoteOnly()
        _state.value = _state.value.copy(
            status = TvConnectionStatus.DISCONNECTED,
            lastActionMessage = "Disconnected from TV."
        )
    }

    private fun disconnectRemoteOnly() {
        readerJob?.cancel()
        readerJob = null
        runCatching { remoteOut?.close() }
        runCatching { remoteSocket?.close() }
        remoteOut = null
        remoteSocket = null
    }

    private fun closePendingPairing() {
        runCatching { pendingPairingOut?.close() }
        runCatching { pendingPairingSocket?.close() }
        pendingPairingOut = null
        pendingPairingSocket = null
        pendingPairingServerCert = null
    }

    private fun openMtlsSocket(host: String, port: Int): Pair<SSLSocket, X509Certificate> {
        val (cert, key) = clientCreds
        val keyStore = KeyStore.getInstance(KeyStore.getDefaultType()).apply {
            load(null, null)
            setKeyEntry("jarvis_tv_client", key, CharArray(0), arrayOf(cert))
        }
        val kmf = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm()).apply {
            init(keyStore, CharArray(0))
        }
        val trustAll = arrayOf<TrustManager>(object : X509TrustManager {
            override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) {}
            override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {}
            override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
        })
        val sslContext = SSLContext.getInstance("TLS").apply {
            init(kmf.keyManagers, trustAll, SecureRandom())
        }
        val socket = sslContext.socketFactory.createSocket() as SSLSocket
        socket.connect(InetSocketAddress(host, port), 5000)
        socket.soTimeout = 15000
        socket.startHandshake()
        val peerCert = socket.session.peerCertificates.firstOrNull() as? X509Certificate
            ?: throw IllegalStateException("TV did not provide a valid pairing certificate.")
        return socket to peerCert
    }

    private fun writeFramedMessage(out: OutputStream, payload: ByteArray) {
        val frame = ByteArrayOutputStream()
        ProtoCodec.writeRawVarint(frame, payload.size)
        frame.write(payload)
        out.write(frame.toByteArray())
        out.flush()
    }

    private fun readFramedMessage(input: InputStream): ByteArray {
        val length = ProtoCodec.readRawVarint(input)
        if (length <= 0 || length > 1_048_576) {
            throw EOFException("Invalid protobuf frame length: $length")
        }
        val buffer = ByteArray(length)
        var readTotal = 0
        while (readTotal < length) {
            val n = input.read(buffer, readTotal, length - readTotal)
            if (n < 0) throw EOFException("Unexpected end of stream")
            readTotal += n
        }
        return buffer
    }

    private fun computePairingSecret(
        clientPub: RSAPublicKey,
        serverPub: RSAPublicKey,
        nonceSuffix: ByteArray
    ): ByteArray {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(bigIntToUnsignedFixed(clientPub.modulus, 256))
        digest.update(bigIntToUnsignedMinimal(clientPub.publicExponent))
        digest.update(bigIntToUnsignedFixed(serverPub.modulus, 256))
        digest.update(bigIntToUnsignedMinimal(serverPub.publicExponent))
        digest.update(nonceSuffix)
        return digest.digest()
    }

    private fun bigIntToUnsignedFixed(value: BigInteger, length: Int): ByteArray {
        val raw = bigIntToUnsignedMinimal(value)
        if (raw.size == length) return raw
        if (raw.size > length) return raw.copyOfRange(raw.size - length, raw.size)
        return ByteArray(length - raw.size) + raw
    }

    private fun bigIntToUnsignedMinimal(value: BigInteger): ByteArray {
        val bytes = value.toByteArray()
        return if (bytes.size > 1 && bytes[0].toInt() == 0) {
            bytes.copyOfRange(1, bytes.size)
        } else {
            bytes
        }
    }

    private fun hexToBytes(hex: String): ByteArray {
        val even = if (hex.length % 2 == 1) "0$hex" else hex
        return ByteArray(even.length / 2) { i ->
            even.substring(i * 2, i * 2 + 2).toInt(16).toByte()
        }
    }

    private fun loadOrCreateClientCert(): Pair<X509Certificate, PrivateKey> {
        val savedCertB64 = preferences.tvClientCertBase64
        val savedKeyB64 = preferences.tvClientPrivateKeyBase64
        if (savedCertB64.isNotBlank() && savedKeyB64.isNotBlank()) {
            try {
                val certBytes = Base64.decode(savedCertB64, Base64.DEFAULT)
                val keyBytes = Base64.decode(savedKeyB64, Base64.DEFAULT)
                val cert = CertificateFactory.getInstance("X.509")
                    .generateCertificate(ByteArrayInputStream(certBytes)) as X509Certificate
                val key = KeyFactory.getInstance("RSA")
                    .generatePrivate(PKCS8EncodedKeySpec(keyBytes))
                return cert to key
            } catch (_: Exception) {
            }
        }

        val kpg = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }
        val keyPair = kpg.generateKeyPair()
        val certDer = SelfSignedX509Generator.generate(keyPair.public.encoded, keyPair.private)
        val cert = CertificateFactory.getInstance("X.509")
            .generateCertificate(ByteArrayInputStream(certDer)) as X509Certificate

        preferences.tvClientCertBase64 = Base64.encodeToString(certDer, Base64.NO_WRAP)
        preferences.tvClientPrivateKeyBase64 = Base64.encodeToString(keyPair.private.encoded, Base64.NO_WRAP)
        return cert to keyPair.private
    }

    companion object {
        const val NSD_SERVICE_TYPE = "_androidtvremote2._tcp."
        const val NSD_CLIENT_SERVICE_NAME = "androidtvremote2"
        const val PAIRING_PORT = 6467
        const val REMOTE_PORT = 6466

        private const val STATUS_OK = 200
        private const val ENCODING_HEXADECIMAL = 3
        private const val ROLE_TYPE_INPUT = 1
        private const val DIRECTION_SHORT = 3
        private const val FEATURE_ACTIVE_MASK = 622

        const val KEYCODE_HOME = 3
        const val KEYCODE_BACK = 4
        const val KEYCODE_UP = 19
        const val KEYCODE_DOWN = 20
        const val KEYCODE_LEFT = 21
        const val KEYCODE_RIGHT = 22
        const val KEYCODE_CENTER = 23
        const val KEYCODE_VOLUME_UP = 24
        const val KEYCODE_VOLUME_DOWN = 25
        const val KEYCODE_POWER = 26
        const val KEYCODE_MEDIA_PLAY_PAUSE = 85
        const val KEYCODE_VOLUME_MUTE = 164

        val POPULAR_TV_APPS = listOf(
            TvAppShortcut("YouTube", "https://www.youtube.com"),
            TvAppShortcut("Netflix", "netflix://"),
            TvAppShortcut("Prime Video", "https://app.primevideo.com"),
            TvAppShortcut("Disney+", "https://www.disneyplus.com"),
            TvAppShortcut("Spotify", "spotify://"),
            TvAppShortcut("Play Store", "market://launch?id=com.android.vending")
        )
    }
}

/**
 * Minimal Protobuf wire-format encoder & reader tailored for Android TV Remote v2 frames.
 */
private object ProtoCodec {
    class Writer {
        private val out = ByteArrayOutputStream()

        fun writeVarintField(fieldNumber: Int, value: Int) {
            writeRawVarint(out, (fieldNumber shl 3) or 0)
            writeRawVarint(out, value)
        }

        fun writeStringField(fieldNumber: Int, value: String) {
            writeBytesField(fieldNumber, value.toByteArray(Charsets.UTF_8))
        }

        fun writeBytesField(fieldNumber: Int, bytes: ByteArray) {
            writeRawVarint(out, (fieldNumber shl 3) or 2)
            writeRawVarint(out, bytes.size)
            out.write(bytes)
        }

        fun writeMessageField(fieldNumber: Int, block: Writer.() -> Unit) {
            val nested = Writer().apply(block).toByteArray()
            writeBytesField(fieldNumber, nested)
        }

        fun toByteArray(): ByteArray = out.toByteArray()
    }

    inline fun buildMessage(block: Writer.() -> Unit): ByteArray = Writer().apply(block).toByteArray()

    fun writeRawVarint(out: OutputStream, value: Int) {
        var v = value
        while ((v and 0x7F.inv()) != 0) {
            out.write((v and 0x7F) or 0x80)
            v = v ushr 7
        }
        out.write(v and 0x7F)
    }

    fun readRawVarint(input: InputStream): Int {
        var result = 0
        var shift = 0
        while (shift < 32) {
            val b = input.read()
            if (b == -1) throw EOFException("EOF reading varint")
            result = result or ((b and 0x7F) shl shift)
            if ((b and 0x80) == 0) return result
            shift += 7
        }
        throw IllegalStateException("Malformed varint")
    }

    fun parseTopLevelFields(data: ByteArray): Map<Int, ByteArray> {
        val map = mutableMapOf<Int, ByteArray>()
        var pos = 0
        while (pos < data.size) {
            val (tag, nextPos) = readVarintFromArray(data, pos)
            pos = nextPos
            val fieldNumber = tag ushr 3
            when (tag and 0x07) {
                0 -> { // varint
                    val (v, p2) = readVarintFromArray(data, pos)
                    pos = p2
                    map[fieldNumber] = byteArrayOf(
                        (v and 0xFF).toByte(),
                        ((v ushr 8) and 0xFF).toByte(),
                        ((v ushr 16) and 0xFF).toByte(),
                        ((v ushr 24) and 0xFF).toByte()
                    )
                }
                2 -> { // length-delimited
                    val (len, p2) = readVarintFromArray(data, pos)
                    pos = p2
                    val end = (pos + len).coerceAtMost(data.size)
                    map[fieldNumber] = data.copyOfRange(pos, end)
                    pos = end
                }
                1 -> pos = (pos + 8).coerceAtMost(data.size)
                5 -> pos = (pos + 4).coerceAtMost(data.size)
                else -> break
            }
        }
        return map
    }

    fun readTopLevelVarint(data: ByteArray, targetField: Int): Int? {
        var pos = 0
        while (pos < data.size) {
            val (tag, nextPos) = readVarintFromArray(data, pos)
            pos = nextPos
            val fieldNumber = tag ushr 3
            when (tag and 0x07) {
                0 -> {
                    val (v, p2) = readVarintFromArray(data, pos)
                    if (fieldNumber == targetField) return v
                    pos = p2
                }
                2 -> {
                    val (len, p2) = readVarintFromArray(data, pos)
                    pos = (p2 + len).coerceAtMost(data.size)
                }
                1 -> pos = (pos + 8).coerceAtMost(data.size)
                5 -> pos = (pos + 4).coerceAtMost(data.size)
                else -> break
            }
        }
        return null
    }

    private fun readVarintFromArray(data: ByteArray, start: Int): Pair<Int, Int> {
        var result = 0
        var shift = 0
        var pos = start
        while (pos < data.size && shift < 35) {
            val b = data[pos++].toInt() and 0xFF
            result = result or ((b and 0x7F) shl shift)
            if ((b and 0x80) == 0) return result to pos
            shift += 7
        }
        return result to pos
    }
}

/**
 * Generates a pure-DER self-signed X.509 v3 RSA-SHA256 certificate without BouncyCastle.
 */
private object SelfSignedX509Generator {

    private val OID_SHA256_RSA = byteArrayOf(
        0x2A, 0x86.toByte(), 0x48, 0x86.toByte(), 0xF7.toByte(), 0x0D, 0x01, 0x01, 0x0B
    )
    private val OID_COMMON_NAME = byteArrayOf(0x55, 0x04, 0x03)

    fun generate(subjectPublicKeyInfoDer: ByteArray, privateKey: PrivateKey): ByteArray {
        val serialBytes = ByteArray(8).apply { SecureRandom().nextBytes(this) }
        serialBytes[0] = (serialBytes[0].toInt() and 0x7F).toByte() // Ensure positive integer
        if (serialBytes[0].toInt() == 0) serialBytes[0] = 0x01

        val sigAlg = derSequence(derOid(OID_SHA256_RSA) + byteArrayOf(0x05, 0x00))
        val name = derSequence(
            derSet(
                derSequence(
                    derOid(OID_COMMON_NAME) + derUtf8("JARVIS_Mark_LXXXV")
                )
            )
        )
        val validity = derSequence(
            derUtcTime("240101000000Z") + derUtcTime("491231235959Z")
        )

        val versionField = derTag(0xA0, derInteger(byteArrayOf(0x02))) // v3 = 2
        val tbs = derSequence(
            versionField +
                derInteger(serialBytes) +
                sigAlg +
                name +
                validity +
                name +
                subjectPublicKeyInfoDer
        )

        val signer = Signature.getInstance("SHA256withRSA").apply {
            initSign(privateKey)
            update(tbs)
        }
        val signature = signer.sign()
        val bitStringSig = derTag(0x03, byteArrayOf(0x00) + signature)

        return derSequence(tbs + sigAlg + bitStringSig)
    }

    private fun derSequence(content: ByteArray) = derTag(0x30, content)
    private fun derSet(content: ByteArray) = derTag(0x31, content)
    private fun derOid(oid: ByteArray) = derTag(0x06, oid)
    private fun derUtf8(text: String) = derTag(0x0C, text.toByteArray(Charsets.UTF_8))
    private fun derUtcTime(utc: String) = derTag(0x17, utc.toByteArray(Charsets.US_ASCII))
    private fun derInteger(bytes: ByteArray) = derTag(0x02, bytes)

    private fun derTag(tag: Int, content: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(tag)
        val len = content.size
        when {
            len < 128 -> out.write(len)
            len < 256 -> {
                out.write(0x81)
                out.write(len)
            }
            else -> {
                out.write(0x82)
                out.write((len shr 8) and 0xFF)
                out.write(len and 0xFF)
            }
        }
        out.write(content)
        return out.toByteArray()
    }
}
