package com.example.linkpoint.protocol

import com.example.linkpoint.build.PrimBuildPackets
import com.example.linkpoint.scene.ColorRgba
import com.example.linkpoint.management.DirectoryCategory
import com.example.linkpoint.management.DirectorySearchResult
import com.example.linkpoint.management.GroupMembershipInfo
import com.example.linkpoint.management.GroupNoticeRecord
import com.example.linkpoint.management.GroupProfileInfo
import com.example.linkpoint.management.GroupRoleInfo
import com.example.linkpoint.management.GroupTitleInfo
import com.example.linkpoint.management.MuteEntry
import com.example.linkpoint.management.ParcelManagementInfo
import com.example.linkpoint.management.ParcelReturnType
import com.example.linkpoint.management.PayPriceInfo
import com.example.linkpoint.management.WorldManagementPackets
import com.example.linkpoint.scene.PrimShape
import com.example.linkpoint.scene.Quat
import com.example.linkpoint.scene.SceneObject
import com.example.linkpoint.scene.Vec3
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.SocketTimeoutException
import java.nio.ByteBuffer
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

sealed class SimEvent {
    data class RegionHandshakeReceived(
        val regionName: String,
        val simOwner: UUID,
        val waterHeight: Float,
        val regionFlags: Int,
        val regionId: UUID = UUID(0L, 0L),
        val cacheId: UUID = UUID(0L, 0L),
        val simAccess: Int = 0,
        val productName: String = ""
    ) : SimEvent()

    data class ProtocolAuditLog(val line: String) : SimEvent()

    data class ChatReceived(
        val fromName: String,
        val sourceId: UUID,
        val chatType: Int,
        val message: String,
        val position: Vec3,
        val sourceType: Int = 0,
        val audible: Int = 1
    ) : SimEvent()

    data class InstantMessageReceived(
        val fromAgentId: UUID,
        val fromName: String,
        val imSessionId: UUID,
        val message: String,
        val dialog: Int,
        val isAutoResponse: Boolean = false
    ) : SimEvent()

    data class FriendOnlineStatusChanged(
        val agentIds: List<UUID>,
        val isOnline: Boolean
    ) : SimEvent()

    data class PeerTypingStateChanged(
        val fromAgentId: UUID,
        val fromName: String,
        val imSessionId: UUID,
        val isTyping: Boolean
    ) : SimEvent()

    data class TeleportLureReceived(
        val fromAgentId: UUID,
        val fromName: String,
        val lureId: UUID,
        val message: String,
        val isTeleportRequest: Boolean = false
    ) : SimEvent()

    data class FriendshipOfferReceived(
        val fromAgentId: UUID,
        val fromName: String,
        val transactionId: UUID,
        val message: String
    ) : SimEvent()

    data class FriendshipResponseReceived(
        val fromAgentId: UUID,
        val fromName: String,
        val accepted: Boolean
    ) : SimEvent()

    data class GroupChatReceived(
        val sessionId: UUID,
        val groupName: String,
        val fromAgentId: UUID,
        val fromName: String,
        val message: String,
        val isNotice: Boolean = false
    ) : SimEvent()

    data class ObjectUpdated(val sceneObject: SceneObject) : SimEvent()
    data class AvatarObjectUpdated(
        val agentId: UUID,
        val localId: Int,
        val name: String?,
        val position: Vec3,
        val rotation: Quat,
        val scale: Vec3,
        val textureEntry: ParsedTextureEntry,
        val parentId: Int = 0
    ) : SimEvent()
    data class AvatarAnimationsUpdated(
        val agentId: UUID,
        val animations: List<LludpPackets.AvatarAnimationEntry>,
        val sourceObjectIds: List<UUID> = emptyList()
    ) : SimEvent()
    data class ObjectAnimationsUpdated(
        val objectId: UUID,
        val animations: List<LludpPackets.AvatarAnimationEntry>
    ) : SimEvent()
    data class TerseObjectUpdated(
        val localId: Int,
        val isAvatar: Boolean,
        val position: Vec3,
        val rotation: Quat,
        val textureEntry: ParsedTextureEntry? = null
    ) : SimEvent()
    data class AvatarAppearanceReceived(
        val agentId: UUID,
        val bakedTextures: ParsedTextureEntry,
        val visualParams: ByteArray
    ) : SimEvent()
    data class AvatarPropertiesReceived(
        val agentId: UUID,
        val imageId: UUID?,
        val flImageId: UUID?,
        val partnerId: UUID?,
        val aboutText: String,
        val firstLifeText: String,
        val bornOn: String,
        val profileUrl: String,
        val isOnline: Boolean
    ) : SimEvent()
    data class AgentWearablesReceived(
        val agentId: UUID,
        val wearableCount: Int,
        val wearableAssetIds: List<Pair<Int, UUID>>,
        val wearableItems: List<Triple<Int, UUID, UUID>> = emptyList()
    ) : SimEvent()
    data class AvatarAnimationReceived(
        val senderId: UUID,
        val animations: List<SignaledAnimation>,
        val objectSourceIds: List<UUID> = emptyList()
    ) : SimEvent()
    data class UuidNamesResolved(val names: Map<UUID, String>) : SimEvent()
    data class ObjectKilled(val localId: Int) : SimEvent()
    data class DeRezAckReceived(val transactionId: UUID, val success: Boolean) : SimEvent()
    data class ObjectCacheMissRequested(
        val regionHandle: Long,
        val misses: List<LludpPackets.ObjectCacheMissRequest>,
        val framedPackets: List<ByteArray>
    ) : SimEvent()
    data class ObjectPropertiesReceived(
        val objectId: UUID,
        val creatorId: UUID,
        val ownerId: UUID,
        val name: String,
        val description: String
    ) : SimEvent()

    data class ParcelPropertiesReceived(
        val parcel: LludpPackets.ParsedParcelProperties
    ) : SimEvent()

    data class SoundTriggered(
        val sound: LludpPackets.ParsedSoundTrigger
    ) : SimEvent()

    data class AttachedSoundReceived(
        val sound: LludpPackets.ParsedAttachedSound
    ) : SimEvent()

    data class AttachedSoundGainChanged(
        val change: LludpPackets.ParsedAttachedSoundGainChange
    ) : SimEvent()

    data class SoundsPreloaded(
        val entries: List<LludpPackets.ParsedPreloadSoundEntry>
    data class ScriptQuestionReceived(
        val taskId: UUID,
        val itemId: UUID,
        val objectName: String,
        val objectOwner: String,
        val questions: Int,
        val permissions: List<ScriptAndEconomyProtocol.LslPermissionInfo>,
        val hasDebitPermission: Boolean,
        val experienceId: UUID = UUID(0L, 0L)
    data class ScriptDialogReceived(
        val objectId: UUID,
        val ownerName: String,
        val message: String,
        val buttons: List<String>,
        val channel: Int,
        val isTextBox: Boolean
    data class MoneyBalanceReceived(
        val moneyBalance: Int,
        val transactionSuccess: Boolean,
        val description: String,
        val amount: Int = 0,
        val transactionType: Int = 0
    ) : SimEvent()

    data class CoarseLocationsUpdated(val locations: List<Vec3>) : SimEvent()
    data class TerrainPatchReceived(val patchX: Int, val patchY: Int, val avgHeight: Float) : SimEvent()
    data class MapBlockReceived(val x: Int, val y: Int, val name: String, val access: Int, val agents: Int) : SimEvent()
    data class DirectoryResultsReceived(
        val queryId: UUID,
        val category: DirectoryCategory,
        val results: List<DirectorySearchResult>
    ) : SimEvent()
    data class AgentGroupsUpdated(val groups: List<GroupMembershipInfo>) : SimEvent()
    data class GroupProfileReceived(val profile: GroupProfileInfo) : SimEvent()
    data class GroupTitlesReceived(val groupId: UUID, val titles: List<GroupTitleInfo>) : SimEvent()
    data class GroupRolesReceived(val groupId: UUID, val roles: List<GroupRoleInfo>) : SimEvent()
    data class GroupNoticesListReceived(val groupId: UUID, val notices: List<GroupNoticeRecord>) : SimEvent()
    data class ParcelInfoReceived(val parcel: ParcelManagementInfo) : SimEvent()
    data class ParcelPropertiesReceived(val parcel: ParcelManagementInfo) : SimEvent()
    data class MuteListSyncReceived(val filename: String, val cached: Boolean) : SimEvent()
    data class PayPriceReceived(val payPrice: PayPriceInfo) : SimEvent()
    data class MapSearchNotFound(val queryName: String) : SimEvent()
    data class TeleportProgressReceived(val flags: Int, val message: String) : SimEvent()
    data class TeleportFailedReceived(val reason: String, val alertMessages: List<String> = emptyList()) : SimEvent()
    data class TeleportLocalReceived(
        val locationId: Int,
        val position: Vec3,
        val lookAt: Vec3,
        val flags: Int
    data class EnableSimulatorReceived(
        val regionHandle: Long,
        val simIp: String,
        val simPort: Int,
    data class DisableSimulatorReceived(
        val regionHandle: Long = 0L
    data class PingUpdated(val pingMs: Int) : SimEvent()
    data class CircuitHealthChanged(
        val status: LayerHealthStatus,
        val detail: String,
        val packetsTx: Long,
        val packetsRx: Long,
        val retryAttempt: Int = 0,
        val maxRetries: Int = 3,
        val errorCategory: NetworkErrorCategory? = null
    ) : SimEvent()
    data class CircuitError(
        val message: String,
        val category: NetworkErrorCategory = NetworkErrorCategory.CIRCUIT_UNREACHABLE,
        val technicalDetail: String = message
    ) : SimEvent()
    data object LoggedOut : SimEvent()
}

/**
 * Native Kotlin Coroutine-driven LLUDP Circuit Engine (modeled on Linkpoint-kotlin & Linkpoint Next).
 * Features isolated per-packet exception boundaries, handshake watchdog retries, socket auto-recovery,
 * reliable packet ACK retransmission, and live Tx/Rx health telemetry.
 */
class LludpCircuitEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _events = MutableSharedFlow<SimEvent>(extraBufferCapacity = 160)
    val events: SharedFlow<SimEvent> = _events.asSharedFlow()

    private var socket: DatagramSocket? = null
    private var simAddress: InetAddress? = null
    private var simIpString: String = ""
    private var simPort: Int = 13000
    private var lastSession: LoginSessionResponse? = null

    private var agentId: UUID = UUID(0L, 0L)
    private var sessionId: UUID = UUID(0L, 0L)
    private var circuitCode: Int = 0

    private val seqCounter = AtomicInteger(1)
    private val circuitGeneration = AtomicInteger(0)
    private val running = AtomicBoolean(false)
    private val handshakeCompleted = AtomicBoolean(false)
    private val packetsTx = AtomicLong(0L)
    private val packetsRx = AtomicLong(0L)
    private val consecutiveSendErrors = AtomicInteger(0)
    private val lastRxTimestampMs = AtomicLong(0L)

    private val pendingAcks = ConcurrentLinkedQueue<Int>()
    private val unackedReliable = ConcurrentHashMap<Int, Pair<Long, ByteArray>>()
    val objectCache = RegionObjectCache()
    private val neighborSimulators = ConcurrentHashMap<Long, LludpPackets.NeighborSimulatorEndpoint>()
    private var circuitJob: Job? = null
    private var heartbeatJob: Job? = null
    private var lastPingSentMs: Long = 0L

    fun getNeighborSimulators(): Map<Long, LludpPackets.NeighborSimulatorEndpoint> = neighborSimulators.toMap()

    @Volatile var avatarPos = Vec3(128f, 128f, 25f)
    @Volatile var avatarYaw = 0f
    @Volatile var cameraEye = Vec3(124f, 124f, 28f)
    @Volatile var cameraAt = Vec3(1f, 0f, 0f)
    @Volatile var controlFlags = 0
    @Volatile var drawDistance = 96f

    companion object {
        private const val MAX_CIRCUIT_RETRIES = 3
        private const val HANDSHAKE_WATCHDOG_MS = 3500L
        private const val IDLE_DEGRADED_THRESHOLD_MS = 18000L
        private const val MAX_OBJECTS_PER_CACHE_MISS_PACKET = 64
    }

    fun connect(session: LoginSessionResponse) {
        disconnect(sendLogout = false)
        lastSession = session
        if (session.simIp.isBlank() || session.simPort !in 1..65535) {
            val msg = "Invalid simulator UDP endpoint: ${session.simIp}:${session.simPort}"
            ProtocolAuditLogger.logError("[HANDSHAKE] $msg")
            _events.tryEmit(SimEvent.ProtocolAuditLog("[HANDSHAKE ERROR] $msg"))
            _events.tryEmit(SimEvent.CircuitHealthChanged(LayerHealthStatus.FAILED, msg, 0, 0, errorCategory = NetworkErrorCategory.CIRCUIT_UNREACHABLE))
            _events.tryEmit(SimEvent.CircuitError(msg, NetworkErrorCategory.CIRCUIT_UNREACHABLE, msg))
            return
        }
        if (session.agentId == ProtocolAuditLogger.ZERO_UUID ||
            session.sessionId == ProtocolAuditLogger.ZERO_UUID ||
            session.circuitCode == 0
        ) {
            val msg = "Refusing UDP circuit with invalid login tokens (agent=${session.agentId}, session=${session.sessionId}, circuit=${session.circuitCode.toUInt()})"
            ProtocolAuditLogger.logError("[HANDSHAKE] $msg")
            _events.tryEmit(SimEvent.ProtocolAuditLog("[HANDSHAKE ERROR] $msg"))
            _events.tryEmit(SimEvent.CircuitHealthChanged(LayerHealthStatus.FAILED, msg, 0, 0, errorCategory = NetworkErrorCategory.PROTOCOL_PARSE))
            _events.tryEmit(SimEvent.CircuitError(msg, NetworkErrorCategory.PROTOCOL_PARSE, msg))
            return
        }
        agentId = session.agentId
        sessionId = session.sessionId
        circuitCode = session.circuitCode
        simIpString = session.simIp
        simPort = session.simPort
        seqCounter.set(1)
        packetsTx.set(0L)
        packetsRx.set(0L)
        consecutiveSendErrors.set(0)
        handshakeCompleted.set(false)
        lastRxTimestampMs.set(0L)

        running.set(true)
        val gen = circuitGeneration.incrementAndGet()
        circuitJob = scope.launch {
            runCircuitWithRecovery(gen)
        }
    }

    /**
     * Switches the active LLUDP circuit to a destination simulator during inter-region
     * `TeleportFinish` or `CrossedRegion` handoff without sending `LogoutRequest` to the
     * departing simulator, then performs `UseCircuitCode` + `CompleteAgentMovement` + `AgentThrottle`.
     */
    fun switchSimulator(
        newSimIp: String,
        newSimPort: Int,
        newSeedCapability: String? = null,
        newRegionHandle: Long = 0L,
        newCircuitCode: Int = this.circuitCode,
        newSessionId: UUID = this.sessionId,
        newAgentId: UUID = this.agentId
    ): Boolean {
        if (newSimIp.isBlank() || newSimPort !in 1..65535) {
            val msg = "Invalid destination simulator UDP endpoint: $newSimIp:$newSimPort"
            ProtocolAuditLogger.logError("[HANDSHAKE] $msg")
            _events.tryEmit(SimEvent.ProtocolAuditLog("[HANDSHAKE ERROR] $msg"))
            _events.tryEmit(SimEvent.CircuitError(msg, NetworkErrorCategory.CIRCUIT_UNREACHABLE, msg))
            return false
        }
        if (newAgentId == ProtocolAuditLogger.ZERO_UUID ||
            newSessionId == ProtocolAuditLogger.ZERO_UUID ||
            newCircuitCode == 0
        ) {
            val msg = "Cannot switch simulator without active circuit credentials"
            ProtocolAuditLogger.logError("[HANDSHAKE] $msg")
            _events.tryEmit(SimEvent.ProtocolAuditLog("[HANDSHAKE ERROR] $msg"))
            return false
        }

        // Tear down departing simulator circuit quietly (never send LogoutRequest during handoff)
        running.set(false)
        handshakeCompleted.set(false)
        heartbeatJob?.cancel()
        circuitJob?.cancel()
        runCatching { socket?.close() }
        socket = null
        unackedReliable.clear()
        pendingAcks.clear()
        if (newRegionHandle != 0L) {
            neighborSimulators.remove(newRegionHandle)
        }

        agentId = newAgentId
        sessionId = newSessionId
        circuitCode = newCircuitCode
        simIpString = newSimIp
        simPort = newSimPort

        lastSession = lastSession?.let { prev ->
            prev.copy(
                simIp = newSimIp,
                simPort = newSimPort,
                circuitCode = newCircuitCode,
                sessionId = newSessionId,
                agentId = newAgentId,
                seedCapability = newSeedCapability?.takeIf { it.isNotBlank() } ?: prev.seedCapability,
                regionX = if (newRegionHandle != 0L) LludpPackets.regionHandleToGridX(newRegionHandle) * 256 else prev.regionX,
                regionY = if (newRegionHandle != 0L) LludpPackets.regionHandleToGridY(newRegionHandle) * 256 else prev.regionY
            )
        }

        seqCounter.set(1)
        packetsTx.set(0L)
        packetsRx.set(0L)
        consecutiveSendErrors.set(0)
        lastRxTimestampMs.set(0L)

        running.set(true)
        val gen = circuitGeneration.incrementAndGet()
        circuitJob = scope.launch {
            runCircuitWithRecovery(gen)
        }
        return true
    }

    /**
     * Triggers an immediate manual circuit reconnect using the active login session.
     */
    fun reconnectCircuit(): Boolean {
        val session = lastSession ?: return false
        connect(session)
        return true
    }

    private suspend fun runCircuitWithRecovery(gen: Int) {
        val retryPolicy = RetryPolicy(maxAttempts = MAX_CIRCUIT_RETRIES, initialDelayMs = 1500L, maxDelayMs = 6000L)
        var attempt = 1

        while (running.get() && circuitGeneration.get() == gen && attempt <= MAX_CIRCUIT_RETRIES) {
            var openedSocket: DatagramSocket? = null
            try {
                emitHealth(
                    status = if (attempt == 1) LayerHealthStatus.CONNECTING else LayerHealthStatus.RETRYING,
                    detail = if (attempt == 1) "Opening UDP $simIpString:$simPort..." else "Reconnecting UDP ($attempt/$MAX_CIRCUIT_RETRIES)...",
                    retryAttempt = attempt
                )

                simAddress = InetAddress.getByName(simIpString)
                openedSocket = DatagramSocket().apply { soTimeout = 250 }
                if (!running.get() || circuitGeneration.get() != gen) {
                    runCatching { openedSocket.close() }
                    return
                }
                socket = openedSocket
                consecutiveSendErrors.set(0)

                sendHandshakeSequence()
                startHeartbeatLoop(gen)
                receiveLoop(gen, openedSocket)

                // If receiveLoop exited cleanly while stopped or superseded, exit without retrying
                if (!running.get() || circuitGeneration.get() != gen) return
            } catch (e: CancellationException) {
                runCatching { openedSocket?.close() }
                throw e
            } catch (e: Exception) {
                runCatching { openedSocket?.close() }
                if (!running.get() || circuitGeneration.get() != gen) return
                val classified = NetworkResilience.classifyException(
                    ProtocolLayer.LLUDP_CIRCUIT,
                    "$simIpString:$simPort",
                    e
                )
                heartbeatJob?.cancel()
                if (socket === openedSocket) {
                    socket = null
                }

                if (attempt < MAX_CIRCUIT_RETRIES && classified.category.isRetryable) {
                    val delayMs = retryPolicy.delayForAttempt(attempt)
                    val sec = "%.1f".format(delayMs / 1000f)
                    emitHealth(
                        status = LayerHealthStatus.RETRYING,
                        detail = "${classified.category.label} — retrying in ${sec}s ($attempt/$MAX_CIRCUIT_RETRIES)",
                        retryAttempt = attempt,
                        errorCategory = classified.category
                    )
                    _events.tryEmit(SimEvent.CircuitError(classified.userMessage, classified.category, classified.technicalDetail))
                    delay(delayMs)
                    attempt++
                } else {
                    emitHealth(
                        status = LayerHealthStatus.FAILED,
                        detail = classified.userMessage,
                        retryAttempt = attempt,
                        errorCategory = classified.category
                    )
                    _events.tryEmit(SimEvent.CircuitError(classified.userMessage, classified.category, classified.technicalDetail))
                    return
                }
            }
        }
    }

    private suspend fun sendHandshakeSequence() {
        val useCircuitBody = LludpPackets.buildUseCircuitCode(circuitCode, sessionId, agentId)
        val completeMoveBody = LludpPackets.buildCompleteAgentMovement(agentId, sessionId, circuitCode)
        val throttleBody = LludpPackets.buildAgentThrottle(agentId, sessionId, circuitCode)

        val tokenAudit = ProtocolAuditLogger.verifyOutboundCircuitTokens(
            agentId = agentId,
            sessionId = sessionId,
            circuitCode = circuitCode,
            useCircuitCodeBytes = useCircuitBody,
            completeAgentMovementBytes = completeMoveBody
        )
        tokenAudit.logLines.forEach { _events.tryEmit(SimEvent.ProtocolAuditLog(it)) }

        // Step 1: UseCircuitCode (transmitted directly on IO thread in strict sequence order)
        sendDirect(LludpPackets.MSG_USE_CIRCUIT_CODE, useCircuitBody, reliable = true)
        delay(80)
        // Step 2: CompleteAgentMovement
        sendDirect(LludpPackets.MSG_COMPLETE_AGENT_MOVEMENT, completeMoveBody, reliable = true)
        delay(80)
        // Step 3: AgentThrottle
        sendDirect(LludpPackets.MSG_AGENT_THROTTLE, throttleBody, reliable = true)
    }

    private fun startHeartbeatLoop(gen: Int) {
        heartbeatJob?.cancel()
        heartbeatJob = scope.launch {
            var tick = 0
            val startedMs = System.currentTimeMillis()
            var handshakeRetryCount = 0

            while (isActive && running.get() && circuitGeneration.get() == gen) {
                // 20Hz AgentUpdate (every 50ms) when moving, or 4Hz idle heartbeat
                val activeMove = controlFlags != 0
                if (activeMove || tick % 5 == 0) {
                    val halfYaw = avatarYaw * 0.5f
                    val rot = Quat(0f, 0f, kotlin.math.sin(halfYaw), kotlin.math.cos(halfYaw))
                    val body = LludpPackets.buildAgentUpdate(
                        agentId = agentId,
                        sessionId = sessionId,
                        bodyRot = rot,
                        headRot = rot,
                        cameraCenter = cameraEye,
                        cameraAt = cameraAt,
                        cameraLeft = Vec3(-cameraAt.y, cameraAt.x, 0f),
                        cameraUp = Vec3(0f, 0f, 1f),
                        farClip = drawDistance,
                        controlFlags = controlFlags
                    )
                    send(LludpPackets.MSG_AGENT_UPDATE, body, reliable = false, zeroCode = true)
                }

                // Retransmit unacked reliable packets & flush pending ACKs
                if (tick % 10 == 0) {
                    val now = System.currentTimeMillis()
                    unackedReliable.entries.forEach { (seq, pair) ->
                        val age = now - pair.first
                        if (age > 4500L) {
                            unackedReliable.remove(seq)
                        } else if (age > 1200L) {
                            transmitRaw(pair.second)
                        }
                    }
                    flushPendingAcks()

                    // Handshake watchdog: if no packets received yet, re-send UseCircuitCode/CompleteAgentMovement
                    val rx = packetsRx.get()
                    if (rx == 0L && now - startedMs > HANDSHAKE_WATCHDOG_MS * (handshakeRetryCount + 1)) {
                        if (handshakeRetryCount < MAX_CIRCUIT_RETRIES) {
                            handshakeRetryCount++
                            emitHealth(
                                status = LayerHealthStatus.RETRYING,
                                detail = "Awaiting simulator UDP reply (retry $handshakeRetryCount/$MAX_CIRCUIT_RETRIES)...",
                                retryAttempt = handshakeRetryCount,
                                errorCategory = NetworkErrorCategory.TIMEOUT
                            )
                            sendHandshakeSequence()
                        } else if (handshakeRetryCount == MAX_CIRCUIT_RETRIES) {
                            handshakeRetryCount++
                            emitHealth(
                                status = LayerHealthStatus.DEGRADED,
                                detail = "No UDP packets received from $simIpString:$simPort (NAT/firewall?)",
                                retryAttempt = MAX_CIRCUIT_RETRIES,
                                errorCategory = NetworkErrorCategory.CIRCUIT_UNREACHABLE
                            )
                            _events.tryEmit(
                                SimEvent.CircuitError(
                                    message = "Simulator $simIpString:$simPort did not answer UDP handshake. Tap Retry Circuit if on a restricted network.",
                                    category = NetworkErrorCategory.CIRCUIT_UNREACHABLE,
                                    technicalDetail = "[LLUDP] 0 packets received after $MAX_CIRCUIT_RETRIES handshake attempts (Tx=${packetsTx.get()})"
                                )
                            )
                        }
                    } else if (rx > 0L) {
                        val silenceMs = now - lastRxTimestampMs.get()
                        if (silenceMs > IDLE_DEGRADED_THRESHOLD_MS) {
                            emitHealth(
                                status = LayerHealthStatus.DEGRADED,
                                detail = "No packets for ${silenceMs / 1000}s (Tx:${packetsTx.get()} Rx:$rx)",
                                errorCategory = NetworkErrorCategory.TIMEOUT
                            )
                        }
                    }
                }
                tick++
                delay(50)
            }
        }
    }

    private fun receiveLoop(gen: Int, sock: DatagramSocket) {
        val buffer = ByteArray(4096)
        val datagram = DatagramPacket(buffer, buffer.size)
        while (running.get() && circuitGeneration.get() == gen) {
            try {
                sock.receive(datagram)
                if (!running.get() || circuitGeneration.get() != gen) break
                val rxCount = packetsRx.incrementAndGet()
                lastRxTimestampMs.set(System.currentTimeMillis())
                if (rxCount == 1L) {
                    emitHealth(
                        status = LayerHealthStatus.HEALTHY,
                        detail = "Circuit active ($simIpString:$simPort)"
                    )
                }

                // Isolate per-packet parsing so one malformed datagram never kills the UDP circuit
                try {
                    val decoded = LludpPackets.decodePacket(datagram.data, datagram.length) ?: continue
                    if ((decoded.flags and LludpPackets.FLAG_RELIABLE) != 0) {
                        pendingAcks.add(decoded.sequenceNumber)
                    }
                    for (ack in decoded.acks) {
                        unackedReliable.remove(ack)
                    }
                    val sourceIp = datagram.address?.hostAddress.orEmpty()
                    val sourcePort = datagram.port
                    handleDecodedPacket(decoded, sourceIp, sourcePort)
                } catch (_: Exception) {
                    // Safely ignore single malformed packet without dropping simulator circuit
                }
            } catch (_: SocketTimeoutException) {
                // Normal poll timeout so we can check running flag cleanly
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (running.get() && circuitGeneration.get() == gen) throw e
                break
            }
        }
    }

    internal fun decodeAndDispatchForTesting(framedPacket: ByteArray) {
        val decoded = LludpPackets.decodePacket(framedPacket, framedPacket.size) ?: return
        handleDecodedPacket(decoded)
    internal fun configureIdentityForTest(testAgentId: UUID, testSessionId: UUID, testCircuitCode: Int = 1) {
        agentId = testAgentId
        sessionId = testSessionId
        circuitCode = testCircuitCode
    }

    internal fun processRawDatagramForTest(raw: ByteArray, length: Int = raw.size): LludpPackets.DecodedPacket? {
        val decoded = LludpPackets.decodePacket(raw, length) ?: return null
        if ((decoded.flags and LludpPackets.FLAG_RELIABLE) != 0) {
            pendingAcks.add(decoded.sequenceNumber)
        for (ack in decoded.acks) {
            unackedReliable.remove(ack)
        return decoded
    }

    private fun handleDecodedPacket(pkt: LludpPackets.DecodedPacket) {
    private fun handleDecodedPacket(
        pkt: LludpPackets.DecodedPacket,
        sourceIp: String = simIpString,
        sourcePort: Int = simPort
    ) {
        val buf = pkt.payload
        when (pkt.messageId) {
            LludpPackets.MSG_START_PING_CHECK -> {
                if (buf.remaining() >= 1) {
                    val pingId = buf.get()
                    send(LludpPackets.MSG_COMPLETE_PING_CHECK, LludpPackets.buildCompletePingCheck(pingId), reliable = false)
                    val now = System.currentTimeMillis()
                    if (lastPingSentMs > 0) {
                        val rtt = ((now - lastPingSentMs) / 20L).toInt().coerceIn(18, 450)
                        _events.tryEmit(SimEvent.PingUpdated(rtt))
                    }
                    lastPingSentMs = now
                }
            }
            LludpPackets.MSG_PACKET_ACK -> {
                if (buf.remaining() >= 1) {
                    val count = buf.get().toInt() and 0xFF
                    repeat(count) {
                        if (buf.remaining() >= 4) unackedReliable.remove(buf.int)
                    }
                }
            }
            LludpPackets.MSG_REGION_HANDSHAKE -> {
                val parsed = LludpPackets.parseRegionHandshake(buf)
                if (parsed != null) {
                    val replyFlags = LludpPackets.REGION_HANDSHAKE_SUPPORTS_SELF_APPEARANCE
                    val replyBytes = LludpPackets.buildRegionHandshakeReply(
                        agentId = agentId,
                        sessionId = sessionId,
                        flags = replyFlags
                    )
                    val handshakeReport = ProtocolAuditLogger.verifyRegionHandshake(
                        handshake = parsed,
                        agentId = agentId,
                        sessionId = sessionId,
                        replyFlags = replyFlags,
                        replyBytes = replyBytes
                    )
                    handshakeReport.logLines.forEach { _events.tryEmit(SimEvent.ProtocolAuditLog(it)) }

                    sendDirect(
                        LludpPackets.MSG_REGION_HANDSHAKE_REPLY,
                        replyBytes,
                        reliable = true
                    )
                    // Request our worn wearables & profile immediately on region entry
                    send(
                        LludpPackets.MSG_AGENT_WEARABLES_REQUEST,
                        LludpPackets.buildAgentWearablesRequest(agentId, sessionId),
                        reliable = true
                    )
                    send(
                        LludpPackets.MSG_AVATAR_PROPERTIES_REQUEST,
                        LludpPackets.buildAvatarPropertiesRequest(agentId, sessionId, agentId),
                        reliable = true
                    )
                    send(
                        LludpPackets.MSG_MONEY_BALANCE_REQUEST,
                        LludpPackets.buildMoneyBalanceRequest(agentId, sessionId, UUID.randomUUID()),
                        reliable = true,
                        zeroCode = LludpPackets.isMessageZeroCoded(LludpPackets.MSG_MONEY_BALANCE_REQUEST)
                    )
                    handshakeCompleted.set(true)
                    emitHealth(
                        status = LayerHealthStatus.HEALTHY,
                        detail = "Connected • ${parsed.regionName} (Tx:${packetsTx.get()} Rx:${packetsRx.get()})"
                    )
                    _events.tryEmit(
                        SimEvent.RegionHandshakeReceived(
                            regionName = parsed.regionName,
                            simOwner = parsed.simOwner,
                            waterHeight = parsed.waterHeight,
                            regionFlags = parsed.regionFlags,
                            regionId = parsed.regionId,
                            cacheId = parsed.cacheId,
                            simAccess = parsed.simAccess,
                            productName = parsed.productName
                        )
                    )
                }
            }
            LludpPackets.MSG_CHAT_FROM_SIMULATOR -> {
                if (buf.remaining() >= 25) {
                    val nameLen = buf.get().toInt() and 0xFF
                    val fromName = LludpPackets.readCString(buf, nameLen)
                    val sourceId = LludpPackets.readUuid(buf)
                    LludpPackets.readUuid(buf) // OwnerId
                    var sourceType = 0
                    var chatType = 1
                    var audible = 1
                    if (buf.remaining() >= 3) {
                        sourceType = buf.get().toInt() and 0xFF
                        chatType = buf.get().toInt() and 0xFF
                        audible = buf.get().toInt() // Signed S8: -1 = Not, 0 = Barely, 1 = Fully
                    }
                    val pos = if (buf.remaining() >= 12) Vec3(buf.float, buf.float, buf.float) else Vec3(128f, 128f, 25f)
                    val msgLen = if (buf.remaining() >= 2) buf.short.toInt() and 0xFFFF else 0
                    val msg = LludpPackets.readCString(buf, msgLen)
                    if (msg.isNotBlank() && audible > 0) {
                        _events.tryEmit(SimEvent.ChatReceived(fromName, sourceId, chatType, msg, pos, sourceType, audible))
                    }
                }
            }
            LludpPackets.MSG_ONLINE_NOTIFICATION -> {
                val onlineIds = SocialProtocolPackets.parsePresenceNotification(buf)
                if (onlineIds.isNotEmpty()) {
                    _events.tryEmit(SimEvent.FriendOnlineStatusChanged(onlineIds, isOnline = true))
                }
            }
            LludpPackets.MSG_OFFLINE_NOTIFICATION -> {
                val offlineIds = SocialProtocolPackets.parsePresenceNotification(buf)
                if (offlineIds.isNotEmpty()) {
                    _events.tryEmit(SimEvent.FriendOnlineStatusChanged(offlineIds, isOnline = false))
                }
            }
            LludpPackets.MSG_IMPROVED_INSTANT_MESSAGE -> {
                val decoded = SocialProtocolPackets.decodeImprovedInstantMessage(buf)
                if (decoded != null) {
                    dispatchRoutedInstantMessage(SocialProtocolPackets.routeInstantMessage(decoded))
                }
            }
            LludpPackets.MSG_OBJECT_UPDATE -> parseObjectUpdate(buf)
            LludpPackets.MSG_OBJECT_UPDATE_COMPRESSED -> parseObjectUpdateCompressed(buf)
            LludpPackets.MSG_OBJECT_UPDATE_CACHED -> parseObjectUpdateCached(buf)
            LludpPackets.MSG_IMPROVED_TERSE_OBJECT_UPDATE -> parseImprovedTerseObjectUpdate(buf)
            LludpPackets.MSG_AVATAR_ANIMATION,
            LludpPackets.MSG_OBJECT_ANIMATION -> {
                SceneObjectDecoder.decodeAvatarAnimationPacket(buf)?.let { decoded ->
                    _events.tryEmit(
                        SimEvent.AvatarAnimationReceived(
                            senderId = decoded.senderId,
                            animations = decoded.animations,
                            objectSourceIds = decoded.objectSourceIds
                        )
                    )
                }
            }
            LludpPackets.MSG_AVATAR_ANIMATION -> parseAvatarAnimation(buf)
            LludpPackets.MSG_OBJECT_ANIMATION -> parseObjectAnimation(buf)
            LludpPackets.MSG_AVATAR_APPEARANCE -> parseAvatarAppearance(buf)
            LludpPackets.MSG_AVATAR_PROPERTIES_REPLY -> parseAvatarPropertiesReply(buf)
            LludpPackets.MSG_AGENT_WEARABLES_UPDATE -> parseAgentWearablesUpdate(buf)
            LludpPackets.MSG_UUID_NAME_REPLY -> parseUuidNameReply(buf)
            LludpPackets.MSG_KILL_OBJECT -> {
                if (buf.remaining() >= 1) {
                    val count = buf.get().toInt() and 0xFF
                    repeat(count) {
                        if (buf.remaining() >= 4) {
                            val killedId = buf.int
                            objectCache.remove(killedId)
                            _events.tryEmit(SimEvent.ObjectKilled(killedId))
                        }
                    }
                }
            }
            LludpPackets.MSG_COARSE_LOCATION_UPDATE -> {
                if (buf.remaining() >= 1) {
                    val count = buf.get().toInt() and 0xFF
                    val list = mutableListOf<Vec3>()
                    repeat(count) {
                        if (buf.remaining() >= 3) {
                            val x = (buf.get().toInt() and 0xFF).toFloat()
                            val y = (buf.get().toInt() and 0xFF).toFloat()
                            val z = ((buf.get().toInt() and 0xFF) * 4).toFloat()
                            list.add(Vec3(x, y, z))
                        }
                    }
                    _events.tryEmit(SimEvent.CoarseLocationsUpdated(list))
                }
            }
            LludpPackets.MSG_LAYER_DATA -> {
                if (buf.remaining() >= 6) {
                    val layerType = buf.get().toInt() and 0xFF
                    if (layerType == 0x4C) {
                        val patchLen = buf.short.toInt() and 0xFFFF
                        if (patchLen >= 4 && buf.remaining() >= 4) {
                            val header = buf.int
                            val px = (header and 0x0F).coerceIn(0, 15)
                            val py = ((header shr 4) and 0x0F).coerceIn(0, 15)
                            val avgH = 21f + ((header shr 8) and 0x1F) * 0.45f
                            _events.tryEmit(SimEvent.TerrainPatchReceived(px, py, avgH))
                        }
                    }
                }
            }
            LludpPackets.MSG_TELEPORT_START -> {
                val flags = if (buf.remaining() >= 4) buf.int else 0
                _events.tryEmit(SimEvent.TeleportProgressReceived(flags, "Starting teleport..."))
            }
            LludpPackets.MSG_TELEPORT_PROGRESS -> {
                val parsed = LludpPackets.parseTeleportProgress(buf)
                if (parsed != null) {
                    _events.tryEmit(
                        SimEvent.TeleportProgressReceived(
                            flags = parsed.teleportFlags,
                            message = parsed.message.ifBlank { "Teleporting..." }
                        )
                    )
                }
            }
            LludpPackets.MSG_TELEPORT_FAILED -> {
                val parsed = LludpPackets.parseTeleportFailed(buf)
                if (parsed != null) {
                    _events.tryEmit(
                        SimEvent.TeleportFailedReceived(
                            reason = parsed.reason,
                            alertMessages = parsed.alertMessages
                        )
                    )
                }
            }
            LludpPackets.MSG_TELEPORT_LOCAL -> {
                val parsed = LludpPackets.parseTeleportLocal(buf)
                if (parsed != null) {
                    avatarPos = parsed.position
                    _events.tryEmit(
                        SimEvent.TeleportLocalReceived(
                            locationId = parsed.locationId,
                            position = parsed.position,
                            lookAt = parsed.lookAt,
                            flags = parsed.teleportFlags
                        )
                    )
                }
            }
            LludpPackets.MSG_MAP_BLOCK_REPLY -> {
                if (buf.remaining() >= 38) {
                    LludpPackets.readUuid(buf)
                    buf.int
                    val count = buf.get().toInt() and 0xFF
                    repeat(count) {
                        if (buf.remaining() >= 10) {
                            val x = buf.short.toInt() and 0xFFFF
                            val y = buf.short.toInt() and 0xFFFF
                            val nameLen = buf.get().toInt() and 0xFF
                            val name = LludpPackets.readCString(buf, nameLen)
                            val access = if (buf.remaining() >= 1) buf.get().toInt() and 0xFF else 13
                            if (buf.remaining() >= 4) buf.int
                            if (buf.remaining() >= 1) buf.get()
                            val agents = if (buf.remaining() >= 1) buf.get().toInt() and 0xFF else 0
                            if (buf.remaining() >= 16) LludpPackets.readUuid(buf)
                            if (x == 0 && y == 0 || access == 255) {
                                if (name.isNotBlank()) {
                                    _events.tryEmit(SimEvent.MapSearchNotFound(name))
                                }
                            } else if (name.isNotBlank()) {
                                _events.tryEmit(SimEvent.MapBlockReceived(x, y, name, access, agents))
                            }
                        }
                    }
                }
            }
            LludpPackets.MSG_OBJECT_PROPERTIES -> {
                if (buf.remaining() >= 50) {
                    val count = buf.get().toInt() and 0xFF
                    repeat(count) {
                        if (buf.remaining() >= 64) {
                            val objId = LludpPackets.readUuid(buf)
                            val creatorId = LludpPackets.readUuid(buf)
                            val ownerId = LludpPackets.readUuid(buf)
                            LludpPackets.readUuid(buf)
                            if (buf.remaining() >= 28) buf.position(buf.position() + 28)
                            if (buf.remaining() >= 25) buf.position(buf.position() + 25)
                            val nameLen = if (buf.remaining() >= 1) buf.get().toInt() and 0xFF else 0
                            val name = LludpPackets.readCString(buf, nameLen)
                            val descLen = if (buf.remaining() >= 1) buf.get().toInt() and 0xFF else 0
                            val desc = LludpPackets.readCString(buf, descLen)
                            _events.tryEmit(SimEvent.ObjectPropertiesReceived(objId, creatorId, ownerId, name, desc))
                        }
                    }
                }
            }
            LludpPackets.MSG_PARCEL_PROPERTIES -> {
                val parsed = LludpPackets.parseParcelProperties(buf)
                if (parsed != null) {
                    _events.tryEmit(SimEvent.ParcelPropertiesReceived(parsed))
                }
            }
            LludpPackets.MSG_SOUND_TRIGGER -> {
                val parsed = LludpPackets.parseSoundTrigger(buf)
                if (parsed != null) {
                    _events.tryEmit(SimEvent.SoundTriggered(parsed))
                }
            }
            LludpPackets.MSG_ATTACHED_SOUND -> {
                val parsed = LludpPackets.parseAttachedSound(buf)
                if (parsed != null) {
                    _events.tryEmit(SimEvent.AttachedSoundReceived(parsed))
                }
            }
            LludpPackets.MSG_ATTACHED_SOUND_GAIN_CHANGE -> {
                val parsed = LludpPackets.parseAttachedSoundGainChange(buf)
                if (parsed != null) {
                    _events.tryEmit(SimEvent.AttachedSoundGainChanged(parsed))
                }
            }
            LludpPackets.MSG_PRELOAD_SOUND -> {
                val entries = LludpPackets.parsePreloadSound(buf)
                if (entries.isNotEmpty()) {
                    _events.tryEmit(SimEvent.SoundsPreloaded(entries))
                }
            LludpPackets.MSG_SCRIPT_QUESTION -> {
                val parsed = LludpPackets.parseScriptQuestion(buf)
                if (parsed != null && parsed.questions != 0) {
                    _events.tryEmit(
                        SimEvent.ScriptQuestionReceived(
                            taskId = parsed.taskId,
                            itemId = parsed.itemId,
                            objectName = parsed.objectName,
                            objectOwner = parsed.objectOwner,
                            questions = parsed.questions,
                            permissions = parsed.permissions,
                            hasDebitPermission = parsed.hasDebitPermission,
                            experienceId = parsed.experienceId
                        )
            LludpPackets.MSG_SCRIPT_DIALOG -> {
                val parsed = LludpPackets.parseScriptDialog(buf)
                        SimEvent.ScriptDialogReceived(
                            objectId = parsed.objectId,
                            ownerName = parsed.ownerName,
                            message = parsed.message,
                            buttons = parsed.buttons,
                            channel = parsed.chatChannel,
                            isTextBox = parsed.isTextBox
            LludpPackets.MSG_ENABLE_SIMULATOR -> {
                val parsed = LludpPackets.parseEnableSimulator(buf)
                    neighborSimulators[parsed.regionHandle] = LludpPackets.NeighborSimulatorEndpoint(
                        regionHandle = parsed.regionHandle,
                        simIp = parsed.simIp,
                        simPort = parsed.simPort
                        SimEvent.EnableSimulatorReceived(
            LludpPackets.MSG_MONEY_BALANCE_REPLY -> {
                val parsed = LludpPackets.parseMoneyBalanceReply(buf, hasRoutedTargetHeader = false)
                        SimEvent.MoneyBalanceReceived(
                            moneyBalance = parsed.moneyBalance,
                            transactionSuccess = parsed.transactionSuccess,
                            description = parsed.description,
                            amount = parsed.amount,
                            transactionType = parsed.transactionType
            LludpPackets.MSG_ROUTED_MONEY_BALANCE_REPLY -> {
                val parsed = LludpPackets.parseMoneyBalanceReply(buf, hasRoutedTargetHeader = true)
            LludpPackets.MSG_DISABLE_SIMULATOR -> {
                val matched = neighborSimulators.entries.firstOrNull { (_, ep) ->
                    ep.simIp == sourceIp && ep.simPort == sourcePort
                } ?: if (sourceIp.isBlank() && neighborSimulators.size == 1) {
                    neighborSimulators.entries.firstOrNull()
                } else null

                val removedHandle = matched?.key ?: 0L
                val effectiveIp = matched?.value?.simIp ?: sourceIp.ifBlank { simIpString }
                val effectivePort = matched?.value?.simPort ?: if (sourcePort > 0) sourcePort else simPort
                if (removedHandle != 0L) {
                    neighborSimulators.remove(removedHandle)
                    SimEvent.DisableSimulatorReceived(
                        simIp = effectiveIp,
                        simPort = effectivePort,
                        regionHandle = removedHandle
            }
            LludpPackets.MSG_LOGOUT_REPLY -> {
                _events.tryEmit(SimEvent.LoggedOut)
            }
            LludpPackets.MSG_DEREZ_ACK -> {
                if (buf.remaining() >= 17) {
                    val ack = PrimBuildPackets.parseDeRezAckPayload(buf)
                    _events.tryEmit(SimEvent.DeRezAckReceived(ack.transactionId, ack.success))
            WorldManagementPackets.MSG_DIR_PEOPLE_REPLY -> {
                val (queryId, results) = WorldManagementPackets.parseDirPeopleReply(buf)
                _events.tryEmit(SimEvent.DirectoryResultsReceived(queryId, DirectoryCategory.PEOPLE, results))
            }
            WorldManagementPackets.MSG_DIR_PLACES_REPLY -> {
                val (queryId, results) = WorldManagementPackets.parseDirPlacesReply(buf)
                _events.tryEmit(SimEvent.DirectoryResultsReceived(queryId, DirectoryCategory.PLACES, results))
            WorldManagementPackets.MSG_DIR_GROUPS_REPLY -> {
                val (queryId, results) = WorldManagementPackets.parseDirGroupsReply(buf)
                _events.tryEmit(SimEvent.DirectoryResultsReceived(queryId, DirectoryCategory.GROUPS, results))
            WorldManagementPackets.MSG_DIR_EVENTS_REPLY -> {
                val (queryId, results) = WorldManagementPackets.parseDirEventsReply(buf)
                _events.tryEmit(SimEvent.DirectoryResultsReceived(queryId, DirectoryCategory.EVENTS, results))
            WorldManagementPackets.MSG_AGENT_GROUP_DATA_UPDATE -> {
                val groups = WorldManagementPackets.parseAgentGroupDataUpdate(buf)
                if (groups.isNotEmpty()) {
                    _events.tryEmit(SimEvent.AgentGroupsUpdated(groups))
            WorldManagementPackets.MSG_GROUP_PROFILE_REPLY -> {
                WorldManagementPackets.parseGroupProfileReply(buf)?.let {
                    _events.tryEmit(SimEvent.GroupProfileReceived(it))
            WorldManagementPackets.MSG_GROUP_TITLES_REPLY -> {
                val (groupId, titles) = WorldManagementPackets.parseGroupTitlesReply(buf)
                if (groupId != ZERO_UUID) {
                    _events.tryEmit(SimEvent.GroupTitlesReceived(groupId, titles))
            WorldManagementPackets.MSG_GROUP_ROLE_DATA_REPLY -> {
                val (groupId, roles) = WorldManagementPackets.parseGroupRoleDataReply(buf)
                    _events.tryEmit(SimEvent.GroupRolesReceived(groupId, roles))
            WorldManagementPackets.MSG_GROUP_NOTICES_LIST_REPLY -> {
                val (groupId, notices) = WorldManagementPackets.parseGroupNoticesListReply(buf)
                    _events.tryEmit(SimEvent.GroupNoticesListReceived(groupId, notices))
            WorldManagementPackets.MSG_PARCEL_INFO_REPLY -> {
                WorldManagementPackets.parseParcelInfoReply(buf)?.let {
                    _events.tryEmit(SimEvent.ParcelInfoReceived(it))
            WorldManagementPackets.MSG_PARCEL_PROPERTIES -> {
                WorldManagementPackets.parseParcelProperties(buf)?.let {
                    _events.tryEmit(SimEvent.ParcelPropertiesReceived(it))
            WorldManagementPackets.MSG_MUTE_LIST_UPDATE -> {
                WorldManagementPackets.parseMuteListUpdate(buf)?.let { (_, filename) ->
                    _events.tryEmit(SimEvent.MuteListSyncReceived(filename = filename, cached = false))
            WorldManagementPackets.MSG_USE_CACHED_MUTE_LIST -> {
                _events.tryEmit(SimEvent.MuteListSyncReceived(filename = "", cached = true))
            WorldManagementPackets.MSG_PAY_PRICE_REPLY -> {
                WorldManagementPackets.parsePayPriceReply(buf)?.let {
                    _events.tryEmit(SimEvent.PayPriceReceived(it))
                }
            }
        }
    }

    internal fun dispatchRawPacketForTesting(raw: ByteArray, length: Int = raw.size) {
        val decoded = LludpPackets.decodePacket(raw, length) ?: return
        handleDecodedPacket(decoded)
    }

    private fun parseObjectUpdate(buf: ByteBuffer) {
        if (buf.remaining() < 11) return
        val regionHandle = buf.long
        buf.short // TimeDilation
        val count = buf.get().toInt() and 0xFF
        repeat(count) {
            if (buf.remaining() < 48) return
            val localId = buf.int
            val state = buf.get().toInt() and 0xFF
            val fullId = LludpPackets.readUuid(buf)
            val crc = buf.int
            val pCode = buf.get().toInt() and 0xFF
            buf.get() // Material
            buf.get() // ClickAction
            val sx = buf.float.coerceIn(0.01f, 64f)
            val sy = buf.float.coerceIn(0.01f, 64f)
            val sz = buf.float.coerceIn(0.01f, 64f)

            val objDataLen = if (buf.remaining() >= 1) buf.get().toInt() and 0xFF else return
            if (buf.remaining() < objDataLen) return
            val objStart = buf.position()
            buf.position(objStart + objDataLen)

            if (buf.remaining() < 31) return
            val parentId = buf.int
            val updateFlags = buf.int
            val pathCurve = buf.get().toInt() and 0xFF
            val profileCurve = buf.get().toInt() and 0xFF
            // Skip exact 21 fixed prim shape bytes:
            // PathBegin(2)+PathEnd(2)+PathScaleX/Y(2)+PathShearX/Y(2)+PathTwist(1)+PathTwistBegin(1)+
            // PathRadiusOffset(1)+PathTaperX/Y(2)+PathRevolutions(1)+PathSkew(1)+
            // ProfileBegin(2)+ProfileEnd(2)+ProfileHollow(2) = 21 bytes
            buf.position(buf.position() + 21)

            // Decode ObjectData now that we know whether this is a root object (world coords) or child/attachment (signed local coords)
            val afterShapePos = buf.position()
            val isChildOrAttachment = parentId != 0
            var pos = if (isChildOrAttachment) Vec3(0f, 0f, 0f) else Vec3(128f, 128f, 25f)
            var rot = Quat()
            buf.position(objStart)
            when {
                objDataLen >= 76 -> {
                    // 76-byte full avatar block: 16B footplane + 12B pos + 12B vel + 12B acc + 12B rot + 12B angVel
                    buf.position(objStart + 16)
                    val px = buf.float; val py = buf.float; val pz = buf.float
                    pos = clampObjectPosition(px, py, pz, isChildOrAttachment)
                    buf.position(objStart + 52)
                    rot = LludpPackets.readLlQuaternion(buf)
                }
                objDataLen >= 60 -> {
                    // 60-byte standard prim/attachment block: 12B pos + 12B vel + 12B acc + 12B rot + 12B angVel
                    val px = buf.float; val py = buf.float; val pz = buf.float
                    pos = clampObjectPosition(px, py, pz, isChildOrAttachment)
                    buf.position(objStart + 36)
                    rot = LludpPackets.readLlQuaternion(buf)
                }
                objDataLen >= 48 -> {
                    // 48-byte compressed avatar block: 16B footplane + 6B pos + 6B vel + 6B acc + 8B rot + 6B angVel
                    buf.position(objStart + 16)
                    pos = readQuantizedPosition(buf, isChildOrAttachment)
                    buf.position(objStart + 34)
                    rot = readQuantizedQuat(buf)
                }
                objDataLen >= 32 -> {
                    // 32-byte compressed prim/attachment block: 6B pos + 6B vel + 6B acc + 8B rot + 6B angVel
                    pos = readQuantizedPosition(buf, isChildOrAttachment)
                    buf.position(objStart + 18)
                    rot = readQuantizedQuat(buf)
                }
                objDataLen >= 12 -> {
                    val px = buf.float; val py = buf.float; val pz = buf.float
                    pos = clampObjectPosition(px, py, pz, isChildOrAttachment)
                }
            }
            buf.position(afterShapePos)

            // TextureEntry (2-byte length)
            val teLen = if (buf.remaining() >= 2) buf.short.toInt() and 0xFFFF else return
            if (buf.remaining() < teLen) return
            val teBytes = ByteArray(teLen)
            buf.get(teBytes)
            val texEntry = SlBinaryParsers.parseTextureEntry(teBytes)

            // TextureAnim (1-byte length)
            val animLen = if (buf.remaining() >= 1) buf.get().toInt() and 0xFF else return
            if (buf.remaining() < animLen) return
            buf.position(buf.position() + animLen)

            // NameValue (2-byte length) — carries Avatar FirstName/LastName/Title
            val nvLen = if (buf.remaining() >= 2) buf.short.toInt() and 0xFFFF else return
            if (buf.remaining() < nvLen) return
            val nvStr = LludpPackets.readCString(buf, nvLen)
            val nameValues = SlBinaryParsers.parseNameValues(nvStr)

            // Data (2-byte length)
            val dataLen = if (buf.remaining() >= 2) buf.short.toInt() and 0xFFFF else return
            if (buf.remaining() < dataLen) return
            buf.position(buf.position() + dataLen)

            // Text (1-byte length) + TextColor (4B)
            val textLen = if (buf.remaining() >= 1) buf.get().toInt() and 0xFF else return
            if (buf.remaining() < textLen + 4) return
            val hoverText = LludpPackets.readCString(buf, textLen)
            buf.int // TextColor

            // MediaURL (1-byte length)
            val mediaLen = if (buf.remaining() >= 1) buf.get().toInt() and 0xFF else return
            if (buf.remaining() < mediaLen) return
            buf.position(buf.position() + mediaLen)

            // PSBlock (1-byte length)
            val psLen = if (buf.remaining() >= 1) buf.get().toInt() and 0xFF else return
            if (buf.remaining() < psLen) return
            val psBytes = ByteArray(psLen)
            if (psLen > 0) buf.get(psBytes)

            // ExtraParams (1-byte length) — contains Flexi (0x10), Light (0x20), Sculpt (0x30), Mesh (0x60)
            val extraLen = if (buf.remaining() >= 1) buf.get().toInt() and 0xFF else return
            if (buf.remaining() < extraLen) return
            val extraBytes = ByteArray(extraLen)
            buf.get(extraBytes)
            val decodedBlocks = SceneObjectDecoder.decodeUncompressedBlocks(psBytes, extraBytes)
            val extraParams = decodedBlocks.extraParams

            // Trailing Sound (16B) + OwnerID (16B) + Gain (4B) + Flags (1B) + Radius (4B) + JointType (1B) + JointPivot (12B) + JointAxis (12B) = 66B
            var ownerId = UUID(0L, 0L)
            if (buf.remaining() >= 66) {
                LludpPackets.readUuid(buf) // Sound
                ownerId = LludpPackets.readUuid(buf)
                buf.position(buf.position() + 34)
            }

            if (pCode == 47) {
                val avName = SlBinaryParsers.extractAvatarName(nameValues)
                _events.tryEmit(
                    SimEvent.AvatarObjectUpdated(
                        agentId = fullId,
                        localId = localId,
                        name = avName,
                        position = pos,
                        rotation = rot,
                        scale = Vec3(sx, sy, sz),
                        textureEntry = texEntry,
                        parentId = parentId
                    )
                )
            } else {
                val attachmentPoint = SlBinaryParsers.decodeAttachmentPoint(state, parentId)
                val attachItemId = nameValues["AttachItemID"]?.trim()?.let { raw ->
                    runCatching { UUID.fromString(raw) }.getOrNull()?.takeIf { it != UUID(0L, 0L) }
                }
                val shape = primShapeFromCurves(pCode, pathCurve, profileCurve)
                val isAnimesh = extraParams.isAnimatedObject ||
                    (updateFlags and SlBinaryParsers.OBJECT_FLAG_ANIM_SOURCE) != 0
                val label = hoverText.takeIf { it.isNotBlank() }
                    ?: if (attachmentPoint in 31..38) "HUD Attachment #$localId"
                    else if (attachmentPoint in 1..56) "Attachment #$localId"
                    else if (isAnimesh) "Animesh #$localId"
                    else if (extraParams.isMesh) "Mesh #$localId"
                    else "Object #$localId"
                val sceneObject = SceneObject(
                    localId = localId,
                    uuid = fullId,
                    parentId = parentId,
                    ownerId = ownerId,
                    name = label,
                    description = if (extraParams.isMesh) "Streamed SL Mesh" else "Streamed LLUDP Object (PCode=$pCode)",
                    pCode = pCode,
                    shape = shape,
                    position = pos,
                    rotation = rot,
                    scale = Vec3(sx, sy, sz),
                    color = texEntry.defaultColor,
                    meshAssetId = extraParams.meshAssetId,
                    isMesh = extraParams.isMesh,
                    defaultTextureId = texEntry.defaultTextureId,
                    faceTextures = texEntry.faceTextures,
                    faceColors = texEntry.faceColors,
                    isScripted = (updateFlags and 0x00000004) != 0,
                    isPhysical = (updateFlags and 0x00000001) != 0,
                    isPhantom = (updateFlags and 0x00000020) != 0,
                    attachmentPoint = attachmentPoint,
                    crc = crc,
                    updateFlags = updateFlags,
                    itemId = attachItemId,
                    renderMaterialIds = extraParams.renderMaterialIds,
                    partData = decodedBlocks.partData,
                    flexibleParams = extraParams.flexibleParams,
                    lightParams = extraParams.lightParams,
                    sculptParams = extraParams.sculptParams
                val defaultMat = if (extraParams.defaultRenderMaterialId != null) {
                    texEntry.defaultMaterial.copy(renderMaterialId = extraParams.defaultRenderMaterialId)
                } else {
                    texEntry.defaultMaterial
                },
                _events.tryEmit(
                    SimEvent.ObjectUpdated(
                        SceneObject(
                            localId = localId,
                            uuid = fullId,
                            parentId = parentId,
                            ownerId = ownerId,
                            name = label,
                            description = if (extraParams.isMesh) "Streamed SL Mesh" else "Streamed LLUDP Object (PCode=$pCode)",
                            pCode = pCode,
                            shape = shape,
                            position = pos,
                            rotation = rot,
                            scale = Vec3(sx, sy, sz),
                            color = texEntry.defaultColor,
                            meshAssetId = extraParams.meshAssetId,
                            isMesh = extraParams.isMesh,
                            defaultTextureId = texEntry.defaultTextureId,
                            faceTextures = texEntry.faceTextures,
                            faceColors = texEntry.faceColors,
                            isFullbright = texEntry.defaultFullbright,
                            glow = texEntry.defaultGlow,
                            isScripted = (updateFlags and 0x00000004) != 0,
                            isPhysical = (updateFlags and 0x00000001) != 0,
                            isPhantom = (updateFlags and 0x00000020) != 0,
                            attachmentPoint = attachmentPoint
                            description = when {
                                isAnimesh -> "Streamed SL Animesh"
                                extraParams.isMesh -> "Streamed SL Mesh"
                                else -> "Streamed LLUDP Object (PCode=$pCode)"
                            defaultMaterial = defaultMat,
                            faceMaterials = texEntry.faceMaterials,
                            isFullbright = texEntry.isDefaultFullbright,
                            isAnimesh = isAnimesh,
                        )
                )
                objectCache.put(regionHandle, sceneObject)
                _events.tryEmit(SimEvent.ObjectUpdated(sceneObject))
            }
        }
    }

    private fun parseObjectUpdateCompressed(buf: ByteBuffer) {
        if (buf.remaining() < 11) return
        val regionHandle = buf.long
        buf.short // TimeDilation
        val count = buf.get().toInt() and 0xFF
        repeat(count) {
            if (buf.remaining() < 6) return
            val updateFlags = buf.int
            val dataLen = buf.short.toInt() and 0xFFFF
            if (dataLen < 68 || buf.remaining() < dataLen) return
            val blockEnd = (buf.position() + dataLen).coerceAtMost(buf.limit())

            try {
                val fullId = LludpPackets.readUuid(buf)
                val localId = buf.int
                val pCode = buf.get().toInt() and 0xFF
                val state = buf.get().toInt() and 0xFF
                val crc = buf.int
                buf.get() // Material
                buf.get() // ClickAction
                val sx = buf.float.coerceIn(0.01f, 64f)
                val sy = buf.float.coerceIn(0.01f, 64f)
                val sz = buf.float.coerceIn(0.01f, 64f)
                val rawPx = buf.float
                val rawPy = buf.float
                val rawPz = buf.float
                val rot = LludpPackets.readLlQuaternion(buf)
                val compFlags = buf.int
                val ownerId = LludpPackets.readUuid(buf)

                if ((compFlags and 0x80) != 0 && buf.remaining() >= 12) {
                    buf.position(buf.position() + 12) // AngularVelocity
                }
                var parentId = 0
                if ((compFlags and 0x20) != 0 && buf.remaining() >= 4) {
                    parentId = buf.int
                }
                val pos = clampObjectPosition(rawPx, rawPy, rawPz, isChildOrAttachment = parentId != 0)
                if ((compFlags and 0x02) != 0 && buf.remaining() >= 1) {
                    buf.get() // Tree species
                }
                if ((compFlags and 0x01) != 0 && buf.remaining() >= 1) {
                    val spLen = buf.get().toInt() and 0xFF
                    if (buf.remaining() >= spLen) buf.position(buf.position() + spLen)
                }
                var hoverText = ""
                if ((compFlags and 0x04) != 0) {
                    hoverText = readNullTerminatedUtf8(buf, blockEnd)
                    if (blockEnd - buf.position() >= 4) buf.int // TextColor
                }
                if ((compFlags and 0x200) != 0) {
                    readNullTerminatedUtf8(buf, blockEnd) // MediaURL
                }
                val decodedBlocks = SceneObjectDecoder.readCompressedParticleAndExtraParams(
                    buf = buf,
                    compFlags = compFlags,
                    blockEnd = blockEnd
                )
                val extraParams = decodedBlocks.extraParams

                if ((compFlags and 0x10) != 0 && blockEnd - buf.position() >= 25) {
                    buf.position(buf.position() + 25) // SoundUUID(16)+Gain(4)+Flags(1)+Radius(4)
                }
                var nameValues: Map<String, String> = emptyMap()
                if ((compFlags and 0x100) != 0) {
                    val nvStr = readNullTerminatedUtf8(buf, blockEnd)
                    nameValues = SlBinaryParsers.parseNameValues(nvStr)
                }

                // Prim shape block (23 bytes) + TextureEntry (4-byte length) for PCode 9
                var pathCurve = 16
                var profileCurve = 1
                var texEntry = ParsedTextureEntry()
                if (pCode == 9 && blockEnd - buf.position() >= 27) {
                    pathCurve = buf.get().toInt() and 0xFF
                    // PathBegin(2)+PathEnd(2)+PathScaleX/Y(2)+PathShearX/Y(2)+PathTwist(1)+PathTwistBegin(1)+
                    // PathRadiusOffset(1)+PathTaperX/Y(2)+PathRevolutions(1)+PathSkew(1) = 15 bytes
                    buf.position(buf.position() + 15)
                    profileCurve = buf.get().toInt() and 0xFF
                    buf.position(buf.position() + 6) // ProfileBegin(2)+ProfileEnd(2)+ProfileHollow(2)
                    val teLen = buf.int
                    if (teLen in 1..(blockEnd - buf.position())) {
                        val teBytes = ByteArray(teLen)
                        buf.get(teBytes)
                        texEntry = SlBinaryParsers.parseTextureEntry(teBytes)
                    }
                } else if (pCode == 47 && blockEnd - buf.position() >= 20) {
                    val teLen = buf.int
                    if (teLen in 16..(blockEnd - buf.position())) {
                        val teBytes = ByteArray(teLen)
                        buf.get(teBytes)
                        texEntry = SlBinaryParsers.parseTextureEntry(teBytes)
                    }
                }

                if (pCode == 47) {
                    val avName = SlBinaryParsers.extractAvatarName(nameValues)
                    _events.tryEmit(
                        SimEvent.AvatarObjectUpdated(
                            agentId = fullId,
                            localId = localId,
                            name = avName,
                            position = pos,
                            rotation = rot,
                            scale = Vec3(sx, sy, sz),
                            textureEntry = texEntry,
                            parentId = parentId
                        )
                    )
                } else {
                    val attachmentPoint = SlBinaryParsers.decodeAttachmentPoint(state, parentId)
                    val attachItemId = nameValues["AttachItemID"]?.trim()?.let { raw ->
                        runCatching { UUID.fromString(raw) }.getOrNull()?.takeIf { it != UUID(0L, 0L) }
                    }
                    val isAnimesh = extraParams.isAnimatedObject ||
                        (updateFlags and SlBinaryParsers.OBJECT_FLAG_ANIM_SOURCE) != 0
                    val label = hoverText.takeIf { it.isNotBlank() }
                        ?: if (attachmentPoint in 31..38) "HUD Attachment #$localId"
                        else if (attachmentPoint in 1..56) "Attachment #$localId"
                        else if (isAnimesh) "Animesh #$localId"
                        else if (extraParams.isMesh) "Mesh #$localId"
                        else "Prim #$localId"
                    val sceneObject = SceneObject(
                        localId = localId,
                        uuid = fullId,
                        parentId = parentId,
                        ownerId = ownerId,
                        name = label,
                        description = if (extraParams.isMesh) "Streamed SL Mesh" else "Compressed LLUDP Object (PCode=$pCode)",
                        pCode = pCode,
                        shape = primShapeFromCurves(pCode, pathCurve, profileCurve),
                        position = pos,
                        rotation = rot,
                        scale = Vec3(sx, sy, sz),
                        color = texEntry.defaultColor,
                        meshAssetId = extraParams.meshAssetId,
                        isMesh = extraParams.isMesh,
                        defaultTextureId = texEntry.defaultTextureId,
                        faceTextures = texEntry.faceTextures,
                        faceColors = texEntry.faceColors,
                        isScripted = (updateFlags and 0x00000004) != 0,
                        isPhysical = (updateFlags and 0x00000001) != 0,
                        isPhantom = (updateFlags and 0x00000020) != 0,
                        attachmentPoint = attachmentPoint,
                        crc = crc,
                        updateFlags = updateFlags,
                        itemId = attachItemId,
                        renderMaterialIds = extraParams.renderMaterialIds,
                        partData = decodedBlocks.partData,
                        flexibleParams = extraParams.flexibleParams,
                        lightParams = extraParams.lightParams,
                        sculptParams = extraParams.sculptParams
                    val defaultMat = if (extraParams.defaultRenderMaterialId != null) {
                        texEntry.defaultMaterial.copy(renderMaterialId = extraParams.defaultRenderMaterialId)
                    } else {
                        texEntry.defaultMaterial
                    },
                    _events.tryEmit(
                        SimEvent.ObjectUpdated(
                            SceneObject(
                                localId = localId,
                                uuid = fullId,
                                parentId = parentId,
                                ownerId = ownerId,
                                name = label,
                                description = if (extraParams.isMesh) "Streamed SL Mesh" else "Compressed LLUDP Object (PCode=$pCode)",
                                pCode = pCode,
                                shape = primShapeFromCurves(pCode, pathCurve, profileCurve),
                                position = pos,
                                rotation = rot,
                                scale = Vec3(sx, sy, sz),
                                color = texEntry.defaultColor,
                                meshAssetId = extraParams.meshAssetId,
                                isMesh = extraParams.isMesh,
                                defaultTextureId = texEntry.defaultTextureId,
                                faceTextures = texEntry.faceTextures,
                                faceColors = texEntry.faceColors,
                                isFullbright = texEntry.defaultFullbright,
                                glow = texEntry.defaultGlow,
                                isScripted = (updateFlags and 0x00000004) != 0,
                                isPhysical = (updateFlags and 0x00000001) != 0,
                                isPhantom = (updateFlags and 0x00000020) != 0,
                                attachmentPoint = attachmentPoint
                                description = when {
                                    isAnimesh -> "Streamed SL Animesh"
                                    extraParams.isMesh -> "Streamed SL Mesh"
                                    else -> "Compressed LLUDP Object (PCode=$pCode)"
                                defaultMaterial = defaultMat,
                                faceMaterials = texEntry.faceMaterials,
                                isFullbright = texEntry.isDefaultFullbright,
                                isAnimesh = isAnimesh,
                            )
                    )
                    objectCache.put(regionHandle, sceneObject)
                    _events.tryEmit(SimEvent.ObjectUpdated(sceneObject))
                }
            } finally {
                buf.position(blockEnd)
            }
        }
    }

    private fun parseObjectUpdateCached(buf: ByteBuffer) {
        val parsed = LludpPackets.parseObjectUpdateCached(buf) ?: return
        val resolution = objectCache.resolveCachedBatch(parsed)
        for (hit in resolution.hits) {
            _events.tryEmit(SimEvent.ObjectUpdated(hit))
        }
        if (resolution.misses.isNotEmpty()) {
            val framedPackets = ArrayList<ByteArray>()
            for (batch in resolution.misses.chunked(MAX_OBJECTS_PER_CACHE_MISS_PACKET)) {
                val body = LludpPackets.buildRequestMultipleObjects(
                    agentId = agentId,
                    sessionId = sessionId,
                    misses = batch
                )
                val framed = frameAndTrack(
                    messageId = LludpPackets.MSG_REQUEST_MULTIPLE_OBJECTS,
                    body = body,
                    reliable = true,
                    zeroCode = true,
                    forceZeroCode = true
                )
                framedPackets.add(framed)
                if (running.get()) {
                    scope.launch { transmitRaw(framed) }
                }
            }
            _events.tryEmit(
                SimEvent.ObjectCacheMissRequested(
                    regionHandle = parsed.regionHandle,
                    misses = resolution.misses,
                    framedPackets = framedPackets
                )
            )
        }
    }

    private fun parseImprovedTerseObjectUpdate(buf: ByteBuffer) {
        if (buf.remaining() < 11) return
        buf.long // RegionHandle
        buf.short // TimeDilation
        val count = buf.get().toInt() and 0xFF
        repeat(count) {
            if (buf.remaining() < 1) return
            val dataLen = buf.get().toInt() and 0xFF
            if (buf.remaining() < dataLen || dataLen < 30) return
            val endPos = buf.position() + dataLen
            val localId = buf.int
            buf.get() // State
            val isAvatarByte = buf.get().toInt() and 0xFF
            val isAvatar = isAvatarByte != 0
            if (isAvatar) {
                if (endPos - buf.position() < 16) { buf.position(endPos); return@repeat }
                buf.position(buf.position() + 16) // CollisionPlane (Vec4)
            }
            var parsedPos: Vec3? = null
            var parsedRot: Quat? = null
            if (endPos - buf.position() >= 32) {
                val rawPx = buf.float
                val rawPy = buf.float
                val rawPz = buf.float
                buf.position(buf.position() + 12) // Velocity(6B) + Acceleration(6B)
                parsedRot = readQuantizedQuat(buf)
                // Both world prims/attachments and seated avatars (`parentId != 0`) can receive signed parent-relative offsets in ImprovedTerseObjectUpdate
                parsedPos = Vec3(
                    if (rawPx.isFinite()) rawPx.coerceIn(-256f, 512f) else 0f,
                    if (rawPy.isFinite()) rawPy.coerceIn(-256f, 512f) else 0f,
                    if (rawPz.isFinite()) rawPz.coerceIn(-256f, 4096f) else 0f
                )
            }
            buf.position(endPos)
            // Optional TextureEntry (2-byte length) — carries updated textures or avatar baked textures
            var parsedTe: ParsedTextureEntry? = null
            if (buf.remaining() >= 2) {
                val teLen = buf.short.toInt() and 0xFFFF
                if (teLen > 0 && buf.remaining() >= teLen) {
                    val teBytes = ByteArray(teLen)
                    buf.get(teBytes)
                    if (teLen >= 16) {
                        parsedTe = SlBinaryParsers.parseTextureEntry(teBytes)
                    }
                } else if (buf.remaining() >= teLen) {
                    buf.position(buf.position() + teLen)
                }
            }
            if (parsedPos != null && parsedRot != null) {
                _events.tryEmit(
                    SimEvent.TerseObjectUpdated(
                        localId = localId,
                        isAvatar = isAvatar,
                        position = parsedPos,
                        rotation = parsedRot,
                        textureEntry = parsedTe
                    )
                )
            }
        }
    }

    private fun parseAvatarAnimation(buf: ByteBuffer) {
        val parsed = LludpPackets.parseAvatarAnimation(buf) ?: return
        _events.tryEmit(
            SimEvent.AvatarAnimationsUpdated(
                agentId = parsed.agentId,
                animations = parsed.animations,
                sourceObjectIds = parsed.sourceObjectIds
            )
        )
    }

    private fun parseObjectAnimation(buf: ByteBuffer) {
        val parsed = LludpPackets.parseObjectAnimation(buf) ?: return
        _events.tryEmit(
            SimEvent.ObjectAnimationsUpdated(
                objectId = parsed.objectId,
                animations = parsed.animations
            )
        )
    }

    private fun parseAvatarAppearance(buf: ByteBuffer) {
        if (buf.remaining() < 19) return
        val avatarId = LludpPackets.readUuid(buf)
        buf.get() // IsTrial
        val teLen = buf.short.toInt() and 0xFFFF
        if (buf.remaining() < teLen) return
        val teBytes = ByteArray(teLen)
        buf.get(teBytes)
        val bakedTex = SlBinaryParsers.parseTextureEntry(teBytes)

        var visualParams = ByteArray(0)
        if (buf.remaining() >= 1) {
            val vpCount = buf.get().toInt() and 0xFF
            if (buf.remaining() >= vpCount) {
                visualParams = ByteArray(vpCount)
                buf.get(visualParams)
            }
        }
        _events.tryEmit(
            SimEvent.AvatarAppearanceReceived(
                agentId = avatarId,
                bakedTextures = bakedTex,
                visualParams = visualParams
            )
        )
    }

    private fun parseAgentWearablesUpdate(buf: ByteBuffer) {
        if (buf.remaining() < 37) return
        val avatarId = LludpPackets.readUuid(buf)
        LludpPackets.readUuid(buf) // SessionID
        buf.int // SerialNum
        val count = buf.get().toInt() and 0xFF
        val wearables = mutableListOf<Pair<Int, UUID>>()
        val wearableItems = mutableListOf<Triple<Int, UUID, UUID>>()
        val zeroUuid = UUID(0L, 0L)
        repeat(count) {
            if (buf.remaining() < 33) return@repeat
            val itemId = LludpPackets.readUuid(buf)
            val assetId = LludpPackets.readUuid(buf)
            val wearableType = buf.get().toInt() and 0xFF
            if (assetId != zeroUuid) {
                wearables.add(wearableType to assetId)
            }
            if (itemId != zeroUuid || assetId != zeroUuid) {
                wearableItems.add(Triple(wearableType, itemId, assetId))
            }
        }
        _events.tryEmit(SimEvent.AgentWearablesReceived(avatarId, wearables.size, wearables, wearableItems))
    }

    private fun parseUuidNameReply(buf: ByteBuffer) {
        if (buf.remaining() < 1) return
        val count = buf.get().toInt() and 0xFF
        val map = LinkedHashMap<UUID, String>()
        repeat(count) {
            if (buf.remaining() < 18) return@repeat
            val id = LludpPackets.readUuid(buf)
            val firstLen = buf.get().toInt() and 0xFF
            val first = LludpPackets.readCString(buf, firstLen)
            val lastLen = if (buf.remaining() >= 1) buf.get().toInt() and 0xFF else 0
            val last = LludpPackets.readCString(buf, lastLen)
            val full = if (last.isBlank() || last.equals("Resident", true)) first else "$first $last".trim()
            if (full.isNotBlank()) map[id] = full
        }
        if (map.isNotEmpty()) {
            _events.tryEmit(SimEvent.UuidNamesResolved(map))
        }
    }

    private fun parseAvatarPropertiesReply(buf: ByteBuffer) {
        if (buf.remaining() < 80) return
        LludpPackets.readUuid(buf) // AgentID (recipient)
        val avatarId = LludpPackets.readUuid(buf)
        val imageId = LludpPackets.readUuid(buf).takeIf { it != UUID(0L, 0L) }
        val flImageId = LludpPackets.readUuid(buf).takeIf { it != UUID(0L, 0L) }
        val partnerId = LludpPackets.readUuid(buf).takeIf { it != UUID(0L, 0L) }

        val aboutLen = if (buf.remaining() >= 2) buf.short.toInt() and 0xFFFF else 0
        val aboutText = LludpPackets.readCString(buf, aboutLen).trim()

        val flAboutLen = if (buf.remaining() >= 1) buf.get().toInt() and 0xFF else 0
        val flAboutText = LludpPackets.readCString(buf, flAboutLen).trim()

        val bornLen = if (buf.remaining() >= 1) buf.get().toInt() and 0xFF else 0
        val bornOn = LludpPackets.readCString(buf, bornLen).trim()

        val urlLen = if (buf.remaining() >= 1) buf.get().toInt() and 0xFF else 0
        val profileUrl = LludpPackets.readCString(buf, urlLen).trim()

        val charterLen = if (buf.remaining() >= 1) buf.get().toInt() and 0xFF else 0
        if (charterLen > 0 && buf.remaining() >= charterLen) {
            buf.position(buf.position() + charterLen)
        }
        val flags = if (buf.remaining() >= 4) buf.int else 0
        val isOnline = (flags and 0x04) != 0

        _events.tryEmit(
            SimEvent.AvatarPropertiesReceived(
                agentId = avatarId,
                imageId = imageId,
                flImageId = flImageId,
                partnerId = partnerId,
                aboutText = aboutText,
                firstLifeText = flAboutText,
                bornOn = bornOn,
                profileUrl = profileUrl,
                isOnline = isOnline
            )
        )
    }

    /**
     * Exposes binary packet decoding for deterministic JVM unit testing without a live UDP socket.
     */
    internal fun decodeAndDispatchForTesting(
        pkt: LludpPackets.DecodedPacket,
        sourceIp: String = simIpString,
        sourcePort: Int = simPort
    ) {
        handleDecodedPacket(pkt, sourceIp, sourcePort)
    }

    internal fun configureIdentityForTesting(agentId: UUID, sessionId: UUID, circuitCode: Int = 1) {
        this.agentId = agentId
        this.sessionId = sessionId
        this.circuitCode = circuitCode
    }

    private fun readNullTerminatedUtf8(buf: ByteBuffer, limitEnd: Int): String {
        val start = buf.position()
        var end = start
        while (end < limitEnd && buf.get(end) != 0.toByte()) end++
        val len = end - start
        val bytes = ByteArray(len)
        if (len > 0) buf.get(bytes)
        if (buf.position() < limitEnd && buf.get() == 0.toByte()) Unit
        return String(bytes, Charsets.UTF_8)
    }

    private fun clampObjectPosition(px: Float, py: Float, pz: Float, isChildOrAttachment: Boolean): Vec3 {
        val sx = if (px.isFinite()) px else 0f
        val sy = if (py.isFinite()) py else 0f
        val sz = if (pz.isFinite()) pz else 0f
        return if (isChildOrAttachment) {
            Vec3(sx.coerceIn(-128f, 128f), sy.coerceIn(-128f, 128f), sz.coerceIn(-128f, 128f))
        } else {
            Vec3(sx.coerceIn(0f, 256f), sy.coerceIn(0f, 256f), sz.coerceIn(0f, 4096f))
        }
    }

    private fun readQuantizedPosition(buf: ByteBuffer, isChildOrAttachment: Boolean): Vec3 {
        val ux = (buf.short.toInt() and 0xFFFF) / 65535f
        val uy = (buf.short.toInt() and 0xFFFF) / 65535f
        val uz = (buf.short.toInt() and 0xFFFF) / 65535f
        return if (isChildOrAttachment) {
            // Child/attachment quantized positions span [-256, +256]
            Vec3(ux * 512f - 256f, uy * 512f - 256f, uz * 512f - 256f)
        } else {
            Vec3(ux * 256f, uy * 256f, uz * 1024f)
        }
    }

    private fun readQuantizedQuat(buf: ByteBuffer): Quat {
        val rx = ((buf.short.toInt() and 0xFFFF) / 65535f) * 2f - 1f
        val ry = ((buf.short.toInt() and 0xFFFF) / 65535f) * 2f - 1f
        val rz = ((buf.short.toInt() and 0xFFFF) / 65535f) * 2f - 1f
        val rw = ((buf.short.toInt() and 0xFFFF) / 65535f) * 2f - 1f
        return Quat(rx, ry, rz, rw).normalized()
    }

    private fun primShapeFromCurves(pCode: Int, pathCurve: Int, profileCurve: Int): PrimShape {
        if (pCode == 47) return PrimShape.AVATAR
        return PrimBuildPackets.PrimPreset.fromCurves(pathCurve, profileCurve).shape
    }

    fun requestUuidNames(uuids: Collection<UUID>) {
        if (!running.get() || uuids.isEmpty()) return
        val body = LludpPackets.buildUuidNameRequest(uuids.toList())
        send(LludpPackets.MSG_UUID_NAME_REQUEST, body, reliable = false)
    }

    fun requestAvatarProperties(targetAvatarId: UUID) {
        if (!running.get()) return
        val body = LludpPackets.buildAvatarPropertiesRequest(agentId, sessionId, targetAvatarId)
        send(LludpPackets.MSG_AVATAR_PROPERTIES_REQUEST, body, reliable = true)
    }

    fun requestSelfWearables() {
        if (!running.get()) return
        val body = LludpPackets.buildAgentWearablesRequest(agentId, sessionId)
        send(LludpPackets.MSG_AGENT_WEARABLES_REQUEST, body, reliable = true)
    }

    // --- Public Command Dispatchers ---

    /** Optional hook for deterministic JVM unit tests to inspect framed outbound LLUDP packets. */
    internal var outboundPacketObserverForTesting: ((ByteArray) -> Unit)? = null

    fun sendChat(message: String, chatType: Byte = 1, channel: Int = 0) {
        if (!running.get() && outboundPacketObserverForTesting == null) return
        val body = LludpPackets.buildChatFromViewer(agentId, sessionId, message, chatType, channel)
        // ChatFromViewer (Low 80 = 0xFFFF0050) is Zerocoded per Second Life message_template.msg
        send(LludpPackets.MSG_CHAT_FROM_VIEWER, body, reliable = true, zeroCode = true)
        // ChatFromViewer (Low 80) is Zerocoded in message_template.msg
        send(
            LludpPackets.MSG_CHAT_FROM_VIEWER,
            body,
            reliable = true,
            zeroCode = LludpPackets.isMessageZeroCoded(LludpPackets.MSG_CHAT_FROM_VIEWER)
        )
    }

    fun sendInstantMessage(
        toAgentId: UUID,
        imSessionId: UUID,
        fromName: String,
        message: String,
        dialog: Int = SocialProtocolPackets.IM_MESSAGE_FROM_AGENT
    ) {
        if (!running.get()) return
        val body = SocialProtocolPackets.buildImprovedInstantMessage(
            agentId = agentId,
            sessionId = sessionId,
            toAgentId = toAgentId,
            imSessionId = imSessionId,
            fromName = fromName,
            message = message,
            dialog = dialog
        )
        // ImprovedInstantMessage (Low 254) is Zerocoded in message_template.msg
        send(LludpPackets.MSG_IMPROVED_INSTANT_MESSAGE, body, reliable = true, zeroCode = true)
    }

    fun sendTypingIndicator(toAgentId: UUID, imSessionId: UUID, fromName: String, isTyping: Boolean) {
        if (!running.get()) return
        val dialog = if (isTyping) {
            SocialProtocolPackets.IM_TYPING_START
        } else {
            SocialProtocolPackets.IM_TYPING_STOP
        }
        val body = SocialProtocolPackets.buildImprovedInstantMessage(
            agentId = agentId,
            sessionId = sessionId,
            toAgentId = toAgentId,
            imSessionId = imSessionId,
            fromName = fromName,
            message = "",
            dialog = dialog
        )
        send(LludpPackets.MSG_IMPROVED_INSTANT_MESSAGE, body, reliable = true, zeroCode = true)
    }

    fun sendStartLure(targetAgentId: UUID, message: String) {
        if (!running.get()) return
        val body = SocialProtocolPackets.buildStartLure(agentId, sessionId, targetAgentId, message)
        // StartLure (Low 70 / 0xFFFF0046) is Unencoded in message_template.msg
        send(LludpPackets.MSG_START_LURE, body, reliable = true, zeroCode = false)
    }

    fun sendTeleportLureRequest(
        lureId: UUID,
        teleportFlags: Int = SocialProtocolPackets.TELEPORT_FLAGS_VIA_LURE
    ) {
        if (!running.get()) return
        val body = SocialProtocolPackets.buildTeleportLureRequest(agentId, sessionId, lureId, teleportFlags)
        // TeleportLureRequest (Low 71 / 0xFFFF0047) is Unencoded in message_template.msg
        send(LludpPackets.MSG_TELEPORT_LURE_REQUEST, body, reliable = true, zeroCode = false)
    }

    fun sendFriendshipOffer(targetAgentId: UUID, fromName: String, message: String) {
        if (!running.get()) return
        val txId = SocialProtocolPackets.computeDirectImSessionId(agentId, targetAgentId)
        val body = SocialProtocolPackets.buildImprovedInstantMessage(
            agentId = agentId,
            sessionId = sessionId,
            toAgentId = targetAgentId,
            imSessionId = txId,
            fromName = fromName,
            message = message,
            dialog = SocialProtocolPackets.IM_FRIENDSHIP_OFFERED
        )
        send(LludpPackets.MSG_IMPROVED_INSTANT_MESSAGE, body, reliable = true, zeroCode = true)
    }

    fun sendAcceptFriendship(transactionId: UUID, callingCardFolderId: UUID = UUID(0L, 0L)) {
        if (!running.get()) return
        val body = SocialProtocolPackets.buildAcceptFriendship(agentId, sessionId, transactionId, callingCardFolderId)
        // AcceptFriendship (Low 297 / 0xFFFF0129) is Unencoded in message_template.msg
        send(LludpPackets.MSG_ACCEPT_FRIENDSHIP, body, reliable = true, zeroCode = false)
    }

    fun sendDeclineFriendship(transactionId: UUID) {
        if (!running.get()) return
        val body = SocialProtocolPackets.buildDeclineFriendship(agentId, sessionId, transactionId)
        // DeclineFriendship (Low 298 / 0xFFFF012A) is Unencoded in message_template.msg
        send(LludpPackets.MSG_DECLINE_FRIENDSHIP, body, reliable = true, zeroCode = false)
    }

    fun sendTerminateFriendship(otherAgentId: UUID) {
        if (!running.get()) return
        val body = SocialProtocolPackets.buildTerminateFriendship(agentId, sessionId, otherAgentId)
        // TerminateFriendship (Low 300 / 0xFFFF012C) is Unencoded in message_template.msg
        send(LludpPackets.MSG_TERMINATE_FRIENDSHIP, body, reliable = true, zeroCode = false)
    }

    fun sendGroupSessionStart(groupId: UUID, fromName: String) {
        if (!running.get()) return
        val body = SocialProtocolPackets.buildImprovedInstantMessage(
            agentId = agentId,
            sessionId = sessionId,
            toAgentId = groupId,
            imSessionId = groupId,
            fromName = fromName,
            message = "",
            dialog = SocialProtocolPackets.IM_SESSION_GROUP_START,
            binaryBucket = byteArrayOf(0)
        )
        send(LludpPackets.MSG_IMPROVED_INSTANT_MESSAGE, body, reliable = true, zeroCode = true)
    }

    fun sendGroupChat(groupId: UUID, fromName: String, message: String) {
        if (!running.get()) return
        val body = SocialProtocolPackets.buildImprovedInstantMessage(
            agentId = agentId,
            sessionId = sessionId,
            toAgentId = groupId,
            imSessionId = groupId,
            fromName = fromName,
            message = message,
            dialog = SocialProtocolPackets.IM_SESSION_SEND,
            binaryBucket = byteArrayOf(0)
        )
        send(LludpPackets.MSG_IMPROVED_INSTANT_MESSAGE, body, reliable = true, zeroCode = true)
    }

    internal fun dispatchRoutedInstantMessage(routed: SocialProtocolPackets.RoutedInstantMessage) {
        when (routed) {
            is SocialProtocolPackets.RoutedInstantMessage.DirectMessage -> {
                _events.tryEmit(
                    SimEvent.InstantMessageReceived(
                        fromAgentId = routed.fromAgentId,
                        fromName = routed.fromName,
                        imSessionId = routed.imSessionId,
                        message = routed.message,
                        dialog = routed.dialog,
                        isAutoResponse = routed.isAutoResponse
                    )
                )
            }
            is SocialProtocolPackets.RoutedInstantMessage.TypingIndicator -> {
                _events.tryEmit(
                    SimEvent.PeerTypingStateChanged(
                        fromAgentId = routed.fromAgentId,
                        fromName = routed.fromName,
                        imSessionId = routed.imSessionId,
                        isTyping = routed.isTyping
                    )
                )
            }
            is SocialProtocolPackets.RoutedInstantMessage.TeleportLureOffer -> {
                _events.tryEmit(
                    SimEvent.TeleportLureReceived(
                        fromAgentId = routed.fromAgentId,
                        fromName = routed.fromName,
                        lureId = routed.lureId,
                        message = routed.message,
                        isTeleportRequest = routed.isTeleportRequest
                    )
                )
            }
            is SocialProtocolPackets.RoutedInstantMessage.FriendshipOffered -> {
                _events.tryEmit(
                    SimEvent.FriendshipOfferReceived(
                        fromAgentId = routed.fromAgentId,
                        fromName = routed.fromName,
                        transactionId = routed.transactionId,
                        message = routed.message
                    )
                )
            }
            is SocialProtocolPackets.RoutedInstantMessage.FriendshipResponse -> {
                _events.tryEmit(
                    SimEvent.FriendshipResponseReceived(
                        fromAgentId = routed.fromAgentId,
                        fromName = routed.fromName,
                        accepted = routed.accepted
                    )
                )
            }
            is SocialProtocolPackets.RoutedInstantMessage.GroupChatMessage -> {
                _events.tryEmit(
                    SimEvent.GroupChatReceived(
                        sessionId = routed.sessionId,
                        groupName = routed.groupName,
                        fromAgentId = routed.fromAgentId,
                        fromName = routed.fromName,
                        message = routed.message,
                        isNotice = false
                    )
                )
            }
            is SocialProtocolPackets.RoutedInstantMessage.GroupNotice -> {
                val attachmentSuffix = if (routed.attachedItemName.isNotBlank()) {
                    " [Attached: ${routed.attachedItemName}]"
                } else ""
                val formatted = "[Notice: ${routed.subject}] ${routed.body}$attachmentSuffix".trim()
                _events.tryEmit(
                    SimEvent.GroupChatReceived(
                        sessionId = routed.groupId,
                        groupName = "Group Notice",
                        fromAgentId = routed.fromAgentId,
                        fromName = routed.fromName,
                        message = formatted,
                        isNotice = true
                    )
                )
            }
            is SocialProtocolPackets.RoutedInstantMessage.Unhandled -> Unit
        }
    }

    fun sendObjectTouch(localId: Int, faceIndex: Int = 0, uvS: Float = 0.5f, uvT: Float = 0.5f) {
        if (!running.get()) return
        val st = Vec3(uvS, uvT, 0f)
        val grab = LludpPackets.buildObjectGrab(agentId, sessionId, localId, stCoord = st, uvCoord = st, faceIndex = faceIndex)
        send(LludpPackets.MSG_OBJECT_GRAB, grab, reliable = true)
        send(LludpPackets.MSG_OBJECT_DEGRAB, grab, reliable = true)
    }

    fun sendObjectSelect(localId: Int) {
        if (!running.get()) return
        send(LludpPackets.MSG_OBJECT_SELECT, LludpPackets.buildObjectSelect(agentId, sessionId, localId), reliable = true)
    }

    fun sendSitRequest(targetUuid: UUID) {
        if (!running.get()) return
        send(LludpPackets.MSG_AGENT_REQUEST_SIT, LludpPackets.buildAgentRequestSit(agentId, sessionId, targetUuid), reliable = true)
    }

    fun sendTeleportLocation(regionHandle: Long, pos: Vec3, lookAt: Vec3 = Vec3(1f, 0f, 0f)) {
        if (!running.get()) return
        send(
            LludpPackets.MSG_TELEPORT_LOCATION_REQUEST,
            LludpPackets.buildTeleportLocationRequest(agentId, sessionId, regionHandle, pos, lookAt),
            reliable = true
        )
    }

    fun sendTeleportHome() {
        if (!running.get()) return
        send(
            LludpPackets.MSG_TELEPORT_HOME_REQUEST,
            LludpPackets.buildTeleportHomeRequest(agentId, sessionId),
            reliable = true,
            zeroCode = true
        )
    }

    fun sendTeleportLandmark(landmarkId: UUID) {
        if (!running.get()) return
        send(
            LludpPackets.MSG_TELEPORT_LANDMARK_REQUEST,
            LludpPackets.buildTeleportLandmarkRequest(agentId, sessionId, landmarkId),
            reliable = true,
            zeroCode = true
        )
    }

    fun requestMapName(name: String, flags: Int = 0) {
        if (!running.get() || name.isBlank()) return
        val body = LludpPackets.buildMapNameRequest(agentId, sessionId, name, flags = flags)
        send(LludpPackets.MSG_MAP_NAME_REQUEST, body, reliable = true)
    }

    fun requestMapBlocks(centerX: Int, centerY: Int) {
        if (!running.get()) return
        val body = LludpPackets.buildMapBlockRequest(agentId, sessionId, centerX - 4, centerX + 4, centerY - 4, centerY + 4)
        send(LludpPackets.MSG_MAP_BLOCK_REQUEST, body, reliable = true)
    }

    fun sendAgentIsNowWearing(wearables: List<Pair<UUID, Int>>) {
        if (!running.get()) return
        val body = LludpPackets.buildAgentIsNowWearing(agentId, sessionId, wearables)
        send(LludpPackets.MSG_AGENT_IS_NOW_WEARING, body, reliable = true)
    }

    fun attachInventoryItem(itemId: UUID, attachmentPoint: Int, name: String, append: Boolean = false) {
        if (!running.get()) return
        val body = LludpPackets.buildRezSingleAttachment(agentId, sessionId, itemId, agentId, attachmentPoint, name, append = append)
        send(LludpPackets.MSG_REZ_SINGLE_ATTACHMENT, body, reliable = true)
    }

    fun detachInventoryItem(itemId: UUID) {
        if (!running.get()) return
        val body = LludpPackets.buildDetachAttachment(agentId, sessionId, itemId)
        send(LludpPackets.MSG_DETACH_ATTACHMENT, body, reliable = true)
    }

    // --- Phase 7: Prim Build, Transform, Appearance & Linkset Dispatchers ---

    fun rezObject(
        preset: PrimBuildPackets.PrimPreset,
        rayStart: Vec3,
        rayEnd: Vec3,
        scale: Vec3 = preset.defaultScale,
        rotation: Quat = Quat.IDENTITY,
        material: PrimBuildPackets.PrimMaterial = PrimBuildPackets.PrimMaterial.WOOD,
        groupId: UUID = PrimBuildPackets.ZERO_UUID,
        createSelected: Boolean = true,
        rayEndIsIntersection: Boolean = false
    ) {
        if (!running.get()) return
        val flags = if (createSelected) PrimBuildPackets.ADD_FLAG_CREATE_SELECTED else 0
        val body = PrimBuildPackets.buildObjectAddBody(
            agentId = agentId,
            sessionId = sessionId,
            groupId = groupId,
            preset = preset,
            material = material,
            addFlags = flags,
            rayStart = rayStart,
            rayEnd = rayEnd,
            rayEndIsIntersection = rayEndIsIntersection,
            scale = scale,
            rotation = rotation
        )
        send(PrimBuildPackets.MSG_OBJECT_ADD, body, reliable = true, zeroCode = true)
    }

    fun updateObjectTransform(
        localId: Int,
        position: Vec3? = null,
        rotation: Quat? = null,
        scale: Vec3? = null,
        editLinkedParts: Boolean = false
    ) {
        if (!running.get()) return
        val entry = PrimBuildPackets.ObjectTransformEntry(
            localId = localId,
            position = position,
            rotation = rotation,
            scale = scale,
            editLinkedParts = editLinkedParts
        )
        if ((entry.computeTypeMask() and 0x07) == 0) return
        val body = PrimBuildPackets.buildMultipleObjectUpdateBody(agentId, sessionId, listOf(entry))
        send(PrimBuildPackets.MSG_MULTIPLE_OBJECT_UPDATE, body, reliable = true, zeroCode = true)
    }

    fun setObjectName(localId: Int, name: String) {
        if (!running.get()) return
        val body = PrimBuildPackets.buildObjectNameBody(agentId, sessionId, localId, name)
        send(PrimBuildPackets.MSG_OBJECT_NAME, body, reliable = true, zeroCode = true)
    }

    fun setObjectDescription(localId: Int, description: String) {
        if (!running.get()) return
        val body = PrimBuildPackets.buildObjectDescriptionBody(agentId, sessionId, localId, description)
        send(PrimBuildPackets.MSG_OBJECT_DESCRIPTION, body, reliable = true, zeroCode = true)
    }

    fun updateObjectFlags(
        localId: Int,
        usePhysics: Boolean,
        isPhantom: Boolean,
        isTemporary: Boolean = false,
        castsShadows: Boolean = true
    ) {
        if (!running.get()) return
        val body = PrimBuildPackets.buildObjectFlagUpdateBody(
            agentId = agentId,
            sessionId = sessionId,
            localId = localId,
            usePhysics = usePhysics,
            isTemporary = isTemporary,
            isPhantom = isPhantom,
            castsShadows = castsShadows
        )
        send(PrimBuildPackets.MSG_OBJECT_FLAG_UPDATE, body, reliable = true, zeroCode = true)
    }

    fun updateObjectShape(localId: Int, volumeParams: PrimBuildPackets.PrimVolumeParams) {
        if (!running.get()) return
        val body = PrimBuildPackets.buildObjectShapeBody(agentId, sessionId, listOf(localId to volumeParams))
        send(PrimBuildPackets.MSG_OBJECT_SHAPE, body, reliable = true, zeroCode = true)
    }

    fun updateObjectAppearance(
        localId: Int,
        defaultTextureId: UUID?,
        faceTextures: Map<Int, UUID> = emptyMap(),
        color: ColorRgba,
        faceColors: Map<Int, ColorRgba> = emptyMap(),
        fullbright: Boolean,
        faceFullbright: Map<Int, Boolean> = emptyMap(),
        glow: Float,
        faceGlows: Map<Int, Float> = emptyMap()
    ) {
        if (!running.get()) return
        val teBytes = PrimBuildPackets.buildCompactTextureEntry(
            defaultTextureId = defaultTextureId,
            faceTextures = faceTextures,
            defaultColor = color,
            faceColors = faceColors,
            fullbright = fullbright,
            faceFullbright = faceFullbright,
            glow = glow,
            faceGlows = faceGlows
        )
        val body = PrimBuildPackets.buildObjectImageBody(agentId, sessionId, localId, teBytes)
        send(PrimBuildPackets.MSG_OBJECT_IMAGE, body, reliable = true, zeroCode = true)
    }

    fun updateObjectExtraParams(
        localId: Int,
        paramType: Int,
        paramInUse: Boolean,
        paramData: ByteArray
    ) {
        if (!running.get()) return
        val body = PrimBuildPackets.buildObjectExtraParamsBody(
            agentId = agentId,
            sessionId = sessionId,
            localId = localId,
            paramType = paramType,
            paramInUse = paramInUse,
            paramData = paramData
        )
        send(PrimBuildPackets.MSG_OBJECT_EXTRA_PARAMS, body, reliable = true, zeroCode = true)
    }

    fun linkObjects(localIds: List<Int>) {
        if (!running.get() || localIds.size < 2) return
        val body = PrimBuildPackets.buildObjectLinkBody(agentId, sessionId, localIds)
        send(PrimBuildPackets.MSG_OBJECT_LINK, body, reliable = true, zeroCode = false)
    }

    fun delinkObjects(localIds: List<Int>) {
        if (!running.get() || localIds.isEmpty()) return
        val body = PrimBuildPackets.buildObjectDelinkBody(agentId, sessionId, localIds)
        send(PrimBuildPackets.MSG_OBJECT_DELINK, body, reliable = true, zeroCode = false)
    }

    fun duplicateObjects(
        localIds: List<Int>,
        offset: Vec3 = Vec3(0.5f, 0.5f, 0f),
        groupId: UUID = PrimBuildPackets.ZERO_UUID
    ) {
        if (!running.get() || localIds.isEmpty()) return
        val body = PrimBuildPackets.buildObjectDuplicateBody(
            agentId = agentId,
            sessionId = sessionId,
            groupId = groupId,
            offset = offset,
            localIds = localIds
        )
        send(PrimBuildPackets.MSG_OBJECT_DUPLICATE, body, reliable = true, zeroCode = true)
    }

    fun deRezObjects(
        localIds: List<Int>,
        destination: PrimBuildPackets.DeRezDestination,
        destinationId: UUID = PrimBuildPackets.ZERO_UUID,
        groupId: UUID = PrimBuildPackets.ZERO_UUID
    ) {
        if (!running.get() || localIds.isEmpty()) return
        val body = PrimBuildPackets.buildObjectDeRezBody(
            agentId = agentId,
            sessionId = sessionId,
            groupId = groupId,
            destination = destination,
            destinationId = destinationId,
            localIds = localIds
        )
        send(PrimBuildPackets.MSG_OBJECT_DEREZ, body, reliable = true, zeroCode = true)
    // ── Phase 10 World Management Outbound Senders ──────────────────────
    fun sendDirectorySearch(queryId: UUID, queryText: String, category: DirectoryCategory) {
        if (category == DirectoryCategory.PLACES) {
            val body = WorldManagementPackets.buildDirPlacesQuery(
                queryId = queryId,
                queryText = queryText,
                queryFlags = category.defaultFlags
            send(WorldManagementPackets.MSG_DIR_PLACES_QUERY, body, reliable = true, zeroCode = true)
        } else {
            val body = WorldManagementPackets.buildDirFindQuery(
            send(WorldManagementPackets.MSG_DIR_FIND_QUERY, body, reliable = true, zeroCode = true)
    fun sendActivateGroup(groupId: UUID) {
        val body = WorldManagementPackets.buildActivateGroup(agentId, sessionId, groupId)
        send(WorldManagementPackets.MSG_ACTIVATE_GROUP, body, reliable = true, zeroCode = true)
    fun sendGroupDetailsRequests(groupId: UUID) {
        send(
            WorldManagementPackets.MSG_GROUP_PROFILE_REQUEST,
            WorldManagementPackets.buildGroupProfileRequest(agentId, sessionId, groupId),
            reliable = true,
            WorldManagementPackets.MSG_GROUP_TITLES_REQUEST,
            WorldManagementPackets.buildGroupTitlesRequest(agentId, sessionId, groupId),
            WorldManagementPackets.MSG_GROUP_ROLE_DATA_REQUEST,
            WorldManagementPackets.buildGroupRoleDataRequest(agentId, sessionId, groupId),
            WorldManagementPackets.MSG_GROUP_NOTICES_LIST_REQUEST,
            WorldManagementPackets.buildGroupNoticesListRequest(agentId, sessionId, groupId),
            zeroCode = false
    fun sendGroupNoticeRequest(groupNoticeId: UUID) {
        val body = WorldManagementPackets.buildGroupNoticeRequest(agentId, sessionId, groupNoticeId)
        send(WorldManagementPackets.MSG_GROUP_NOTICE_REQUEST, body, reliable = true, zeroCode = false)
    fun sendGroupTitleUpdate(groupId: UUID, titleRoleId: UUID) {
        val body = WorldManagementPackets.buildGroupTitleUpdate(agentId, sessionId, groupId, titleRoleId)
        send(WorldManagementPackets.MSG_GROUP_TITLE_UPDATE, body, reliable = true)
    fun sendGroupNotice(groupId: UUID, fromAgentName: String, subject: String, message: String) {
        val body = WorldManagementPackets.buildGroupNoticePacket(
            fromAgentName = fromAgentName,
            subject = subject,
            message = message
        send(LludpPackets.MSG_IMPROVED_INSTANT_MESSAGE, body, reliable = true, zeroCode = true)
    fun sendParcelPropertiesAt(pos: Vec3) {
        val west = (pos.x - 2f).coerceIn(0f, 252f)
        val south = (pos.y - 2f).coerceIn(0f, 252f)
        val body = WorldManagementPackets.buildParcelPropertiesRequest(
            west = west,
            south = south,
            east = (west + 4f).coerceAtMost(256f),
            north = (south + 4f).coerceAtMost(256f)
        send(WorldManagementPackets.MSG_PARCEL_PROPERTIES_REQUEST, body, reliable = true, zeroCode = true)
    fun sendParcelInfoRequest(parcelId: UUID) {
        if (!running.get() || parcelId == ZERO_UUID) return
        val body = WorldManagementPackets.buildParcelInfoRequest(agentId, sessionId, parcelId)
        send(WorldManagementPackets.MSG_PARCEL_INFO_REQUEST, body, reliable = true)
    fun sendParcelReturnObjects(localId: Int, returnType: ParcelReturnType) {
        val body = WorldManagementPackets.buildParcelReturnObjects(
            returnType = returnType
        send(WorldManagementPackets.MSG_PARCEL_RETURN_OBJECTS, body, reliable = true, zeroCode = true)
    fun sendParcelBuyPass(localId: Int) {
        val body = WorldManagementPackets.buildParcelBuyPass(agentId, sessionId, localId)
        send(WorldManagementPackets.MSG_PARCEL_BUY_PASS, body, reliable = true)
    fun sendCreateInventoryFolder(folderId: UUID, parentId: UUID, type: Int, name: String) {
        val body = WorldManagementPackets.buildCreateInventoryFolder(
            folderId = folderId,
            parentId = parentId,
            type = type,
            name = name,
        send(WorldManagementPackets.MSG_CREATE_INVENTORY_FOLDER, body, reliable = true)
    fun sendLinkInventoryItem(
        callbackId: Int = 0,
        folderId: UUID,
        oldItemId: UUID,
        assetType: Int,
        invType: Int,
        name: String,
        description: String
        val body = WorldManagementPackets.buildLinkInventoryItem(
            callbackId = callbackId,
            oldItemId = oldItemId,
            assetType = assetType,
            invType = invType,
            description = description
        send(WorldManagementPackets.MSG_LINK_INVENTORY_ITEM, body, reliable = true, zeroCode = true)
    fun sendMuteListRequest(muteCrc: Int = 0) {
        val body = WorldManagementPackets.buildMuteListRequest(agentId, sessionId, muteCrc)
        send(WorldManagementPackets.MSG_MUTE_LIST_REQUEST, body, reliable = true)
    fun sendUpdateMuteListEntry(entry: MuteEntry) {
        val body = WorldManagementPackets.buildUpdateMuteListEntry(agentId, sessionId, entry)
        send(WorldManagementPackets.MSG_UPDATE_MUTE_LIST_ENTRY, body, reliable = true)
    fun sendRemoveMuteListEntry(muteId: UUID, muteName: String) {
        val body = WorldManagementPackets.buildRemoveMuteListEntry(agentId, sessionId, muteId, muteName)
        send(WorldManagementPackets.MSG_REMOVE_MUTE_LIST_ENTRY, body, reliable = true)
    fun sendRequestPayPrice(objectId: UUID) {
        if (!running.get() || objectId == ZERO_UUID) return
        val body = WorldManagementPackets.buildRequestPayPrice(objectId)
        send(WorldManagementPackets.MSG_REQUEST_PAY_PRICE, body, reliable = true)
    fun sendMoneyTransferRequest(destId: UUID, amount: Int, description: String = "") {
        if (!running.get() || amount <= 0) return
        val body = WorldManagementPackets.buildMoneyTransferRequest(
            destId = destId,
            amount = amount,
        send(WorldManagementPackets.MSG_MONEY_TRANSFER_REQUEST, body, reliable = true, zeroCode = true)
    fun sendScriptAnswerYes(taskId: UUID, itemId: UUID, questions: Int) {
        val body = LludpPackets.buildScriptAnswerYes(agentId, sessionId, taskId, itemId, questions)
            LludpPackets.MSG_SCRIPT_ANSWER_YES,
            body,
            zeroCode = LludpPackets.isMessageZeroCoded(LludpPackets.MSG_SCRIPT_ANSWER_YES)
    fun requestMoneyBalance() {
        val body = LludpPackets.buildMoneyBalanceRequest(agentId, sessionId, UUID.randomUUID())
            LludpPackets.MSG_MONEY_BALANCE_REQUEST,
            zeroCode = LludpPackets.isMessageZeroCoded(LludpPackets.MSG_MONEY_BALANCE_REQUEST)
    fun sendMoneyTransfer(
        destId: UUID,
        amount: Int,
        transactionType: Int,
        description: String = "",
        flags: Int = 0,
        aggregatePermNextOwner: Int = 0,
        aggregatePermInventory: Int = 0
        if (amount <= 0) return
        val body = LludpPackets.buildMoneyTransferRequest(
            sourceId = agentId,
            transactionType = transactionType,
            flags = flags,
            aggregatePermNextOwner = aggregatePermNextOwner,
            aggregatePermInventory = aggregatePermInventory,
            LludpPackets.MSG_MONEY_TRANSFER_REQUEST,
            zeroCode = LludpPackets.isMessageZeroCoded(LludpPackets.MSG_MONEY_TRANSFER_REQUEST)
    internal fun decodeAndDispatchForTesting(rawBytes: ByteArray, length: Int = rawBytes.size): Boolean {
        val decoded = LludpPackets.decodePacket(rawBytes, length) ?: return false
        handleDecodedPacket(decoded)
        return true
    }

    private fun flushPendingAcks() {
        val acks = mutableListOf<Int>()
        while (acks.size < 32) {
            val next = pendingAcks.poll() ?: break
            acks.add(next)
        }
        if (acks.isEmpty()) return
        val buf = ByteBuffer.allocate(1 + acks.size * 4).order(java.nio.ByteOrder.LITTLE_ENDIAN)
        buf.put(acks.size.toByte())
        for (a in acks) buf.putInt(a)
        send(LludpPackets.MSG_PACKET_ACK, buf.array(), reliable = false)
    }

    private fun send(
        messageId: Int,
        body: ByteArray,
        reliable: Boolean,
        zeroCode: Boolean = WorldManagementPackets.isZeroCoded(messageId)
    ) {
        val framed = frameAndTrack(messageId, body, reliable, zeroCode)
        scope.launch { transmitRaw(framed) }
    }

    private fun sendDirect(
        messageId: Int,
        body: ByteArray,
        reliable: Boolean,
        zeroCode: Boolean = WorldManagementPackets.isZeroCoded(messageId)
    ) {
        val framed = frameAndTrack(messageId, body, reliable, zeroCode)
    private fun send(messageId: Int, body: ByteArray, reliable: Boolean, zeroCode: Boolean = false, forceZeroCode: Boolean = false) {
        val framed = frameAndTrack(messageId, body, reliable, zeroCode, forceZeroCode)
    private fun sendDirect(messageId: Int, body: ByteArray, reliable: Boolean, zeroCode: Boolean = false, forceZeroCode: Boolean = false) {
        transmitRaw(framed)
    }

    private fun frameAndTrack(
        messageId: Int,
        body: ByteArray,
        reliable: Boolean,
        zeroCode: Boolean,
        forceZeroCode: Boolean = false
    ): ByteArray {
        val seq = seqCounter.getAndIncrement()
        val piggyAcks = mutableListOf<Int>()
        while (piggyAcks.size < 8) {
            val next = pendingAcks.poll() ?: break
            piggyAcks.add(next)
        }
        val framed = LludpPackets.framePacket(seq, reliable, messageId, body, piggyAcks, zeroCode, forceZeroCode)
        val framed = LludpPackets.framePacket(seq, reliable, messageId, body, piggyAcks, zeroCode)
        outboundPacketObserverForTesting?.invoke(framed)
        if (reliable) {
            unackedReliable[seq] = System.currentTimeMillis() to framed
        }
        return framed
    }

    private fun transmitRaw(bytes: ByteArray) {
        val addr = simAddress ?: return
        val sock = socket ?: return
        try {
            sock.send(DatagramPacket(bytes, bytes.size, addr, simPort))
            packetsTx.incrementAndGet()
            consecutiveSendErrors.set(0)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val errCount = consecutiveSendErrors.incrementAndGet()
            if (running.get() && errCount == 3) {
                val classified = NetworkResilience.classifyException(ProtocolLayer.LLUDP_CIRCUIT, "$simIpString:$simPort", e)
                emitHealth(LayerHealthStatus.DEGRADED, classified.userMessage, errorCategory = classified.category)
                _events.tryEmit(SimEvent.CircuitError(classified.userMessage, classified.category, classified.technicalDetail))
            }
        }
    }

    private fun emitHealth(
        status: LayerHealthStatus,
        detail: String,
        retryAttempt: Int = 0,
        errorCategory: NetworkErrorCategory? = null
    ) {
        _events.tryEmit(
            SimEvent.CircuitHealthChanged(
                status = status,
                detail = detail,
                packetsTx = packetsTx.get(),
                packetsRx = packetsRx.get(),
                retryAttempt = retryAttempt,
                maxRetries = MAX_CIRCUIT_RETRIES,
                errorCategory = errorCategory
            )
        )
    }

    internal fun handleDecodedPacketForTesting(pkt: LludpPackets.DecodedPacket) {
        handleDecodedPacket(pkt)
    }

    fun disconnect(sendLogout: Boolean = true) {
        val wasRunning = running.getAndSet(false)
        circuitGeneration.incrementAndGet()
        handshakeCompleted.set(false)
        heartbeatJob?.cancel()
        circuitJob?.cancel()

        val departingSocket = socket
        val departingAddr = simAddress
        val departingPort = simPort
        socket = null

        unackedReliable.clear()
        pendingAcks.clear()
        objectCache.clear()
        neighborSimulators.clear()

        if (sendLogout && wasRunning && departingSocket != null && departingAddr != null) {
            val logoutBody = LludpPackets.buildLogoutRequest(agentId, sessionId)
            val logoutFramed = LludpPackets.framePacket(
                sequenceNumber = seqCounter.getAndIncrement(),
                reliable = true,
                messageId = LludpPackets.MSG_LOGOUT_REQUEST,
                body = logoutBody,
                useZeroCoding = false
            )
            val closeFramed = LludpPackets.framePacket(
                reliable = false,
                messageId = LludpPackets.MSG_CLOSE_CIRCUIT,
                body = LludpPackets.buildCloseCircuit(),
            val packetsToSend = listOf(logoutFramed, closeFramed)
            var sentCount = 0
            var needsAsyncFallback = false
            try {
                for (pktBytes in packetsToSend) {
                    departingSocket.send(DatagramPacket(pktBytes, pktBytes.size, departingAddr, departingPort))
                    packetsTx.incrementAndGet()
                    sentCount++
                }
            } catch (t: Throwable) {
                if (t.javaClass.simpleName == "NetworkOnMainThreadException") {
                    needsAsyncFallback = true
            if (needsAsyncFallback) {
                val remaining = packetsToSend.drop(sentCount)
                scope.launch {
                        for (pktBytes in remaining) {
                            runCatching {
                    } finally {
                        runCatching { departingSocket.close() }
            } else {
            runCatching { departingSocket?.close() }
        emitHealth(LayerHealthStatus.IDLE, "Circuit closed")
    }
}
