package com.example.linkpoint.client

import android.app.Application
import android.graphics.Bitmap
import android.view.KeyEvent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.linkpoint.build.PrimBuildPackets
import com.example.linkpoint.build.PrimTransformMath
import com.example.linkpoint.audio.AndroidMediaPlayerStreamPlayer
import com.example.linkpoint.audio.AudioCategory
import com.example.linkpoint.audio.SlAudioEngine
import com.example.linkpoint.audio.SlVoiceWebRtcProtocol
import com.example.linkpoint.cache.GridConfigEntity
import com.example.linkpoint.cache.LandmarkCacheEntity
import com.example.linkpoint.cache.LinkpointCacheRepository
import com.example.linkpoint.cache.LinkpointDatabase
import com.example.linkpoint.cache.PreferencesRepository
import com.example.linkpoint.cache.SavedAccountEntity
import com.example.linkpoint.designsystem.AccentPreset
import com.example.linkpoint.designsystem.DesignLanguage
import com.example.linkpoint.designsystem.DesignStarterPreset
import com.example.linkpoint.designsystem.DockPosition
import com.example.linkpoint.designsystem.DockToolId
import com.example.linkpoint.designsystem.JoystickSide
import com.example.linkpoint.designsystem.KthemeCatalog
import com.example.linkpoint.designsystem.PersonalDesignState
import com.example.linkpoint.designsystem.TelemetryPosition
import com.example.linkpoint.designsystem.UiDensity
import com.example.linkpoint.management.DirectoryCategory
import com.example.linkpoint.management.DirectorySearchResult
import com.example.linkpoint.management.EditableNotecard
import com.example.linkpoint.management.GroupMembershipInfo
import com.example.linkpoint.management.GroupNoticeRecord
import com.example.linkpoint.management.GroupPowers
import com.example.linkpoint.management.GroupProfileInfo
import com.example.linkpoint.management.GroupRoleInfo
import com.example.linkpoint.management.GroupTitleInfo
import com.example.linkpoint.management.MuteEntry
import com.example.linkpoint.management.MuteFlags
import com.example.linkpoint.management.MuteType
import com.example.linkpoint.management.OutfitFolderPlanner
import com.example.linkpoint.management.OutfitInventoryConstants
import com.example.linkpoint.management.OutfitSaveCoordinator
import com.example.linkpoint.management.ParcelFlags
import com.example.linkpoint.management.ParcelManagementInfo
import com.example.linkpoint.management.ParcelReturnType
import com.example.linkpoint.management.PayPriceInfo
import com.example.linkpoint.management.SavedOutfitRecord
import com.example.linkpoint.management.WorldManagementState
import com.example.linkpoint.protocol.AisLinkRequest
import com.example.linkpoint.protocol.AssetStreamEvent
import com.example.linkpoint.protocol.AvatarTextureIndex
import com.example.linkpoint.protocol.CapabilityManager
import com.example.linkpoint.protocol.CapsAttachmentTransform
import com.example.linkpoint.protocol.CapsEvent
import com.example.linkpoint.protocol.ConnectionHealthSnapshot
import com.example.linkpoint.protocol.GridAssetManager
import com.example.linkpoint.protocol.LayerHealthStatus
import com.example.linkpoint.protocol.LludpCircuitEngine
import com.example.linkpoint.protocol.LludpPackets
import com.example.linkpoint.protocol.LoginRequestParams
import com.example.linkpoint.protocol.LoginSessionResponse
import com.example.linkpoint.protocol.NetworkErrorCategory
import com.example.linkpoint.protocol.NetworkResilience
import com.example.linkpoint.protocol.ScriptAndEconomyProtocol
import com.example.linkpoint.protocol.SimEvent
import com.example.linkpoint.protocol.SignaledAnimation
import com.example.linkpoint.protocol.ChatEmoteFormatter
import com.example.linkpoint.protocol.SlBinaryParsers
import com.example.linkpoint.protocol.SocialProtocolPackets
import com.example.linkpoint.protocol.SimulatorFeatures
import com.example.linkpoint.protocol.SlurlParser
import com.example.linkpoint.protocol.SlAssetType
import com.example.linkpoint.protocol.SlFolderType
import com.example.linkpoint.protocol.SlInventoryType
import com.example.linkpoint.protocol.SlWearableType
import com.example.linkpoint.protocol.XmlRpcLoginClient
import com.example.linkpoint.render.LindenAnimBinaryDecoder
import com.example.linkpoint.render.LinkpointGlRenderer
import com.example.linkpoint.render.PlayingAvatarAnimation
import com.example.linkpoint.render.RenderSceneSnapshot
import com.example.linkpoint.rlv.RlvChatOutcome
import com.example.linkpoint.rlv.RlvConstants
import com.example.linkpoint.rlv.RlvEngine
import com.example.linkpoint.rlv.RlvHostCallbacks
import com.example.linkpoint.rlv.RlvUiSnapshot
import com.example.linkpoint.scene.AvatarAnimState
import com.example.linkpoint.scene.AvatarAnimationCatalog
import com.example.linkpoint.scene.AvatarEntity
import com.example.linkpoint.scene.AvatarHudSlotState
import com.example.linkpoint.scene.CameraMode
import com.example.linkpoint.scene.ColorRgba
import com.example.linkpoint.scene.EnvironmentPreset
import com.example.linkpoint.scene.FaceMaterialParams
import com.example.linkpoint.scene.HudAttachmentPoint
import com.example.linkpoint.scene.HudHitResult
import com.example.linkpoint.scene.LocalSandboxBuilder
import com.example.linkpoint.scene.ProjectedNametag
import com.example.linkpoint.scene.Quat
import com.example.linkpoint.scene.RegionEnvironmentSettings
import com.example.linkpoint.scene.SceneObject
import com.example.linkpoint.scene.SeatedAvatarTransformResolver
import com.example.linkpoint.scene.TerrainGrid
import com.example.linkpoint.scene.Vec3
import com.example.linkpoint.store.AdaptiveHudCoordinator
import com.example.linkpoint.store.ChatMessage
import com.example.linkpoint.store.ChatRange
import com.example.linkpoint.store.ConnectionState
import com.example.linkpoint.store.FriendEntry
import com.example.linkpoint.store.FriendshipOfferPrompt
import com.example.linkpoint.store.GridReachability
import com.example.linkpoint.store.GroupChatSession
import com.example.linkpoint.store.ImConversation
import com.example.linkpoint.store.InventoryEntry
import com.example.linkpoint.store.MapRegionTile
import com.example.linkpoint.store.NearbyAvatarInfo
import com.example.linkpoint.store.NotecardViewerState
import com.example.linkpoint.store.ScriptDialogPrompt
import com.example.linkpoint.store.TeleportOfferPrompt
import com.example.linkpoint.store.ScriptPermissionPrompt
import com.example.linkpoint.store.TexturePreviewState
import com.example.linkpoint.store.ViewerState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.sin

class ViewerSessionViewModel(application: Application) : AndroidViewModel(application), ViewerClient {

    private val db = LinkpointDatabase.getInstance(application)
    private val cacheRepo = LinkpointCacheRepository(db)
    private val prefsRepo = PreferencesRepository(application)
    private val loginClient = XmlRpcLoginClient()
    internal val capabilityManager = CapabilityManager()
    internal val lludpEngine = LludpCircuitEngine()
    private val assetManager = GridAssetManager()
    val audioEngine = SlAudioEngine(parcelStreamPlayer = AndroidMediaPlayerStreamPlayer())

    val renderer = LinkpointGlRenderer(
        onFpsMeasured = ::onFpsMeasured,
        onNametagsProjected = ::onNametagsProjected
    )

    private val _state = MutableStateFlow(ViewerState())
    val state: StateFlow<ViewerState> = _state.asStateFlow()

    private var terrain = LocalSandboxBuilder.buildTerrain()
    private val allSceneObjects = LinkedHashMap<Int, SceneObject>()
    private val manualHudAttachments = LinkedHashMap<Int, SceneObject>()
    private val nextManualAttachmentLocalId = AtomicInteger(9200)
    private val wornWearablesByType = ConcurrentHashMap<Int, UUID>()
    private val cofLinksByTargetItemId = ConcurrentHashMap<UUID, UUID>()
    @Volatile private var currentCofFolderId: UUID? = null
    private val capsAttachmentOverridesByUuid = ConcurrentHashMap<UUID, CapsAttachmentTransform>()
    private val capsAttachmentOverridesByLocalId = ConcurrentHashMap<Int, CapsAttachmentTransform>()
    private val animeshAnimationsByUuid = ConcurrentHashMap<UUID, List<LludpPackets.AvatarAnimationEntry>>()
    private val resolvedRenderMaterials = ConcurrentHashMap<UUID, FaceMaterialParams>()
    private val requestedRenderMaterialIds = ConcurrentHashMap.newKeySet<UUID>()
    private val avatars = LinkedHashMap<UUID, AvatarEntity>()
    private val knownNames = LinkedHashMap<UUID, String>()
    private val neighborSimulators = ConcurrentHashMap<Long, LludpPackets.NeighborSimulatorEndpoint>()

    private var selfAgentId: UUID = UUID.fromString("11111111-1111-4111-8111-111111111111")
    private var selfAvatarName: String = "Resident"
    private var isWideScreen = false

    @Volatile private var joyForward = 0f
    @Volatile private var joyStrafe = 0f
    @Volatile private var joyTurn = 0f
    @Volatile private var moveVelX = 0f
    @Volatile private var moveVelY = 0f
    @Volatile private var turnVel = 0f
    @Volatile private var groundedGraceSec = 0f
    @Volatile private var textInputFocused = false
    @Volatile private var verticalVelocityZ = 0f
    @Volatile private var jumpPulseTicks = 0
    @Volatile private var hasServerSelfPosition = false
    @Volatile private var lastServerSelfZ = 23f
    @Volatile private var receivedEventQueueAgentGroups = false
    @Volatile private var liveRegionEnvironment: RegionEnvironmentSettings? = null
    @Volatile private var lastUiSnapshotSyncMs = 0L
    @Volatile private var lastUiPosSyncMs = 0L
    private val pressedMoveKeys = ConcurrentHashMap.newKeySet<Int>()
    private val requestedProfiles = ConcurrentHashMap.newKeySet<UUID>()
    private val sessionStartNs = System.nanoTime()
    private val pendingDesignSaves = AtomicInteger(0)
    private val startedGroupSessions = ConcurrentHashMap.newKeySet<UUID>()
    private val activeOutboundTypingSessions = ConcurrentHashMap.newKeySet<UUID>()
    private val outboundTypingJobs = ConcurrentHashMap<UUID, Job>()
    private val inboundTypingExpiryJobs = ConcurrentHashMap<UUID, Job>()
    private var callingCardFolderId: UUID = UUID(0L, 0L)
    private var simLoopJob: Job? = null

    private data class LoginAttemptSpec(
        val grid: GridConfigEntity,
        val firstName: String,
        val lastName: String,
        val credential: String,
        val isAlreadyHashed: Boolean,
        val startLocation: String,
        val rememberLogin: Boolean,
        val savedAccount: SavedAccountEntity?,
        val mfaHash: String = ""
    )
    private data class PendingRegionTeleport(
        val targetRegionName: String,
        val position: Vec3,
        val requestedAtMs: Long = System.currentTimeMillis()
    )

    private var lastLoginAttempt: LoginAttemptSpec? = null
    private var loginJob: Job? = null
    private var handoffJob: Job? = null
    private var pendingTeleportTimeoutJob: Job? = null
    @Volatile private var pendingRegionTeleport: PendingRegionTeleport? = null
    private var lastRegionGridX: Int = 1000
    private var lastRegionGridY: Int = 1000

    val rlvEngine: RlvEngine = RlvEngine(
        host = object : RlvHostCallbacks {
            override fun sayOnChannel(channel: Int, message: String) {
                if (channel <= 0) return
                when (_state.value.connection) {
                    is ConnectionState.Connected -> {
                        lludpEngine.sendChat(message, RlvConstants.CHAT_TYPE_NORMAL.toByte(), channel)
                    }
                    is ConnectionState.LocalSandbox -> {
                        appendLocalChat(
                            ChatMessage(
                                speaker = "RLVa Reply [ch $channel]",
                                text = message.ifEmpty { "(empty)" },
                                channel = channel,
                                isFromHud = true
                            )
                        )
                    }
                    else -> Unit
                }
            }

            override fun forceTeleportTo(x: Float, y: Float, z: Float, regionName: String?, sourceId: UUID) {
                val localX = if (x >= 256f || x < 0f) ((x % 256f) + 256f) % 256f else x
                val localY = if (y >= 256f || y < 0f) ((y % 256f) + 256f) % 256f else y
                performTeleportInternal(
                    regionName = regionName?.takeIf { it.isNotBlank() } ?: currentRegionName(),
                    x = localX.toInt(),
                    y = localY.toInt(),
                    z = z.toInt()
                )
            }

            override fun forceSitOnObject(targetId: UUID, sourceId: UUID) {
                val self = avatars[selfAgentId] ?: return
                val target = allSceneObjects.values.firstOrNull { it.uuid == targetId }
                if (_state.value.connection is ConnectionState.Connected) {
                    lludpEngine.sendSitRequest(targetId)
                }
                val newPos = if (target != null) {
                    target.position + Vec3(0f, 0f, target.scale.z * 0.5f)
                } else {
                    self.position
                }
                avatars[selfAgentId] = self.copy(position = newPos, isFlying = false, isSitting = true)
                _state.update {
                    it.copy(
                        isSitting = true,
                        sittingOnObjectId = targetId,
                        isFlying = false,
                        avatarPosition = newPos
                    )
                }
                showToast("RLVa forced sit on ${target?.name ?: targetId.toString().take(8)}")
                pushSceneSnapshot()
            }

            override fun forceUnsit(sourceId: UUID) {
                val self = avatars[selfAgentId] ?: return
                if (!self.isSitting && _state.value.sittingOnObjectId == null) return
                avatars[selfAgentId] = self.copy(isSitting = false)
                _state.update { it.copy(isSitting = false, sittingOnObjectId = null) }
                showToast("RLVa forced stand (@unsit=force)")
                pushSceneSnapshot()
            }

            override fun forceDetachAttachment(attachmentPointId: Int?, sourceId: UUID) {
                val candidates = _state.value.inventoryEntries.filter { entry ->
                    !entry.isFolder && entry.isWorn && entry.assetType == 6 &&
                        (attachmentPointId == null || entry.attachmentPoint == attachmentPointId) &&
                        rlvEngine.canDetach(entry.id, entry.attachmentPoint)
                }
                candidates.forEach { entry ->
                    performSetInventoryWornInternal(entry, nextWorn = false, slot = entry.attachmentPoint)
                }
            }

            override fun forceRemoveOutfit(layerName: String?, sourceId: UUID) {
                val candidates = _state.value.inventoryEntries.filter { entry ->
                    if (entry.isFolder || !entry.isWorn || entry.assetType != 5) return@filter false
                    val inferred = RlvConstants.inferWearableLayer(entry.name, entry.assetType) ?: return@filter false
                    if (inferred in RlvConstants.BODY_PART_LAYERS) return@filter false
                    (layerName == null || inferred == layerName) && rlvEngine.canRemoveOutfit(inferred)
                }
                candidates.forEach { entry ->
                    performSetInventoryWornInternal(entry, nextWorn = false, slot = entry.attachmentPoint)
                }
            }

            override fun isWearableLayerWorn(layerName: String): Boolean {
                if (layerName in RlvConstants.BODY_PART_LAYERS && avatars.containsKey(selfAgentId)) {
                    return true
                }
                return _state.value.inventoryEntries.any { entry ->
                    !entry.isFolder && entry.isWorn &&
                        RlvConstants.inferWearableLayer(entry.name, entry.assetType) == layerName
                }
            }

            override fun isAttachmentPointOccupied(pointId: Int): Boolean {
                if (pointId <= 0) return false
                if (_state.value.inventoryEntries.any { !it.isFolder && it.isWorn && it.assetType == 6 && it.attachmentPoint == pointId }) {
                    return true
                }
                if (manualHudAttachments.values.any { it.attachmentPoint == pointId }) {
                    return true
                }
                val selfLocalId = avatars[selfAgentId]?.localId ?: 0
                return allSceneObjects.values.any { obj ->
                    obj.attachmentPoint == pointId &&
                        (obj.attachedAvatarId == selfAgentId || (selfLocalId != 0 && obj.parentId == selfLocalId))
                }
            }

            override fun getCurrentSitTargetId(): UUID? = _state.value.sittingOnObjectId

            override fun onStateChanged(snapshot: RlvUiSnapshot) {
                _state.update { it.copy(rlvSnapshot = snapshot) }
            }
        }
    private val sandboxMapRegions = listOf(
        MapRegionTile(1000, 1000, "Linkpoint Archipelago", "PG", 3),
        MapRegionTile(1001, 1000, "Harbor Reach", "PG", 1),
        MapRegionTile(1000, 1001, "Obsidian Spire", "Mature", 2),
        MapRegionTile(999, 1000, "Emerald Cove", "PG", 0)
    )

    init {
        viewModelScope.launch {
            audioEngine.state.collect { audioVoice ->
                _state.update { it.copy(audioVoice = audioVoice) }
            }
        }
        viewModelScope.launch {
            cacheRepo.ensureBuiltInGrids()
        }
        viewModelScope.launch {
            cacheRepo.grids.collect { grids ->
                _state.update { s ->
                    val selected = if (grids.any { it.gridId == s.selectedGridId }) s.selectedGridId
                    else grids.firstOrNull()?.gridId ?: "sl_agni"
                    s.copy(grids = grids, selectedGridId = selected)
                }
            }
        }
        viewModelScope.launch {
            cacheRepo.savedAccounts.collect { accounts ->
                _state.update { it.copy(savedAccounts = accounts) }
            }
        }
        viewModelScope.launch {
            cacheRepo.landmarks.collect { lms ->
                _state.update { it.copy(savedLandmarks = lms) }
            }
        }
        viewModelScope.launch {
            prefsRepo.designStateFlow.collect { design ->
                if (pendingDesignSaves.get() > 0) return@collect
                rlvEngine.setEnabled(design.rlvaEnabled)
                _state.update { it.copy(design = design, rlvSnapshot = rlvEngine.getSnapshot()) }
                lludpEngine.drawDistance = design.drawDistance
                pushSceneSnapshot()
            }
        }
        viewModelScope.launch {
            prefsRepo.hasCustomPresetFlow.collect { has ->
                _state.update { it.copy(hasCustomPreset = has) }
            }
        }
        observeProtocolEvents()
    }

    private fun observeProtocolEvents() {
        viewModelScope.launch {
            lludpEngine.events.collect { evt ->
                when (evt) {
                    is SimEvent.ProtocolAuditLog -> {
                        appendDiagnostic(evt.line)
                    }
                    is SimEvent.RegionHandshakeReceived -> {
                        terrain.waterHeight = evt.waterHeight
                        lludpEngine.requestMapBlocks(lastRegionGridX, lastRegionGridY)
                        lludpEngine.sendMuteListRequest()
                        lludpEngine.sendParcelPropertiesAt(_state.value.avatarPosition)
                        _state.update { s ->
                            val conn = s.connection
                            val updatedConn = if (conn is ConnectionState.Connected) {
                                conn.copy(regionName = evt.regionName.ifBlank { conn.regionName })
                            } else conn
                            s.copy(
                                connection = updatedConn,
                                worldManagement = s.worldManagement.copy(
                                    currentParcel = s.worldManagement.currentParcel.copy(
                                        simName = evt.regionName.ifBlank { s.worldManagement.currentParcel.simName }
                                    )
                                ),
                                isTeleporting = false,
                                teleportStatusMessage = null,
                                localChat = (s.localChat + ChatMessage(
                                    speaker = "Region",
                                    text = "Connected to ${evt.regionName} (Water ${evt.waterHeight}m)",
                                    isSystem = true
                                )).takeLast(120)
                            )
                        }
                        pushSceneSnapshot()
                    }
                    is SimEvent.ChatReceived -> {
                        val isMuted = _state.value.worldManagement.muteList.any {
                            it.muteId == evt.sourceId || it.name.equals(evt.fromName, ignoreCase = true)
                        }
                        if (!isMuted) {
                            val msg = ChatMessage(speaker = evt.fromName, text = evt.message)
                            appendLocalChat(msg)
                            viewModelScope.launch {
                                cacheRepo.logChat(evt.fromName, evt.message, 0, currentRegionName())
                            }
                        }
                    }
                    is SimEvent.InstantMessageReceived -> {
                        val isMuted = _state.value.worldManagement.muteList.any {
                            it.muteId == evt.fromAgentId || it.name.equals(evt.fromName, ignoreCase = true)
                        }
                        if (!isMuted) {
                            if (evt.dialog == 32 || evt.dialog == 37) {
                                val parts = evt.message.split("|", limit = 2)
                                val subj = parts.firstOrNull()?.ifBlank { "Group Notice" } ?: "Group Notice"
                                val body = parts.getOrNull(1)?.ifBlank { evt.message } ?: evt.message
                                val matchingGroup = _state.value.worldManagement.groups.firstOrNull {
                                    it.groupId == evt.imSessionId
                                }
                                val notice = GroupNoticeRecord(
                                    id = UUID.randomUUID().toString(),
                                    groupId = matchingGroup?.groupId ?: evt.imSessionId,
                                    groupName = matchingGroup?.name ?: "Group Notice",
                                    subject = subj,
                                    message = body,
                                    senderName = evt.fromName,
                                    timestampLabel = "Just now"
                                )
                                mutateWorldManagement { wm ->
                                    wm.copy(
                                        groupNotices = (listOf(notice) + wm.groupNotices).take(30),
                                        lastManagementStatus = "Group notice: $subj"
                                    )
                                }
                            }
                            appendImMessage(evt.imSessionId, evt.fromAgentId, evt.fromName, evt.fromName, evt.message)
                        }
                        if (rlvEngine.onIncomingChat(
                                sourceId = evt.sourceId,
                                fromName = evt.fromName,
                                chatType = evt.chatType,
                                message = evt.message,
                                sourceType = evt.sourceType,
                                audibleLevel = evt.audible
                        ) {
                            return@collect
                        if (evt.sourceType != RlvConstants.SOURCE_TYPE_OBJECT &&
                            evt.sourceId != selfAgentId &&
                            !rlvEngine.canReceiveChat(evt.message, evt.sourceId)
                            appendLocalChat(ChatMessage(speaker = RlvConstants.REDACTED_TEXT, text = "..."))
                        val speakerName = if (!rlvEngine.canShowNames() &&
                            evt.sourceType != RlvConstants.SOURCE_TYPE_OBJECT &&
                            evt.sourceId != selfAgentId
                            RlvConstants.REDACTED_TEXT
                        } else {
                            evt.fromName,
                        val msg = ChatMessage(speaker = speakerName, text = evt.message)
                            cacheRepo.logChat(speakerName, evt.message, 0, currentRegionName())
                        if (!rlvEngine.canReceiveIm(evt.fromAgentId)) {
                            if (_state.value.connection is ConnectionState.Connected) {
                                lludpEngine.sendInstantMessage(
                                    evt.fromAgentId,
                                    evt.imSessionId,
                                    selfAvatarName,
                                    "*** The resident you messaged is prevented from reading Instant Messages right now (RLVa). ***"
                            appendImMessage(
                                "RLVa",
                                "[Incoming IM blocked by @recvim=n]"
                        val peerDisplay = if (!rlvEngine.canShowNames()) RlvConstants.REDACTED_TEXT else evt.fromName
                        appendImMessage(evt.imSessionId, evt.fromAgentId, peerDisplay, peerDisplay, evt.message)
                        if (!isAgentMuted(evt.sourceId)) {
                            val msg = ChatMessage(
                                speaker = evt.fromName,
                                text = evt.message,
                                sourceAgentId = evt.sourceId
                        if (!isAgentMuted(evt.fromAgentId)) {
                            val resolved = resolveKnownName(evt.fromAgentId, evt.fromName)
                            setInboundPeerTyping(evt.fromAgentId, evt.imSessionId, resolved, isTyping = false)
                                sessionId = evt.imSessionId,
                                peerId = evt.fromAgentId,
                                peerName = resolved,
                                speaker = resolved,
                                sourceAgentId = evt.fromAgentId
                    is SimEvent.FriendOnlineStatusChanged -> {
                        handleFriendOnlineStatusChanged(evt.agentIds, evt.isOnline)
                    is SimEvent.PeerTypingStateChanged -> {
                            setInboundPeerTyping(evt.fromAgentId, evt.imSessionId, resolved, evt.isTyping)
                    is SimEvent.TeleportLureReceived -> {
                            _state.update {
                                it.copy(
                                    incomingTeleportOffer = TeleportOfferPrompt(
                                        fromAgentId = evt.fromAgentId,
                                        fromName = resolved,
                                        lureId = evt.lureId,
                                        isTeleportRequest = evt.isTeleportRequest
                    is SimEvent.FriendshipOfferReceived -> {
                                    incomingFriendshipOffer = FriendshipOfferPrompt(
                                        sessionId = evt.transactionId,
                    is SimEvent.FriendshipResponseReceived -> {
                        if (evt.accepted) {
                            upsertFriend(evt.fromAgentId, resolved, isOnline = true)
                            showToast("$resolved accepted your friendship offer")
                            showToast("$resolved declined your friendship offer")
                    is SimEvent.GroupChatReceived -> {
                            appendIncomingGroupChat(
                                sessionId = evt.sessionId,
                                groupName = evt.groupName,
                                isNotice = evt.isNotice
                    }
                    is SimEvent.ObjectUpdated -> {
                        var obj = mergeIncomingObjectWithCaps(evt.sceneObject)
                        val cachedMat = obj.renderMaterialIds.values.firstNotNullOfOrNull { assetManager.getCachedGltfMaterial(it) }
                        if (cachedMat != null && obj.pbrChannelTransforms === com.example.linkpoint.render.PbrMaterialChannelTransforms.IDENTITY) {
                            obj = obj.copy(pbrChannelTransforms = cachedMat)
                        }
                        // Prioritize any attachment root OR child prim (linkset children frequently carry rigged mesh bodies/heads/hair!)
                        val isAvatarPriority = obj.parentId != 0 || obj.isAvatarBodyAttachment || obj.isHudAttachment
                        val distinctItemId = obj.itemId
                        obj.meshAssetId?.let { assetManager.requestMesh(it, highPriority = isAvatarPriority, itemId = distinctItemId) }
                        obj.defaultTextureId?.let { assetManager.requestTexture(it, highPriority = isAvatarPriority, itemId = distinctItemId) }
                        obj.faceTextures.values.forEach { assetManager.requestTexture(it, highPriority = isAvatarPriority, itemId = distinctItemId) }
                        obj.partData?.textureId?.let { assetManager.requestParticleTexture(it, itemId = distinctItemId) }
                        obj.sculptParams?.takeIf { it.isSculptedPrim }?.sculptTextureId?.let {
                            assetManager.requestSculptMap(it, highPriority = isAvatarPriority, itemId = distinctItemId)
                        }
                        obj.renderMaterialIds.values.forEach { matAssetId ->
                            assetManager.requestGltfMaterial(matAssetId, itemId = distinctItemId)
                        }
                        listOfNotNull(
                            obj.pbrChannelTransforms.baseColorTextureId,
                            obj.pbrChannelTransforms.normalTextureId,
                            obj.pbrChannelTransforms.metallicRoughnessTextureId,
                            obj.pbrChannelTransforms.occlusionTextureId,
                            obj.pbrChannelTransforms.emissiveTextureId
                        ).distinct().forEach { assetManager.requestTexture(it, highPriority = isAvatarPriority, itemId = distinctItemId) }
                        animeshAnimationsByUuid[obj.uuid]?.let { cachedAnims ->
                            obj = obj.withUpdatedAnimations(
                                animationIds = cachedAnims.map { it.animId },
                                sequenceIds = cachedAnims.associate { it.animId to it.sequenceId }
                            )
                        if (resolvedRenderMaterials.isNotEmpty()) {
                            obj = obj.withResolvedRenderMaterials(resolvedRenderMaterials)
                        val isAvatarPriority = obj.parentId != 0 || obj.isAvatarBodyAttachment || obj.isHudAttachment || obj.isAnimesh
                        obj.meshAssetId?.let { assetManager.requestMesh(it, highPriority = isAvatarPriority) }
                        obj.defaultTextureId?.let { assetManager.requestTexture(it, highPriority = isAvatarPriority) }
                        obj.faceTextures.values.forEach { assetManager.requestTexture(it, highPriority = isAvatarPriority) }
                        requestPbrMaterialTextures(obj.defaultMaterial, highPriority = isAvatarPriority)
                        obj.faceMaterials.values.forEach { requestPbrMaterialTextures(it, highPriority = isAvatarPriority) }
                        requestUnresolvedRenderMaterials(obj)

                        allSceneObjects[obj.localId] = obj
                        val selId = _state.value.selectedObject?.localId
                        if (selId != null && (selId == obj.localId || allSceneObjects[selId]?.parentId == obj.localId)) {
                            syncSelectedObjectState(selId)
                        }
                        pushSceneSnapshot()
                    }
                    is SimEvent.AvatarObjectUpdated -> {
                        val isSelf = evt.agentId == selfAgentId
                        val existing = avatars[evt.agentId]
                        val resolvedName = evt.name?.takeIf { it.isNotBlank() }
                            ?: knownNames[evt.agentId]
                            ?: existing?.displayName?.takeIf { !it.startsWith("Resident ") }
                            ?: if (isSelf) selfAvatarName else "Resident ${evt.agentId.toString().take(6)}"
                        if (!evt.name.isNullOrBlank()) {
                            knownNames[evt.agentId] = evt.name
                        }
                        val parentId = evt.parentId
                        val incomingRot = evt.rotation.normalized()
                        val seatedTransform = if (parentId != 0) {
                            SeatedAvatarTransformResolver.resolveSeatedWorldTransform(
                                localSitPosition = evt.position,
                                localSitRotation = incomingRot,
                                parentId = parentId,
                                sceneObjectsByLocalId = allSceneObjects
                            )
                        } else null

                        val worldPos = when {
                            parentId == 0 -> evt.position
                            seatedTransform != null -> seatedTransform.position
                            existing != null -> existing.position
                            else -> Vec3(128f, 128f, 23f)
                        }
                        val worldRot = when {
                            parentId == 0 -> incomingRot
                            seatedTransform != null -> seatedTransform.rotation
                            existing != null -> existing.worldRotation
                            else -> incomingRot
                        }
                        val yawRad = SeatedAvatarTransformResolver.extractYawRadians(worldRot)
                        val heightM = evt.scale.z.takeIf { it in 1.1f..2.8f } ?: existing?.heightMeters ?: 1.82f
                        val baked = evt.textureEntry
                        val mergedBakes = AvatarTextureIndex.extractBakedTextures(
                            baked,
                            existing?.effectiveBakedTextures().orEmpty()
                        )
                        val headTex = mergedBakes[AvatarTextureIndex.HeadBaked] ?: existing?.bakedHeadTextureId
                        val upperTex = mergedBakes[AvatarTextureIndex.UpperBaked] ?: existing?.bakedUpperTextureId
                        val lowerTex = mergedBakes[AvatarTextureIndex.LowerBaked] ?: existing?.bakedLowerTextureId
                        val eyesTex = mergedBakes[AvatarTextureIndex.EyesBaked] ?: existing?.bakedEyesTextureId
                        val hairTex = mergedBakes[AvatarTextureIndex.HairBaked] ?: existing?.bakedHairTextureId

                        (mergedBakes.values + listOfNotNull(baked.defaultTextureId))
                            .forEach { assetManager.requestTexture(it, highPriority = true) }

                        val activeAnimIds = existing?.activeAnimationIds.orEmpty()
                        val nextAnimState = when {
                            activeAnimIds.isNotEmpty() ->
                                AvatarAnimationCatalog.classifyAnimations(activeAnimIds, isSeatedOnPrim = parentId != 0).primaryState
                            parentId != 0 -> AvatarAnimState.SIT
                            existing?.parentId != 0 && parentId == 0 -> AvatarAnimState.STAND
                            else -> existing?.animState ?: AvatarAnimState.STAND
                        }
                        val sittingNow = parentId != 0 ||
                            nextAnimState == AvatarAnimState.SIT ||
                            nextAnimState == AvatarAnimState.GROUND_SIT
                        val flyingNow = !sittingNow && (
                            nextAnimState == AvatarAnimState.FLY ||
                                nextAnimState == AvatarAnimState.HOVER ||
                                (existing?.isFlying == true && parentId == 0)
                            )

                        val updatedAvatar = (existing ?: AvatarEntity(
                            agentId = evt.agentId,
                            localId = evt.localId,
                            displayName = resolvedName,
                            legacyName = evt.name ?: if (isSelf) selfAvatarName else "",
                            position = worldPos,
                            isSelf = isSelf
                        )).copy(
                            localId = evt.localId,
                            displayName = resolvedName,
                            legacyName = evt.name?.takeIf { it.isNotBlank() } ?: existing?.legacyName.orEmpty(),
                            position = worldPos,
                            yaw = yawRad,
                            parentId = parentId,
                            localPosition = evt.position,
                            localRotation = incomingRot,
                            worldRotation = worldRot,
                            animState = nextAnimState,
                            isSitting = sittingNow,
                            isFlying = flyingNow,
                            isSelf = isSelf,
                            heightMeters = heightM,
                            bakedHeadTextureId = headTex,
                            bakedUpperTextureId = upperTex,
                            bakedLowerTextureId = lowerTex,
                            bakedEyesTextureId = eyesTex,
                            bakedHairTextureId = hairTex,
                            bakedTextures = mergedBakes
                        )
                        avatars[evt.agentId] = updatedAvatar

                        // Remove any coarse-radar placeholder within 6m of this real avatar
                        val stalePlaceholders = avatars.entries.filter { (id, av) ->
                            id.mostSignificantBits == COARSE_RADAR_MSB && av.position.distanceTo(worldPos) < 6f
                        }.map { it.key }
                        stalePlaceholders.forEach { avatars.remove(it) }

                        if (isSelf) {
                            if (parentId == 0 || seatedTransform != null) {
                                hasServerSelfPosition = true
                                if (parentId == 0) lastServerSelfZ = worldPos.z
                            }
                            lludpEngine.avatarPos = worldPos
                            _state.update {
                                it.copy(
                                    avatarPosition = worldPos,
                                    isSitting = sittingNow,
                                    isFlying = flyingNow
                                )
                            }
                        } else if (evt.name.isNullOrBlank() && !knownNames.containsKey(evt.agentId)) {
                            assetManager.requestDisplayNames(listOf(evt.agentId))
                            lludpEngine.requestUuidNames(listOf(evt.agentId))
                        }

                        // Automatically fetch real avatar profile metadata once per resident
                        if (requestedProfiles.add(evt.agentId)) {
                            lludpEngine.requestAvatarProperties(evt.agentId)
                        }

                        refreshNearbyRadar()
                        pushSceneSnapshot()
                    }
                    is SimEvent.TerseObjectUpdated -> {
                        val incomingRot = evt.rotation.normalized()
                        val yawRad = SeatedAvatarTransformResolver.extractYawRadians(incomingRot)
                        val matchingAvatar = avatars.values.firstOrNull { it.localId == evt.localId }
                        if (matchingAvatar != null) {
                            val te = evt.textureEntry
                            val mergedBakes = AvatarTextureIndex.extractBakedTextures(
                                te,
                                matchingAvatar.effectiveBakedTextures()
                            )
                            val headTex = mergedBakes[AvatarTextureIndex.HeadBaked] ?: matchingAvatar.bakedHeadTextureId
                            val upperTex = mergedBakes[AvatarTextureIndex.UpperBaked] ?: matchingAvatar.bakedUpperTextureId
                            val lowerTex = mergedBakes[AvatarTextureIndex.LowerBaked] ?: matchingAvatar.bakedLowerTextureId
                            val eyesTex = mergedBakes[AvatarTextureIndex.EyesBaked] ?: matchingAvatar.bakedEyesTextureId
                            val hairTex = mergedBakes[AvatarTextureIndex.HairBaked] ?: matchingAvatar.bakedHairTextureId
                            if (te != null) {
                                mergedBakes.values.forEach { assetManager.requestTexture(it, highPriority = true) }
                            }

                            if (matchingAvatar.parentId != 0) {
                                // Seated avatar: TerseObjectUpdated carries parent-relative local sit offset & rotation
                                avatars[matchingAvatar.agentId] = matchingAvatar.copy(
                                    localPosition = evt.position,
                                    localRotation = incomingRot,
                                    bakedHeadTextureId = headTex,
                                    bakedUpperTextureId = upperTex,
                                    bakedLowerTextureId = lowerTex,
                                    bakedEyesTextureId = eyesTex,
                                    bakedHairTextureId = hairTex,
                                    bakedTextures = mergedBakes
                                )
                            } else {
                                val isActivelySteeringSelf = matchingAvatar.isSelf && isSelfActivelySteering()
                                if (matchingAvatar.isSelf) {
                                    hasServerSelfPosition = true
                                    lastServerSelfZ = evt.position.z
                                }
                                val horizDelta = hypot(
                                    (evt.position.x - matchingAvatar.position.x).toDouble(),
                                    (evt.position.y - matchingAvatar.position.y).toDouble()
                                ).toFloat()
                                val inferredAnim = if (matchingAvatar.activeAnimationIds.isNotEmpty()) {
                                    matchingAvatar.animState
                                } else when {
                                    matchingAvatar.isSitting -> AvatarAnimState.GROUND_SIT
                                    matchingAvatar.isFlying -> if (horizDelta > 0.08f) AvatarAnimState.FLY else AvatarAnimState.HOVER
                                    horizDelta > 0.45f -> AvatarAnimState.RUN
                                    horizDelta > 0.04f -> AvatarAnimState.WALK
                                    else -> AvatarAnimState.STAND
                                }

                                if (!isActivelySteeringSelf) {
                                    avatars[matchingAvatar.agentId] = matchingAvatar.copy(
                                        position = evt.position,
                                        localPosition = evt.position,
                                        localRotation = incomingRot,
                                        worldRotation = incomingRot,
                                        yaw = yawRad,
                                        animState = inferredAnim,
                                        bakedHeadTextureId = headTex,
                                        bakedUpperTextureId = upperTex,
                                        bakedLowerTextureId = lowerTex,
                                        bakedEyesTextureId = eyesTex,
                                        bakedHairTextureId = hairTex,
                                    )
                                    if (matchingAvatar.isSelf) {
                                        lludpEngine.avatarPos = evt.position
                                        _state.update { it.copy(avatarPosition = evt.position) }
                                    }
                                } else {
                                    // Smoothly reconcile simulator authoritative altitude/position while steering so stairs/floors stay accurate
                                    val blended = Vec3(
                                        matchingAvatar.position.x * 0.72f + evt.position.x * 0.28f,
                                        matchingAvatar.position.y * 0.72f + evt.position.y * 0.28f,
                                        matchingAvatar.position.z * 0.65f + evt.position.z * 0.35f
                                    )
                                    avatars[matchingAvatar.agentId] = matchingAvatar.copy(
                                        position = blended,
                                        localPosition = blended,
                                        bakedHeadTextureId = headTex,
                                        bakedUpperTextureId = upperTex,
                                        bakedLowerTextureId = lowerTex,
                                        bakedEyesTextureId = eyesTex,
                                        bakedHairTextureId = hairTex
                                    )
                                }
                                    bakedTextures = mergedBakes
                            }
                            refreshNearbyRadar()
                            pushSceneSnapshot()
                        } else if (allSceneObjects.containsKey(evt.localId)) {
                            allSceneObjects[evt.localId]?.let { existing ->
                                val te = evt.textureEntry
                                val isAttachment = existing.isAvatarBodyAttachment || existing.isHudAttachment || existing.isCapsTransform
                                val isPriority = existing.parentId != 0 || isAttachment
                                te?.defaultTextureId?.let { assetManager.requestTexture(it, highPriority = isPriority) }
                                te?.faceTextures?.values?.forEach { assetManager.requestTexture(it, highPriority = isPriority) }
                                val safePos = if (isAttachment && !isPlausibleJointLocalOffset(evt.position)) {
                                    // Never overwrite a joint-relative attachment offset with global region coordinates
                                    existing.position
                                } else {
                                    evt.position
                                }
                                allSceneObjects[evt.localId] = existing.copy(
                                    position = safePos,
                                    rotation = incomingRot,
                                    defaultTextureId = te?.defaultTextureId ?: existing.defaultTextureId,
                                    faceTextures = if (te != null && te.faceTextures.isNotEmpty()) te.faceTextures else existing.faceTextures,
                                    defaultMaterial = te?.defaultMaterial ?: existing.defaultMaterial,
                                    faceMaterials = if (te != null && te.faceMaterials.isNotEmpty()) te.faceMaterials else existing.faceMaterials,
                                    isFullbright = te?.isDefaultFullbright ?: existing.isFullbright
                                )
                                val selId = _state.value.selectedObject?.localId
                                if (selId != null && (selId == evt.localId || allSceneObjects[selId]?.parentId == evt.localId)) {
                                    syncSelectedObjectState(selId)
                                }
                                pushSceneSnapshot()
                            }
                        }
                    }
                    is SimEvent.AvatarAnimationsUpdated -> {
                        val isSelf = evt.agentId == selfAgentId
                        val existing = avatars[evt.agentId]
                        val base = existing ?: AvatarEntity(
                            agentId = evt.agentId,
                            localId = 0,
                            displayName = knownNames[evt.agentId] ?: if (isSelf) selfAvatarName else "Resident ${evt.agentId.toString().take(6)}",
                            legacyName = if (isSelf) selfAvatarName else "",
                            position = if (isSelf) _state.value.avatarPosition else Vec3(128f, 128f, 23f),
                            isSelf = isSelf
                        )
                        val seatedOnPrim = base.parentId != 0
                        val resolved = AvatarAnimationCatalog.classifyAnimations(
                            animIds = evt.animations.map { it.animId },
                            sequenceIds = evt.animations.associate { it.animId to it.sequenceId },
                            isSeatedOnPrim = seatedOnPrim
                        )
                        val nextSitting = seatedOnPrim || resolved.impliesSitting
                        val nextFlying = !nextSitting && resolved.impliesFlying
                        val nextTyping = resolved.isTyping || (isSelf && textInputFocused)

                        avatars[evt.agentId] = base.copy(
                            animState = resolved.primaryState,
                            isTyping = nextTyping,
                            activeAnimationIds = resolved.activeAnimIds,
                            isSitting = nextSitting,
                            isFlying = nextFlying
                        )
                        if (isSelf) {
                            _state.update { it.copy(isSitting = nextSitting, isFlying = nextFlying) }
                        }
                        pushSceneSnapshot()
                    }
                    is SimEvent.ObjectAnimationsUpdated -> {
                        animeshAnimationsByUuid[evt.objectId] = evt.animations
                        val animIds = evt.animations.map { it.animId }
                        val seqMap = evt.animations.associate { it.animId to it.sequenceId }
                        var updatedAny = false
                        for (entry in allSceneObjects.entries) {
                            val existing = entry.value
                            if (existing.uuid == evt.objectId) {
                                val updated = existing.withUpdatedAnimations(animIds, seqMap)
                                entry.setValue(updated)
                                updatedAny = true
                                if (_state.value.selectedObject?.localId == existing.localId) {
                                    _state.update { it.copy(selectedObject = updated) }
                                }
                            }
                        }
                        if (updatedAny) {
                            pushSceneSnapshot()
                        }
                    }
                    is SimEvent.AvatarAppearanceReceived -> {
                        val baked = evt.bakedTextures
                        val existing = avatars[evt.agentId]
                        val mergedBakes = AvatarTextureIndex.extractBakedTextures(
                            baked,
                            existing?.effectiveBakedTextures().orEmpty()
                        )
                        val headTex = mergedBakes[AvatarTextureIndex.HeadBaked]
                        val upperTex = mergedBakes[AvatarTextureIndex.UpperBaked]
                        val lowerTex = mergedBakes[AvatarTextureIndex.LowerBaked]
                        val eyesTex = mergedBakes[AvatarTextureIndex.EyesBaked]
                        val hairTex = mergedBakes[AvatarTextureIndex.HairBaked]

                        (mergedBakes.values + listOfNotNull(baked.defaultTextureId))
                            .forEach { assetManager.requestTexture(it, highPriority = true) }
                        baked.faceTextures.values.forEach { assetManager.requestTexture(it, highPriority = true) }

                        fun vpScale(index: Int, minS: Float, maxS: Float, fallback: Float): Float {
                            if (index >= evt.visualParams.size) return fallback
                            val norm = (evt.visualParams[index].toInt() and 0xFF) / 255f
                            return minS + norm * (maxS - minS)
                        }

                        val isSelf = evt.agentId == selfAgentId
                        val base = existing ?: AvatarEntity(
                            agentId = evt.agentId,
                            localId = 0,
                            displayName = knownNames[evt.agentId] ?: if (isSelf) selfAvatarName else "Resident ${evt.agentId.toString().take(6)}",
                            legacyName = if (isSelf) selfAvatarName else "",
                            position = if (isSelf) _state.value.avatarPosition else Vec3(128f, 128f, 23f),
                            isSelf = isSelf
                        )
                        avatars[evt.agentId] = base.copy(
                            heightMeters = if (evt.visualParams.size > 33) vpScale(33, 1.52f, 2.18f, base.heightMeters) else base.heightMeters,
                            torsoScale = vpScale(34, 0.85f, 1.24f, base.torsoScale),
                            shoulderScale = vpScale(36, 0.86f, 1.25f, base.shoulderScale),
                            legScale = vpScale(151, 0.88f, 1.18f, base.legScale),
                            headScale = vpScale(193, 0.88f, 1.18f, base.headScale),
                            bakedHeadTextureId = headTex ?: base.bakedHeadTextureId,
                            bakedUpperTextureId = upperTex ?: base.bakedUpperTextureId,
                            bakedLowerTextureId = lowerTex ?: base.bakedLowerTextureId,
                            bakedEyesTextureId = eyesTex ?: base.bakedEyesTextureId,
                            bakedHairTextureId = hairTex ?: base.bakedHairTextureId,
                            bakedTextures = mergedBakes,
                            visualParamsCount = evt.visualParams.size
                        )
                        if (!isSelf && !knownNames.containsKey(evt.agentId)) {
                            assetManager.requestDisplayNames(listOf(evt.agentId))
                            lludpEngine.requestUuidNames(listOf(evt.agentId))
                        }
                        if (requestedProfiles.add(evt.agentId)) {
                            lludpEngine.requestAvatarProperties(evt.agentId)
                        }
                        pushSceneSnapshot()
                    }
                    is SimEvent.AvatarPropertiesReceived -> {
                        evt.imageId?.let { assetManager.requestTexture(it, highPriority = true) }
                        evt.flImageId?.let { assetManager.requestTexture(it, highPriority = false) }
                        val existing = avatars[evt.agentId]
                        if (existing != null) {
                            avatars[evt.agentId] = existing.copy(
                                bornOn = evt.bornOn,
                                aboutText = evt.aboutText,
                                firstLifeText = evt.firstLifeText,
                                profileUrl = evt.profileUrl,
                                profileImageId = evt.imageId,
                                partnerId = evt.partnerId,
                                isOnline = evt.isOnline,
                                profileLoaded = true
                            )
                            pushSceneSnapshot()
                        }
                    }
                    is SimEvent.AgentWearablesReceived -> {
                        val zeroUuid = UUID(0L, 0L)
                        evt.wearableItems.forEach { (wType, itemId, _) ->
                            if (itemId != zeroUuid) {
                                wornWearablesByType[wType] = itemId
                            }
                        }
                        val wornItemIds = wornWearablesByType.values.toSet()
                        if (wornItemIds.isNotEmpty()) {
                            _state.update { s ->
                                s.copy(
                                    inventoryEntries = s.inventoryEntries.map { entry ->
                                        val matchedType = evt.wearableItems.firstOrNull { it.second == entry.id }?.first
                                        if (matchedType != null) {
                                            entry.copy(isWorn = true, wearableType = matchedType)
                                        } else if ((entry.assetType == SlWearableType.ASSET_TYPE_CLOTHING || entry.assetType == SlWearableType.ASSET_TYPE_BODYPART) && entry.isWorn && entry.id !in wornItemIds) {
                                            entry.copy(isWorn = false)
                                        } else {
                                            entry
                                        }
                                    }
                                )
                            }
                        }
                        avatars[selfAgentId]?.let { selfAv ->
                            avatars[selfAgentId] = selfAv.copy(wearableCount = evt.wearableCount)
                        }
                        appendDiagnostic("[Avatar] Loaded ${evt.wearableCount} wearables from simulator")
                        appendLocalChat(
                            ChatMessage(
                                speaker = "Avatar",
                                text = "Synced ${evt.wearableCount} grid wearables & appearance layers",
                                isSystem = true
                            )
                        )
                        pushSceneSnapshot()
                    }
                    is SimEvent.AvatarAnimationReceived -> {
                        evt.animations.forEach { assetManager.requestAnimation(it.animId) }
                        val targetAv = avatars[evt.senderId]
                            ?: avatars.values.firstOrNull { av -> allSceneObjects[av.localId]?.uuid == evt.senderId }
                        if (targetAv != null) {
                            val nowSec = sessionElapsedSec()
                            val updatedPlaying = reconcileSignaledAnimations(targetAv.playingAnimations, evt.animations, nowSec)
                            avatars[targetAv.agentId] = targetAv.copy(playingAnimations = updatedPlaying)
                            recomputeAvatarAnimations(targetAv.agentId, nowSec)
                            pushSceneSnapshot()
                        }
                    }
                    is SimEvent.UuidNamesResolved -> {
                        evt.names.forEach { (id, name) ->
                            knownNames[id] = name
                            avatars[id]?.let { av ->
                                avatars[id] = av.copy(
                                    displayName = if (av.displayName.startsWith("Resident ")) name else av.displayName,
                                    legacyName = name
                                )
                            }
                        }
                        applyResolvedSocialNames(evt.names)
                        refreshNearbyRadar()
                        pushSceneSnapshot()
                    }
                    is SimEvent.ObjectKilled -> {
                        val killedObj = allSceneObjects.remove(evt.localId) ?: manualHudAttachments.remove(evt.localId)
                        manualHudAttachments.remove(evt.localId)
                        if (_state.value.selectedObject?.localId == evt.localId || evt.localId in _state.value.buildSelectionIds) {
                            syncSelectedObjectState(_state.value.selectedObject?.localId?.takeIf { it != evt.localId })
                        }
                        audioEngine.onObjectKilled(evt.localId)
                        killedObj?.let { rlvEngine.onObjectDetached(it.uuid) }
                        val deadAv = avatars.values.firstOrNull { it.localId == evt.localId && !it.isSelf }
                        if (deadAv != null) {
                            avatars.remove(deadAv.agentId)
                            refreshNearbyRadar()
                        }
                        pushSceneSnapshot()
                    }
                    is SimEvent.ObjectCacheMissRequested -> {
                        appendDiagnostic(
                            "[LLUDP] ObjectUpdateCached miss -> RequestMultipleObjects (0xFF03) for ${evt.misses.size} prim(s)"
                        )
                    }
                    is SimEvent.ParcelPropertiesReceived -> {
                        if (evt.parcel.sequenceId != -1 && evt.parcel.name.isNotBlank()) {
                            _state.update { it.copy(parcelName = evt.parcel.name) }
                        audioEngine.onParcelProperties(
                            localId = evt.parcel.localId,
                            name = evt.parcel.name,
                            musicUrl = evt.parcel.musicUrl,
                            mediaUrl = evt.parcel.mediaUrl,
                            sequenceId = evt.parcel.sequenceId
                    is SimEvent.SoundTriggered -> {
                        audioEngine.onSoundTrigger(evt.sound)
                    is SimEvent.AttachedSoundReceived -> {
                        audioEngine.onAttachedSound(evt.sound)
                    is SimEvent.AttachedSoundGainChanged -> {
                        audioEngine.onAttachedSoundGainChange(evt.change)
                    is SimEvent.SoundsPreloaded -> {
                        audioEngine.onPreloadSounds(evt.entries)
                    is SimEvent.ObjectPropertiesReceived -> {
                        allSceneObjects.values.firstOrNull { it.uuid == evt.objectId }?.let { existing ->
                            val updated = existing.copy(
                                name = evt.name.ifBlank { existing.name },
                                description = evt.description,
                                creatorId = evt.creatorId,
                                ownerId = evt.ownerId
                            )
                            allSceneObjects[existing.localId] = updated
                            if (_state.value.selectedObject?.localId == existing.localId) {
                                syncSelectedObjectState(existing.localId)
                            }
                            pushSceneSnapshot()
                        }
                    }
                    is SimEvent.ScriptQuestionReceived -> {
                        _state.update {
                            it.copy(
                                scriptQuestion = ScriptPermissionPrompt(
                                    taskId = evt.taskId,
                                    itemId = evt.itemId,
                                    objectName = evt.objectName,
                                    ownerName = evt.objectOwner,
                                    questions = evt.questions,
                                    experienceId = evt.experienceId,
                                    permissions = evt.permissions,
                                    hasDebitPermission = evt.hasDebitPermission
                                )
                            )
                        }
                    }
                    is SimEvent.ScriptDialogReceived -> {
                        _state.update {
                            it.copy(
                                scriptDialog = ScriptDialogPrompt(
                                    objectName = evt.objectName,
                                    message = evt.message,
                                    buttons = evt.buttons,
                                    channel = evt.channel,
                                    isTextBox = evt.isTextBox,
                                    objectId = evt.objectId,
                                    ownerName = evt.ownerName
                                )
                            )
                        }
                    }
                    is SimEvent.MoneyBalanceReceived -> {
                        handleMoneyBalanceUpdate(evt.moneyBalance, evt.transactionSuccess, evt.description)
                    }
                    is SimEvent.TerrainPatchReceived -> {
                        terrain.applyPatch(evt.patchX, evt.patchY, evt.avgHeight)
                        pushSceneSnapshot()
                    }
                    is SimEvent.CoarseLocationsUpdated -> {
                        val selfPos = avatars[selfAgentId]?.position ?: Vec3(128f, 128f, 25f)
                        val realAvatars = avatars.values.filter { it.agentId.mostSignificantBits != COARSE_RADAR_MSB }
                        // Clear previous coarse radar dots before refreshing
                        avatars.keys.filter { it.mostSignificantBits == COARSE_RADAR_MSB }.forEach { avatars.remove(it) }
                        evt.locations.forEachIndexed { idx, pos ->
                            val matchesReal = realAvatars.any { it.position.distanceTo(pos) < 5.0f }
                            if (pos.distanceTo(selfPos) > 2.0f && !matchesReal) {
                                val syntheticId = UUID(COARSE_RADAR_MSB, idx.toLong() + 1L)
                                avatars[syntheticId] = AvatarEntity(
                                    agentId = syntheticId,
                                    localId = 8000 + idx,
                                    displayName = "Distant Resident #${idx + 1}",
                                    position = pos
                                )
                            }
                        }
                        refreshNearbyRadar()
                        pushSceneSnapshot()
                    }
                    is SimEvent.MapBlockReceived -> {
                        val accessLabel = when (evt.access) {
                            13 -> "PG"
                            21 -> "Mature"
                            42 -> "Adult"
                            else -> "Region"
                        }
                        val tile = MapRegionTile(evt.x, evt.y, evt.name, accessLabel, evt.agents)
                        if (evt.name.equals(currentRegionName(), ignoreCase = true)) {
                            lastRegionGridX = evt.x
                            lastRegionGridY = evt.y
                        }
                        _state.update { s ->
                            val next = (s.mapRegions.filterNot {
                                (it.gridX == evt.x && it.gridY == evt.y) || it.name.equals(evt.name, ignoreCase = true)
                            } + tile).takeLast(64)
                            s.copy(mapRegions = next)
                        }
                        val pending = pendingRegionTeleport
                        if (pending != null && evt.name.equals(pending.targetRegionName, ignoreCase = true)) {
                            pendingRegionTeleport = null
                            pendingTeleportTimeoutJob?.cancel()
                            val handle = LludpPackets.toRegionHandle(evt.x, evt.y)
                            _state.update {
                                it.copy(
                                    isTeleporting = true,
                                    teleportStatusMessage = "Teleporting to ${evt.name} <${pending.position.x.toInt()}, ${pending.position.y.toInt()}, ${pending.position.z.toInt()}>..."
                                )
                            }
                            lludpEngine.sendTeleportLocation(handle, pending.position)
                            scheduleTeleportWatchdog(evt.name)
                        }
                    }
                    is SimEvent.MapSearchNotFound -> {
                        val pending = pendingRegionTeleport
                        if (pending != null && evt.queryName.equals(pending.targetRegionName, ignoreCase = true)) {
                            pendingRegionTeleport = null
                            pendingTeleportTimeoutJob?.cancel()
                            failTeleport("Region \"${pending.targetRegionName}\" was not found on the grid.")
                        }
                    }
                    is SimEvent.TeleportProgressReceived -> {
                        _state.update {
                            it.copy(
                                isTeleporting = true,
                                teleportStatusMessage = evt.message.ifBlank { "Teleporting..." }
                            )
                        }
                    }
                    is SimEvent.TeleportFailedReceived -> {
                        val detail = if (evt.alertMessages.isNotEmpty()) {
                            "${evt.reason} (${evt.alertMessages.joinToString("; ")})"
                        } else {
                            evt.reason
                        }
                        failTeleport(detail)
                    }
                    is SimEvent.TeleportLocalReceived -> {
                        pendingRegionTeleport = null
                        pendingTeleportTimeoutJob?.cancel()
                        val currentSelf = avatars[selfAgentId]
                        val nextYaw = if (hypot(evt.lookAt.x, evt.lookAt.y) > 1e-3f) {
                            atan2(evt.lookAt.y, evt.lookAt.x)
                        } else {
                            currentSelf?.yaw ?: 0f
                        }
                        if (currentSelf != null) {
                            avatars[selfAgentId] = currentSelf.copy(
                                position = evt.position,
                                yaw = nextYaw,
                                isSitting = false
                            )
                        }
                        lludpEngine.avatarPos = evt.position
                        lludpEngine.avatarYaw = nextYaw
                        hasServerSelfPosition = true
                        lastServerSelfZ = evt.position.z
                        verticalVelocityZ = 0f
                        renderer.focusOverride = null
                        renderer.resetOrbitView(alignYaw = nextYaw)
                        _state.update {
                            it.copy(
                                avatarPosition = evt.position,
                                isSitting = false,
                                isTeleporting = false,
                                teleportStatusMessage = null
                            )
                        }
                        refreshNearbyRadar()
                        pushSceneSnapshot()
                        showToast("Teleported to <${evt.position.x.toInt()}, ${evt.position.y.toInt()}, ${evt.position.z.toInt()}>")
                    }
                    is SimEvent.EnableSimulatorReceived -> {
                        val gx = LludpPackets.regionHandleToGridX(evt.regionHandle)
                        val gy = LludpPackets.regionHandleToGridY(evt.regionHandle)
                        val endpoint = LludpPackets.NeighborSimulatorEndpoint(
                            regionHandle = evt.regionHandle,
                            simIp = evt.simIp,
                            simPort = evt.simPort
                        )
                        neighborSimulators[evt.regionHandle] = endpoint
                        _state.update { it.copy(neighborSimulators = neighborSimulators.toMap()) }
                        appendDiagnostic("[LLUDP] EnableSimulator neighbor ($gx, $gy) @ ${evt.simIp}:${evt.simPort}")
                    }
                    is SimEvent.DisableSimulatorReceived -> {
                        if (evt.regionHandle != 0L) {
                            neighborSimulators.remove(evt.regionHandle)
                        } else {
                            val matchingKey = neighborSimulators.entries.firstOrNull { (_, ep) ->
                                ep.simIp == evt.simIp && ep.simPort == evt.simPort
                            }?.key
                            if (matchingKey != null) neighborSimulators.remove(matchingKey)
                        }
                        _state.update { it.copy(neighborSimulators = neighborSimulators.toMap()) }
                        appendDiagnostic("[LLUDP] DisableSimulator neighbor @ ${evt.simIp}:${evt.simPort}")
                    }
                    is SimEvent.DirectoryResultsReceived -> {
                        mutateWorldManagement { wm ->
                            val combined = (wm.searchResults.filterNot { res ->
                                evt.results.any { it.id == res.id }
                            } + evt.results).takeLast(60)
                            wm.copy(
                                isSearching = false,
                                searchCategory = evt.category,
                                searchResults = combined,
                                lastManagementStatus = "Found ${combined.size} ${evt.category.label.lowercase()} result(s)"
                            )
                        }
                    }
                    is SimEvent.AgentGroupsUpdated -> {
                        // UDP Low 389 is UDPDeprecated on Agni; only use it as an OpenSim fallback
                        // when EventQueueGet has not delivered authoritative AgentGroupDataUpdate.
                        if (!receivedEventQueueAgentGroups) {
                            applyAgentGroupMemberships(evt.groups, sourceLabel = "OpenSim UDP")
                        }
                    }
                    is SimEvent.GroupProfileReceived -> {
                        mutateWorldManagement { wm ->
                            wm.copy(
                                groupProfiles = wm.groupProfiles + (evt.profile.groupId to evt.profile),
                                lastManagementStatus = "Loaded group profile: ${evt.profile.name}"
                            )
                        }
                    }
                    is SimEvent.GroupTitlesReceived -> {
                        mutateWorldManagement { wm ->
                            val activeTitle = evt.titles.firstOrNull { it.selected }?.title
                            val updatedGroups = if (activeTitle != null) {
                                wm.groups.map { g ->
                                    if (g.groupId == evt.groupId) g.copy(activeTitle = activeTitle) else g
                                }
                            } else wm.groups
                            wm.copy(
                                groups = updatedGroups,
                                groupTitles = wm.groupTitles + (evt.groupId to evt.titles)
                            )
                        }
                    }
                    is SimEvent.GroupRolesReceived -> {
                        mutateWorldManagement { wm ->
                            wm.copy(
                                groupRoles = wm.groupRoles + (evt.groupId to evt.roles)
                            )
                        }
                    }
                    is SimEvent.GroupNoticesListReceived -> {
                        mutateWorldManagement { wm ->
                            val grpName = wm.groups.firstOrNull { it.groupId == evt.groupId }?.name ?: "Group"
                            val enriched = evt.notices.map { n ->
                                if (n.groupName.isBlank()) n.copy(groupName = grpName) else n
                            }
                            val merged = (enriched + wm.groupNotices.filterNot { existing ->
                                enriched.any { it.id == existing.id }
                            }).take(40)
                            wm.copy(
                                groupNotices = merged,
                                lastManagementStatus = "Loaded ${enriched.size} group notice(s)"
                            )
                        }
                    }
                    is SimEvent.ParcelInfoReceived -> {
                        _state.update { s ->
                            s.copy(
                                parcelName = evt.parcel.name.ifBlank { s.parcelName },
                                worldManagement = s.worldManagement.copy(
                                    currentParcel = evt.parcel,
                                    lastManagementStatus = "Parcel info updated: ${evt.parcel.name}"
                                )
                            )
                        }
                    }
                    is SimEvent.ParcelPropertiesReceived -> {
                        _state.update { s ->
                            s.copy(
                                parcelName = evt.parcel.name.ifBlank { s.parcelName },
                                worldManagement = s.worldManagement.copy(
                                    currentParcel = evt.parcel,
                                    lastManagementStatus = "Parcel synced: ${evt.parcel.name} (${evt.parcel.totalPrims}/${evt.parcel.maxPrims} LI)"
                                )
                            )
                        }
                        if (evt.parcel.parcelId.mostSignificantBits != 0L || evt.parcel.parcelId.leastSignificantBits != 0L) {
                            lludpEngine.sendParcelInfoRequest(evt.parcel.parcelId)
                        }
                    }
                    is SimEvent.MuteListSyncReceived -> {
                        mutateWorldManagement { wm ->
                            wm.copy(
                                lastManagementStatus = if (evt.cached) {
                                    "Mute list up to date (cached)"
                                } else {
                                    "Mute list synced (${evt.filename})"
                                }
                            )
                        }
                    }
                    is SimEvent.PayPriceReceived -> {
                        mutateWorldManagement { wm ->
                            wm.copy(
                                payPrices = wm.payPrices + (evt.payPrice.objectId to evt.payPrice)
                            )
                        }
                    }
                    is SimEvent.PingUpdated -> {
                        _state.update { s ->
                            val conn = s.connection
                            if (conn is ConnectionState.Connected) s.copy(connection = conn.copy(pingMs = evt.pingMs))
                            else s
                        }
                    }
                    is SimEvent.CircuitHealthChanged -> {
                        _state.update { s ->
                            s.copy(
                                connectionHealth = s.connectionHealth.copy(
                                    lludpStatus = evt.status,
                                    lludpDetail = evt.detail,
                                    packetsTx = evt.packetsTx,
                                    packetsRx = evt.packetsRx,
                                    retryAttempt = evt.retryAttempt,
                                    maxRetryAttempts = evt.maxRetries,
                                    lastErrorCategory = evt.errorCategory ?: s.connectionHealth.lastErrorCategory
                                )
                            )
                        }
                    }
                    is SimEvent.CircuitError -> {
                        appendDiagnostic(evt.technicalDetail)
                        showToast(evt.message)
                    }
                    is SimEvent.DeRezAckReceived -> {
                        appendDiagnostic("LLUDP <- DeRezAck tx=${evt.transactionId} success=${evt.success}")
                        if (!evt.success) {
                            showToast("Simulator declined DeRezObject request")
                        }
                    }
                    SimEvent.LoggedOut -> disconnect()
                }
            }
        }
        viewModelScope.launch {
            capabilityManager.capsEvents.collect { evt ->
                when (evt) {
                    is CapsEvent.SimulatorFeaturesUpdated -> {
                        audioEngine.onSimulatorVoiceFeatures(evt.features)
                        appendDiagnostic(
                            "[CAPS] SimulatorFeatures VoiceServerType=" +
                                "${evt.features.rawVoiceServerType.ifBlank { evt.features.voiceProvider.serverType }} " +
                                "-> provider=${evt.features.voiceProvider}"
                        )
                    }
                    is CapsEvent.ParcelProperties -> {
                        if (evt.sequenceId != -1 && evt.parcelName.isNotBlank()) {
                            _state.update { it.copy(parcelName = evt.parcelName) }
                        }
                        audioEngine.onParcelProperties(
                            localId = evt.localId,
                            name = evt.parcelName,
                            musicUrl = evt.musicUrl,
                            mediaUrl = evt.mediaUrl,
                            sequenceId = evt.sequenceId
                        )
                    }
                    is CapsEvent.ParcelVoiceInfoUpdate -> {
                        appendDiagnostic("[Voice] ParcelVoiceInfo region=${evt.info.regionName} localId=${evt.info.localId}")
                    }
                    is CapsEvent.SimulatorFeaturesReceived -> {
                        _state.update { it.copy(simulatorFeatures = evt.features) }
                            "[CAPS] SimulatorFeatures: meshRez=${evt.features.meshRezEnabled}, " +
                                "physics=${evt.features.physicsShapeTypes.joinToString("/")}, " +
                                "pbr=${evt.features.pbrMaterialEnabled}, " +
                                "voice=${evt.features.voiceServerType.ifBlank { "default" }}, " +
                                "maxMaterials=${evt.features.maxMaterialsPerTransaction}"
                    is CapsEvent.ParcelProperties -> _state.update { it.copy(parcelName = evt.parcelName) }
                    is CapsEvent.ScriptDialog -> _state.update {
                        it.copy(
                            scriptDialog = ScriptDialogPrompt(
                                objectName = evt.objectName,
                                message = evt.message,
                                buttons = evt.buttons,
                                channel = evt.channel,
                                isTextBox = evt.isTextBox,
                                objectId = evt.objectId,
                                ownerName = evt.ownerName
                            )
                        )
                    }
                    is CapsEvent.MoneyBalanceUpdated -> {
                        handleMoneyBalanceUpdate(evt.moneyBalance, evt.transactionSuccess, evt.description)
                    }
                    is CapsEvent.AttachmentsUpdated -> {
                        applyCapsAttachmentUpdates(evt.updates)
                    }
                    is CapsEvent.AgentGroupDataUpdate -> {
                        if (evt.agentId == null || evt.agentId == selfAgentId || _state.value.connection !is ConnectionState.Connected) {
                            receivedEventQueueAgentGroups = true
                            applyAgentGroupMemberships(evt.groups, sourceLabel = "EventQueueGet")
                        }
                    }
                    is CapsEvent.ChatterBoxInvitationReceived -> {
                        if (!isAgentMuted(evt.fromAgentId)) {
                            handleChatterBoxInvitation(evt)
                    is CapsEvent.ChatterBoxSessionEventReceived -> {
                        handleChatterBoxSessionEvent(evt)
                    is CapsEvent.EnvironmentUpdated -> {
                        liveRegionEnvironment = evt.settings
                        appendDiagnostic(
                            "[EEP] Live region environment synced (daylight=${evt.settings.isDaylight}, sunZ=${"%.2f".format(evt.settings.sunDirection.z)})"
                        )
                        pushSceneSnapshot()
                    is CapsEvent.RenderMaterialsUpdated -> {
                        if (evt.materials.isNotEmpty()) {
                            resolvedRenderMaterials.putAll(evt.materials)
                            evt.materials.values.forEach { mat ->
                                requestPbrMaterialTextures(mat, highPriority = false)
                            var updatedCount = 0
                            for (entry in allSceneObjects.entries) {
                                val existing = entry.value
                                val updated = existing.withResolvedRenderMaterials(evt.materials)
                                if (updated !== existing) {
                                    entry.setValue(updated)
                                    updatedCount++
                                    if (_state.value.selectedObject?.localId == existing.localId) {
                                        _state.update { it.copy(selectedObject = updated) }
                            appendDiagnostic("[PBR] Synced ${evt.materials.size} glTF RenderMaterials ($updatedCount objects updated)")
                            if (updatedCount > 0) {
                    is CapsEvent.GenericNotice -> appendLocalChat(
                        ChatMessage(speaker = evt.title, text = evt.message, isSystem = true)
                    )
                    is CapsEvent.TeleportFinish -> {
                        showToast("Arrived at simulator ${evt.simIp}:${evt.simPort}")
                        viewModelScope.launch { capabilityManager.fetchEnvironmentSettings() }
                        performSimulatorHandoff(
                            simIp = evt.simIp,
                            simPort = evt.simPort,
                            seedCap = evt.seedCap,
                            regionHandle = evt.regionHandle,
                            isTeleport = true,
                            newPosition = null,
                            newLookAt = null
                        )
                    }
                    is CapsEvent.CrossedRegion -> {
                            isTeleport = false,
                            newPosition = evt.position,
                            newLookAt = evt.lookAt
                    is CapsEvent.TeleportFailed -> {
                        failTeleport(evt.reason)
                    }
                    is CapsEvent.HealthChanged -> {
                        _state.update { s ->
                            s.copy(
                                connectionHealth = s.connectionHealth.copy(
                                    capsStatus = evt.status,
                                    capsDetail = evt.detail,
                                    capsResolvedCount = evt.resolvedCount,
                                    lastErrorCategory = evt.errorCategory ?: s.connectionHealth.lastErrorCategory
                                )
                            )
                        }
                    }
                    is CapsEvent.CapsError -> {
                        appendDiagnostic(evt.technicalDetail)
                    }
                }
            }
        }
        viewModelScope.launch {
            assetManager.events.collect { evt ->
                when (evt) {
                    is AssetStreamEvent.MeshReady -> {
                        renderer.putStreamedMesh(evt.meshId, evt.asset)
                    }
                    is AssetStreamEvent.TextureReady -> {
                        renderer.putStreamedTexture(evt.textureId, evt.bitmap)
                        _state.update { s ->
                            val nextPreview = if (s.activeTexturePreview?.textureId == evt.textureId) {
                                s.activeTexturePreview.copy(isLoading = false, error = null)
                            } else {
                                s.activeTexturePreview
                            }
                            s.copy(
                                textureRevision = s.textureRevision + 1,
                                activeTexturePreview = nextPreview
                            )
                        }
                    }
                    is AssetStreamEvent.NotecardReady -> {
                        _state.update { s ->
                            val nextNotecard = if (s.activeNotecard?.assetId == evt.assetId) {
                                s.activeNotecard.copy(body = evt.text, isLoading = false, error = null)
                            } else {
                                s.activeNotecard
                            }
                            s.copy(activeNotecard = nextNotecard)
                        }
                    }
                    is AssetStreamEvent.AnimationReady -> {
                        val nowSec = sessionElapsedSec()
                        var changed = false
                        for (agentId in avatars.keys.toList()) {
                            val av = avatars[agentId] ?: continue
                            if (av.playingAnimations.any { it.animId == evt.animId }) {
                                if (recomputeAvatarAnimations(agentId, nowSec)) changed = true
                            }
                        }
                        if (changed) pushSceneSnapshot()
                    }
                    is AssetStreamEvent.GltfMaterialReady -> {
                        var changed = false
                        for ((localId, obj) in allSceneObjects.entries.toList()) {
                            if (obj.renderMaterialIds.values.contains(evt.materialId)) {
                                val isPrio = obj.parentId != 0 || obj.isAvatarBodyAttachment || obj.isHudAttachment
                                listOfNotNull(
                                    evt.material.baseColorTextureId,
                                    evt.material.normalTextureId,
                                    evt.material.metallicRoughnessTextureId,
                                    evt.material.occlusionTextureId,
                                    evt.material.emissiveTextureId
                                ).distinct().forEach {
                                    assetManager.requestTexture(it, highPriority = isPrio, itemId = obj.itemId)
                                }
                                allSceneObjects[localId] = obj.copy(pbrChannelTransforms = evt.material)
                                changed = true
                            }
                        }
                        if (changed) pushSceneSnapshot()
                    }
                    is AssetStreamEvent.DisplayNamesResolved -> {
                        evt.names.forEach { (id, name) ->
                            knownNames[id] = name
                            avatars[id]?.let { av ->
                                avatars[id] = av.copy(displayName = name)
                            }
                        }
                        applyResolvedSocialNames(evt.names)
                        refreshNearbyRadar()
                        pushSceneSnapshot()
                    }
                    is AssetStreamEvent.StatsUpdated -> {
                        _state.update { it.copy(assetStats = evt.stats) }
                    }
                }
            }
        }
    }

    private fun appendDiagnostic(line: String) {
        if (line.isBlank()) return
        _state.update { s ->
            s.copy(
                connectionHealth = s.connectionHealth.copy(
                    diagnostics = (s.connectionHealth.diagnostics + line).takeLast(80)
                )
            )
        }
    }

    // --- Grid & Session Commands ---

    override fun selectGrid(gridId: String) {
        _state.update { s ->
            val nextConn = if (s.selectedGridId != gridId && s.connection is ConnectionState.Error) {
                ConnectionState.Disconnected
            } else s.connection
            s.copy(selectedGridId = gridId, connection = nextConn)
        }
    }

    override fun probeAllGrids() {
        val currentGrids = _state.value.grids
        for (grid in currentGrids) {
            viewModelScope.launch {
                _state.update { s ->
                    s.copy(gridStatusMap = s.gridStatusMap + (grid.gridId to GridReachability(isChecking = true)))
                }
                val result = loginClient.probeGrid(grid.loginUri)
                _state.update { s ->
                    s.copy(
                        gridStatusMap = s.gridStatusMap + (
                            grid.gridId to GridReachability(
                                isChecking = false,
                                isReachable = result.isReachable,
                                latencyMs = result.latencyMs,
                                note = result.gridName ?: result.error.orEmpty()
                            )
                        )
                    )
                }
            }
        }
    }

    override fun addCustomGrid(name: String, loginUri: String, description: String) {
        val trimmedUri = loginUri.trim()
        if (name.isBlank() || !XmlRpcLoginClient.isValidGridUri(trimmedUri)) {
            showToast("Enter a grid name and valid https:// or http:// Login URI")
            return
        }
        val id = "custom_${System.currentTimeMillis()}"
        val entity = GridConfigEntity(
            gridId = id,
            name = name.trim(),
            loginUri = trimmedUri,
            gridType = "OPENSIM",
            isBuiltIn = false,
            isHttps = trimmedUri.startsWith("https://", ignoreCase = true),
            description = description.trim().ifBlank { "Custom OpenSimulator / Hypergrid URI" }
        )
        viewModelScope.launch {
            cacheRepo.upsertGrid(entity)
            _state.update { it.copy(selectedGridId = id) }
            val probe = loginClient.probeGrid(trimmedUri)
            _state.update { s ->
                s.copy(
                    gridStatusMap = s.gridStatusMap + (
                        id to GridReachability(false, probe.isReachable, probe.latencyMs, probe.gridName ?: probe.error.orEmpty())
                    )
                )
            }
            showToast("Added grid: ${entity.name}")
        }
    }

    override fun deleteCustomGrid(gridId: String) {
        viewModelScope.launch { cacheRepo.deleteCustomGrid(gridId) }
    }

    override fun deleteSavedAccount(accountId: Long) {
        viewModelScope.launch { cacheRepo.deleteAccount(accountId) }
    }

    override fun connectToGrid(
        firstName: String,
        lastName: String,
        password: String,
        startLocation: String,
        rememberLogin: Boolean,
        savedAccount: SavedAccountEntity?
    ) {
        val grid = _state.value.grids.firstOrNull { it.gridId == _state.value.selectedGridId }
            ?: LinkpointCacheRepository.DEFAULT_GRIDS.first()
        if (firstName.isBlank()) {
            _state.update {
                it.copy(
                    connection = ConnectionState.Error(
                        message = "Enter your avatar first name",
                        category = NetworkErrorCategory.AUTH_REJECTED,
                        canRetry = false
                    )
                )
            }
            return
        }
        val savedDigest = savedAccount?.rememberedDigest
        val useHash = password.isBlank() && savedDigest != null
        val cred = if (useHash) savedDigest.orEmpty() else password
        if (cred.isBlank()) {
            _state.update {
                it.copy(
                    connection = ConnectionState.Error(
                        message = "Enter your grid password",
                        category = NetworkErrorCategory.AUTH_REJECTED,
                        canRetry = false
                    )
                )
            }
            return
        }
        val spec = LoginAttemptSpec(
            grid = grid,
            firstName = firstName,
            lastName = lastName,
            credential = cred,
            isAlreadyHashed = useHash,
            startLocation = startLocation,
            rememberLogin = rememberLogin,
            savedAccount = savedAccount
        )
        lastLoginAttempt = spec
        executeGridLogin(spec = spec, mfaToken = "", overrideMfaHash = "")
    }

    override fun submitMfaCode(code: String) {
        val pending = lastLoginAttempt ?: return
        val cleaned = code.trim()
        if (cleaned.isEmpty()) {
            showToast("Enter your 6-digit authenticator code")
            return
        }
        executeGridLogin(spec = pending, mfaToken = cleaned, overrideMfaHash = pending.mfaHash)
    }

    override fun cancelMfaChallenge() {
        _state.update { it.copy(connection = ConnectionState.Disconnected) }
    }

    override fun retryLastConnection() {
        val spec = lastLoginAttempt
        if (spec == null) {
            showToast("Enter credentials to connect to a grid")
            return
        }
        lludpEngine.disconnect(sendLogout = false)
        capabilityManager.shutdown()
        executeGridLogin(spec = spec, mfaToken = "", overrideMfaHash = spec.mfaHash)
    }

    override fun cancelConnectionAttempt() {
        loginJob?.cancel()
        loginJob = null
        lludpEngine.disconnect(sendLogout = false)
        capabilityManager.shutdown()
        _state.update {
            it.copy(
                connection = ConnectionState.Disconnected,
                connectionHealth = ConnectionHealthSnapshot(
                    xmlRpcDetail = "Cancelled by user",
                    diagnostics = it.connectionHealth.diagnostics + "[Network] Connection cancelled by user"
                )
            )
        }
    }

    override fun retryTransportLayers() {
        if (_state.value.connection !is ConnectionState.Connected) return
        showToast("Retrying LLUDP circuit & CAPS...")
        appendDiagnostic("[Recovery] Manual retry triggered for LLUDP & CAPS")
        val reconnected = lludpEngine.reconnectCircuit()
        if (!reconnected) {
            retryLastConnection()
            return
        }
        viewModelScope.launch {
            val capsRes = capabilityManager.retryCapabilities()
            capsRes.diagnostics.forEach { appendDiagnostic(it) }
            if (capsRes.capabilities.isNotEmpty()) {
                assetManager.configureCapabilities(capsRes.capabilities)
                if (capsRes.capabilities.containsKey("EnvironmentSettings") || capsRes.capabilities.containsKey("ExtEnvironment")) {
                    capabilityManager.fetchEnvironmentSettings()
                if (capsRes.capabilities.containsKey("SimulatorFeatures")) {
                    launch { capabilityManager.fetchSimulatorFeatures() }
                }
                showToast("Transport recovered (${capsRes.capabilities.size} CAPS active)")
            }
        }
    }

    override fun refreshSimulatorFeatures() {
        if (_state.value.connection !is ConnectionState.Connected) return
        viewModelScope.launch {
            capabilityManager.fetchSimulatorFeatures()
        }
    }

    override fun getSimulatorFeatures(): SimulatorFeatures? = _state.value.simulatorFeatures

    override fun getNeighborSimulators(): Map<Long, LludpPackets.NeighborSimulatorEndpoint> =
        neighborSimulators.toMap()

    override fun runNetworkDiagnostics() {
        val grid = _state.value.grids.firstOrNull { it.gridId == _state.value.selectedGridId }
            ?: LinkpointCacheRepository.DEFAULT_GRIDS.first()
        viewModelScope.launch {
            _state.update { it.copy(isRunningDiagnostics = true) }
            val report = NetworkResilience.runLiveNetworkDiagnostics(
                context = getApplication(),
                gridName = grid.name,
                loginUri = grid.loginUri
            )
            _state.update {
                it.copy(
                    isRunningDiagnostics = false,
                    diagnosticReport = report
                )
            }
        }
    }

    override fun clearDiagnosticReport() {
        _state.update { it.copy(diagnosticReport = null) }
    }

    private fun executeGridLogin(
        spec: LoginAttemptSpec,
        mfaToken: String,
        overrideMfaHash: String
    ) {
        loginJob?.cancel()
        receivedEventQueueAgentGroups = false
        loginJob = viewModelScope.launch {
            val grid = spec.grid
            val (resolvedFirst, resolvedLast) = XmlRpcLoginClient.resolveAvatarName(spec.firstName, spec.lastName)
            val accountKey = "${grid.gridId}:${resolvedFirst.lowercase()}_${resolvedLast.lowercase()}"
            val preflight = NetworkResilience.checkConnectivity(getApplication())
            val preflightLog = "[Network] Transport=${preflight.transportLabel}, Internet=${preflight.isConnected}, Validated=${preflight.isValidated}, Proxy=${preflight.proxySummary}"

            try {
                val (macHash, id0Hash) = runCatching { prefsRepo.getOrCreateClientIdentity() }
                    .getOrElse {
                        XmlRpcLoginClient.md5Hex("linkpoint-fallback-mac") to XmlRpcLoginClient.md5Hex("linkpoint-fallback-id0")
                    }
                // When submitting a fresh 2FA code, use ONLY the challenge's overrideMfaHash (never a stale cached hash)
                val cachedMfaHash = if (mfaToken.isBlank() && overrideMfaHash.isBlank()) {
                    runCatching { prefsRepo.getMfaHash(accountKey) }.getOrDefault("")
                } else ""
                val effectiveMfaHash = overrideMfaHash.ifBlank { cachedMfaHash }

                _state.update {
                    it.copy(
                        connection = ConnectionState.Connecting(
                            stage = "Authenticating $resolvedFirst $resolvedLast via XML-RPC (${grid.name})...",
                            progress = 0.22f,
                            attempt = 1,
                            maxAttempts = 3
                        ),
                        connectionHealth = ConnectionHealthSnapshot(
                            xmlRpcStatus = LayerHealthStatus.CONNECTING,
                            xmlRpcDetail = "POST ${grid.loginUri}",
                            diagnostics = listOf(preflightLog)
                        )
                    )
                }

                suspend fun runLoginAttempt(mfaHashToSend: String) = loginClient.login(
                    params = LoginRequestParams(
                        gridName = grid.name,
                        loginUri = grid.loginUri,
                        firstName = resolvedFirst,
                        lastName = resolvedLast,
                        passwordOrMd5Hash = spec.credential,
                        isAlreadyHashed = spec.isAlreadyHashed,
                        startLocation = spec.startLocation,
                        clientMacHash = macHash,
                        clientId0Hash = id0Hash,
                        mfaToken = mfaToken,
                        mfaHash = mfaHashToSend
                    ),
                    onAttemptStatus = { attempt, maxAttempts, statusText ->
                        _state.update { s ->
                            s.copy(
                                connection = ConnectionState.Connecting(
                                    stage = statusText,
                                    progress = 0.20f + (attempt * 0.08f),
                                    attempt = attempt,
                                    maxAttempts = maxAttempts
                                ),
                                connectionHealth = s.connectionHealth.copy(
                                    xmlRpcStatus = if (attempt > 1) LayerHealthStatus.RETRYING else LayerHealthStatus.CONNECTING,
                                    xmlRpcDetail = statusText,
                                    retryAttempt = attempt,
                                    maxRetryAttempts = maxAttempts
                                )
                            )
                        }
                    }
                )

                var response = runLoginAttempt(effectiveMfaHash)
                val extraDiagnostics = mutableListOf<String>()

                // If login failed with AUTH_REJECTED while sending a cached MFA hash, clear stale hash & retry once cleanly
                if (!response.success && !response.mfaRequired &&
                    response.errorCategory == NetworkErrorCategory.AUTH_REJECTED &&
                    cachedMfaHash.isNotBlank() && mfaToken.isBlank()
                ) {
                    runCatching { prefsRepo.clearMfaHash(accountKey) }
                    extraDiagnostics.add("[XML-RPC] Cleared stale cached mfa_hash and retried login cleanly")
                    response = runLoginAttempt("")
                }

                val allDiagnostics = listOf(preflightLog) + extraDiagnostics + response.diagnostics

                if (!response.success) {
                    if (response.mfaRequired) {
                        runCatching { prefsRepo.clearMfaHash(accountKey) }
                        lastLoginAttempt = spec.copy(
                            firstName = resolvedFirst,
                            lastName = resolvedLast,
                            mfaHash = response.mfaHash
                        )
                        _state.update {
                            it.copy(
                                connection = ConnectionState.MfaRequired(
                                    gridName = grid.name,
                                    message = response.message,
                                    mfaHash = response.mfaHash,
                                    diagnostics = allDiagnostics
                                ),
                                connectionHealth = it.connectionHealth.copy(
                                    xmlRpcStatus = LayerHealthStatus.DEGRADED,
                                    xmlRpcDetail = "Awaiting 2FA code",
                                    lastErrorCategory = NetworkErrorCategory.MFA_REQUIRED,
                                    diagnostics = allDiagnostics
                                )
                            )
                        }
                    } else {
                        val cat = response.errorCategory ?: NetworkErrorCategory.UNKNOWN
                        val hint = if (cat == NetworkErrorCategory.AUTH_REJECTED && spec.isAlreadyHashed) {
                            "Saved password digest was rejected by ${grid.name}. Type your current password directly to re-authenticate."
                        } else {
                            cat.recoveryHint
                        }
                        _state.update {
                            it.copy(
                                connection = ConnectionState.Error(
                                    message = response.message,
                                    category = cat,
                                    recoveryHint = hint,
                                    canRetry = true,
                                    attemptsUsed = response.attemptsUsed,
                                    diagnostics = allDiagnostics
                                ),
                                connectionHealth = it.connectionHealth.copy(
                                    xmlRpcStatus = LayerHealthStatus.FAILED,
                                    xmlRpcDetail = "${cat.label} (${response.attemptsUsed} attempt${if (response.attemptsUsed == 1) "" else "s"})",
                                    lastErrorCategory = cat,
                                    diagnostics = allDiagnostics
                                )
                            )
                        }
                    }
                    return@launch
                }

                if (response.mfaHash.isNotBlank()) {
                    runCatching { prefsRepo.saveMfaHash(accountKey, response.mfaHash) }
                }

                if (spec.rememberLogin) {
                    val digest = if (spec.isAlreadyHashed) spec.credential else XmlRpcLoginClient.computeSlPasswordHash(spec.credential)
                    runCatching {
                        cacheRepo.saveAccount(
                            SavedAccountEntity(
                                id = spec.savedAccount?.id ?: 0L,
                                firstName = response.firstName,
                                lastName = response.lastName,
                                gridId = grid.gridId,
                                startLocation = spec.startLocation.ifBlank { "last" },
                                rememberedDigest = digest,
                                lastUsedAt = System.currentTimeMillis()
                            )
                        )
                    }
                }

                _state.update {
                    it.copy(
                        connection = ConnectionState.Connecting("Negotiating Seed CAPS & EventQueueGet...", 0.56f, 1, 2),
                        connectionHealth = it.connectionHealth.copy(
                            xmlRpcStatus = LayerHealthStatus.HEALTHY,
                            xmlRpcDetail = "Authenticated (${response.simIp}:${response.simPort})",
                            capsStatus = LayerHealthStatus.CONNECTING,
                            capsDetail = "Requesting seed CAPS...",
                            diagnostics = allDiagnostics
                        )
                    )
                }

            val capsResult = capabilityManager.requestSeedCapabilities(
                seedUrl = response.seedCapability,
                onAttemptStatus = { attempt, maxAttempts, detail ->
                    _state.update { s ->
                        s.copy(
                            connection = ConnectionState.Connecting(detail, 0.58f + attempt * 0.05f, attempt, maxAttempts)
                        )
                    }
                }
            )
            val combinedDiagnostics = (allDiagnostics + capsResult.diagnostics).takeLast(80)
            assetManager.clearSession()
            renderer.clearStreamedAssets()
            assetManager.configureCapabilities(capsResult.capabilities)

            _state.update {
                it.copy(
                    connection = ConnectionState.Connecting("Opening LLUDP Circuit (${response.simIp}:${response.simPort})...", 0.84f, 1, 3),
                    connectionHealth = it.connectionHealth.copy(
                        capsStatus = if (capsResult.capabilities.isNotEmpty()) LayerHealthStatus.HEALTHY else LayerHealthStatus.DEGRADED,
                        capsDetail = if (capsResult.capabilities.isNotEmpty()) {
                            "${capsResult.capabilities.size} CAPS active"
                        } else {
                            capsResult.errorMessage ?: "CAPS degraded"
                        },
                        capsResolvedCount = capsResult.capabilities.size,
                        lludpStatus = LayerHealthStatus.CONNECTING,
                        lludpDetail = "Handshaking ${response.simIp}:${response.simPort}...",
                        diagnostics = combinedDiagnostics
                    )
                )
            }

            selfAgentId = response.agentId
            selfAvatarName = "${response.firstName} ${response.lastName}".trim()
            terrain = TerrainGrid(gridSize = 65, waterHeight = 20.0f)
            allSceneObjects.clear()
            manualHudAttachments.clear()
            wornWearablesByType.clear()
            cofLinksByTargetItemId.clear()
            currentCofFolderId = null
            capsAttachmentOverridesByUuid.clear()
            capsAttachmentOverridesByLocalId.clear()
            animeshAnimationsByUuid.clear()
            resolvedRenderMaterials.clear()
            requestedRenderMaterialIds.clear()
            avatars.clear()
            knownNames.clear()
            neighborSimulators.clear()
            requestedProfiles.clear()
            pressedMoveKeys.clear()
            verticalVelocityZ = 0f
            hasServerSelfPosition = false
            liveRegionEnvironment = null
            knownNames[selfAgentId] = selfAvatarName
            avatars[selfAgentId] = AvatarEntity(
                agentId = selfAgentId,
                localId = 1,
                displayName = selfAvatarName,
                legacyName = selfAvatarName,
                position = Vec3(128f, 128f, 23f),
                isSelf = true
            )

            val cofFolder = response.inventorySkeleton.firstOrNull { f ->
                f.typeDefault == SlFolderType.CURRENT_OUTFIT.code ||
                    f.name.equals("Current Outfit", ignoreCase = true)
            }
            currentCofFolderId = cofFolder?.folderId

            val invEntries = response.inventorySkeleton.map { f ->
                InventoryEntry(
                    id = f.folderId,
                    parentId = f.parentId,
                    name = f.name,
                    isFolder = true,
                    assetType = f.typeDefault,
                    folderType = f.typeDefault
                )
            }
            callingCardFolderId = response.inventorySkeleton
                .firstOrNull { it.typeDefault == 2 || it.name.equals("Calling Cards", ignoreCase = true) }
                ?.folderId
                ?: response.inventoryRootId
            startedGroupSessions.clear()
            clearTypingTimers()

            val initialFriends = response.buddyList.map { buddy ->
                FriendEntry(
                    agentId = buddy.buddyId,
                    name = knownNames[buddy.buddyId] ?: "Resident ${buddy.buddyId.toString().take(8)}",
                    isOnline = false,
                    rightsGiven = buddy.rightsGiven,
                    rightsHas = buddy.rightsHas
                )
            }

            lastRegionGridX = (response.regionX / 256).coerceAtLeast(0)
            lastRegionGridY = (response.regionY / 256).coerceAtLeast(0)
            audioEngine.resetSession()
            val resolvedVoiceProvider = capabilityManager.resolveRegionVoiceProvider()
            audioEngine.onSimulatorVoiceFeatures(
                SlVoiceWebRtcProtocol.SimulatorVoiceFeatures(
                    voiceProvider = resolvedVoiceProvider,
                    rawVoiceServerType = resolvedVoiceProvider.serverType
                )
            )
            lludpEngine.connect(response)
            if (initialFriends.isNotEmpty()) {
                val buddyIds = initialFriends.map { it.agentId }
                assetManager.requestDisplayNames(buddyIds)
                lludpEngine.requestUuidNames(buddyIds)
            if (capsResult.capabilities.containsKey("SimulatorFeatures")) {
                viewModelScope.launch { capabilityManager.fetchSimulatorFeatures() }
            }
            if (capsResult.capabilities.containsKey("AttachmentResources")) {
                viewModelScope.launch { capabilityManager.fetchAttachmentResources() }
            }
            if (capsResult.capabilities.containsKey("EnvironmentSettings") || capsResult.capabilities.containsKey("ExtEnvironment")) {
                viewModelScope.launch { capabilityManager.fetchEnvironmentSettings() }
            if (capabilityManager.hasAis3Support()) {
                syncCurrentOutfitFolder()
            }

            _state.update { s ->
                s.copy(
                    connection = ConnectionState.Connected(
                        gridName = grid.name,
                        regionName = response.homeRegionName.ifBlank { "${grid.name} Region" },
                        avatarName = selfAvatarName,
                        agentId = response.agentId,
                        simIp = response.simIp,
                        simPort = response.simPort
                    ),
                    avatarPosition = Vec3(128f, 128f, 23f),
                    simulatorFeatures = capabilityManager.simulatorFeatures,
                    neighborSimulators = emptyMap(),
                    inventoryEntries = invEntries,
                    friends = initialFriends,
                    groupChats = emptyList(),
                    activeGroupSessionId = null,
                    activeImSessionId = null,
                    incomingTeleportOffer = null,
                    incomingFriendshipOffer = null,
                    lindenBalance = null,
                    scriptDialog = null,
                    scriptQuestion = null,
                    currentOutfitFolderId = currentCofFolderId,
                    cofVersion = cofFolder?.version ?: 0,
                    activeNotecard = null,
                    activeTexturePreview = null,
                    localChat = listOf(
                        ChatMessage(speaker = grid.name, text = response.message, isSystem = true),
                        ChatMessage(
                            speaker = "Linkpoint Protocol",
                            text = "LLUDP circuit active (${response.simIp}:${response.simPort}) • CAPS resolved: ${capsResult.capabilities.size} • Friends: ${initialFriends.size}",
                            isSystem = true
                        )
                    ),
                    activeFloater = null
                )
            }
            startSimLoop()
            pushSceneSnapshot()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val classified = NetworkResilience.classifyException(
                    com.example.linkpoint.protocol.ProtocolLayer.XML_RPC_LOGIN,
                    grid.name,
                    e
                )
                val trace = listOf(preflightLog, classified.technicalDetail)
                _state.update {
                    it.copy(
                        connection = ConnectionState.Error(
                            message = classified.userMessage,
                            category = classified.category,
                            recoveryHint = classified.category.recoveryHint,
                            canRetry = true,
                            attemptsUsed = 1,
                            diagnostics = trace
                        ),
                        connectionHealth = it.connectionHealth.copy(
                            xmlRpcStatus = LayerHealthStatus.FAILED,
                            xmlRpcDetail = classified.category.label,
                            lastErrorCategory = classified.category,
                            diagnostics = trace
                        )
                    )
                }
            }
        }
    }

    override fun enterLocalSandbox() {
        lludpEngine.disconnect(sendLogout = false)
        capabilityManager.shutdown()
        assetManager.clearSession()
        renderer.clearStreamedAssets()

        terrain = LocalSandboxBuilder.buildTerrain()
        allSceneObjects.clear()
        LocalSandboxBuilder.buildWorldObjects(terrain).forEach { allSceneObjects[it.localId] = it }

        manualHudAttachments.clear()
        wornWearablesByType.clear()
        cofLinksByTargetItemId.clear()
        currentCofFolderId = null
        capsAttachmentOverridesByUuid.clear()
        capsAttachmentOverridesByLocalId.clear()
        animeshAnimationsByUuid.clear()
        resolvedRenderMaterials.clear()
        requestedRenderMaterialIds.clear()
        knownNames.clear()
        neighborSimulators.clear()
        requestedProfiles.clear()
        pressedMoveKeys.clear()
        verticalVelocityZ = 0f
        hasServerSelfPosition = false
        receivedEventQueueAgentGroups = false
        liveRegionEnvironment = null
        LocalSandboxBuilder.buildDefaultAvatarHuds().forEach { manualHudAttachments[it.localId] = it }
        manualHudAttachments[9035] = SceneObject(
            localId = 9035,
            uuid = LocalSandboxBuilder.SANDBOX_RLV_RELAY_UUID,
            name = "OpenCollar RLVa Relay HUD",
            description = "Worn RLVa controller attachment on Slot 35 (Center). Open Design Studio -> RLVa to test restrictions.",
            attachmentPoint = 35,
            isFullbright = true,
            isScripted = true,
            scale = Vec3(0.02f, 0.24f, 0.08f),
            color = ColorRgba(0.18f, 0.12f, 0.28f, 0.90f)
        )
        rlvEngine.clearAllRestrictions()

        avatars.clear()
        val sandboxAvatars = LocalSandboxBuilder.buildSandboxAvatars(terrain)
        sandboxAvatars.forEach { avatars[it.agentId] = it }
        val self = sandboxAvatars.first { it.isSelf }
        selfAgentId = self.agentId
        selfAvatarName = self.displayName

        val rootId = UUID.fromString("aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa")
        val objectsFolder = UUID.fromString("eeeeeeee-eeee-4eee-8eee-eeeeeeeeeeee")
        val hudsFolder = UUID.fromString("bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb")
        val bodyPartsFolder = UUID.fromString("b1111111-1111-4111-8111-111111111111")
        val clothingFolder = UUID.fromString("dddddddd-dddd-4ddd-8ddd-dddddddddddd")
        val outerwearFolder = UUID.fromString("d1111111-1111-4111-8111-111111111111")
        val everydayLayersFolder = UUID.fromString("d2222222-2222-4222-8222-222222222222")
        val objectsFolder = UUID.fromString("bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb")
        val hudsSubfolder = UUID.fromString("b2222222-2222-4222-8222-222222222222")
        val accessoriesSubfolder = UUID.fromString("b3333333-3333-4333-8333-333333333333")
        val notecardsFolder = UUID.fromString("eeeeeeee-eeee-4eee-8eee-eeeeeeeeeeee")
        val texturesFolder = UUID.fromString("ffffffff-ffff-4fff-8fff-ffffffffffff")
        val landmarksFolder = UUID.fromString("cccccccc-cccc-4ccc-8ccc-cccccccccccc")
        val outfitsFolder = UUID.fromString("dddddddd-dddd-4ddd-8ddd-dddddddddddd")
        val notecardsFolder = UUID.fromString("eeeeeeee-eeee-4eee-8eee-eeeeeeeeeeee")
        val currentOutfitFolder = UUID.fromString("ffffffff-ffff-4fff-8fff-ffffffffffff")

        val welcomeNoteId = UUID.fromString("70707070-1111-4111-8111-111111111111")
        val builderChecklistId = UUID.fromString("70707070-2222-4222-8222-222222222222")
        val shapeItemId = UUID.fromString("10000000-0000-4000-8000-000000000001")
        val skinItemId = UUID.fromString("10000000-0000-4000-8000-000000000002")
        val eyesItemId = UUID.fromString("10000000-0000-4000-8000-000000000003")
        val hairItemId = UUID.fromString("10000000-0000-4000-8000-000000000004")
        val jacketItemId = UUID.fromString("20000000-0000-4000-8000-000000000001")
        val coatItemId = UUID.fromString("20000000-0000-4000-8000-000000000002")
        val pantsItemId = UUID.fromString("20000000-0000-4000-8000-000000000003")
        val bootsItemId = UUID.fromString("20000000-0000-4000-8000-000000000004")
        val universalTattooItemId = UUID.fromString("20000000-0000-4000-8000-000000000005")
        val welcomeNotecardAssetId = UUID.fromString("70000000-0000-4000-8000-000000000001")
        val lslGuideNotecardAssetId = UUID.fromString("70000000-0000-4000-8000-000000000002")
        val mosaicTextureAssetId = UUID.fromString("80000000-0000-4000-8000-000000000001")
        val neonGridTextureAssetId = UUID.fromString("80000000-0000-4000-8000-000000000002")
        seedSandboxPreviewAssets(
            welcomeNotecardAssetId = welcomeNotecardAssetId,
            lslGuideNotecardAssetId = lslGuideNotecardAssetId,
            mosaicTextureAssetId = mosaicTextureAssetId,
            neonGridTextureAssetId = neonGridTextureAssetId
        )
        wornWearablesByType[SlWearableType.SHAPE.code] = shapeItemId
        wornWearablesByType[SlWearableType.SKIN.code] = skinItemId
        wornWearablesByType[SlWearableType.EYES.code] = eyesItemId
        wornWearablesByType[SlWearableType.JACKET.code] = jacketItemId
        wornWearablesByType[SlWearableType.PANTS.code] = pantsItemId

        val sandboxInventory = listOf(
            InventoryEntry(rootId, UUID(0L, 0L), "My Inventory (Local Sandbox)", true, 8),
            InventoryEntry(objectsFolder, rootId, "Objects", true, 6),
            InventoryEntry(hudsFolder, rootId, "Avatar HUD Attachments", true, 6),
            InventoryEntry(bodyPartsFolder, rootId, "Body Parts", true, 13),
            InventoryEntry(clothingFolder, rootId, "Clothing", true, 5),
            InventoryEntry(outerwearFolder, clothingFolder, "Outerwear", true, 5),
            InventoryEntry(everydayLayersFolder, clothingFolder, "Everyday Layers", true, 5),
            InventoryEntry(objectsFolder, rootId, "Objects & HUDs", true, 6),
            InventoryEntry(hudsSubfolder, objectsFolder, "Avatar HUD Attachments", true, 6),
            InventoryEntry(accessoriesSubfolder, objectsFolder, "3D Accessories", true, 6),
            InventoryEntry(notecardsFolder, rootId, "Notecards", true, 7),
            InventoryEntry(texturesFolder, rootId, "Textures", true, 0),
            InventoryEntry(landmarksFolder, rootId, "Landmarks", true, 3),
            InventoryEntry(outfitsFolder, rootId, "My Outfits", true, OutfitInventoryConstants.FT_MY_OUTFITS),
            InventoryEntry(currentOutfitFolder, rootId, "Current Outfit", true, OutfitInventoryConstants.FT_CURRENT_OUTFIT),
            InventoryEntry(notecardsFolder, rootId, "Notecards", true, OutfitInventoryConstants.AT_NOTECARD),
            InventoryEntry(manualHudAttachments[9032]!!.uuid, hudsFolder, "AO & Flight Booster HUD", false, 6, isWorn = true, attachmentPoint = 32),
            InventoryEntry(manualHudAttachments[9034]!!.uuid, hudsFolder, "EEP Atmosphere HUD", false, 6, isWorn = true, attachmentPoint = 34),
            InventoryEntry(manualHudAttachments[9036]!!.uuid, hudsFolder, "Avatar Outfit & Tint HUD", false, 6, isWorn = true, attachmentPoint = 36),
            InventoryEntry(LocalSandboxBuilder.SANDBOX_RLV_RELAY_UUID, hudsFolder, "OpenCollar RLVa Relay HUD", false, 6, isWorn = true, attachmentPoint = 35),
            InventoryEntry(UUID.randomUUID(), outfitsFolder, "Obsidian Telemetry Jacket", false, 5, isWorn = true, attachmentPoint = 5),
            InventoryEntry(welcomeNoteId, notecardsFolder, "Linkpoint Welcome Guide", false, OutfitInventoryConstants.AT_NOTECARD),
            InventoryEntry(builderChecklistId, notecardsFolder, "Parcel & Vendor Quick-Pay Notes", false, OutfitInventoryConstants.AT_NOTECARD),
            InventoryEntry(UUID.randomUUID(), rootId, "RLVa Protocol Guide", false, 7),
            InventoryEntry(UUID.randomUUID(), landmarksFolder, "Linkpoint Welcome Deck", false, 3, assetId = UUID.randomUUID()),
            InventoryEntry(UUID.randomUUID(), landmarksFolder, "Harbor Signal Spire", false, 3, assetId = UUID.randomUUID())

            // System Body Parts (assetType = 13)
            InventoryEntry(
                id = shapeItemId,
                parentId = bodyPartsFolder,
                name = "Cybernetic Explorer Shape",
                isFolder = false,
                assetType = 13,
                isWorn = true,
                description = "Balanced Bento proportion shape",
                invType = 18,
                flags = SlWearableType.SHAPE.code,
                wearableType = SlWearableType.SHAPE.code
            ),
                id = skinItemId,
                name = "Warm Alabaster Skin",
                description = "Baked-on-Mesh system skin layer",
                flags = SlWearableType.SKIN.code,
                wearableType = SlWearableType.SKIN.code
                id = eyesItemId,
                name = "Luminous Horizon Eyes",
                description = "Deep cyan iris system eyes",
                flags = SlWearableType.EYES.code,
                wearableType = SlWearableType.EYES.code
                id = hairItemId,
                name = "Cobalt Breeze System Hair",
                isWorn = false,
                description = "System hair & brow base",
                flags = SlWearableType.HAIR.code,
                wearableType = SlWearableType.HAIR.code
            // System Clothing (assetType = 5) inside nested subfolders
                id = jacketItemId,
                parentId = outerwearFolder,
                name = "Obsidian Telemetry Jacket",
                assetType = 5,
                description = "High-collar system jacket layer",
                flags = SlWearableType.JACKET.code,
                wearableType = SlWearableType.JACKET.code
                id = coatItemId,
                name = "Stormshield Expedition Coat",
                description = "Weatherproof overcoat (replaces Jacket slot)",
                id = pantsItemId,
                parentId = everydayLayersFolder,
                name = "Carbon Weave Cargo Pants",
                description = "Reinforced system pants layer",
                flags = SlWearableType.PANTS.code,
                wearableType = SlWearableType.PANTS.code
                id = bootsItemId,
                name = "Grid Strider Boots",
                assetType = SlAssetType.CLOTHING.code,
                description = "All-terrain system footwear",
                invType = SlInventoryType.WEARABLE.code,
                flags = SlWearableType.SHOES.code,
                wearableType = SlWearableType.SHOES.code
                id = universalTattooItemId,
                name = "Bakes-on-Mesh Aux Universal Tattoo",
                description = "BoM Universal wearable (type 17) targeting Aux1..Aux3 & LeftArm/LeftLeg bakes",
                flags = SlWearableType.UNIVERSAL.code,
                wearableType = SlWearableType.UNIVERSAL.code
            // 3D Objects & HUDs (assetType = 6) inside nested subfolders
            InventoryEntry(manualHudAttachments[9032]!!.uuid, hudsSubfolder, "AO & Flight Booster HUD", false, 6, isWorn = true, attachmentPoint = 32, invType = 17),
            InventoryEntry(manualHudAttachments[9034]!!.uuid, hudsSubfolder, "EEP Atmosphere HUD", false, 6, isWorn = true, attachmentPoint = 34, invType = 17),
            InventoryEntry(manualHudAttachments[9036]!!.uuid, hudsSubfolder, "Avatar Outfit & Tint HUD", false, 6, isWorn = true, attachmentPoint = 36, invType = 17),
            InventoryEntry(UUID.fromString("60000000-0000-4000-8000-000000000001"), hudsSubfolder, "Tactical Radar Compass HUD", false, 6, isWorn = false, attachmentPoint = 35, description = "Compact mini-compass HUD for Top Center", invType = 17),
            InventoryEntry(UUID.fromString("60000000-0000-4000-8000-000000000002"), accessoriesSubfolder, "Holo Wrist Communicator", false, 6, isWorn = false, attachmentPoint = 10, description = "3D forearm projector attachment", invType = 6),
            InventoryEntry(UUID.fromString("60000000-0000-4000-8000-000000000003"), accessoriesSubfolder, "Surveyor Companion Drone", false, 6, isWorn = false, attachmentPoint = 5, description = "Hovering shoulder companion", invType = 6),
            // Notecards (assetType = 7)
                id = UUID.fromString("71000000-0000-4000-8000-000000000001"),
                parentId = notecardsFolder,
                name = "Linkpoint Phase 2 Welcome Guide",
                assetType = 7,
                assetId = welcomeNotecardAssetId,
                description = "Overview of nested folders, wearables, attachments & viewers",
                invType = 7
                id = UUID.fromString("71000000-0000-4000-8000-000000000002"),
                name = "LSL HUD & Attachment Slot Reference",
                assetId = lslGuideNotecardAssetId,
                description = "HUD slots 31–38 & RezSingleAttachment 0x80 Add flag guide",
            // Textures (assetType = 0)
                id = UUID.fromString("81000000-0000-4000-8000-000000000001"),
                parentId = texturesFolder,
                name = "Archipelago Plaza Mosaic",
                assetType = 0,
                assetId = mosaicTextureAssetId,
                description = "Architectural stone & cyan inlay diffuse map",
                invType = 0
                id = UUID.fromString("81000000-0000-4000-8000-000000000002"),
                name = "Neon Telemetry Calibration Grid",
                assetId = neonGridTextureAssetId,
                description = "High-contrast UV & alpha alignment grid",
            // Landmarks (assetType = 3)
            InventoryEntry(UUID.randomUUID(), landmarksFolder, "Linkpoint Welcome Deck", false, 3),
            InventoryEntry(UUID.randomUUID(), landmarksFolder, "Harbor Signal Spire", false, 3)
        )

        pendingRegionTeleport = null
        pendingTeleportTimeoutJob?.cancel()
        handoffJob?.cancel()

        startedGroupSessions.clear()
        clearTypingTimers()

        val greeterId = UUID.fromString("22222222-2222-4222-8222-222222222222")
        val torleyId = UUID.fromString("44444444-4444-4444-8444-444444444444")
        val lyraId = UUID.fromString("55555555-5555-4555-8555-555555555555")
        val pioneersGroupId = UUID.fromString("66666666-6666-4666-8666-666666666666")
        sandboxAvatars.forEach { knownNames[it.agentId] = it.displayName }
        knownNames[torleyId] = "Torley Navigator"
        knownNames[lyraId] = "Lyra Architect"

        val sandboxFriends = listOf(
            FriendEntry(agentId = greeterId, name = "Grid Greeter Bot", isOnline = true),
            FriendEntry(agentId = torleyId, name = "Torley Navigator", isOnline = true),
            FriendEntry(agentId = lyraId, name = "Lyra Architect", isOnline = false)
        )

        val sandboxGroupChats = listOf(
            GroupChatSession(
                sessionId = pioneersGroupId,
                groupName = "Linkpoint Pioneers",
                isJoined = true,
                unreadCount = 1,
                messages = listOf(
                    ChatMessage(
                        speaker = "Torley Navigator",
                        text = "Welcome to the Linkpoint Pioneers group channel! Try /me emotes here or in Local Chat.",
                        sourceAgentId = torleyId
                    ),
                    ChatMessage(
                        speaker = "Grid Greeter Bot",
                        text = "/me waves from the Welcome Deck",
                        isEmote = true,
                        sourceAgentId = greeterId
                    )
                )
            )
        )

        val sandboxWorldManagement = buildSandboxWorldManagement(
            selfId = self.agentId,
            selfName = self.displayName,
            welcomeNoteId = welcomeNoteId,
            builderChecklistId = builderChecklistId,
            wornItems = sandboxInventory.filter { it.isWorn }
        )

        _state.update { s ->
            s.copy(
                connection = ConnectionState.LocalSandbox(),
                avatarPosition = self.position,
                parcelName = sandboxWorldManagement.currentParcel.name,
                isFlying = false,
                isSitting = false,
                lindenBalance = 2500,
                sittingOnObjectId = null,
                activeNotecardPreview = null,
                isTeleporting = false,
                teleportStatusMessage = null,
                simulatorFeatures = null,
                neighborSimulators = emptyMap(),
                inventoryEntries = sandboxInventory,
                expandedFolderIds = setOf(rootId, objectsFolder, hudsFolder, landmarksFolder, notecardsFolder),
                mapRegions = sandboxMap,
                worldManagement = sandboxWorldManagement,
                localChat = listOf(
                    ChatMessage(
                        speaker = "Linkpoint Sandbox",
                        text = "Offline 3D, Design System & World Management Preview active. Open World (04-WLD) for Search, Groups, Land, Outfits/Notecards & Mute, or Design Studio (07-SYS) for all 6 layouts & 32 Kthemes!",
                friends = sandboxFriends,
                groupChats = sandboxGroupChats,
                activeGroupSessionId = null,
                activeImSessionId = null,
                incomingTeleportOffer = null,
                incomingFriendshipOffer = null,
                mutedAgentIds = emptySet(),
                lindenBalance = ScriptAndEconomyProtocol.SANDBOX_DEFAULT_BALANCE,
                scriptDialog = null,
                scriptQuestion = null,
                expandedFolderIds = setOf(rootId, hudsFolder, landmarksFolder, clothingFolder, outerwearFolder, objectsFolder, hudsSubfolder, notecardsFolder, texturesFolder),
                mapRegions = sandboxMapRegions,
                activeNotecard = null,
                activeTexturePreview = null,
                        text = "Offline 3D & HUD Engine Preview active. Drag to orbit, use joystick to walk/fly, tap the Avatar Attachment HUDs, or open Design Studio -> RLVa to run the Test RLVa Relay Demo!",
                        isSystem = true
                    )
                ),
                activeFloater = null,
                selectedObject = null,
                editLinkedParts = false,
                buildSelectionIds = emptyList()
                rlvSnapshot = rlvEngine.getSnapshot()
            )
        }
        // Perform non-restrictive initial RLVa relay version handshake on sandbox entry
        if (rlvEngine.isEnabled()) {
            rlvEngine.onIncomingChat(
                sourceId = LocalSandboxBuilder.SANDBOX_RLV_RELAY_UUID,
                fromName = "OpenCollar RLVa Relay HUD",
                chatType = RlvConstants.CHAT_TYPE_OWNER,
                message = "@versionnew=4711",
                sourceType = RlvConstants.SOURCE_TYPE_OBJECT
            )
        }
        renderer.focusOverride = null
        audioEngine.resetSession()
        audioEngine.syncSceneObjects(
            objects = allSceneObjects.values + manualHudAttachments.values,
            avatars = sandboxAvatars,
            selfAgentId = selfAgentId,
            selfPosition = self.position
        )
        audioEngine.onParcelProperties(
            localId = 101,
            name = "Linkpoint Welcome Deck (Local Preview)",
            musicUrl = "https://streams.linkpoint.example/archipelago-ambient.ogg",
            mediaUrl = "https://media.linkpoint.example/welcome-deck"
        )
        audioEngine.onVoiceSessionConnected(
            viewerSession = "sandbox-webrtc-local-101",
            channelName = "Linkpoint Archipelago Local Voice",
            channelType = "local",
            primary = true
        )
        val greeter = sandboxAvatars.firstOrNull { !it.isSelf }
        if (greeter != null) {
            audioEngine.upsertVoiceParticipant(
                agentId = greeter.agentId,
                displayName = greeter.displayName,
                audioLevel = 0.62f,
                isSpeaking = true,
                position = greeter.position,
                isInitialJoin = true
            )
        }
        val drone = sandboxAvatars.drop(1).firstOrNull { !it.isSelf && it.agentId != greeter?.agentId }
        if (drone != null) {
            audioEngine.upsertVoiceParticipant(
                agentId = drone.agentId,
                displayName = drone.displayName,
                audioLevel = 0.0f,
                isSpeaking = false,
                position = drone.position,
                isInitialJoin = true
            )
        }
        allSceneObjects.values.firstOrNull()?.let { beacon ->
            audioEngine.onAttachedSound(
                LludpPackets.ParsedAttachedSound(
                    soundId = UUID.fromString("77777777-7777-4777-8777-777777777777"),
                    objectId = beacon.uuid,
                    ownerId = selfAgentId,
                    gain = 0.55f,
                    flags = LludpPackets.SOUND_LOOP
                )
            )
        }
        refreshNearbyRadar()
        startSimLoop()
        pushSceneSnapshot()
    }

    internal fun stopSimLoopForTesting() {
        simLoopJob?.cancel()
        simLoopJob = null
    }

    override fun disconnect() {
        simLoopJob?.cancel()
        val activeVoiceSession = audioEngine.state.value.viewerSessionId
        if (_state.value.connection is ConnectionState.Connected && activeVoiceSession.isNotBlank()) {
            viewModelScope.launch {
                runCatching { capabilityManager.logoutVoiceAccount(activeVoiceSession) }
            }
        }
        audioEngine.resetSession()
        handoffJob?.cancel()
        pendingTeleportTimeoutJob?.cancel()
        pendingRegionTeleport = null
        lludpEngine.disconnect(sendLogout = true)
        capabilityManager.shutdown()
        assetManager.clearSession()
        renderer.clearStreamedAssets()
        allSceneObjects.clear()
        manualHudAttachments.clear()
        wornWearablesByType.clear()
        capsAttachmentOverridesByUuid.clear()
        capsAttachmentOverridesByLocalId.clear()
        animeshAnimationsByUuid.clear()
        resolvedRenderMaterials.clear()
        requestedRenderMaterialIds.clear()
        neighborSimulators.clear()
        pressedMoveKeys.clear()
        requestedProfiles.clear()
        rlvEngine.clearAllRestrictions()
        verticalVelocityZ = 0f
        textInputFocused = false
        receivedEventQueueAgentGroups = false
        liveRegionEnvironment = null
        renderer.focusOverride = null
        startedGroupSessions.clear()
        clearTypingTimers()
        _state.update { s ->
            s.copy(
                connection = ConnectionState.Disconnected,
                isSitting = false,
                sittingOnObjectId = null,
                activeFloater = null,
                activeNotecard = null,
                activeTexturePreview = null,
                selectedObject = null,
                editLinkedParts = false,
                buildSelectionIds = emptyList(),
                selectedAvatarId = null,
                projectedNametags = emptyList(),
                activeKeyboardHint = null,
                lindenBalance = null,
                scriptDialog = null,
                activeNotecardPreview = null,
                hudEditMode = false,
                rlvSnapshot = rlvEngine.getSnapshot()
                incomingTeleportOffer = null,
                incomingFriendshipOffer = null,
                scriptQuestion = null,
                isTeleporting = false,
                teleportStatusMessage = null,
                simulatorFeatures = null,
                neighborSimulators = emptyMap()
            )
        }
    }

    // --- Real-time 3D Movement, Hardware Keyboard & Jump Physics Loop ---

    private fun isSelfActivelySteering(): Boolean {
        return abs(joyForward) > 0.04f ||
            abs(joyStrafe) > 0.04f ||
            abs(joyTurn) > 0.04f ||
            abs(moveVelX) > 0.08f ||
            abs(moveVelY) > 0.08f ||
            abs(turnVel) > 0.05f ||
            pressedMoveKeys.isNotEmpty() ||
            abs(verticalVelocityZ) > 0.05f
    }

    private fun computeKeyboardAxes(): Triple<Float, Float, Float> {
        val fwd = (if (pressedMoveKeys.contains(KeyEvent.KEYCODE_W) || pressedMoveKeys.contains(KeyEvent.KEYCODE_DPAD_UP)) 1f else 0f) -
            (if (pressedMoveKeys.contains(KeyEvent.KEYCODE_S) || pressedMoveKeys.contains(KeyEvent.KEYCODE_DPAD_DOWN)) 1f else 0f)
        // SL Left is +Left (Q = strafe left, E = strafe right)
        val strafe = (if (pressedMoveKeys.contains(KeyEvent.KEYCODE_Q)) 1f else 0f) -
            (if (pressedMoveKeys.contains(KeyEvent.KEYCODE_E)) 1f else 0f)
        // Positive turn rotates right (D / Right Arrow), negative turn rotates left (A / Left Arrow)
        val turn = (if (pressedMoveKeys.contains(KeyEvent.KEYCODE_D) || pressedMoveKeys.contains(KeyEvent.KEYCODE_DPAD_RIGHT)) 1f else 0f) -
            (if (pressedMoveKeys.contains(KeyEvent.KEYCODE_A) || pressedMoveKeys.contains(KeyEvent.KEYCODE_DPAD_LEFT)) 1f else 0f)
        return Triple(fwd, strafe, turn)
    }

    private fun isSprintKeyHeld(): Boolean {
        return pressedMoveKeys.contains(KeyEvent.KEYCODE_SHIFT_LEFT) ||
            pressedMoveKeys.contains(KeyEvent.KEYCODE_SHIFT_RIGHT)
    }

    private fun updateKeyboardHint() {
        val labels = mutableListOf<String>()
        if (pressedMoveKeys.contains(KeyEvent.KEYCODE_W) || pressedMoveKeys.contains(KeyEvent.KEYCODE_DPAD_UP)) labels.add("W")
        if (pressedMoveKeys.contains(KeyEvent.KEYCODE_S) || pressedMoveKeys.contains(KeyEvent.KEYCODE_DPAD_DOWN)) labels.add("S")
        if (pressedMoveKeys.contains(KeyEvent.KEYCODE_A) || pressedMoveKeys.contains(KeyEvent.KEYCODE_DPAD_LEFT)) labels.add("A")
        if (pressedMoveKeys.contains(KeyEvent.KEYCODE_D) || pressedMoveKeys.contains(KeyEvent.KEYCODE_DPAD_RIGHT)) labels.add("D")
        if (pressedMoveKeys.contains(KeyEvent.KEYCODE_Q)) labels.add("Q")
        if (pressedMoveKeys.contains(KeyEvent.KEYCODE_E)) labels.add("E")
        if (isSprintKeyHeld()) labels.add("RUN")
        if (pressedMoveKeys.contains(KeyEvent.KEYCODE_SPACE) || pressedMoveKeys.contains(KeyEvent.KEYCODE_PAGE_UP)) labels.add("JUMP")
        if (pressedMoveKeys.contains(KeyEvent.KEYCODE_C) || pressedMoveKeys.contains(KeyEvent.KEYCODE_PAGE_DOWN)) labels.add("DOWN")
        val hint = if (labels.isEmpty()) null else labels.joinToString("+")
        if (_state.value.activeKeyboardHint != hint) {
            _state.update { it.copy(activeKeyboardHint = hint) }
        }
    }

    fun isMovementKeyActive(keyCode: Int): Boolean = pressedMoveKeys.contains(keyCode)

    override fun onKeyboardKeyEvent(keyCode: Int, isDown: Boolean): Boolean {
        val inWorld = _state.value.connection is ConnectionState.Connected ||
            _state.value.connection is ConnectionState.LocalSandbox
        if (!inWorld) {
            if (!isDown) pressedMoveKeys.remove(keyCode)
            return false
        }
        if (textInputFocused) {
            if (!isDown) pressedMoveKeys.remove(keyCode)
            return false
        }

        return when (keyCode) {
            KeyEvent.KEYCODE_W,
            KeyEvent.KEYCODE_S,
            KeyEvent.KEYCODE_A,
            KeyEvent.KEYCODE_D,
            KeyEvent.KEYCODE_Q,
            KeyEvent.KEYCODE_E,
            KeyEvent.KEYCODE_DPAD_UP,
            KeyEvent.KEYCODE_DPAD_DOWN,
            KeyEvent.KEYCODE_DPAD_LEFT,
            KeyEvent.KEYCODE_DPAD_RIGHT,
            KeyEvent.KEYCODE_SHIFT_LEFT,
            KeyEvent.KEYCODE_SHIFT_RIGHT,
            KeyEvent.KEYCODE_PAGE_UP,
            KeyEvent.KEYCODE_PAGE_DOWN,
            KeyEvent.KEYCODE_C -> {
                if (isDown) pressedMoveKeys.add(keyCode) else pressedMoveKeys.remove(keyCode)
                updateKeyboardHint()
                true
            }
            KeyEvent.KEYCODE_SPACE -> {
                if (isDown) {
                    val wasDown = !pressedMoveKeys.add(keyCode)
                    val self = avatars[selfAgentId]
                    if (!wasDown && self != null && !self.isFlying) {
                        triggerJump()
                    }
                } else {
                    pressedMoveKeys.remove(keyCode)
                }
                updateKeyboardHint()
                true
            }
            KeyEvent.KEYCODE_F,
            KeyEvent.KEYCODE_HOME -> {
                if (isDown) toggleFly()
                true
            }
            else -> false
        }
    }

    override fun clearKeyboardMovement() {
        pressedMoveKeys.clear()
        updateKeyboardHint()
    }

    override fun setTextInputFocused(focused: Boolean) {
        textInputFocused = focused
        if (focused) {
            clearKeyboardMovement()
        }
        avatars[selfAgentId]?.let { self ->
            val serverTyping = AvatarAnimationCatalog.ANIM_AGENT_TYPE in self.activeAnimationIds
            val nextTyping = focused || serverTyping
            if (self.isTyping != nextTyping) {
                avatars[selfAgentId] = self.copy(isTyping = nextTyping)
                pushSceneSnapshot()
            }
        }
    }

    override fun triggerJump() {
        val self = avatars[selfAgentId] ?: return
        if (self.isSitting && !rlvEngine.canUnsit()) {
            showToast(RlvConstants.reasonForBehavior("unsit"))
            return
        }
        if (self.isFlying) {
            elevateAvatar(1.8f)
            return
        }
        val floorZ = computeFloorZ(self.position.x, self.position.y)
        if (self.parentId != 0 || self.position.z <= floorZ + 0.30f || groundedGraceSec > 0f || abs(verticalVelocityZ) < 0.05f) {
            verticalVelocityZ = 6.2f
            groundedGraceSec = 0f
            jumpPulseTicks = 14
            if (self.isSitting) {
                avatars[selfAgentId] = self.copy(isSitting = false)
                _state.update { it.copy(isSitting = false, sittingOnObjectId = null) }
            if (self.isSitting || self.parentId != 0) {
                val unseatedParent = if (_state.value.connection is ConnectionState.LocalSandbox) 0 else self.parentId
                avatars[selfAgentId] = self.copy(
                    parentId = unseatedParent,
                    isSitting = false,
                    animState = AvatarAnimState.CROUCH
                )
                _state.update { it.copy(isSitting = false) }
            }
        }
    }

    private fun computeFloorZ(x: Float, y: Float): Float {
        val halfH = (avatars[selfAgentId]?.heightMeters ?: 1.82f) * 0.50f
        val terrainPelvis = terrain.sampleWorldHeight(x, y).coerceAtLeast(terrain.waterHeight) + halfH
        return if (_state.value.connection is ConnectionState.Connected && hasServerSelfPosition) {
            lastServerSelfZ.coerceAtLeast(terrain.waterHeight + halfH * 0.5f)
        } else {
            terrainPelvis
        }
    }

    private fun startSimLoop() {
        simLoopJob?.cancel()
        moveVelX = 0f
        moveVelY = 0f
        turnVel = 0f
        simLoopJob = viewModelScope.launch {
            var tick = 0
            var lastNs = System.nanoTime()
            while (isActive) {
                val nowNs = System.nanoTime()
                val dt = ((nowNs - lastNs) / 1_000_000_000.0).toFloat().coerceIn(0.004f, 0.05f)
                lastNs = nowNs

                val self = avatars[selfAgentId]
                if (self != null) {
                    val (kbFwd, kbStrafe, kbTurn) = computeKeyboardAxes()
                    val rawFwd = (joyForward + kbFwd).coerceIn(-1f, 1f)
                    val rawStrafe = (joyStrafe + kbStrafe).coerceIn(-1f, 1f)
                    val rawTurn = (joyTurn + kbTurn).coerceIn(-1f, 1f)
                    val keyUp = pressedMoveKeys.contains(KeyEvent.KEYCODE_SPACE) || pressedMoveKeys.contains(KeyEvent.KEYCODE_PAGE_UP)
                    val keyDown = pressedMoveKeys.contains(KeyEvent.KEYCODE_C) || pressedMoveKeys.contains(KeyEvent.KEYCODE_PAGE_DOWN)

                    // Normalize diagonal movement vector so W+Q/E doesn't move 1.41x faster
                    val moveMag = hypot(rawFwd.toDouble(), rawStrafe.toDouble()).toFloat()
                    val normFwd = if (moveMag > 1f) rawFwd / moveMag else rawFwd
                    val normStrafe = if (moveMag > 1f) rawStrafe / moveMag else rawStrafe

                    // Smooth rotational acceleration/deceleration
                    val targetTurnSpeed = rawTurn * 2.45f
                    val turnRate = if (abs(rawTurn) > 0.02f) 16f else 20f
                    turnVel += (targetTurnSpeed - turnVel) * (1f - exp(-turnRate * dt))
                    if (abs(turnVel) < 0.004f && abs(rawTurn) < 0.02f) turnVel = 0f
                    val yawDelta = -turnVel * dt
                    val yaw = self.yaw + yawDelta

                    // Sprint when Shift held or virtual joystick pushed into outer sprint band (> 0.88)
                    val joyMag = hypot(joyForward.toDouble(), joyTurn.toDouble()).toFloat()
                    val isSprinting = isSprintKeyHeld() || (abs(joyForward) > 0.88f && joyMag > 0.90f)
                    val maxSpeed = when {
                        self.isFlying && isSprinting -> 15.5f
                        self.isFlying -> 10.2f
                        isSprinting -> 8.0f
                        else -> 4.9f
                    }
                    val cosY = cos(yaw); val sinY = sin(yaw)
                    val targetVx = (cosY * normFwd - sinY * normStrafe) * maxSpeed
                    val targetVy = (sinY * normFwd + cosY * normStrafe) * maxSpeed
                    val hasMoveInput = abs(normFwd) > 0.02f || abs(normStrafe) > 0.02f
                    val accelRate = when {
                        self.isFlying -> if (hasMoveInput) 7.5f else 5.5f
                        hasMoveInput -> 13.5f
                        else -> 16.0f
                    }
                    val velAlpha = 1f - exp(-accelRate * dt)
                    moveVelX += (targetVx - moveVelX) * velAlpha
                    moveVelY += (targetVy - moveVelY) * velAlpha
                    if (!hasMoveInput && hypot(moveVelX.toDouble(), moveVelY.toDouble()) < 0.025) {
                        moveVelX = 0f
                        moveVelY = 0f
                    }

                    val nx = (self.position.x + moveVelX * dt).coerceIn(4f, 252f)
                    val ny = (self.position.y + moveVelY * dt).coerceIn(4f, 252f)

                    val floorZ = computeFloorZ(nx, ny)
                    var nz = self.position.z
                    if (self.isFlying) {
                        verticalVelocityZ = 0f
                        groundedGraceSec = 0f
                        val vertInput = (if (keyUp) 1f else 0f) - (if (keyDown) 1f else 0f)
                        val flyVertSpeed = if (isSprinting) 10.5f else 7.0f
                        nz = (nz + vertInput * flyVertSpeed * dt).coerceIn(floorZ + 0.35f, 4090f)
                    } else {
                        if (abs(verticalVelocityZ) > 0.01f || nz > floorZ + 0.14f) {
                            groundedGraceSec = (groundedGraceSec - dt).coerceAtLeast(0f)
                            nz += verticalVelocityZ * dt
                            verticalVelocityZ -= 15.8f * dt
                            if (nz <= floorZ) {
                                nz = floorZ
                                verticalVelocityZ = 0f
                                groundedGraceSec = 0.12f
                            }
                        } else {
                            // Smooth slope/stair height following without micro-jitter
                            val zAlpha = 1f - exp(-22f * dt)
                            nz += (floorZ - nz) * zAlpha
                            if (abs(nz - floorZ) < 0.005f) nz = floorZ
                            groundedGraceSec = 0.12f
                        }
                    }

                    // Always keep LLUDP camera & control flags fresh for live grids
                    lludpEngine.cameraEye = renderer.lastCameraEye
                    lludpEngine.cameraAt = renderer.lastCameraAt

                    var flags = 0
                    if (normFwd > 0.10f) flags = flags or LludpPackets.CONTROL_AT_POS
                    if (normFwd < -0.10f) flags = flags or LludpPackets.CONTROL_AT_NEG
                    if (normStrafe > 0.10f) flags = flags or LludpPackets.CONTROL_LEFT_POS
                    if (normStrafe < -0.10f) flags = flags or LludpPackets.CONTROL_LEFT_NEG
                    if (rawTurn < -0.10f) flags = flags or LludpPackets.CONTROL_YAW_POS or LludpPackets.CONTROL_TURN_LEFT
                    if (rawTurn > 0.10f) flags = flags or LludpPackets.CONTROL_YAW_NEG or LludpPackets.CONTROL_TURN_RIGHT
                    if (keyUp || jumpPulseTicks > 0) flags = flags or LludpPackets.CONTROL_UP_POS
                    if (keyDown) flags = flags or LludpPackets.CONTROL_UP_NEG
                    if (self.isFlying) flags = flags or LludpPackets.CONTROL_FLY
                    if (_state.value.cameraMode == CameraMode.MOUSELOOK) flags = flags or LludpPackets.CONTROL_MOUSELOOK
                    if (jumpPulseTicks > 0) jumpPulseTicks--

                    val lockedSeated = self.isSitting && !rlvEngine.canUnsit()
                    val finalPos = if (lockedSeated) self.position else Vec3(nx, ny, nz)
                    val nextSitting = if (lockedSeated) true else false

                    val moved = (!lockedSeated && (
                        abs(nx - self.position.x) > 1e-4f ||
                            abs(ny - self.position.y) > 1e-4f ||
                            abs(nz - self.position.z) > 1e-4f
                        )) || abs(yawDelta) > 1e-4f

                    if (moved) {
                        val updated = self.copy(position = finalPos, yaw = yaw, isSitting = nextSitting)
                        avatars[selfAgentId] = updated
                        if (_state.value.cameraMode == CameraMode.FOLLOW) {
                            renderer.nudgeFollowCamera(
                                deltaAvatarYaw = yawDelta,
                                avatarYaw = yaw,
                                movingForward = !lockedSeated && normFwd > 0.15f,
                                dtSec = dt
                            )
                        }
                        lludpEngine.avatarPos = updated.position
                        lludpEngine.avatarYaw = yaw
                        lludpEngine.controlFlags = if (lockedSeated) (flags and (LludpPackets.CONTROL_YAW_POS or LludpPackets.CONTROL_YAW_NEG or LludpPackets.CONTROL_TURN_LEFT or LludpPackets.CONTROL_TURN_RIGHT)) else flags

                        val nowMs = System.currentTimeMillis()
                        if (nowMs - lastUiPosSyncMs >= 125L) {
                            lastUiPosSyncMs = nowMs
                            _state.update {
                                it.copy(
                                    avatarPosition = updated.position,
                                    isSitting = nextSitting,
                                    sittingOnObjectId = if (nextSitting) it.sittingOnObjectId else null
                                )
                            }
                        }
                        pushSceneSnapshot(syncUiState = false)
                    } else {
                        lludpEngine.avatarYaw = self.yaw
                        lludpEngine.controlFlags = if (lockedSeated) 0 else flags
                    if (self.parentId != 0 && !hasMoveInput && abs(rawTurn) < 0.05f && !keyUp && jumpPulseTicks == 0) {
                        // Seated on a prim/chair: keep authoritative parent-linkset transform and transmit idle control flags
                        lludpEngine.controlFlags = flags
                    } else if (self.parentId != 0 && _state.value.connection is ConnectionState.Connected) {
                        // Seated on a live grid prim/vehicle: send steering/stand control flags to simulator without clobbering local sit offset
                        val horizSpeed = hypot(moveVelX.toDouble(), moveVelY.toDouble()).toFloat()
                        val proceduralAnim = when {
                            self.isSitting && !hasMoveInput -> AvatarAnimState.GROUND_SIT
                            self.isFlying -> if (horizSpeed > 0.35f) AvatarAnimState.FLY else AvatarAnimState.HOVER
                            keyDown -> if (horizSpeed > 0.25f) AvatarAnimState.CROUCH_WALK else AvatarAnimState.CROUCH
                            horizSpeed > 6.0f -> AvatarAnimState.RUN
                            horizSpeed > 0.20f -> AvatarAnimState.WALK
                            else -> AvatarAnimState.STAND
                        val nextAnimState = if (self.activeAnimationIds.isNotEmpty() && !hasMoveInput) {
                            self.animState
                            proceduralAnim
                        val nextSitting = if (hasMoveInput) false else self.isSitting
                        if (moved || self.animState != nextAnimState || self.parentId != 0) {
                            val nextRot = Quat.fromYaw(yaw)
                            val updated = self.copy(
                                position = Vec3(nx, ny, nz),
                                localPosition = Vec3(nx, ny, nz),
                                localRotation = nextRot,
                                worldRotation = nextRot,
                                yaw = yaw,
                                parentId = 0,
                                animState = nextAnimState
                            if (_state.value.cameraMode == CameraMode.FOLLOW && moved) {
                                    movingForward = normFwd > 0.15f,
                                _state.update { it.copy(avatarPosition = updated.position, isSitting = nextSitting) }
                    }

                    // Sync spatial audio listener & SLData pose (throttled internally to 100ms)
                    if (tick % 6 == 0) {
                        val activeAv = avatars[selfAgentId] ?: self
                        val camAt = renderer.lastCameraAt
                        val camYaw = atan2(camAt.y.toDouble(), camAt.x.toDouble()).toFloat()
                        audioEngine.updateListenerAndAvatarPose(
                            avatarPos = activeAv.position,
                            avatarRot = Quat.fromYaw(activeAv.yaw),
                            cameraPos = renderer.lastCameraEye,
                            cameraRot = Quat.fromYaw(camYaw),
                            regionOriginMeters = Vec3(lastRegionGridX * 256f, lastRegionGridY * 256f, 0f)
                        )
                    }

                    // Gentle orbital drift for the sandbox patrol drone
                    if (_state.value.connection is ConnectionState.LocalSandbox && tick % 2 == 0) {
                        val droneId = UUID.fromString("33333333-3333-4333-8333-333333333333")
                        avatars[droneId]?.let { drone ->
                            val angle = tick * 0.0085f
                            val dx = 128f + cos(angle) * 14f
                            val dy = 132f + sin(angle) * 14f
                            val dz = terrain.sampleWorldHeight(dx, dy) + 4.5f + sin(angle * 2f) * 0.5f
                            avatars[droneId] = drone.copy(position = Vec3(dx, dy, dz), yaw = angle + 1.57f)
                            pushSceneSnapshot(syncUiState = false)
                        }
                        if (tick % 60 == 0) refreshNearbyRadar()
                    }

                    if (tick % 2 == 0 && avatars.values.any { it.playingAnimations.isNotEmpty() }) {
                        val nowSec = sessionElapsedSec()
                        var animUpdated = false
                        for (agentId in avatars.keys.toList()) {
                            val av = avatars[agentId] ?: continue
                            if (av.playingAnimations.isNotEmpty()) {
                                if (recomputeAvatarAnimations(agentId, nowSec)) animUpdated = true
                            }
                        }
                        if (animUpdated && !moved) {
                            pushSceneSnapshot(syncUiState = false)
                        }
                    }
                }
                tick++
                delay(16)
            }
        }
    }

    override fun updateJoystickInput(forward: Float, strafe: Float, turn: Float) {
        joyForward = forward.coerceIn(-1f, 1f)
        joyStrafe = strafe.coerceIn(-1f, 1f)
        joyTurn = turn.coerceIn(-1f, 1f)
    }

    override fun toggleFly() {
        val self = avatars[selfAgentId] ?: return
        if (self.isSitting && !rlvEngine.canUnsit()) {
            showToast(RlvConstants.reasonForBehavior("unsit"))
            return
        }
        val nextFly = !self.isFlying
        if (nextFly && "fly" in rlvEngine.getSnapshot().activeBehaviors) {
            showToast(RlvConstants.reasonForBehavior("fly"))
            return
        }
        verticalVelocityZ = 0f
        val floor = computeFloorZ(self.position.x, self.position.y)
        val newZ = if (nextFly) self.position.z + 2.0f else floor
        avatars[selfAgentId] = self.copy(isFlying = nextFly, isSitting = false, position = self.position.copy(z = newZ))
        _state.update {
            it.copy(
                isFlying = nextFly,
                isSitting = false,
                sittingOnObjectId = null,
                avatarPosition = avatars[selfAgentId]!!.position
            )
        }
        val nextPos = self.position.copy(z = newZ)
        val nextRot = Quat.fromYaw(self.yaw)
        avatars[selfAgentId] = self.copy(
            parentId = if (_state.value.connection is ConnectionState.LocalSandbox) 0 else self.parentId,
            animState = if (nextFly) AvatarAnimState.HOVER else AvatarAnimState.STAND,
            position = nextPos,
            localPosition = nextPos,
            localRotation = nextRot,
            worldRotation = nextRot
        _state.update { it.copy(isFlying = nextFly, isSitting = false, avatarPosition = avatars[selfAgentId]!!.position) }
        pushSceneSnapshot()
    }

    override fun elevateAvatar(deltaZ: Float) {
        val self = avatars[selfAgentId] ?: return
        if (self.isSitting && !rlvEngine.canUnsit()) {
            showToast(RlvConstants.reasonForBehavior("unsit"))
            return
        }
        val ground = computeFloorZ(self.position.x, self.position.y)
        val nextZ = (self.position.z + deltaZ).coerceIn(ground, 4090f)
        val flying = nextZ > ground + 0.3f
        val nextPos = self.position.copy(z = nextZ)
        avatars[selfAgentId] = self.copy(
            position = nextPos,
            localPosition = nextPos,
            isFlying = flying,
            animState = if (flying) AvatarAnimState.HOVER else AvatarAnimState.STAND
        )
        _state.update { it.copy(isFlying = flying, avatarPosition = avatars[selfAgentId]!!.position) }
        pushSceneSnapshot()
    }

    override fun standUp() {
        val self = avatars[selfAgentId] ?: return
        if (!self.isSitting) return
        if (!rlvEngine.canUnsit()) {
            showToast(RlvConstants.reasonForBehavior("unsit"))
            return
        }
        avatars[selfAgentId] = self.copy(isSitting = false)
        _state.update { it.copy(isSitting = false, sittingOnObjectId = null) }
        showToast("Stood up")
        pushSceneSnapshot()
    }

    override fun toggleSitOnSelected() {
        val self = avatars[selfAgentId] ?: return
        val target = _state.value.selectedObject
        if (self.isSitting) {
            standUp()
            return
        }
        if (!rlvEngine.canSit()) {
            showToast(RlvConstants.reasonForBehavior("sit"))
            return
        }
        if (target != null) {
            val dist = self.position.distanceTo(target.position)
            if (!rlvEngine.canSitTeleport(dist)) {
                showToast(RlvConstants.reasonForBehavior("sittp"))
                return
            }
            if (_state.value.connection is ConnectionState.Connected) {
        if (self.isSitting || self.parentId != 0) {
            val standRot = Quat.fromYaw(self.yaw)
            avatars[selfAgentId] = self.copy(
                parentId = 0,
                isSitting = false,
                animState = AvatarAnimState.STAND,
                localPosition = self.position,
                localRotation = standRot,
                worldRotation = standRot
            )
            _state.update { it.copy(isSitting = false) }
            showToast("Stood up")
        } else if (target != null) {
            val isLive = _state.value.connection is ConnectionState.Connected
            if (isLive) {
                lludpEngine.sendSitRequest(target.uuid)
                avatars[selfAgentId] = self.copy(
                    isFlying = false,
                    isSitting = true,
                    animState = AvatarAnimState.SIT
                )
            } else {
                val sitLocalOffset = Vec3(0f, 0f, target.scale.z * 0.5f + 0.35f)
                val seated = SeatedAvatarTransformResolver.resolveSeatedWorldTransform(
                    localSitPosition = sitLocalOffset,
                    localSitRotation = Quat.IDENTITY,
                    parentId = target.localId,
                    sceneObjectsByLocalId = allSceneObjects
                )
                val worldPos = seated?.position ?: (target.position + sitLocalOffset)
                val worldRot = seated?.rotation ?: target.rotation
                avatars[selfAgentId] = self.copy(
                    parentId = target.localId,
                    localPosition = sitLocalOffset,
                    localRotation = Quat.IDENTITY,
                    worldRotation = worldRot,
                    position = worldPos,
                    yaw = SeatedAvatarTransformResolver.extractYawRadians(worldRot),
                    isFlying = false,
                    isSitting = true,
                    animState = AvatarAnimState.SIT
                )
            }
            avatars[selfAgentId] = self.copy(
                position = target.position + Vec3(0f, 0f, target.scale.z * 0.5f),
                isFlying = false,
                isSitting = true
            )
            _state.update {
                it.copy(
                    isSitting = true,
                    sittingOnObjectId = target.uuid,
                    isFlying = false,
                    avatarPosition = avatars[selfAgentId]!!.position
                )
            }
            showToast("Sitting on ${target.name}")
        } else {
            avatars[selfAgentId] = self.copy(isSitting = true, isFlying = false)
            _state.update { it.copy(isSitting = true, sittingOnObjectId = null, isFlying = false) }
            _state.update { it.copy(isSitting = true, isFlying = false, avatarPosition = avatars[selfAgentId]!!.position) }
                parentId = 0,
                animState = AvatarAnimState.GROUND_SIT
            _state.update { it.copy(isSitting = true, isFlying = false) }
            showToast("Ground Sit enabled")
        }
        pushSceneSnapshot()
    }

    override fun cycleCameraMode(mode: CameraMode?) {
        val next = mode ?: CameraMode.entries[(CameraMode.entries.indexOf(_state.value.cameraMode) + 1) % CameraMode.entries.size]
        if (next != CameraMode.ORBIT) {
            renderer.focusOverride = null
            if (next == CameraMode.FOLLOW) {
                renderer.resetOrbitView(alignYaw = avatars[selfAgentId]?.yaw)
            }
        }
        _state.update { it.copy(cameraMode = next) }
        pushSceneSnapshot()
    }

    override fun focusCameraOn(position: Vec3?) {
        renderer.focusOverride = position
        if (position != null) {
            renderer.orbitCamera.resetOrbit(alignYaw = null, defaultDistance = 6.5f, defaultPitch = 0.34f)
            _state.update { it.copy(cameraMode = CameraMode.ORBIT) }
            showToast("Camera focused on <${position.x.toInt()}, ${position.y.toInt()}, ${position.z.toInt()}>")
        } else {
            renderer.resetOrbitView(alignYaw = avatars[selfAgentId]?.yaw)
        }
        pushSceneSnapshot()
    }

    override fun onViewportMetricsChanged(isWideScreen: Boolean) {
        if (this.isWideScreen != isWideScreen) {
            this.isWideScreen = isWideScreen
            pushSceneSnapshot()
        }
    }

    override fun onFpsMeasured(fps: Int) {
        if (_state.value.fps != fps) {
            _state.update { it.copy(fps = fps) }
        }
    }

    private fun onNametagsProjected(tags: List<ProjectedNametag>) {
        val current = _state.value.projectedNametags
        if (current.size == tags.size) {
            var changed = false
            for (i in tags.indices) {
                val a = current[i]
                val b = tags[i]
                if (a.agentId != b.agentId ||
                    a.displayName != b.displayName ||
                    a.isStreaming != b.isStreaming ||
                    abs(a.normX - b.normX) > 0.0025f ||
                    abs(a.normY - b.normY) > 0.0025f ||
                    abs(a.distanceMeters - b.distanceMeters) > 0.5f
                ) {
                    changed = true
                    break
                }
            }
            if (!changed) return
        }
        _state.update { it.copy(projectedNametags = tags) }
    }

    /**
     * Handles real UV STCoord touch raycasts on worn Avatar Attachment HUDs (Slots 31..38).
     * Dispatches ObjectGrab/ObjectDeGrab on live grids and executes LSL-style HUD controls in Sandbox.
     */
    override fun onHudAttachmentTapped(hit: HudHitResult) {
        val obj = hit.sceneObject
        if (_state.value.connection is ConnectionState.Connected) {
            lludpEngine.sendObjectTouch(obj.localId, hit.faceIndex, hit.uvS, hit.uvT)
        }
        val uvText = "UV(${"%.2f".format(hit.uvS)}, ${"%.2f".format(hit.uvT)})"
        val btn = hit.matchedButton
        if (btn != null) {
            when (btn.actionTag) {
                "HUD_TOGGLE_FLY" -> toggleFly()
                "HUD_HOVER_BOOST" -> elevateAvatar(4.5f)
                "HUD_TOGGLE_SIT" -> toggleSitOnSelected()
                "HUD_EEP_AUTO" -> setEnvironmentPreset(EnvironmentPreset.AUTO_REGION_EEP)
                "HUD_EEP_MIDDAY" -> setEnvironmentPreset(EnvironmentPreset.MIDDAY)
                "HUD_EEP_TWILIGHT" -> setEnvironmentPreset(EnvironmentPreset.TWILIGHT)
                "HUD_EEP_MIDNIGHT" -> setEnvironmentPreset(EnvironmentPreset.MIDNIGHT)
                "HUD_EEP_NEON" -> setEnvironmentPreset(EnvironmentPreset.CYBER_GRID)
                "HUD_TINT_CYAN" -> reTintSelfAvatar(ColorRgba(0.22f, 0.78f, 0.98f, 1f))
                "HUD_TINT_GOLD" -> reTintSelfAvatar(ColorRgba(0.96f, 0.64f, 0.12f, 1f))
                "HUD_TINT_ROSE" -> reTintSelfAvatar(ColorRgba(0.94f, 0.28f, 0.44f, 1f))
            }
            appendLocalChat(
                ChatMessage(
                    speaker = obj.name,
                    text = "HUD Touch [${btn.label}] @ $uvText (Slot ${obj.attachmentPoint})",
                    isFromHud = true
                )
            )
            showToast("${obj.name}: ${btn.label}")
        } else {
            appendLocalChat(
                ChatMessage(
                    speaker = obj.name,
                    text = "ObjectGrab sent @ $uvText (Face ${hit.faceIndex}, Slot ${obj.attachmentPoint})",
                    isFromHud = true
                )
            )
            showToast("Touched ${obj.name} $uvText")
        }
        pushSceneSnapshot(flashLocalId = obj.localId)
    }

    private fun reTintSelfAvatar(color: ColorRgba) {
        val self = avatars[selfAgentId] ?: return
        avatars[selfAgentId] = self.copy(shirtColor = color)
        pushSceneSnapshot()
    }

    override fun onWorldObjectSelected(obj: SceneObject?) {
        val resolved = obj?.let { resolveWorldSceneObject(it.localId) ?: it }
        _state.update { s ->
            s.copy(
                selectedObject = resolved,
                activeFloater = if (resolved != null) DockToolId.INSPECTOR else s.activeFloater
            )
        }
        if (resolved != null && _state.value.connection is ConnectionState.Connected) {
            lludpEngine.sendObjectSelect(resolved.localId)
        if (obj != null && _state.value.connection is ConnectionState.Connected) {
            lludpEngine.sendObjectSelect(obj.localId)
            lludpEngine.sendRequestPayPrice(obj.uuid)
        }
        pushSceneSnapshot()
    }

    override fun touchSelectedObject() {
        val sel = _state.value.selectedObject ?: return
        val raw = allSceneObjects[sel.localId] ?: sel
        if (_state.value.connection is ConnectionState.Connected) {
            lludpEngine.sendObjectTouch(raw.localId)
        } else {
            // Cycle beacon glow color in local sandbox
            val palette = listOf(
                ColorRgba(0.22f, 0.78f, 0.98f, raw.color.a),
                ColorRgba(0.96f, 0.62f, 0.08f, raw.color.a),
                ColorRgba(0.10f, 0.80f, 0.56f, raw.color.a),
                ColorRgba(0.88f, 0.30f, 0.55f, raw.color.a)
            )
            val nextColor = palette[(raw.localId + (System.currentTimeMillis() / 500L).toInt()) % palette.size]
            val updated = raw.copy(color = nextColor, isFullbright = true)
            allSceneObjects[raw.localId] = updated
            _state.update { it.copy(selectedObject = resolveWorldSceneObject(raw.localId)) }
            pushSceneSnapshot()
        }
        appendLocalChat(ChatMessage(speaker = raw.name, text = "Triggered ObjectGrab touch_start()"))
        showToast("Touched ${raw.name}")
    }

    // --- Phase 7: Prim Build, Transform, Appearance & Linkset Studio ---

    private fun allocateLocalPrimId(): Int {
        val maxExisting = allSceneObjects.keys.filter { it < 9000 }.maxOrNull() ?: 5000
        return maxExisting.coerceAtLeast(5000) + 1
    }

    private fun resolveWorldSceneObject(localId: Int): SceneObject? {
        val obj = allSceneObjects[localId] ?: return null
        if (obj.parentId != 0) {
            val parent = allSceneObjects[obj.parentId]
            if (parent != null && parent.parentId == 0 && !parent.isHudAttachment && parent.attachmentPoint == 0) {
                val world = PrimTransformMath.linkLocalToWorld(
                    childLocalPos = obj.position,
                    childLocalRot = obj.rotation,
                    rootWorldPos = parent.position,
                    rootWorldRot = parent.rotation
                )
                return obj.copy(position = world.position, rotation = world.rotation)
            }
        }
        return obj
    }

    private fun syncSelectedObjectState(preferredLocalId: Int? = _state.value.selectedObject?.localId) {
        val refreshed = preferredLocalId?.let { resolveWorldSceneObject(it) }
        val validQueue = _state.value.buildSelectionIds.filter { allSceneObjects.containsKey(it) }
        _state.update { s ->
            s.copy(
                selectedObject = refreshed,
                buildSelectionIds = validQueue
            )
        }
    }

    override fun rezPrim(
        preset: PrimBuildPackets.PrimPreset,
        position: Vec3?,
        scale: Vec3,
        material: PrimBuildPackets.PrimMaterial
    ) {
        val self = avatars[selfAgentId]
        val avPos = self?.position ?: _state.value.avatarPosition
        val avYaw = self?.yaw ?: 0f
        val clampedScale = PrimTransformMath.clampScale(scale)
        val (rayStart, computedEnd) = PrimTransformMath.computeRezRay(
            avatarPos = avPos,
            avatarYawRad = avYaw,
            primScaleZ = clampedScale.z
        ) { x, y ->
            terrain.sampleWorldHeight(x, y).coerceAtLeast(terrain.waterHeight)
        }
        val targetPos = position?.let { PrimTransformMath.clampWorldPosition(it) } ?: computedEnd

        if (_state.value.connection is ConnectionState.Connected) {
            lludpEngine.rezObject(
                preset = preset,
                rayStart = rayStart,
                rayEnd = targetPos,
                scale = clampedScale,
                rotation = Quat.IDENTITY,
                material = material,
                createSelected = true
            )
            showToast("Rezzing ${preset.label} at <${"%.1f".format(targetPos.x)}, ${"%.1f".format(targetPos.y)}, ${"%.1f".format(targetPos.z)}>")
        } else {
            val newId = allocateLocalPrimId()
            val defaultTint = when (preset) {
                PrimBuildPackets.PrimPreset.BOX -> ColorRgba(0.85f, 0.72f, 0.52f, 1f)
                PrimBuildPackets.PrimPreset.CYLINDER -> ColorRgba(0.38f, 0.78f, 0.92f, 1f)
                PrimBuildPackets.PrimPreset.PRISM -> ColorRgba(0.94f, 0.62f, 0.28f, 1f)
                PrimBuildPackets.PrimPreset.SPHERE -> ColorRgba(0.46f, 0.86f, 0.64f, 1f)
                PrimBuildPackets.PrimPreset.TORUS -> ColorRgba(0.84f, 0.46f, 0.90f, 1f)
                PrimBuildPackets.PrimPreset.TUBE -> ColorRgba(0.34f, 0.64f, 0.96f, 1f)
                PrimBuildPackets.PrimPreset.RING -> ColorRgba(0.96f, 0.78f, 0.32f, 1f)
            }
            val newObj = SceneObject(
                localId = newId,
                uuid = UUID.randomUUID(),
                parentId = 0,
                name = "New ${preset.label}",
                description = "${material.label} ${preset.label} Prim",
                ownerId = selfAgentId,
                creatorId = selfAgentId,
                pCode = PrimBuildPackets.PCODE_PRIM,
                shape = preset.shape,
                position = targetPos,
                rotation = Quat.IDENTITY,
                scale = clampedScale,
                color = defaultTint
            )
            allSceneObjects[newId] = newObj
            _state.update { s ->
                s.copy(
                    selectedObject = newObj,
                    activeFloater = s.activeFloater ?: DockToolId.INSPECTOR
                )
            }
            pushSceneSnapshot(flashLocalId = newId)
            showToast("Rezzed ${preset.label} (#$newId)")
        }
    }

    override fun setEditLinkedParts(enabled: Boolean) {
        _state.update { it.copy(editLinkedParts = enabled) }
    }

    override fun updateObjectTransform(
        localId: Int,
        position: Vec3?,
        rotation: Quat?,
        scale: Vec3?,
        editLinkedParts: Boolean?
    ) {
        val rawTarget = allSceneObjects[localId] ?: return
        val editParts = editLinkedParts ?: _state.value.editLinkedParts
        val clampedScale = scale?.let { PrimTransformMath.clampScale(it) }

        val parentObj = if (rawTarget.parentId != 0) allSceneObjects[rawTarget.parentId] else null
        val isLinksetChild = parentObj != null && parentObj.parentId == 0 && !parentObj.isHudAttachment && parentObj.attachmentPoint == 0

        if (!editParts && isLinksetChild) {
            // Whole-linkset mode while a child prim is selected: shift/rotate the linkset root by the world delta
            val currentChildWorld = resolveWorldSceneObject(localId) ?: rawTarget
            val nextRootPos = position?.let { desiredChildWorld ->
                val delta = desiredChildWorld - currentChildWorld.position
                PrimTransformMath.clampWorldPosition(parentObj.position + delta)
            }
            val nextRootRot = rotation?.let { desiredChildWorldRot ->
                val deltaRot = (desiredChildWorldRot.normalized() * currentChildWorld.rotation.inverse()).normalized()
                (deltaRot * parentObj.rotation).normalized()
            }
            val updatedRoot = parentObj.copy(
                position = nextRootPos ?: parentObj.position,
                rotation = nextRootRot ?: parentObj.rotation,
                scale = if (clampedScale != null && localId == parentObj.localId) clampedScale else parentObj.scale
            )
            allSceneObjects[parentObj.localId] = updatedRoot
            if (clampedScale != null) {
                allSceneObjects[localId] = rawTarget.copy(scale = clampedScale)
            }
            if (_state.value.connection is ConnectionState.Connected) {
                if (nextRootPos != null || nextRootRot != null) {
                    lludpEngine.updateObjectTransform(
                        localId = parentObj.localId,
                        position = nextRootPos,
                        rotation = nextRootRot,
                        scale = null,
                        editLinkedParts = false
                    )
                }
                if (clampedScale != null) {
                    lludpEngine.updateObjectTransform(
                        localId = localId,
                        scale = clampedScale,
                        editLinkedParts = true
                    )
                }
            }
        } else if (isLinksetChild) {
            // Edit Linked Parts on a child prim: convert desired world pos/rot into root-relative local coordinates
            val currentWorld = resolveWorldSceneObject(localId) ?: rawTarget
            val targetWorldPos = position?.let { PrimTransformMath.clampWorldPosition(it) } ?: currentWorld.position
            val targetWorldRot = rotation?.normalized() ?: currentWorld.rotation
            val localFrame = PrimTransformMath.worldToLinkLocal(
                childWorldPos = targetWorldPos,
                childWorldRot = targetWorldRot,
                rootWorldPos = parentObj.position,
                rootWorldRot = parentObj.rotation
            )
            val updatedChild = rawTarget.copy(
                position = if (position != null || rotation != null) localFrame.position else rawTarget.position,
                rotation = if (rotation != null || position != null) localFrame.rotation else rawTarget.rotation,
                scale = clampedScale ?: rawTarget.scale
            )
            allSceneObjects[localId] = updatedChild
            if (_state.value.connection is ConnectionState.Connected) {
                lludpEngine.updateObjectTransform(
                    localId = localId,
                    position = if (position != null) updatedChild.position else null,
                    rotation = if (rotation != null) updatedChild.rotation else null,
                    scale = clampedScale,
                    editLinkedParts = true
                )
            }
        } else {
            // Root or standalone world prim
            val nextWorldPos = position?.let { PrimTransformMath.clampWorldPosition(it) } ?: rawTarget.position
            val nextWorldRot = rotation?.normalized() ?: rawTarget.rotation

            if (editParts && (position != null || rotation != null)) {
                // Keep child prims stationary in world space when moving/rotating ONLY the root prim in Edit Linked Parts mode
                val children = allSceneObjects.values.filter { it.parentId == localId }
                val childWorldSnapshots = children.map { child ->
                    child to PrimTransformMath.linkLocalToWorld(child.position, child.rotation, rawTarget.position, rawTarget.rotation)
                }
                allSceneObjects[localId] = rawTarget.copy(
                    position = nextWorldPos,
                    rotation = nextWorldRot,
                    scale = clampedScale ?: rawTarget.scale
                )
                for ((child, worldSnap) in childWorldSnapshots) {
                    val recomputedLocal = PrimTransformMath.worldToLinkLocal(
                        childWorldPos = worldSnap.position,
                        childWorldRot = worldSnap.rotation,
                        rootWorldPos = nextWorldPos,
                        rootWorldRot = nextWorldRot
                    )
                    allSceneObjects[child.localId] = child.copy(
                        position = recomputedLocal.position,
                        rotation = recomputedLocal.rotation
                    )
                }
            } else {
                allSceneObjects[localId] = rawTarget.copy(
                    position = nextWorldPos,
                    rotation = nextWorldRot,
                    scale = clampedScale ?: rawTarget.scale
                )
            }

            if (_state.value.connection is ConnectionState.Connected) {
                lludpEngine.updateObjectTransform(
                    localId = localId,
                    position = position?.let { nextWorldPos },
                    rotation = rotation?.let { nextWorldRot },
                    scale = clampedScale,
                    editLinkedParts = editParts
                )
            }
        }

        syncSelectedObjectState(localId)
        pushSceneSnapshot()
    }

    override fun updateObjectMetadata(localId: Int, name: String?, description: String?) {
        val raw = allSceneObjects[localId] ?: return
        val nextName = name?.take(63) ?: raw.name
        val nextDesc = description?.take(127) ?: raw.description
        allSceneObjects[localId] = raw.copy(name = nextName, description = nextDesc)
        if (_state.value.connection is ConnectionState.Connected) {
            if (name != null) lludpEngine.setObjectName(localId, nextName)
            if (description != null) lludpEngine.setObjectDescription(localId, nextDesc)
        }
        syncSelectedObjectState(localId)
        pushSceneSnapshot()
    }

    override fun updateObjectFlags(
        localId: Int,
        usePhysics: Boolean,
        isPhantom: Boolean,
        isTemporary: Boolean,
        castsShadows: Boolean
    ) {
        val raw = allSceneObjects[localId] ?: return
        allSceneObjects[localId] = raw.copy(
            isPhysical = usePhysics,
            isPhantom = isPhantom,
            isTemporary = isTemporary,
            castsShadows = castsShadows
        )
        if (_state.value.connection is ConnectionState.Connected) {
            lludpEngine.updateObjectFlags(
                localId = localId,
                usePhysics = usePhysics,
                isPhantom = isPhantom,
                isTemporary = isTemporary,
                castsShadows = castsShadows
            )
        }
        syncSelectedObjectState(localId)
        pushSceneSnapshot()
    }

    override fun updateObjectAppearance(
        localId: Int,
        color: ColorRgba,
        isFullbright: Boolean,
        glow: Float
    ) {
        val raw = allSceneObjects[localId] ?: return
        val clampedColor = ColorRgba(
            r = color.r.coerceIn(0f, 1f),
            g = color.g.coerceIn(0f, 1f),
            b = color.b.coerceIn(0f, 1f),
            a = color.a.coerceIn(0f, 1f)
        )
        val clampedGlow = glow.coerceIn(0f, 1f)
        allSceneObjects[localId] = raw.copy(
            color = clampedColor,
            faceColors = if (raw.faceColors.isEmpty()) emptyMap() else raw.faceColors.mapValues { clampedColor },
            isFullbright = isFullbright,
            glow = clampedGlow
        )
        if (_state.value.connection is ConnectionState.Connected) {
            lludpEngine.updateObjectAppearance(
                localId = localId,
                defaultTextureId = raw.defaultTextureId,
                faceTextures = raw.faceTextures,
                color = clampedColor,
                fullbright = isFullbright,
                glow = clampedGlow
            )
        }
        syncSelectedObjectState(localId)
        pushSceneSnapshot()
    }

    override fun toggleBuildQueueSelection(localId: Int) {
        if (!allSceneObjects.containsKey(localId)) return
        _state.update { s ->
            val next = if (localId in s.buildSelectionIds) {
                s.buildSelectionIds - localId
            } else {
                s.buildSelectionIds + localId
            }
            s.copy(buildSelectionIds = next)
        }
    }

    override fun clearBuildQueueSelection() {
        _state.update { it.copy(buildSelectionIds = emptyList()) }
    }

    override fun linkObjects(localIds: List<Int>) {
        val validIds = localIds
            .distinct()
            .filter { id ->
                val o = allSceneObjects[id]
                o != null && !o.isHudAttachment && o.attachmentPoint == 0 && o.attachedAvatarId == null
            }
        if (validIds.size < 2) {
            showToast("Select at least 2 prims to link")
            return
        }
        val rootId = validIds.first()
        val worldSnapshots = validIds.associateWith { id -> resolveWorldSceneObject(id)!! }
        val rootSnap = worldSnapshots.getValue(rootId)

        // Detach any existing child pointers to old linksets cleanly and parent all selected children under rootId
        allSceneObjects[rootId] = allSceneObjects.getValue(rootId).copy(
            parentId = 0,
            position = rootSnap.position,
            rotation = rootSnap.rotation
        )
        for (childId in validIds.drop(1)) {
            val childWorld = worldSnapshots.getValue(childId)
            val localFrame = PrimTransformMath.worldToLinkLocal(
                childWorldPos = childWorld.position,
                childWorldRot = childWorld.rotation,
                rootWorldPos = rootSnap.position,
                rootWorldRot = rootSnap.rotation
            )
            allSceneObjects[childId] = allSceneObjects.getValue(childId).copy(
                parentId = rootId,
                position = localFrame.position,
                rotation = localFrame.rotation
            )
            // Also re-parent any children that previously had childId as root
            allSceneObjects.values.filter { it.parentId == childId }.forEach { grandChild ->
                val gcWorld = PrimTransformMath.linkLocalToWorld(
                    grandChild.position,
                    grandChild.rotation,
                    childWorld.position,
                    childWorld.rotation
                )
                val gcNewLocal = PrimTransformMath.worldToLinkLocal(
                    gcWorld.position,
                    gcWorld.rotation,
                    rootSnap.position,
                    rootSnap.rotation
                )
                allSceneObjects[grandChild.localId] = grandChild.copy(
                    parentId = rootId,
                    position = gcNewLocal.position,
                    rotation = gcNewLocal.rotation
                )
            }
        }

        if (_state.value.connection is ConnectionState.Connected) {
            lludpEngine.linkObjects(validIds)
        }
        _state.update { s ->
            s.copy(
                selectedObject = resolveWorldSceneObject(rootId),
                buildSelectionIds = emptyList()
            )
        }
        pushSceneSnapshot(flashLocalId = rootId)
        showToast("Linked ${validIds.size} prims (Root #$rootId)")
    }

    override fun unlinkObjects(localIds: List<Int>) {
        if (localIds.isEmpty()) return
        val expandedIds = LinkedHashSet<Int>()
        for (id in localIds) {
            val obj = allSceneObjects[id] ?: continue
            expandedIds.add(id)
            if (obj.parentId == 0) {
                // Unlinking a root prim unlinks all of its child prims
                allSceneObjects.values.filter { it.parentId == id }.forEach { expandedIds.add(it.localId) }
            } else if (!_state.value.editLinkedParts) {
                // Whole-linkset unlink when a child is selected
                val rootId = obj.parentId
                expandedIds.add(rootId)
                allSceneObjects.values.filter { it.parentId == rootId }.forEach { expandedIds.add(it.localId) }
            }
        }
        if (expandedIds.isEmpty()) return

        var unlinkedCount = 0
        for (id in expandedIds) {
            val obj = allSceneObjects[id] ?: continue
            if (obj.parentId != 0) {
                val world = resolveWorldSceneObject(id) ?: obj
                allSceneObjects[id] = obj.copy(
                    parentId = 0,
                    position = world.position,
                    rotation = world.rotation
                )
                unlinkedCount++
            }
        }

        if (_state.value.connection is ConnectionState.Connected) {
            lludpEngine.delinkObjects(expandedIds.toList())
        }
        syncSelectedObjectState()
        pushSceneSnapshot()
        showToast(if (unlinkedCount > 0) "Unlinked $unlinkedCount child prim(s)" else "Sent ObjectDelink")
    }

    override fun duplicateObject(localId: Int, offset: Vec3) {
        val raw = allSceneObjects[localId] ?: return
        val editParts = _state.value.editLinkedParts
        val rootId = if (!editParts && raw.parentId != 0 && allSceneObjects.containsKey(raw.parentId)) {
            raw.parentId
        } else {
            localId
        }
        val sourceRoot = allSceneObjects[rootId] ?: return

        if (_state.value.connection is ConnectionState.Connected) {
            lludpEngine.duplicateObjects(listOf(rootId), offset = offset)
            showToast("Duplicating ${sourceRoot.name}...")
            return
        }

        val sourceWorld = resolveWorldSceneObject(rootId) ?: sourceRoot
        val newRootId = allocateLocalPrimId()
        val dupRootPos = PrimTransformMath.clampWorldPosition(sourceWorld.position + offset)
        val dupRoot = sourceRoot.copy(
            localId = newRootId,
            uuid = UUID.randomUUID(),
            parentId = 0,
            name = "${sourceRoot.name} Copy",
            position = dupRootPos,
            rotation = sourceWorld.rotation
        )
        allSceneObjects[newRootId] = dupRoot

        if (!editParts && sourceRoot.parentId == 0) {
            val children = allSceneObjects.values.filter { it.parentId == rootId }
            for (child in children) {
                val newChildId = allocateLocalPrimId()
                allSceneObjects[newChildId] = child.copy(
                    localId = newChildId,
                    uuid = UUID.randomUUID(),
                    parentId = newRootId
                )
            }
        }

        _state.update { it.copy(selectedObject = dupRoot) }
        pushSceneSnapshot(flashLocalId = newRootId)
        showToast("Duplicated ${sourceRoot.name} (#$newRootId)")
    }

    override fun takeObjectToInventory(localId: Int) {
        val raw = allSceneObjects[localId] ?: return
        val rootId = if (!_state.value.editLinkedParts && raw.parentId != 0 && allSceneObjects.containsKey(raw.parentId)) {
            raw.parentId
        } else {
            localId
        }
        val target = allSceneObjects[rootId] ?: return
        val objectsFolderId = _state.value.inventoryEntries
            .firstOrNull { it.isFolder && it.name.contains("Object", ignoreCase = true) }?.id
            ?: _state.value.inventoryEntries.firstOrNull { it.isFolder }?.id
            ?: PrimBuildPackets.ZERO_UUID

        if (_state.value.connection is ConnectionState.Connected) {
            lludpEngine.deRezObjects(
                localIds = listOf(rootId),
                destination = PrimBuildPackets.DeRezDestination.TAKE_TO_AGENT_INVENTORY,
                destinationId = objectsFolderId
            )
        }

        val familyIds = buildSet {
            add(rootId)
            if (target.parentId == 0) {
                allSceneObjects.values.filter { it.parentId == rootId }.forEach { add(it.localId) }
            }
        }
        familyIds.forEach { allSceneObjects.remove(it) }

        val takenEntry = InventoryEntry(
            id = target.uuid,
            parentId = objectsFolderId,
            name = target.name,
            isFolder = false,
            assetType = 6
        )
        _state.update { s ->
            val nextInv = if (s.inventoryEntries.any { it.id == takenEntry.id }) {
                s.inventoryEntries
            } else {
                s.inventoryEntries + takenEntry
            }
            val nextSel = s.selectedObject?.takeIf { it.localId !in familyIds }
            s.copy(
                inventoryEntries = nextInv,
                selectedObject = nextSel,
                buildSelectionIds = s.buildSelectionIds.filterNot { it in familyIds }
            )
        }
        pushSceneSnapshot()
        showToast("Took ${target.name} to Inventory")
    }

    override fun deleteObjectToTrash(localId: Int) {
        val raw = allSceneObjects[localId] ?: return
        val rootId = if (!_state.value.editLinkedParts && raw.parentId != 0 && allSceneObjects.containsKey(raw.parentId)) {
            raw.parentId
        } else {
            localId
        }
        val target = allSceneObjects[rootId] ?: return
        val trashFolderId = _state.value.inventoryEntries
            .firstOrNull { it.isFolder && it.name.contains("Trash", ignoreCase = true) }?.id
            ?: PrimBuildPackets.ZERO_UUID

        if (_state.value.connection is ConnectionState.Connected) {
            lludpEngine.deRezObjects(
                localIds = listOf(rootId),
                destination = PrimBuildPackets.DeRezDestination.TRASH_FOLDER,
                destinationId = trashFolderId
            )
        }

        val familyIds = buildSet {
            add(rootId)
            if (target.parentId == 0) {
                allSceneObjects.values.filter { it.parentId == rootId }.forEach { add(it.localId) }
            }
        }
        familyIds.forEach { allSceneObjects.remove(it) }

        _state.update { s ->
            s.copy(
                selectedObject = s.selectedObject?.takeIf { it.localId !in familyIds },
                buildSelectionIds = s.buildSelectionIds.filterNot { it in familyIds }
            )
        }
        pushSceneSnapshot()
        showToast("Deleted ${target.name}")
    }

    override fun onAvatarSelected(agentId: UUID?) {
        _state.update { s ->
            s.copy(
                selectedAvatarId = agentId,
                activeFloater = if (agentId != null && !isWideScreen) null else s.activeFloater
            )
        }
        if (agentId != null && _state.value.connection is ConnectionState.Connected) {
            lludpEngine.requestAvatarProperties(agentId)
            assetManager.requestDisplayNames(listOf(agentId))
            lludpEngine.requestUuidNames(listOf(agentId))
            avatars[agentId]?.let { av ->
                av.profileImageId?.let { assetManager.requestTexture(it, highPriority = true) }
                listOfNotNull(
                    av.bakedHeadTextureId,
                    av.bakedUpperTextureId,
                    av.bakedLowerTextureId,
                    av.bakedEyesTextureId,
                    av.bakedHairTextureId
                ).forEach { assetManager.requestTexture(it, highPriority = true) }
            }
        }
        pushSceneSnapshot()
    }

    override fun requestAvatarRefresh(agentId: UUID) {
        val av = avatars[agentId] ?: return
        if (_state.value.connection is ConnectionState.Connected) {
            lludpEngine.requestAvatarProperties(agentId)
            assetManager.requestDisplayNames(listOf(agentId))
            lludpEngine.requestUuidNames(listOf(agentId))
            if (av.isSelf) lludpEngine.requestSelfWearables()

            val texIds = listOfNotNull(
                av.profileImageId,
                av.bakedHeadTextureId,
                av.bakedUpperTextureId,
                av.bakedLowerTextureId,
                av.bakedEyesTextureId,
                av.bakedHairTextureId
            )
            texIds.forEach {
                assetManager.retryFailedAsset(it)
                assetManager.requestTexture(it, highPriority = true)
            }
            val assembled = _state.value.sceneSnapshot.avatars.firstOrNull { it.agentId == agentId }?.attachments.orEmpty()
            assembled.forEach { att ->
                att.meshAssetId?.let {
                    assetManager.retryFailedAsset(it)
                    assetManager.requestMesh(it, highPriority = true)
                }
                att.defaultTextureId?.let {
                    assetManager.retryFailedAsset(it)
                    assetManager.requestTexture(it, highPriority = true)
                }
                att.faceTextures.values.forEach {
                    assetManager.retryFailedAsset(it)
                    assetManager.requestTexture(it, highPriority = true)
                }
            }
            showToast("Refreshing ${av.displayName}'s profile & appearance...")
        } else {
            showToast("${av.displayName} is synced locally")
        }
    }

    override fun getCachedTextureBitmap(textureId: UUID?): Bitmap? {
        return textureId?.let { assetManager.getCachedTexture(it) }
    }

    // --- Dual-Layer Avatar Attachment HUD Slot Controls ---

    override fun toggleHudSlotMinimized(slotId: Int) {
        updateSlotOverride(slotId) { it.copy(minimized = !it.minimized) }
    }

    override fun toggleHudSlotVisible(slotId: Int) {
        updateSlotOverride(slotId) { it.copy(visible = !it.visible) }
    }

    override fun updateHudSlotScale(slotId: Int, scale: Float) {
        updateSlotOverride(slotId) { it.copy(scale = scale.coerceIn(0.5f, 1.5f)) }
    }

    override fun nudgeHudSlot(slotId: Int, dx: Float, dy: Float) {
        updateSlotOverride(slotId) {
            it.copy(
                offsetX = (it.offsetX + dx).coerceIn(-0.4f, 0.4f),
                offsetY = (it.offsetY + dy).coerceIn(-0.4f, 0.4f)
            )
        }
    }

    override fun resetHudSlot(slotId: Int) {
        _state.update { s -> s.copy(hudSlotStates = s.hudSlotStates + (slotId to AvatarHudSlotState(slotId))) }
        pushSceneSnapshot()
    }

    override fun toggleHudEditMode() {
        _state.update { it.copy(hudEditMode = !it.hudEditMode) }
    }

    override fun toggleHudTouchCapture() {
        mutateDesign { it.copy(hudTouchCaptureEnabled = !it.hudTouchCaptureEnabled) }
    }

    private fun updateSlotOverride(slotId: Int, transform: (AvatarHudSlotState) -> AvatarHudSlotState) {
        _state.update { s ->
            val current = s.hudSlotStates[slotId] ?: AvatarHudSlotState(slotId)
            s.copy(hudSlotStates = s.hudSlotStates + (slotId to transform(current)))
        }
        pushSceneSnapshot()
    }

    // --- Floaters, Chat, IM, Map & Inventory ---

    override fun toggleFloater(tool: DockToolId?) {
        if (tool == DockToolId.INVENTORY && _state.value.activeFloater != DockToolId.INVENTORY && !rlvEngine.canShowInventory()) {
            showToast(RlvConstants.reasonForBehavior("showinv"))
            return
        }
        _state.update { s ->
            val next = if (tool == null || s.activeFloater == tool) null else tool
            s.copy(
                activeFloater = next,
                selectedAvatarId = if (next != null && !isWideScreen) null else s.selectedAvatarId
            )
        }
        pushSceneSnapshot()
    }

    override fun sendLocalChat(text: String, range: ChatRange) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return

        when (val outcome = rlvEngine.processOutgoingChat(trimmed, range.packetType.toInt())) {
            is RlvChatOutcome.Blocked -> {
                showToast(outcome.reason)
            }
            is RlvChatOutcome.RedirectToChannels -> {
                for (ch in outcome.channels) {
                    if (_state.value.connection is ConnectionState.Connected) {
                        lludpEngine.sendChat(outcome.text, outcome.chatType.toByte(), ch)
                    } else {
                        appendLocalChat(
                            ChatMessage(
                                speaker = "RLVa Redirect [ch $ch]",
                                text = outcome.text,
                                channel = ch,
                                isFromHud = true
                            )
                        )
                    }
                    viewModelScope.launch { cacheRepo.logChat(selfAvatarName, outcome.text, ch, currentRegionName()) }
                }
            }
            is RlvChatOutcome.SendOnChannel -> {
                if (_state.value.connection is ConnectionState.Connected) {
                    lludpEngine.sendChat(outcome.text, outcome.chatType.toByte(), outcome.channel)
                }
                appendLocalChat(
                    ChatMessage(
                        speaker = selfAvatarName,
                        text = "[ch ${outcome.channel}] ${outcome.text}",
                        channel = outcome.channel
                    )
                )
                viewModelScope.launch { cacheRepo.logChat(selfAvatarName, outcome.text, outcome.channel, currentRegionName()) }
            }
            is RlvChatOutcome.SendPublic -> {
                if (_state.value.connection is ConnectionState.Connected) {
                    lludpEngine.sendChat(outcome.text, outcome.chatType.toByte(), 0)
                }
                val effectiveLabel = when (outcome.chatType) {
                    RlvConstants.CHAT_TYPE_WHISPER -> ChatRange.WHISPER.label
                    RlvConstants.CHAT_TYPE_SHOUT -> ChatRange.SHOUT.label
                    else -> ChatRange.SAY.label
                }
                val prefix = if (outcome.chatType != RlvConstants.CHAT_TYPE_NORMAL) "($effectiveLabel) " else ""
                appendLocalChat(ChatMessage(speaker = selfAvatarName, text = "$prefix${outcome.text}", channel = 0))
                viewModelScope.launch { cacheRepo.logChat(selfAvatarName, outcome.text, 0, currentRegionName()) }
            }
        }
        val emote = ChatEmoteFormatter.analyze(body)
        val wireBody = if (emote.isEmote) emote.wireMessage else body
        if (_state.value.connection is ConnectionState.Connected) {
            lludpEngine.sendChat(wireBody, range.packetType, channel)
        }
        val localText = when {
            emote.isEmote -> wireBody
            channel != 0 -> "[ch $channel] $body"
            range != ChatRange.SAY -> "(${range.label}) $body"
            else -> body
        }
        appendLocalChat(
            ChatMessage(
                speaker = selfAvatarName,
                text = localText,
                channel = channel,
                isEmote = emote.isEmote,
                sourceAgentId = selfAgentId
            )
        )
        viewModelScope.launch { cacheRepo.logChat(selfAvatarName, wireBody, channel, currentRegionName()) }
    }

    override fun openImWith(agentId: UUID, name: String) {
        if (!rlvEngine.canSendIm(agentId)) {
            showToast(RlvConstants.reasonForBehavior("sendim"))
            return
        }
        val displayName = if (!rlvEngine.canShowNames()) RlvConstants.REDACTED_TEXT else name
        val existing = _state.value.imConversations.firstOrNull { it.peerAgentId == agentId }
        val sessionId = existing?.sessionId ?: SocialProtocolPackets.computeDirectImSessionId(selfAgentId, agentId)
        val resolvedName = name.ifBlank { knownNames[agentId] ?: "Resident ${agentId.toString().take(8)}" }
        if (existing == null) {
            _state.update { s ->
                s.copy(
                    imConversations = s.imConversations + ImConversation(sessionId, agentId, resolvedName),
                    activeImSessionId = sessionId,
                    activeGroupSessionId = null,
                    activeFloater = DockToolId.CHAT
                )
            }
        } else {
            _state.update { s ->
                s.copy(
                    activeImSessionId = sessionId,
                    activeGroupSessionId = null,
                    imConversations = s.imConversations.map {
                        if (it.sessionId == sessionId) it.copy(unreadCount = 0) else it
                    },
                    activeFloater = DockToolId.CHAT
                )
            }
        }
        pushSceneSnapshot()
    }

    override fun selectImSession(sessionId: UUID?) {
        _state.update { s ->
            s.copy(
                activeImSessionId = sessionId,
                activeGroupSessionId = if (sessionId != null) null else null,
                imConversations = s.imConversations.map {
                    if (it.sessionId == sessionId) it.copy(unreadCount = 0) else it
                }
            )
        }
    }

    override fun onImDraftChanged(sessionId: UUID, draftText: String) {
        val convo = _state.value.imConversations.firstOrNull { it.sessionId == sessionId } ?: return
        val hasText = draftText.isNotBlank()
        if (!hasText) {
            stopOutboundTyping(convo.sessionId, convo.peerAgentId)
            return
        }
        if (activeOutboundTypingSessions.add(convo.sessionId)) {
            if (_state.value.connection is ConnectionState.Connected) {
                lludpEngine.sendTypingIndicator(convo.peerAgentId, convo.sessionId, selfAvatarName, isTyping = true)
            }
        }
        outboundTypingJobs[convo.sessionId]?.cancel()
        outboundTypingJobs[convo.sessionId] = viewModelScope.launch {
            delay(5000L)
            stopOutboundTyping(convo.sessionId, convo.peerAgentId)
        }
    }

    override fun sendInstantMessage(sessionId: UUID, text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        val convo = _state.value.imConversations.firstOrNull { it.sessionId == sessionId } ?: return
        if (!rlvEngine.canSendIm(convo.peerAgentId)) {
            showToast(RlvConstants.reasonForBehavior("sendim"))
            return
        }
        stopOutboundTyping(convo.sessionId, convo.peerAgentId)
        val emote = ChatEmoteFormatter.analyze(trimmed)
        val wireText = if (emote.isEmote) emote.wireMessage else trimmed
        if (_state.value.connection is ConnectionState.Connected) {
            lludpEngine.sendInstantMessage(convo.peerAgentId, sessionId, selfAvatarName, wireText)
        }
        appendImMessage(
            sessionId = sessionId,
            peerId = convo.peerAgentId,
            peerName = convo.peerName,
            speaker = selfAvatarName,
            text = wireText,
            sourceAgentId = selfAgentId
        )
    }

    override fun selectGroupChatSession(sessionId: UUID?) {
        val target = sessionId?.let { id -> _state.value.groupChats.firstOrNull { it.sessionId == id } }
        _state.update { s ->
            s.copy(
                activeGroupSessionId = sessionId,
                activeImSessionId = null,
                groupChats = s.groupChats.map { g ->
                    if (g.sessionId == sessionId) g.copy(unreadCount = 0) else g
                }
            )
        }
        if (target != null && (!target.isJoined || target.isPendingInvite)) {
            joinGroupChatSession(target.sessionId)
        } else if (target != null && _state.value.connection is ConnectionState.Connected && startedGroupSessions.add(target.sessionId)) {
            viewModelScope.launch {
                capabilityManager.startGroupChatSession(target.sessionId)
                lludpEngine.sendGroupSessionStart(target.sessionId, selfAvatarName)
            }
        }
    }

    override fun joinGroupChatSession(sessionId: UUID) {
        val existing = _state.value.groupChats.firstOrNull { it.sessionId == sessionId }
        val wasInvite = existing?.isPendingInvite == true
        _state.update { s ->
            val updated = if (existing != null) {
                s.groupChats.map { g ->
                    if (g.sessionId == sessionId) g.copy(isJoined = true, isPendingInvite = false, unreadCount = 0) else g
                }
            } else {
                s.groupChats + GroupChatSession(sessionId = sessionId, groupName = "Group Chat", isJoined = true)
            }
            s.copy(
                groupChats = updated,
                activeGroupSessionId = sessionId,
                activeImSessionId = null,
                activeFloater = DockToolId.CHAT
            )
        }
        startedGroupSessions.add(sessionId)
        if (_state.value.connection is ConnectionState.Connected) {
            viewModelScope.launch {
                val ok = if (wasInvite) {
                    capabilityManager.acceptGroupChatInvitation(sessionId)
                } else {
                    capabilityManager.startGroupChatSession(sessionId)
                }
                if (!ok) {
                    lludpEngine.sendGroupSessionStart(sessionId, selfAvatarName)
                }
            }
        }
        showToast("Joined ${existing?.groupName ?: "Group Chat"}")
    }

    override fun sendGroupChatMessage(sessionId: UUID, text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        val group = _state.value.groupChats.firstOrNull { it.sessionId == sessionId } ?: return
        val emote = ChatEmoteFormatter.analyze(trimmed)
        val wireText = if (emote.isEmote) emote.wireMessage else trimmed

        if (_state.value.connection is ConnectionState.Connected) {
            if (startedGroupSessions.add(sessionId)) {
                viewModelScope.launch {
                    capabilityManager.startGroupChatSession(sessionId)
                    lludpEngine.sendGroupSessionStart(sessionId, selfAvatarName)
                    lludpEngine.sendGroupChat(sessionId, selfAvatarName, wireText)
                }
            } else {
                lludpEngine.sendGroupChat(sessionId, selfAvatarName, wireText)
            }
        }
        val msg = ChatMessage(
            speaker = selfAvatarName,
            text = wireText,
            isEmote = emote.isEmote,
            sourceAgentId = selfAgentId
        )
        _state.update { s ->
            s.copy(
                groupChats = s.groupChats.map { g ->
                    if (g.sessionId == group.sessionId) {
                        g.copy(
                            isJoined = true,
                            isPendingInvite = false,
                            messages = (g.messages + msg).takeLast(120),
                            unreadCount = 0
                        )
                    } else g
                }
            )
        }
    }

    override fun offerTeleport(targetAgentId: UUID, targetName: String, message: String) {
        if (targetAgentId == selfAgentId) return
        val resolvedName = targetName.ifBlank { knownNames[targetAgentId] ?: "Resident" }
        val lureMessage = message.trim().ifBlank { "Join me in ${currentRegionName()}!" }
        if (_state.value.connection is ConnectionState.Connected) {
            lludpEngine.sendStartLure(targetAgentId, lureMessage)
        }
        appendLocalChat(
            ChatMessage(
                speaker = "Teleport",
                text = "Offered teleport to $resolvedName (\"$lureMessage\")",
                isSystem = true
            )
        )
        showToast("Teleport offer sent to $resolvedName")
    }

    override fun acceptTeleportOffer() {
        val offer = _state.value.incomingTeleportOffer ?: return
        _state.update { it.copy(incomingTeleportOffer = null) }
        if (_state.value.connection is ConnectionState.Connected) {
            if (offer.isTeleportRequest) {
                lludpEngine.sendStartLure(offer.fromAgentId, "Accepting teleport request to ${currentRegionName()}")
                showToast("Sent teleport lure to ${offer.fromName}")
            } else {
                lludpEngine.sendTeleportLureRequest(offer.lureId)
                showToast("Teleporting to ${offer.fromName}...")
            }
        } else {
            val peerPos = avatars[offer.fromAgentId]?.position
            if (peerPos != null && !offer.isTeleportRequest) {
                teleportToRegion(currentRegionName(), peerPos.x.toInt(), peerPos.y.toInt(), peerPos.z.toInt())
            } else {
                showToast("Accepted teleport from ${offer.fromName}")
            }
        }
    }

    override fun declineTeleportOffer() {
        val offer = _state.value.incomingTeleportOffer ?: return
        _state.update { it.copy(incomingTeleportOffer = null) }
        showToast("Declined teleport from ${offer.fromName}")
    }

    override fun offerFriendship(targetAgentId: UUID, targetName: String, message: String) {
        if (targetAgentId == selfAgentId) return
        val resolvedName = targetName.ifBlank { knownNames[targetAgentId] ?: "Resident" }
        if (_state.value.friends.any { it.agentId == targetAgentId }) {
            showToast("$resolvedName is already in your Friends list")
            return
        }
        val offerMessage = message.trim().ifBlank { "Would you like to be friends in Second Life?" }
        if (_state.value.connection is ConnectionState.Connected) {
            lludpEngine.sendFriendshipOffer(targetAgentId, selfAvatarName, offerMessage)
            showToast("Friendship offer sent to $resolvedName")
        } else {
            upsertFriend(targetAgentId, resolvedName, isOnline = true)
            showToast("Added $resolvedName to Friends")
        }
        appendLocalChat(
            ChatMessage(
                speaker = "Friends",
                text = "Sent friendship offer to $resolvedName",
                isSystem = true
            )
        )
    }

    internal enum class FriendshipResponseTransport {
        HTTP_CAPABILITY,
        UDP_FALLBACK
    }

    internal fun attachConnectedSessionForTesting(
        session: LoginSessionResponse,
        gridName: String = "Test Grid",
        callingCardFolder: UUID = UUID(0L, 0L)
    ) {
        selfAgentId = session.agentId
        selfAvatarName = "${session.firstName} ${session.lastName}".trim().ifBlank { "Resident" }
        callingCardFolderId = callingCardFolder
        lludpEngine.connect(session)
        _state.update { s ->
            s.copy(
                connection = ConnectionState.Connected(
                    gridName = gridName,
                    regionName = session.homeRegionName.ifBlank { "Test Region" },
                    avatarName = selfAvatarName,
                    agentId = session.agentId,
                    simIp = session.simIp,
                    simPort = session.simPort
                )
            )
        }
    }

    internal suspend fun respondToFriendshipOffer(
        accept: Boolean,
        transactionId: UUID,
        fromAgentId: UUID,
        callingCardFolderId: UUID = this.callingCardFolderId
    ): FriendshipResponseTransport {
        if (accept) {
            if (capabilityManager.getCapabilityUrl("AcceptFriendship") != null) {
                val handledByCap = capabilityManager.acceptFriendship(
                    transactionId = transactionId,
                    fromAgentId = fromAgentId,
                    callingCardFolderId = callingCardFolderId,
                    agentName = selfAvatarName
                )
                if (handledByCap) {
                    return FriendshipResponseTransport.HTTP_CAPABILITY
                }
            }
            lludpEngine.sendAcceptFriendship(transactionId, callingCardFolderId)
            return FriendshipResponseTransport.UDP_FALLBACK
        } else {
            if (capabilityManager.getCapabilityUrl("DeclineFriendship") != null) {
                val handledByCap = capabilityManager.declineFriendship(
                    transactionId = transactionId,
                    fromAgentId = fromAgentId
                )
                if (handledByCap) {
                    return FriendshipResponseTransport.HTTP_CAPABILITY
                }
            }
            lludpEngine.sendDeclineFriendship(transactionId)
            return FriendshipResponseTransport.UDP_FALLBACK
        }
    }

    override fun acceptFriendshipOffer() {
        val offer = _state.value.incomingFriendshipOffer ?: return
        _state.update { it.copy(incomingFriendshipOffer = null) }
        if (_state.value.connection is ConnectionState.Connected) {
            val folderId = callingCardFolderId
            viewModelScope.launch {
                respondToFriendshipOffer(
                    accept = true,
                    transactionId = offer.sessionId,
                    fromAgentId = offer.fromAgentId,
                    callingCardFolderId = folderId
                )
            }
        }
        upsertFriend(offer.fromAgentId, offer.fromName, isOnline = true)
        appendLocalChat(
            ChatMessage(
                speaker = "Friends",
                text = "You and ${offer.fromName} are now friends.",
                isSystem = true
            )
        )
        showToast("You and ${offer.fromName} are now friends")
    }

    override fun declineFriendshipOffer() {
        val offer = _state.value.incomingFriendshipOffer ?: return
        _state.update { it.copy(incomingFriendshipOffer = null) }
        if (_state.value.connection is ConnectionState.Connected) {
            viewModelScope.launch {
                respondToFriendshipOffer(
                    accept = false,
                    transactionId = offer.sessionId,
                    fromAgentId = offer.fromAgentId,
                    callingCardFolderId = callingCardFolderId
                )
            }
        }
        showToast("Declined friendship offer from ${offer.fromName}")
    }

    override fun toggleMuteAvatar(agentId: UUID, avatarName: String) {
        if (agentId == selfAgentId) return
        val resolvedName = avatarName.ifBlank { knownNames[agentId] ?: "Resident" }
        val wasMuted = agentId in _state.value.mutedAgentIds
        _state.update { s ->
            val nextMuted = if (wasMuted) s.mutedAgentIds - agentId else s.mutedAgentIds + agentId
            s.copy(
                mutedAgentIds = nextMuted,
                incomingTeleportOffer = s.incomingTeleportOffer?.takeUnless { !wasMuted && it.fromAgentId == agentId },
                incomingFriendshipOffer = s.incomingFriendshipOffer?.takeUnless { !wasMuted && it.fromAgentId == agentId },
                imConversations = s.imConversations.map { c ->
                    if (!wasMuted && c.peerAgentId == agentId) c.copy(isPeerTyping = false) else c
                }
            )
        }
        showToast(if (wasMuted) "Unmuted $resolvedName" else "Muted $resolvedName")
    }

    private fun scheduleTeleportWatchdog(destinationLabel: String) {
        pendingTeleportTimeoutJob?.cancel()
        pendingTeleportTimeoutJob = viewModelScope.launch {
            delay(20000L)
            if (_state.value.isTeleporting) {
                failTeleport("Teleport to $destinationLabel timed out waiting for simulator response.")
            }
        }
    }

    private fun failTeleport(reason: String) {
        pendingRegionTeleport = null
        pendingTeleportTimeoutJob?.cancel()
        val msg = reason.trim().ifBlank { "Teleport failed." }
        _state.update {
            it.copy(
                isTeleporting = false,
                teleportStatusMessage = null
            )
        }
        appendLocalChat(ChatMessage(speaker = "Teleport", text = "Teleport failed: $msg", isSystem = true))
        showToast("Teleport failed: $msg")
    }

    private fun performSimulatorHandoff(
        simIp: String,
        simPort: Int,
        seedCap: String,
        regionHandle: Long,
        isTeleport: Boolean,
        newPosition: Vec3?,
        newLookAt: Vec3?
    ) {
        pendingRegionTeleport = null
        pendingTeleportTimeoutJob?.cancel()
        handoffJob?.cancel()

        val promotedNeighbor = if (regionHandle != 0L) neighborSimulators.remove(regionHandle) else null
        val effectiveSimIp = simIp.ifBlank { promotedNeighbor?.simIp.orEmpty() }
        val effectiveSimPort = if (simPort in 1..65535) simPort else (promotedNeighbor?.simPort ?: simPort)

        // Immediately clear stale departing-region capability URLs and SimulatorFeatures before re-seeding
        capabilityManager.clearRegionCapabilities()
        assetManager.configureCapabilities(emptyMap())

        if (regionHandle != 0L) {
            lastRegionGridX = LludpPackets.regionHandleToGridX(regionHandle)
            lastRegionGridY = LludpPackets.regionHandleToGridY(regionHandle)
        }

        val cachedTile = _state.value.mapRegions.lastOrNull {
            it.gridX == lastRegionGridX && it.gridY == lastRegionGridY
        }

        val selfAv = avatars[selfAgentId]
        val resolvedYaw = if (newLookAt != null && hypot(newLookAt.x, newLookAt.y) > 1e-3f) {
            atan2(newLookAt.y, newLookAt.x)
        } else {
            selfAv?.yaw ?: 0f
        }
        val resolvedPos = newPosition ?: selfAv?.position ?: _state.value.avatarPosition

        // Clear region-scoped prims, localId overrides, and non-self avatars from departing simulator
        allSceneObjects.clear()
        capsAttachmentOverridesByLocalId.clear()
        requestedProfiles.clear()
        avatars.clear()
        if (selfAv != null) {
            avatars[selfAgentId] = selfAv.copy(
                position = resolvedPos,
                yaw = resolvedYaw,
                isSitting = if (isTeleport) false else selfAv.isSitting
            )
        }
        if (isTeleport) {
            terrain = TerrainGrid(gridSize = 65, waterHeight = terrain.waterHeight)
            hasServerSelfPosition = false
            verticalVelocityZ = 0f
            renderer.focusOverride = null
            renderer.resetOrbitView(alignYaw = resolvedYaw)
        } else if (newPosition != null) {
            lludpEngine.avatarPos = newPosition
            lludpEngine.avatarYaw = resolvedYaw
            hasServerSelfPosition = true
            lastServerSelfZ = newPosition.z
        }

        lludpEngine.switchSimulator(
            newSimIp = effectiveSimIp,
            newSimPort = effectiveSimPort,
            newSeedCapability = seedCap,
            newRegionHandle = regionHandle
        )

        _state.update { s ->
            val conn = s.connection
            val updatedConn = if (conn is ConnectionState.Connected) {
                conn.copy(
                    simIp = effectiveSimIp,
                    simPort = effectiveSimPort,
                    regionName = cachedTile?.name ?: conn.regionName
                )
            } else conn
            s.copy(
                connection = updatedConn,
                avatarPosition = resolvedPos,
                simulatorFeatures = null,
                neighborSimulators = neighborSimulators.toMap(),
                isSitting = if (isTeleport) false else s.isSitting,
                selectedObject = null,
                selectedAvatarId = null,
                nearbyAvatars = emptyList(),
                projectedNametags = emptyList(),
                isTeleporting = isTeleport,
                teleportStatusMessage = if (isTeleport) "Connecting to ${cachedTile?.name ?: "$effectiveSimIp:$effectiveSimPort"}..." else null,
                connectionHealth = s.connectionHealth.copy(
                    lludpStatus = LayerHealthStatus.CONNECTING,
                    lludpDetail = "Handshaking $effectiveSimIp:$effectiveSimPort...",
                    capsStatus = if (seedCap.isNotBlank()) LayerHealthStatus.CONNECTING else LayerHealthStatus.DEGRADED,
                    capsDetail = if (seedCap.isNotBlank()) "Negotiating destination CAPS..." else "No destination Seed CAPS"
                )
            )
        }
        pushSceneSnapshot()

        handoffJob = viewModelScope.launch {
            if (seedCap.isNotBlank()) {
                val capsRes = capabilityManager.requestSeedCapabilities(seedCap)
                assetManager.configureCapabilities(capsRes.capabilities)
                capsRes.diagnostics.forEach { appendDiagnostic(it) }
                if (capsRes.capabilities.containsKey("SimulatorFeatures")) {
                    launch { capabilityManager.fetchSimulatorFeatures() }
                }
                if (capsRes.capabilities.containsKey("AttachmentResources")) {
                    launch { capabilityManager.fetchAttachmentResources() }
                }
            } else {
                capabilityManager.shutdown()
                assetManager.configureCapabilities(emptyMap())
            }

            val destName = (_state.value.connection as? ConnectionState.Connected)?.regionName ?: "$effectiveSimIp:$effectiveSimPort"
            _state.update { s ->
                s.copy(
                    isTeleporting = false,
                    teleportStatusMessage = null
                )
            }
            val actionVerb = if (isTeleport) "Arrived at" else "Crossed into"
            appendLocalChat(
                ChatMessage(
                    speaker = "Region Handoff",
                    text = "$actionVerb $destName ($effectiveSimIp:$effectiveSimPort)",
                    isSystem = true
                )
            )
            showToast("$actionVerb $destName")
            refreshNearbyRadar()
            pushSceneSnapshot()
        }
    }

    override fun openSlurl(slurl: String) {
        val parsed = SlurlParser.parse(slurl)
        if (parsed == null) {
            showToast("Invalid SLURL: ${slurl.take(48)}")
            return
        }
        _state.update { s ->
            s.copy(
                mapTargetRegion = parsed.regionName,
                mapTargetX = parsed.x,
                mapTargetY = parsed.y,
                mapTargetZ = parsed.z,
                mapTargetRevision = s.mapTargetRevision + 1
            )
        }
        val conn = _state.value.connection
        if (conn is ConnectionState.Connected || conn is ConnectionState.LocalSandbox) {
            teleportToRegion(parsed.regionName, parsed.x, parsed.y, parsed.z)
        } else {
            showToast("SLURL ready: ${parsed.regionName} <${parsed.x}, ${parsed.y}, ${parsed.z}>")
        }
    }

    override fun searchMapRegions(query: String) {
        val trimmed = query.trim()
        val conn = _state.value.connection

        if (SlurlParser.isPotentialSlurl(trimmed)) {
            val parsed = SlurlParser.parse(trimmed)
            if (parsed == null) {
                showToast("Invalid SLURL format")
                return
            }
            _state.update { s ->
                s.copy(
                    mapTargetRegion = parsed.regionName,
                    mapTargetX = parsed.x,
                    mapTargetY = parsed.y,
                    mapTargetZ = parsed.z,
                    mapTargetRevision = s.mapTargetRevision + 1
                )
            }
            if (conn is ConnectionState.Connected) {
                lludpEngine.requestMapName(parsed.regionName)
                showToast("SLURL target: ${parsed.regionName} <${parsed.x}, ${parsed.y}, ${parsed.z}>")
            } else {
                val matching = sandboxMapRegions.filter { it.name.contains(parsed.regionName, ignoreCase = true) }
                val nextTiles = matching.ifEmpty {
                    listOf(MapRegionTile(1000, 1000, parsed.regionName, "PG", 1)) + sandboxMapRegions
                }
                _state.update { it.copy(mapRegions = nextTiles) }
                showToast("SLURL target: ${parsed.regionName} <${parsed.x}, ${parsed.y}, ${parsed.z}>")
            }
            return
        }

        if (conn is ConnectionState.Connected) {
            if (trimmed.isBlank()) {
                lludpEngine.requestMapBlocks(lastRegionGridX, lastRegionGridY)
                showToast("Refreshing nearby map regions...")
            } else {
                lludpEngine.requestMapName(trimmed)
                showToast("Searching world map for \"$trimmed\"...")
            }
        } else {
            val filtered = if (trimmed.isBlank()) {
                sandboxMapRegions
            } else {
                sandboxMapRegions.filter { it.name.contains(trimmed, ignoreCase = true) }
            }
            _state.update { it.copy(mapRegions = filtered) }
            showToast(
                if (trimmed.isBlank()) "Showing all local sandbox regions"
                else "Found ${filtered.size} sandbox region(s) matching \"$trimmed\""
            )
        }
    }

    override fun teleportToRegion(regionName: String, x: Int, y: Int, z: Int) {
        if (!rlvEngine.canTeleportLocation()) {
            showToast(RlvConstants.reasonForBehavior("tploc"))
            return
        }
        performTeleportInternal(regionName, x, y, z)
    }

    override fun teleportToLandmark(regionName: String, x: Int, y: Int, z: Int) {
        if (!rlvEngine.canTeleportLandmark()) {
            showToast(RlvConstants.reasonForBehavior("tplm"))
            return
        }
        performTeleportInternal(regionName, x, y, z)
    }

    private fun performTeleportInternal(regionName: String, x: Int, y: Int, z: Int) {
        val self = avatars[selfAgentId]
        if (self != null && self.isSitting && !rlvEngine.canUnsit()) {
            showToast(RlvConstants.reasonForBehavior("unsit"))
            return
        }
        val clampedX = x.coerceIn(4, 252).toFloat()
        val clampedY = y.coerceIn(4, 252).toFloat()
        val clampedZ = z.coerceIn(18, 240).toFloat()
        if (_state.value.connection is ConnectionState.Connected) {
            val handle = (1000L shl 32) or 1000L
            lludpEngine.sendTeleportLocation(handle, Vec3(clampedX, clampedY, clampedZ))
            showToast("Teleporting to $regionName <$x, $y, $z>...")
        } else {
            val av = self ?: return
            val ground = terrain.sampleWorldHeight(clampedX, clampedY) + av.heightMeters * 0.50f
            val targetZ = clampedZ.coerceAtLeast(ground)
            avatars[selfAgentId] = av.copy(
                position = Vec3(clampedX, clampedY, targetZ),
                isFlying = targetZ > ground + 1f,
                isSitting = false
            )
            _state.update {
                it.copy(
                    avatarPosition = Vec3(clampedX, clampedY, targetZ),
                    isSitting = false,
                    sittingOnObjectId = null,
                    parcelName = regionName.ifBlank { it.parcelName }
        val slurlOverride = if (SlurlParser.isPotentialSlurl(regionName)) SlurlParser.parse(regionName) else null
        val targetRegion = (slurlOverride?.regionName ?: regionName).trim().ifBlank { currentRegionName() }
        val effX = slurlOverride?.x ?: x
        val effY = slurlOverride?.y ?: y
        val effZ = slurlOverride?.z ?: z
        val clampedX = effX.coerceIn(0, 256).toFloat()
        val clampedY = effY.coerceIn(0, 256).toFloat()
        val clampedZ = effZ.coerceIn(0, 4096).toFloat()
        val targetVec = Vec3(clampedX, clampedY, clampedZ)
        val conn = _state.value.connection
        if (conn is ConnectionState.Connected) {
            pendingTeleportTimeoutJob?.cancel()
            val knownTile = _state.value.mapRegions.lastOrNull {
                it.name.equals(targetRegion, ignoreCase = true)
            when {
                knownTile != null -> {
                    pendingRegionTeleport = null
                    val handle = LludpPackets.toRegionHandle(knownTile.gridX, knownTile.gridY)
                            isTeleporting = true,
                            teleportStatusMessage = "Teleporting to ${knownTile.name} <${clampedX.toInt()}, ${clampedY.toInt()}, ${clampedZ.toInt()}>..."
                    lludpEngine.sendTeleportLocation(handle, targetVec)
                    scheduleTeleportWatchdog(knownTile.name)
                    showToast("Teleporting to ${knownTile.name} <${clampedX.toInt()}, ${clampedY.toInt()}, ${clampedZ.toInt()}>...")
                targetRegion.equals(conn.regionName, ignoreCase = true) -> {
                    val handle = LludpPackets.toRegionHandle(lastRegionGridX, lastRegionGridY)
                            teleportStatusMessage = "Teleporting within $targetRegion <${clampedX.toInt()}, ${clampedY.toInt()}, ${clampedZ.toInt()}>..."
                    scheduleTeleportWatchdog(targetRegion)
                    showToast("Teleporting to $targetRegion <${clampedX.toInt()}, ${clampedY.toInt()}, ${clampedZ.toInt()}>...")
                else -> {
                    pendingRegionTeleport = PendingRegionTeleport(targetRegion, targetVec)
                            teleportStatusMessage = "Resolving region \"$targetRegion\" on world map..."
                    lludpEngine.requestMapName(targetRegion)
                    pendingTeleportTimeoutJob = viewModelScope.launch {
                        delay(8000L)
                        val stillPending = pendingRegionTeleport
                        if (stillPending != null && stillPending.targetRegionName.equals(targetRegion, ignoreCase = true)) {
                            failTeleport("Could not resolve region \"$targetRegion\" on the world map.")
                    showToast("Resolving region \"$targetRegion\"...")
            val self = avatars[selfAgentId] ?: return
            val safeX = clampedX.coerceIn(4f, 252f)
            val safeY = clampedY.coerceIn(4f, 252f)
            val ground = terrain.sampleWorldHeight(safeX, safeY) + self.heightMeters * 0.50f
            val targetZ = clampedZ.coerceIn(ground, 512f)
            val nextPos = Vec3(safeX, safeY, targetZ)
            avatars[selfAgentId] = self.copy(position = nextPos, isFlying = targetZ > ground + 1f, isSitting = false)
            renderer.focusOverride = null
            renderer.resetOrbitView(alignYaw = self.yaw)
            _state.update { s ->
                val updatedConn = (s.connection as? ConnectionState.LocalSandbox)?.copy(
                    regionName = targetRegion.ifBlank { s.connection.regionName }
                ) ?: s.connection
                s.copy(
                    connection = updatedConn,
                    avatarPosition = nextPos,
                    parcelName = targetRegion.ifBlank { s.parcelName },
                    isTeleporting = false,
                    teleportStatusMessage = null
                )
            }
            pushSceneSnapshot()
            showToast("Teleported to $targetRegion <${safeX.toInt()}, ${safeY.toInt()}, ${targetZ.toInt()}>")
        }
    }

    override fun teleportHome() {
        val conn = _state.value.connection
        if (conn is ConnectionState.Connected) {
            pendingRegionTeleport = null
            pendingTeleportTimeoutJob?.cancel()
            _state.update {
                it.copy(
                    isTeleporting = true,
                    teleportStatusMessage = "Teleporting Home..."
                )
            }
            lludpEngine.sendTeleportHome()
            scheduleTeleportWatchdog("Home")
            showToast("Teleporting Home...")
        } else {
            teleportToRegion("Linkpoint Archipelago", 128, 124, 26)
        }
    }

    override fun teleportToLandmark(itemOrAssetId: UUID, name: String) {
        val entry = _state.value.inventoryEntries.firstOrNull {
            it.id == itemOrAssetId || it.assetId == itemOrAssetId
        }
        val landmarkAssetId = entry?.assetId ?: itemOrAssetId
        val label = name.trim().ifBlank { entry?.name ?: "Landmark" }

        val conn = _state.value.connection
        if (conn is ConnectionState.Connected) {
            pendingRegionTeleport = null
            pendingTeleportTimeoutJob?.cancel()
            _state.update {
                it.copy(
                    isTeleporting = true,
                    teleportStatusMessage = "Teleporting to $label..."
                )
            }
            lludpEngine.sendTeleportLandmark(landmarkAssetId)
            scheduleTeleportWatchdog(label)
            showToast("Teleporting to $label...")
        } else {
            val (lx, ly, lz) = if (label.contains("Spire", ignoreCase = true)) {
                Triple(148, 152, 34)
            } else {
                Triple(128, 124, 26)
            }
            teleportToRegion(label, lx, ly, lz)
        }
    }

    override fun saveCurrentLandmark(name: String) {
        val pos = _state.value.avatarPosition
        val entity = LandmarkCacheEntity(
            landmarkId = UUID.randomUUID().toString(),
            name = name.trim().ifBlank { "${currentRegionName()} Bookmark" },
            regionName = currentRegionName(),
            gridId = _state.value.selectedGridId,
            x = pos.x.toInt(),
            y = pos.y.toInt(),
            z = pos.z.toInt()
        )
        viewModelScope.launch {
            cacheRepo.saveLandmark(entity)
            showToast("Saved landmark: ${entity.name}")
        }
    }

    override fun deleteLandmark(landmarkId: String) {
        viewModelScope.launch { cacheRepo.deleteLandmark(landmarkId) }
    }

    override fun isAis3CofActive(): Boolean =
        capabilityManager.hasAis3Support() && currentCofFolderId != null

    override fun syncCurrentOutfitFolder() {
        if (!capabilityManager.hasAis3Support()) return
        viewModelScope.launch {
            val fetched = capabilityManager.fetchCofLinks(currentCofFolderId)
            if (fetched.isNotEmpty()) {
                val resolvedCofFolder = fetched.folders.firstOrNull { it.isCurrentOutfitFolder }
                    ?: fetched.folders.firstOrNull()
                if (resolvedCofFolder != null && currentCofFolderId == null) {
                    currentCofFolderId = resolvedCofFolder.folderId
                }
                fetched.links.forEach { link ->
                    cofLinksByTargetItemId[link.linkedId] = link.linkItemId
                }
                val nextVer = currentCofFolderId?.let { fetched.categoryVersions[it] } ?: resolvedCofFolder?.version
                _state.update { s ->
                    s.copy(
                        currentOutfitFolderId = currentCofFolderId ?: s.currentOutfitFolderId,
                        cofVersion = nextVer ?: s.cofVersion
                    )
                }
            }
        }
    }

    override fun toggleInventoryFolder(folderId: UUID) {
        if (!rlvEngine.canShowInventory()) {
            showToast(RlvConstants.reasonForBehavior("showinv"))
            return
        }
        val currentlyExpanded = folderId in _state.value.expandedFolderIds
        _state.update { s ->
            val next = if (currentlyExpanded) s.expandedFolderIds - folderId else s.expandedFolderIds + folderId
            s.copy(expandedFolderIds = next)
        }
        if (!currentlyExpanded && _state.value.connection is ConnectionState.Connected) {
            viewModelScope.launch {
                val fetched = capabilityManager.fetchFolderContents(folderId, selfAgentId)
                if (fetched.isNotEmpty()) {
                    if (folderId == currentCofFolderId) {
                        fetched.links.forEach { link ->
                            cofLinksByTargetItemId[link.linkedId] = link.linkItemId
                        }
                    }
                    _state.update { s ->
                        val existingIds = s.inventoryEntries.map { it.id }.toSet()
                        val newNodes = fetched.filterNot { it.itemId in existingIds }.map {
                            InventoryEntry(
                                id = it.itemId,
                                parentId = it.parentId,
                                name = it.name,
                                isFolder = false,
                                assetType = it.assetType,
                                assetId = it.assetId,
                                inventoryType = it.inventoryType
                        val newFolders = fetched.folders.filterNot { it.folderId in existingIds }.map { folder ->
                            if (folder.isCurrentOutfitFolder && currentCofFolderId == null) {
                                currentCofFolderId = folder.folderId
                            }
                                id = folder.folderId,
                                parentId = folder.parentId,
                                name = folder.name,
                                isFolder = true,
                                assetType = folder.typeDefault,
                                folderType = folder.typeDefault
                            )
                        }
                        val wornItemIds = wornWearablesByType.values.toSet() + cofLinksByTargetItemId.keys
                        val newItems = fetched.items.filterNot { it.itemId in existingIds }.map { item ->
                            val wType = item.wearableType
                            InventoryEntry(
                                id = item.itemId,
                                parentId = item.parentId,
                                name = item.name,
                                isFolder = false,
                                assetType = item.assetType,
                                isWorn = item.itemId in wornItemIds,
                                assetId = item.assetId,
                                description = item.description,
                                invType = item.invType,
                                flags = item.flags,
                                wearableType = wType
                            )
                        }
                        s.copy(
                            inventoryEntries = s.inventoryEntries + newFolders + newItems,
                            currentOutfitFolderId = currentCofFolderId ?: s.currentOutfitFolderId
                        )
                    }
                }
            }
        }
    }

    override fun toggleWearInventoryItem(itemId: UUID, targetHudSlot: Int?) {
        val entry = _state.value.inventoryEntries.firstOrNull { it.id == itemId } ?: return
        val nextWorn = !entry.isWorn
        val slot = targetHudSlot ?: if (entry.attachmentPoint > 0) entry.attachmentPoint else HudAttachmentPoint.TOP_CENTER.slotId
        val wearableLayer = RlvConstants.inferWearableLayer(entry.name, entry.assetType)

        if (wearableLayer != null) {
            if (nextWorn && !rlvEngine.canAddOutfit(wearableLayer)) {
                showToast(RlvConstants.reasonForBehavior("addoutfit"))
                return
            }
            if (!nextWorn && !rlvEngine.canRemoveOutfit(wearableLayer)) {
                showToast(RlvConstants.reasonForBehavior("remoutfit"))
                return
            }
        } else {
            if (nextWorn && !rlvEngine.canAttach(slot)) {
                showToast(RlvConstants.reasonForBehavior("addattach"))
                return
            }
            if (!nextWorn && !rlvEngine.canDetach(itemId, slot)) {
                showToast(RlvConstants.reasonForBehavior("detach"))
                return
            }
        }

        performSetInventoryWornInternal(entry, nextWorn, slot)
    }

    private fun performSetInventoryWornInternal(entry: InventoryEntry, nextWorn: Boolean, slot: Int) {
        val itemId = entry.id
        if (_state.value.connection is ConnectionState.Connected) {
            if (nextWorn) lludpEngine.attachInventoryItem(itemId, slot, entry.name)
            else lludpEngine.detachInventoryItem(itemId)
        if (entry.isFolder) {
            toggleInventoryFolder(itemId)
        when (entry.assetType) {
            SlWearableType.ASSET_TYPE_CLOTHING,
            SlWearableType.ASSET_TYPE_BODYPART -> toggleSystemWearable(entry)
            SlWearableType.ASSET_TYPE_NOTECARD -> openInventoryNotecard(itemId)
            SlWearableType.ASSET_TYPE_TEXTURE -> openInventoryTexture(itemId)
            SlWearableType.ASSET_TYPE_LANDMARK -> teleportToRegion(entry.name, 128, 128, 26)
            else -> {
                if (targetHudSlot != null) {
                    attachObjectFromInventory(itemId, attachmentPoint = targetHudSlot, add = false)
                } else if (entry.isWorn) {
                    detachInventoryItem(itemId)
                    attachObjectFromInventory(itemId, attachmentPoint = entry.attachmentPoint, add = false)
    private fun toggleSystemWearable(entry: InventoryEntry) {
        val wTypeCode = entry.wearableType
            ?: SlWearableType.resolveWearableType(entry.assetType, entry.flags, entry.name)
            ?: if (entry.assetType == SlWearableType.ASSET_TYPE_BODYPART) SlWearableType.SHAPE.code else SlWearableType.SHIRT.code
        val wType = SlWearableType.fromCode(wTypeCode)
        val isBodyPart = entry.assetType == SlWearableType.ASSET_TYPE_BODYPART || (wType?.isBodyPart == true)
        if (entry.isWorn) {
            if (isBodyPart) {
                val slotName = wType?.label ?: "Body part"
                showToast("$slotName is a required body part — wear another $slotName to replace it")
            wornWearablesByType.remove(wTypeCode)
                val udpPayload = wornWearablesByType.entries.map { (wt, id) -> id to wt } + (UUID(0L, 0L) to wTypeCode)
                val linkToRemove = cofLinksByTargetItemId.remove(entry.id)
                val cofId = currentCofFolderId
                if (capabilityManager.hasAis3Support() && cofId != null && linkToRemove != null) {
                    viewModelScope.launch {
                        val res = capabilityManager.syncWearableCofOrFallback(
                            cofFolderId = cofId,
                            linkToCreate = null,
                            linkItemIdsToRemove = listOf(linkToRemove),
                            onUdpFallback = { lludpEngine.sendAgentIsNowWearing(udpPayload) }
                        )
                        if (res.updatedCofVersion != null) {
                            _state.update { it.copy(cofVersion = res.updatedCofVersion) }
                    lludpEngine.sendAgentIsNowWearing(udpPayload)
            _state.update { s ->
                s.copy(
                    inventoryEntries = s.inventoryEntries.map {
                        if (it.id == entry.id) it.copy(isWorn = false) else it
            avatars[selfAgentId]?.let { selfAv ->
                avatars[selfAgentId] = selfAv.copy(wearableCount = wornWearablesByType.size)
            showToast("Took off ${entry.name}")
            pushSceneSnapshot()
            val previousItemId = wornWearablesByType.put(wTypeCode, entry.id)
                val udpPayload = wornWearablesByType.entries.map { (wt, id) -> id to wt }
                val replacedLinkId = previousItemId?.let { cofLinksByTargetItemId.remove(it) }
                if (capabilityManager.hasAis3Support() && cofId != null) {
                    val linkReq = AisLinkRequest(
                        linkedId = entry.id,
                        assetType = SlAssetType.LINK,
                        inventoryType = SlInventoryType.WEARABLE,
                        name = entry.name,
                        description = CapabilityManager.buildCofOrderDescription(wTypeCode, 0)
                            linkToCreate = linkReq,
                            linkItemIdsToRemove = listOfNotNull(replacedLinkId),
                        if (res.createdLinkItemId != null) {
                            cofLinksByTargetItemId[entry.id] = res.createdLinkItemId
                        when {
                            it.id == entry.id -> it.copy(isWorn = true, wearableType = wTypeCode, attachmentPoint = 0)
                            previousItemId != null && it.id == previousItemId -> it.copy(isWorn = false)
                            it.isWorn && (it.assetType == SlWearableType.ASSET_TYPE_CLOTHING || it.assetType == SlWearableType.ASSET_TYPE_BODYPART) &&
                                (it.wearableType ?: SlWearableType.resolveWearableType(it.assetType, it.flags, it.name)) == wTypeCode ->
                                it.copy(isWorn = false)
                            else -> it
            val layerLabel = wType?.label ?: if (isBodyPart) "Body Part" else "Clothing"
            showToast("Wearing ${entry.name} ($layerLabel)")
    override fun attachObjectFromInventory(itemId: UUID, attachmentPoint: Int, add: Boolean) {
        val entry = _state.value.inventoryEntries.firstOrNull { it.id == itemId } ?: return
        if (entry.isFolder) return
        if (entry.assetType == SlWearableType.ASSET_TYPE_CLOTHING || entry.assetType == SlWearableType.ASSET_TYPE_BODYPART) {
            toggleSystemWearable(entry)
        }

        // Reflect HUD attachment immediately in the Pass-2 OpenGL HUD layer
        if (slot in 31..38) {
            val existingHud = manualHudAttachments.values.firstOrNull { it.itemId == itemId || it.uuid == itemId }
            if (nextWorn && existingHud == null) {
                val id = 9100 + slot
                manualHudAttachments[id] = SceneObject(
                    localId = id,
                    uuid = UUID.nameUUIDFromBytes("hud-object:$itemId".toByteArray()),
                    itemId = itemId,
                    name = entry.name,
                    description = "Attached from Inventory to Slot $slot",
                    attachmentPoint = slot,
                    isFullbright = true,
                    isScripted = true,
                    color = ColorRgba(0.10f, 0.16f, 0.24f, 0.90f)
                )
            } else if (!nextWorn && existingHud != null) {
                manualHudAttachments.remove(existingHud.localId)
        val resolvedPoint = when {
            attachmentPoint > 0 -> attachmentPoint
            entry.attachmentPoint > 0 -> entry.attachmentPoint
            entry.name.contains("HUD", ignoreCase = true) -> HudAttachmentPoint.TOP_CENTER.slotId
            else -> 0
        }

        if (_state.value.connection is ConnectionState.Connected) {
            lludpEngine.attachInventoryItem(itemId, resolvedPoint, entry.name, append = add)
            val cofId = currentCofFolderId
            if (capabilityManager.hasAis3Support() && cofId != null) {
                val invType = if (entry.invType == SlInventoryType.ATTACHMENT.code) {
                    SlInventoryType.ATTACHMENT
                } else {
                    SlInventoryType.OBJECT
                viewModelScope.launch {
                    val created = capabilityManager.createCofLink(
                        cofFolderId = cofId,
                        targetItemId = itemId,
                        inventoryType = invType,
                        description = entry.description
                    created.createdLinks.firstOrNull()?.let { cofLinksByTargetItemId[itemId] = it.linkItemId }
                    if (capabilityManager.hasCofVersionSupport()) {
                        capabilityManager.incrementCofVersion()?.let { v ->
                            _state.update { it.copy(cofVersion = v) }
            }
        }

        if (!nextWorn) {
            rlvEngine.onObjectDetached(itemId)
        val replacedIds = mutableSetOf<UUID>()
        if (!add && resolvedPoint > 0) {
            _state.value.inventoryEntries.forEach { other ->
                if (!other.isFolder && other.id != itemId && other.isWorn &&
                    other.assetType == SlWearableType.ASSET_TYPE_OBJECT &&
                    other.attachmentPoint == resolvedPoint
                ) {
                    replacedIds.add(other.id)
                }

        // Remove any prior HUD proxy for this item or any replaced items on the same slot
        val toRemoveHudKeys = manualHudAttachments.entries
            .filter { (_, obj) -> obj.uuid == itemId || obj.uuid in replacedIds }
            .map { it.key }
        toRemoveHudKeys.forEach { manualHudAttachments.remove(it) }
        if (resolvedPoint in 31..38) {
            val localId = nextManualAttachmentLocalId.getAndIncrement()
            manualHudAttachments[localId] = SceneObject(
                localId = localId,
                uuid = itemId,
                name = entry.name,
                description = if (add) "Added to HUD Slot $resolvedPoint" else "Attached to HUD Slot $resolvedPoint",
                attachmentPoint = resolvedPoint,
                isFullbright = true,
                isScripted = true,
                color = ColorRgba(0.10f, 0.16f, 0.24f, 0.90f)
            )
        }

        _state.update { s ->
            s.copy(
                inventoryEntries = s.inventoryEntries.map {
                    when {
                        it.id == itemId -> it.copy(isWorn = true, attachmentPoint = resolvedPoint)
                        it.id in replacedIds -> it.copy(isWorn = false)
                        else -> it
                    }
                }
            )
        }

        val actionVerb = if (add) "Added" else "Attached"
        val pointSuffix = when {
            resolvedPoint in 31..38 -> " (HUD Slot $resolvedPoint)"
            resolvedPoint > 0 -> " (Point $resolvedPoint)"
            else -> ""
        }
        showToast("$actionVerb ${entry.name}$pointSuffix")
        pushSceneSnapshot()
    }

    override fun openInventoryNotecard(itemId: UUID) {
        if (!rlvEngine.canViewNotecard()) {
            showToast(RlvConstants.reasonForBehavior("viewnote"))
            return
        }
        val entry = _state.value.inventoryEntries.firstOrNull { it.id == itemId } ?: return
        val content = "RLVa Protocol Reference (${entry.name})\n\n" +
            "• @version=<chan>, @versionnew=<chan>, @versionnum=<chan>\n" +
            "• @getstatus[:filter]=<chan>, @getoutfit=<chan>, @getattach=<chan>, @getsitid=<chan>\n" +
            "• @sendchat=n (garbles public chat to '...'), @redirchat:<chan>=add\n" +
            "• @tploc=n, @tplm=n, @tplure=n, @unsit=n, @detach=n, @viewnote=n"
        _state.update { it.copy(activeNotecardPreview = entry.name to content) }
    }

    override fun dismissNotecardPreview() {
        _state.update { it.copy(activeNotecardPreview = null) }
    }

    override fun setRlvaEnabled(enabled: Boolean) {
        rlvEngine.setEnabled(enabled)
        mutateDesign { it.copy(rlvaEnabled = enabled) }
        _state.update { it.copy(rlvSnapshot = rlvEngine.getSnapshot()) }
        if (enabled && _state.value.connection is ConnectionState.LocalSandbox) {
            rlvEngine.onIncomingChat(
                sourceId = LocalSandboxBuilder.SANDBOX_RLV_RELAY_UUID,
                fromName = "OpenCollar RLVa Relay HUD",
                chatType = RlvConstants.CHAT_TYPE_OWNER,
                message = "@versionnew=4711",
                sourceType = RlvConstants.SOURCE_TYPE_OBJECT
            )
        }
        showToast(if (enabled) "RLVa enabled" else "RLVa disabled — restrictions cleared")
    }

    override fun clearAllRlvRestrictions() {
        rlvEngine.clearAllRestrictions()
        showToast("Cleared all active RLVa restrictions")
    }

    override fun clearRlvObjectRestrictions(objectId: UUID) {
        rlvEngine.onObjectDetached(objectId)
        showToast("Released RLVa restrictions for object ${objectId.toString().take(8)}")
    }

    override fun triggerSandboxRlvDemo(preset: String) {
        if (!rlvEngine.isEnabled()) {
            showToast("Enable RLVa first to run the Relay Demo")
            return
        }
        val relayId = LocalSandboxBuilder.SANDBOX_RLV_RELAY_UUID
        val relayName = "OpenCollar RLVa Relay HUD"
        val chairId = LocalSandboxBuilder.SANDBOX_RLV_CHAIR_UUID
        val chairName = "RLVa Restraint Chair"

        when (preset) {
            "handshake" -> {
                rlvEngine.onIncomingChat(
                    sourceId = relayId,
                    fromName = relayName,
                    chatType = RlvConstants.CHAT_TYPE_OWNER,
                    message = "@versionnew=4711,versionnum=4711,getstatus=4711,getoutfit=4711,getsitid=4711",
                    sourceType = RlvConstants.SOURCE_TYPE_OBJECT
                )
                showToast("RLVa Demo: Handshake & status replies sent on ch 4711")
            }
            "redir_gag" -> {
                rlvEngine.onIncomingChat(
                    sourceId = relayId,
                    fromName = relayName,
                    chatType = RlvConstants.CHAT_TYPE_OWNER,
                    message = "@sendchat=n,redirchat:324=add,getstatus=4711",
                    sourceType = RlvConstants.SOURCE_TYPE_OBJECT
                )
                showToast("RLVa Demo: Public chat redirected to ch 324")
            }
            "force_sit" -> {
                rlvEngine.onIncomingChat(
                    sourceId = chairId,
                    fromName = chairName,
                    chatType = RlvConstants.CHAT_TYPE_OWNER,
                    message = "@sit:$chairId=force,unsit=n,getsitid=4711",
                    sourceType = RlvConstants.SOURCE_TYPE_OBJECT
                )
            }
            "sensory_hide" -> {
                rlvEngine.onIncomingChat(
                    sourceId = relayId,
                    fromName = relayName,
                    chatType = RlvConstants.CHAT_TYPE_OWNER,
                    message = "@shownames=n,showloc=n,showinv=n",
                    sourceType = RlvConstants.SOURCE_TYPE_OBJECT
                )
                showToast("RLVa Demo: Censored names, location & inventory")
            }
            "relay_clear" -> {
                rlvEngine.onIncomingChat(
                    sourceId = chairId,
                    fromName = chairName,
                    chatType = RlvConstants.CHAT_TYPE_OWNER,
                    message = "@clear,unsit=force",
                    sourceType = RlvConstants.SOURCE_TYPE_OBJECT
                )
                rlvEngine.onIncomingChat(
                    sourceId = relayId,
                    fromName = relayName,
                    chatType = RlvConstants.CHAT_TYPE_OWNER,
                    message = "@clear,getstatus=4711",
                    sourceType = RlvConstants.SOURCE_TYPE_OBJECT
                )
                showToast("RLVa Demo: Relay issued @clear")
            }
            else -> {
                rlvEngine.onIncomingChat(
                    sourceId = relayId,
                    fromName = relayName,
                    chatType = RlvConstants.CHAT_TYPE_OWNER,
                    message = "@versionnew=4711,detach=n,sendchat=n,tploc=n,unsit=n,viewnote=n,getstatus=4711",
                    sourceType = RlvConstants.SOURCE_TYPE_OBJECT
                )
                showToast("RLVa Demo: Collar locked (@detach, @sendchat, @tploc, @unsit, @viewnote)")
            }
        }
        refreshNearbyRadar()
    }

    override fun respondScriptDialog(buttonLabel: String, channel: Int) {
    override fun detachInventoryItem(itemId: UUID) {
        if (!entry.isWorn) return
        if (entry.assetType == SlWearableType.ASSET_TYPE_CLOTHING || entry.assetType == SlWearableType.ASSET_TYPE_BODYPART) {
            toggleSystemWearable(entry)
        if (_state.value.connection is ConnectionState.Connected) {
            lludpEngine.detachInventoryItem(itemId)
            val linkToRemove = cofLinksByTargetItemId.remove(itemId)
            if (capabilityManager.hasAis3Support() && linkToRemove != null) {
                viewModelScope.launch {
                    capabilityManager.removeInventoryItem(linkToRemove)
                    if (capabilityManager.hasCofVersionSupport()) {
                        capabilityManager.incrementCofVersion()?.let { v ->
                            _state.update { it.copy(cofVersion = v) }
                        }
                    }
                }
            }
        }

        val matchingHudKeys = manualHudAttachments.entries
            .filter { (_, obj) -> obj.uuid == itemId }
            .map { it.key }
        matchingHudKeys.forEach { manualHudAttachments.remove(it) }

        _state.update { s ->
            s.copy(
                inventoryEntries = s.inventoryEntries.map {
                    if (it.id == itemId) it.copy(isWorn = false) else it
                }
            )
        }
        showToast("Detached ${entry.name}")
        pushSceneSnapshot()
    }

    override fun openInventoryNotecard(itemId: UUID) {
        val entry = _state.value.inventoryEntries.firstOrNull { it.id == itemId && !it.isFolder } ?: return
        val assetId = entry.assetId
        val cached = assetId?.let { assetManager.getCachedNotecard(it) }
        if (cached != null) {
            _state.update {
                it.copy(
                    activeTexturePreview = null,
                    activeNotecard = NotecardViewerState(
                        itemId = entry.id,
                        assetId = assetId,
                        title = entry.name,
                        description = entry.description,
                        body = cached,
                        isLoading = false
                    )
                )
            }
            return
        }

        if (_state.value.connection is ConnectionState.LocalSandbox) {
            val fallbackBody = buildString {
                appendLine("=== ${entry.name} ===")
                if (entry.description.isNotBlank()) appendLine(entry.description)
                appendLine()
                appendLine("Viewing local sandbox notecard preview in Linkpoint.")
            }.trimEnd()
            _state.update {
                it.copy(
                    activeTexturePreview = null,
                    activeNotecard = NotecardViewerState(
                        itemId = entry.id,
                        assetId = assetId,
                        title = entry.name,
                        description = entry.description,
                        body = fallbackBody,
                        isLoading = false
                    )
                )
            }
            return
        }

        if (assetId == null) {
            _state.update {
                it.copy(
                    activeTexturePreview = null,
                    activeNotecard = NotecardViewerState(
                        itemId = entry.id,
                        assetId = null,
                        title = entry.name,
                        description = entry.description,
                        isLoading = false,
                        error = "Notecard asset UUID is unavailable (restricted permissions or unseeded item)."
                    )
                )
            }
            return
        }

        _state.update {
            it.copy(
                activeTexturePreview = null,
                activeNotecard = NotecardViewerState(
                    itemId = entry.id,
                    assetId = assetId,
                    title = entry.name,
                    description = entry.description,
                    isLoading = true
                )
            )
        }

        viewModelScope.launch {
            val text = assetManager.fetchNotecard(assetId)
            _state.update { s ->
                val cur = s.activeNotecard
                if (cur?.itemId != entry.id) return@update s
                if (text != null) {
                    s.copy(activeNotecard = cur.copy(body = text, isLoading = false, error = null))
                } else {
                    s.copy(
                        activeNotecard = cur.copy(
                            isLoading = false,
                            error = "Unable to stream notecard via ViewerAsset capability."
                        )
                    )
                }
            }
        }
    }

    override fun dismissNotecardViewer() {
        _state.update { it.copy(activeNotecard = null) }
    }

    override fun openInventoryTexture(itemId: UUID) {
        val entry = _state.value.inventoryEntries.firstOrNull { it.id == itemId && !it.isFolder } ?: return
        val texId = entry.assetId
        val cached = texId?.let { assetManager.getCachedTexture(it) }
        if (cached != null) {
            _state.update {
                it.copy(
                    activeNotecard = null,
                    activeTexturePreview = TexturePreviewState(
                        itemId = entry.id,
                        textureId = texId,
                        title = entry.name,
                        description = entry.description,
                        isLoading = false
                    )
                )
            }
            return
        }

        if (texId == null) {
            _state.update {
                it.copy(
                    activeNotecard = null,
                    activeTexturePreview = TexturePreviewState(
                        itemId = entry.id,
                        textureId = null,
                        title = entry.name,
                        description = entry.description,
                        isLoading = false,
                        error = "Texture asset UUID is unavailable (restricted permissions)."
                    )
                )
            }
            return
        }

        if (_state.value.connection is ConnectionState.LocalSandbox) {
            buildProceduralPreviewBitmap(texId, neonVariant = entry.name.contains("Neon", ignoreCase = true))?.let { bmp ->
                assetManager.putCachedTexture(texId, bmp)
            }
            _state.update {
                it.copy(
                    activeNotecard = null,
                    activeTexturePreview = TexturePreviewState(
                        itemId = entry.id,
                        textureId = texId,
                        title = entry.name,
                        description = entry.description,
                        isLoading = false
                    )
                )
            }
            return
        }

        _state.update {
            it.copy(
                activeNotecard = null,
                activeTexturePreview = TexturePreviewState(
                    itemId = entry.id,
                    textureId = texId,
                    title = entry.name,
                    description = entry.description,
                    isLoading = true
                )
            )
        }
        assetManager.retryFailedAsset(texId)
        assetManager.requestTexture(texId, highPriority = true)
    }

    override fun dismissTexturePreview() {
        _state.update { it.copy(activeTexturePreview = null) }
    }

    private fun seedSandboxPreviewAssets(
        welcomeNotecardAssetId: UUID,
        lslGuideNotecardAssetId: UUID,
        mosaicTextureAssetId: UUID,
        neonGridTextureAssetId: UUID
    ) {
        val welcomeBody = """
            Welcome to Linkpoint — Phase 2 Second Life Viewer Parity!

            • Nested Subfolders: Expand Clothing → Outerwear or Objects & HUDs → Avatar HUD Attachments to browse multi-level inventory trees.
            • System Wearables (Clothing & Body Parts): Wearing or taking off system layers dispatches AgentIsNowWearing (0xFFFF017F) without rezzing 3D HUD prims.
            • 3D Objects & HUDs: Choose Add (0x80 bitflag to stack multiple attachments), Wear (replace on point), HUD 31–38 slot picker, or Detach.
            • Asset Viewers: Tap any Notecard or Texture to inspect streamed ViewerAsset content right inside the Inventory floater.
        """.trimIndent()
        val welcomeLinden = "Linden text version 2\n{\nLLEmbeddedItems version 1\n{\ncount 0\n}\nText length ${welcomeBody.toByteArray(Charsets.UTF_8).size}\n$welcomeBody\n}"
        assetManager.putCachedNotecard(welcomeNotecardAssetId, welcomeLinden)

        val lslBody = """
            // Linkpoint HUD & Attachment Protocol Quick Reference
            // HUD Attachment Points:
            //   31 = Center 2     | 35 = Top Center
            //   32 = Top Right    | 36 = Top Left
            //   33 = Center       | 37 = Bottom Left
            //   34 = Bottom       | 38 = Bottom Right

            default
            {
                attach(key id)
                {
                    if (id != NULL_KEY) {
                        llOwnerSay("Attached on slot " + (string)llGetAttached());
                    }
                }
            }
        """.trimIndent()
        val lslLinden = "Linden text version 2\n{\nLLEmbeddedItems version 1\n{\ncount 0\n}\nBody length ${lslBody.toByteArray(Charsets.UTF_8).size}\n$lslBody\n}"
        assetManager.putCachedNotecard(lslGuideNotecardAssetId, lslLinden)

        buildProceduralPreviewBitmap(mosaicTextureAssetId, neonVariant = false)?.let {
            assetManager.putCachedTexture(mosaicTextureAssetId, it)
        }
        buildProceduralPreviewBitmap(neonGridTextureAssetId, neonVariant = true)?.let {
            assetManager.putCachedTexture(neonGridTextureAssetId, it)
        }
    }

    private fun buildProceduralPreviewBitmap(seedId: UUID, neonVariant: Boolean): Bitmap? = runCatching {
        val size = 128
        val pixels = IntArray(size * size)
        val seedTint = (seedId.leastSignificantBits.toInt() and 0x3F)
        for (y in 0 until size) {
            for (x in 0 until size) {
                val color = if (neonVariant) {
                    val onMajorGrid = (x % 32 == 0) || (y % 32 == 0)
                    val onMinorGrid = (x % 8 == 0) || (y % 8 == 0)
                    val dx = x - size / 2
                    val dy = y - size / 2
                    val ring = kotlin.math.abs(kotlin.math.sqrt((dx * dx + dy * dy).toDouble()).toInt() - 42) <= 2
                    when {
                        ring -> android.graphics.Color.argb(255, 255, 184, 77)
                        onMajorGrid -> android.graphics.Color.argb(255, 36, 224, 255)
                        onMinorGrid -> android.graphics.Color.argb(220, 22, 92, 128)
                        else -> android.graphics.Color.argb(195, 10, 24, 38)
                    }
                } else {
                    val tileX = x / 16
                    val tileY = y / 16
                    val grout = (x % 16 == 0) || (y % 16 == 0)
                    val inlay = ((tileX + tileY) % 4 == 0) && (x % 16 in 4..11) && (y % 16 in 4..11)
                    when {
                        grout -> android.graphics.Color.argb(255, 24, 34, 46)
                        inlay -> android.graphics.Color.argb(255, 42, 198, 226)
                        (tileX + tileY) % 2 == 0 -> android.graphics.Color.argb(255, 74 + seedTint / 2, 90, 108)
                        else -> android.graphics.Color.argb(255, 56, 70, 86 + seedTint / 2)
                    }
                }
                pixels[y * size + x] = color
            }
        }
        Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
    }.getOrNull()

    override fun respondScriptDialog(buttonLabel: String, channel: Int) {
        val currentDialog = _state.value.scriptDialog
        val payload = if (currentDialog?.isTextBox == true) {
            val bytes = buttonLabel.toByteArray(Charsets.UTF_8)
            if (bytes.size <= 250) buttonLabel else String(bytes, 0, 250, Charsets.UTF_8)
        } else {
            buttonLabel
        }
        setTextInputFocused(false)
        if (_state.value.connection is ConnectionState.Connected) {
            lludpEngine.sendChat(payload, 1, channel)
        } else if (_state.value.connection is ConnectionState.LocalSandbox) {
            appendLocalChat(
                ChatMessage(
                    speaker = selfAvatarName,
                    text = "[ch $channel] $payload",
                    channel = channel,
                    isSystem = true
                )
            )
            showToast("Submitted to ${currentDialog?.objectName ?: "Script"} on ch $channel")
        }
        _state.update { it.copy(scriptDialog = null) }
    }

    override fun dismissScriptDialog() {
        setTextInputFocused(false)
        _state.update { it.copy(scriptDialog = null) }
    }

    override fun respondScriptPermission(grant: Boolean) {
        val prompt = _state.value.scriptQuestion ?: return
        val answerMask = ScriptAndEconomyProtocol.resolveScriptAnswerQuestions(prompt.questions, grant)
        if (_state.value.connection is ConnectionState.Connected) {
            lludpEngine.sendScriptAnswerYes(prompt.taskId, prompt.itemId, answerMask)
        }
        _state.update { it.copy(scriptQuestion = null) }
        val statusMsg = if (grant) {
            "Granted script permissions to ${prompt.objectName}"
        } else {
            "Denied script permissions for ${prompt.objectName}"
        }
        appendLocalChat(ChatMessage(speaker = "Permissions", text = statusMsg, isSystem = true))
        showToast(statusMsg)
    }

    override fun dismissScriptPermission() {
        respondScriptPermission(grant = false)
    }

    override fun requestBalanceRefresh() {
        when (_state.value.connection) {
            is ConnectionState.Connected -> {
                lludpEngine.requestMoneyBalance()
                showToast("Refreshing L$ balance…")
            }
            is ConnectionState.LocalSandbox -> {
                val bal = _state.value.lindenBalance ?: ScriptAndEconomyProtocol.SANDBOX_DEFAULT_BALANCE
                showToast("Sandbox Demo Balance: ${ScriptAndEconomyProtocol.formatLindenAmount(bal)}")
            }
            else -> Unit
        }
    }

    override fun payAvatar(targetAvatarId: UUID, targetName: String, amount: Int, description: String) {
        executePayment(
            destId = targetAvatarId,
            recipientLabel = targetName.ifBlank { "Resident" },
            amount = amount,
            transactionType = ScriptAndEconomyProtocol.TRANS_PAY_GIFT,
            description = description
        )
    }

    override fun payObject(targetObject: SceneObject, amount: Int, description: String) {
        executePayment(
            destId = targetObject.uuid,
            recipientLabel = targetObject.name.ifBlank { "Object #${targetObject.localId}" },
            amount = amount,
            transactionType = ScriptAndEconomyProtocol.TRANS_PAY_OBJECT,
            description = description
        )
    }

    private fun executePayment(
        destId: UUID,
        recipientLabel: String,
        amount: Int,
        transactionType: Int,
        description: String
    ) {
        setTextInputFocused(false)
        if (amount <= 0) {
            showToast("Enter an L$ amount greater than 0")
            return
        }
        val cleanNote = description.trim()
        val formattedAmount = ScriptAndEconomyProtocol.formatLindenAmount(amount)
        when (_state.value.connection) {
            is ConnectionState.Connected -> {
                val knownBalance = _state.value.lindenBalance
                if (knownBalance != null && amount > knownBalance) {
                    showToast("Insufficient balance (${ScriptAndEconomyProtocol.formatLindenAmount(knownBalance)})")
                    return
                }
                lludpEngine.sendMoneyTransfer(
                    destId = destId,
                    amount = amount,
                    transactionType = transactionType,
                    description = cleanNote
                )
                val noteSuffix = if (cleanNote.isNotEmpty()) " — \"$cleanNote\"" else ""
                appendLocalChat(
                    ChatMessage(
                        speaker = "Economy",
                        text = "Sent $formattedAmount to $recipientLabel$noteSuffix",
                        isSystem = true
                    )
                )
                showToast("Sending $formattedAmount to $recipientLabel…")
            }
            is ConnectionState.LocalSandbox -> {
                val current = _state.value.lindenBalance ?: ScriptAndEconomyProtocol.SANDBOX_DEFAULT_BALANCE
                if (amount > current) {
                    showToast("Insufficient sandbox balance (${ScriptAndEconomyProtocol.formatLindenAmount(current)})")
                    return
                }
                val nextBalance = current - amount
                val noteSuffix = if (cleanNote.isNotEmpty()) " — \"$cleanNote\"" else ""
                _state.update { it.copy(lindenBalance = nextBalance) }
                appendLocalChat(
                    ChatMessage(
                        speaker = "Economy",
                        text = "Paid $formattedAmount to $recipientLabel$noteSuffix (Balance: ${ScriptAndEconomyProtocol.formatLindenAmount(nextBalance)})",
                        isSystem = true
                    )
                )
                showToast("Paid $formattedAmount to $recipientLabel")
            }
            else -> {
                showToast("Connect to a grid or enter Local Sandbox to send L$")
            }
        }
    }

    private fun handleMoneyBalanceUpdate(moneyBalance: Int, transactionSuccess: Boolean, description: String) {
        _state.update { it.copy(lindenBalance = moneyBalance) }
        if (description.isNotBlank()) {
            appendLocalChat(
                ChatMessage(
                    speaker = "Economy",
                    text = description,
                    isSystem = true
                )
            )
            showToast(description)
        } else if (!transactionSuccess) {
            showToast("L$ transaction could not be completed")
        }
    }

    override fun dismissToast() {
        _state.update { it.copy(toastMessage = null) }
    }

    // --- Personal Layout & Multi-Language Design Studio Commands ---

    override fun setDesignLanguage(language: DesignLanguage) {
        val defaultAccent = when (language) {
            DesignLanguage.POLISHED -> AccentPreset.AZURE_CYAN
            DesignLanguage.TERMINAL -> AccentPreset.PHOSPHOR_GREEN
            DesignLanguage.LCARS -> AccentPreset.LCARS_APRICOT
            DesignLanguage.METRO -> AccentPreset.METRO_COBALT
            DesignLanguage.RULE_AND_RAIL -> AccentPreset.BEACON_AMBER
            DesignLanguage.PRESS -> AccentPreset.AZURE_CYAN
        }
        mutateDesign { s ->
            val defaultPosture = if (language == DesignLanguage.PRESS && s.kthemeId.isBlank()) true else s.useLightPosture
            s.copy(designLanguage = language, accentPreset = defaultAccent, useLightPosture = defaultPosture)
        }
    }

    override fun setAccentPreset(preset: AccentPreset) = mutateDesign { it.copy(accentPreset = preset, kthemeId = "") }

    override fun setKthemePalette(kthemeId: String) {
        val palette = KthemeCatalog.findById(kthemeId)
        mutateDesign { s ->
            s.copy(
                kthemeId = palette?.id.orEmpty(),
                useLightPosture = palette?.isDaylight ?: s.useLightPosture
            )
        }
        if (palette != null) {
            showToast("Applied Ktheme: ${palette.name}")
        }
    }
    override fun setLightPosture(light: Boolean) = mutateDesign { it.copy(useLightPosture = light) }
    override fun setDockPosition(position: DockPosition) = mutateDesign { it.copy(dockPosition = position) }
    override fun setTelemetryPosition(position: TelemetryPosition) = mutateDesign { it.copy(telemetryPosition = position) }
    override fun setJoystickSide(side: JoystickSide) = mutateDesign { it.copy(joystickSide = side) }
    override fun setJoystickScale(scale: Float) = mutateDesign { it.copy(joystickScale = scale.coerceIn(0.75f, 1.35f)) }
    override fun setJoystickOpacity(opacity: Float) = mutateDesign { it.copy(joystickOpacity = opacity.coerceIn(0.25f, 1.0f)) }
    override fun setPanelOpacity(opacity: Float) = mutateDesign { it.copy(panelOpacity = opacity.coerceIn(0.55f, 1.0f)) }
    override fun setUiDensity(density: UiDensity) = mutateDesign { it.copy(uiDensity = density) }
    override fun setHudGlobalScale(scale: Float) = mutateDesign { it.copy(hudGlobalScale = scale.coerceIn(0.55f, 1.45f)) }
    override fun setDrawDistance(meters: Float) = mutateDesign { it.copy(drawDistance = meters.coerceIn(48f, 256f)) }
    override fun setEnvironmentPreset(preset: EnvironmentPreset) = mutateDesign { it.copy(environmentPreset = preset) }

    override fun togglePinnedTool(tool: DockToolId) {
        if (tool == DockToolId.STUDIO) return // Always keep Design Studio accessible
        mutateDesign { s ->
            val next = if (tool in s.pinnedTools) s.pinnedTools - tool else s.pinnedTools + tool
            s.copy(pinnedTools = next)
        }
    }

    override fun movePinnedTool(tool: DockToolId, delta: Int) {
        mutateDesign { s ->
            val list = s.pinnedTools.toMutableList()
            val idx = list.indexOf(tool)
            val target = (idx + delta).coerceIn(0, list.lastIndex)
            if (idx >= 0 && idx != target) {
                val item = list.removeAt(idx)
                list.add(target, item)
            }
            s.copy(pinnedTools = list)
        }
    }

    override fun applyStarterPreset(preset: DesignStarterPreset) {
        mutateDesign { prev -> preset.state.copy(rlvaEnabled = prev.rlvaEnabled) }
        showToast("Applied preset: ${preset.name}")
    }

    override fun saveAsCustomPreset() {
        viewModelScope.launch {
            prefsRepo.saveCustomUserPreset(_state.value.design)
            showToast("Saved personal layout & design preset")
        }
    }

    override fun loadCustomPreset() {
        viewModelScope.launch {
            val loaded = prefsRepo.loadCustomUserPreset(_state.value.design)
            prefsRepo.saveDesignState(loaded)
            showToast("Restored your personal preset")
        }
    }

    override fun resetDesignToDefault() {
        val next = PersonalDesignState()
        rlvEngine.setEnabled(next.rlvaEnabled)
        mutateDesign { next }
        showToast("Reset design & layout to default")
    }

    // --- Phase 10: Directory Search, Group Admin, Parcel Management, Outfits/Notecards, Mute & Quick-Pay ---

    override fun setSearchCategory(category: DirectoryCategory) {
        mutateWorldManagement { wm ->
            wm.copy(searchCategory = category)
        }
        if (_state.value.connection !is ConnectionState.Connected) {
            searchDirectory(_state.value.worldManagement.searchQuery, category)
        }
    }

    override fun searchDirectory(query: String, category: DirectoryCategory?) {
        val targetCat = category ?: _state.value.worldManagement.searchCategory
        val trimmed = query.trim()
        if (_state.value.connection is ConnectionState.Connected) {
            mutateWorldManagement { wm ->
                wm.copy(
                    searchQuery = query,
                    searchCategory = targetCat,
                    isSearching = true,
                    searchResults = emptyList(),
                    lastManagementStatus = "Searching ${targetCat.label} for \"${trimmed.ifBlank { "*" }}\"..."
                )
            }
            lludpEngine.sendDirectorySearch(UUID.randomUUID(), trimmed.ifBlank { "a" }, targetCat)
        } else {
            val catalog = sandboxDirectoryCatalog()
            val filtered = catalog.filter { item ->
                item.category == targetCat && (
                    trimmed.isEmpty() ||
                        item.title.contains(trimmed, ignoreCase = true) ||
                        item.subtitle.contains(trimmed, ignoreCase = true) ||
                        item.regionName.contains(trimmed, ignoreCase = true)
                    )
            }
            mutateWorldManagement { wm ->
                wm.copy(
                    searchQuery = query,
                    searchCategory = targetCat,
                    isSearching = false,
                    searchResults = filtered,
                    lastManagementStatus = "Found ${filtered.size} ${targetCat.label.lowercase()} result(s)"
                )
            }
        }
    }

    override fun activateGroup(groupId: UUID) {
        if (_state.value.connection is ConnectionState.Connected) {
            lludpEngine.sendActivateGroup(groupId)
            lludpEngine.sendGroupDetailsRequests(groupId)
        }
        val groupName = _state.value.worldManagement.groups.firstOrNull { it.groupId == groupId }?.name ?: "None"
        mutateWorldManagement { wm ->
            wm.copy(
                activeGroupId = groupId,
                selectedGroupId = groupId,
                lastManagementStatus = "Activated group tag: $groupName"
            )
        }
        showToast("Active group: $groupName")
    }

    override fun inspectGroup(groupId: UUID) {
        if (_state.value.connection is ConnectionState.Connected) {
            lludpEngine.sendGroupDetailsRequests(groupId)
        }
        val groupName = _state.value.worldManagement.groups.firstOrNull { it.groupId == groupId }?.name ?: "Group"
        mutateWorldManagement { wm ->
            wm.copy(
                selectedGroupId = groupId,
                lastManagementStatus = "Inspecting $groupName"
            )
        }
    }

    override fun selectGroupTitle(groupId: UUID, roleId: UUID) {
        if (_state.value.connection is ConnectionState.Connected) {
            lludpEngine.sendGroupTitleUpdate(groupId, roleId)
        }
        mutateWorldManagement { wm ->
            val updatedTitles = wm.groupTitles[groupId]?.map { t ->
                t.copy(selected = t.roleId == roleId)
            }.orEmpty()
            val chosenTitle = updatedTitles.firstOrNull { it.selected }?.title
            val updatedGroups = if (chosenTitle != null) {
                wm.groups.map { g -> if (g.groupId == groupId) g.copy(activeTitle = chosenTitle) else g }
            } else wm.groups
            wm.copy(
                groups = updatedGroups,
                groupTitles = if (updatedTitles.isNotEmpty()) wm.groupTitles + (groupId to updatedTitles) else wm.groupTitles,
                lastManagementStatus = "Updated group title${chosenTitle?.let { ": $it" }.orEmpty()}"
            )
        }
        showToast("Updated group role title")
    }

    override fun sendGroupNotice(groupId: UUID, subject: String, message: String) {
        val cleanSubject = subject.trim()
        val cleanBody = message.trim()
        if (cleanSubject.isEmpty() || cleanBody.isEmpty()) {
            showToast("Enter both notice subject and message")
            return
        }
        if (_state.value.connection is ConnectionState.Connected) {
            lludpEngine.sendGroupNotice(groupId, selfAvatarName, cleanSubject, cleanBody)
        }
        val groupName = _state.value.worldManagement.groups.firstOrNull { it.groupId == groupId }?.name ?: "Group"
        val record = GroupNoticeRecord(
            id = UUID.randomUUID().toString(),
            groupId = groupId,
            groupName = groupName,
            subject = cleanSubject,
            message = cleanBody,
            senderName = selfAvatarName,
            timestampLabel = "Sent now"
        )
        mutateWorldManagement { wm ->
            wm.copy(
                groupNotices = (listOf(record) + wm.groupNotices).take(30),
                lastManagementStatus = "Sent notice to $groupName: $cleanSubject"
            )
        }
        showToast("Group notice sent to $groupName")
    }

    override fun refreshParcelDetails() {
        val pos = _state.value.avatarPosition
        if (_state.value.connection is ConnectionState.Connected) {
            lludpEngine.sendParcelPropertiesAt(pos)
            val parcelId = _state.value.worldManagement.currentParcel.parcelId
            if (parcelId.mostSignificantBits != 0L || parcelId.leastSignificantBits != 0L) {
                lludpEngine.sendParcelInfoRequest(parcelId)
            }
            showToast("Refreshing parcel properties...")
        } else {
            mutateWorldManagement { wm ->
                wm.copy(lastManagementStatus = "Parcel synced: ${wm.currentParcel.name}")
            }
            showToast("Parcel details up to date")
        }
    }

    override fun returnParcelObjects(returnType: ParcelReturnType) {
        val parcel = _state.value.worldManagement.currentParcel
        if (_state.value.connection is ConnectionState.Connected) {
            lludpEngine.sendParcelReturnObjects(parcel.localId, returnType)
            mutateWorldManagement { wm ->
                wm.copy(lastManagementStatus = "Requested ${returnType.label} on ${parcel.name}")
            }
            showToast("Sent ${returnType.label} for ${parcel.name}")
        } else {
            mutateWorldManagement { wm ->
                val p = wm.currentParcel
                val updatedParcel = when (returnType) {
                    ParcelReturnType.OWNER -> p.copy(
                        totalPrims = (p.totalPrims - p.ownerPrims).coerceAtLeast(0),
                        ownerPrims = 0
                    )
                    ParcelReturnType.GROUP -> p.copy(
                        totalPrims = (p.totalPrims - p.groupPrims).coerceAtLeast(0),
                        groupPrims = 0
                    )
                    ParcelReturnType.OTHER, ParcelReturnType.LIST -> p.copy(
                        totalPrims = (p.totalPrims - p.otherPrims).coerceAtLeast(0),
                        otherPrims = 0
                    )
                }
                wm.copy(
                    currentParcel = updatedParcel,
                    lastManagementStatus = "Returned objects (${returnType.label}) on ${p.name}"
                )
            }
            showToast("${returnType.label} completed on ${parcel.name}")
        }
    }

    override fun buyParcelPass() {
        val parcel = _state.value.worldManagement.currentParcel
        if (!parcel.canBuyPass) {
            showToast("No parcel pass available on ${parcel.name}")
            return
        }
        if (_state.value.connection is ConnectionState.Connected) {
            lludpEngine.sendParcelBuyPass(parcel.localId)
        }
        _state.update { s ->
            s.copy(
                lindenBalance = (s.lindenBalance - parcel.passPrice).coerceAtLeast(0),
                worldManagement = s.worldManagement.copy(
                    lastManagementStatus = "Purchased parcel pass (L$${parcel.passPrice} for ${parcel.passHours}h)"
                )
            )
        }
        showToast("Purchased parcel pass for L$${parcel.passPrice}")
    }

    override fun selectNotecard(itemId: UUID) {
        mutateWorldManagement { wm ->
            wm.copy(activeNotecardId = itemId)
        }
    }

    override fun createNewNotecard(title: String, initialBody: String) {
        val cleanTitle = title.trim().ifBlank { "New Notecard" }
        val newItemId = UUID.randomUUID()
        val newAssetId = UUID.randomUUID()
        val noteFolderId = _state.value.inventoryEntries.firstOrNull {
            it.isFolder && (it.assetType == OutfitInventoryConstants.AT_NOTECARD || it.name.contains("Notecard", ignoreCase = true))
        }?.id ?: _state.value.inventoryEntries.firstOrNull { it.isFolder }?.id ?: UUID(0L, 0L)

        val note = EditableNotecard(
            itemId = newItemId,
            assetId = newAssetId,
            title = cleanTitle,
            description = "Created in Linkpoint",
            bodyText = initialBody,
            lastSavedStatus = "Draft"
        )
        _state.update { s ->
            s.copy(
                inventoryEntries = s.inventoryEntries + InventoryEntry(
                    id = newItemId,
                    parentId = noteFolderId,
                    name = cleanTitle,
                    isFolder = false,
                    assetType = OutfitInventoryConstants.AT_NOTECARD
                ),
                worldManagement = s.worldManagement.copy(
                    notecards = s.worldManagement.notecards + note,
                    activeNotecardId = newItemId,
                    lastManagementStatus = "Created notecard: $cleanTitle"
                )
            )
        }
        showToast("Created notecard: $cleanTitle")
    }

    override fun saveNotecard(itemId: UUID, bodyText: String) {
        val isLive = _state.value.connection is ConnectionState.Connected
        mutateWorldManagement { wm ->
            wm.copy(
                isSavingNotecard = true,
                notecards = wm.notecards.map { n ->
                    if (n.itemId == itemId) n.copy(bodyText = bodyText, lastSavedStatus = "Uploading...") else n
                }
            )
        }
        if (isLive) {
            viewModelScope.launch {
                val res = capabilityManager.updateNotecardAgentInventory(itemId = itemId, bodyText = bodyText)
                mutateWorldManagement { wm ->
                    wm.copy(
                        isSavingNotecard = false,
                        notecards = wm.notecards.map { n ->
                            if (n.itemId == itemId) {
                                n.copy(
                                    bodyText = bodyText,
                                    assetId = res.newAssetId ?: n.assetId,
                                    lastSavedStatus = if (res.success) "Saved via CAPS" else res.statusMessage
                                )
                            } else n
                        },
                        lastManagementStatus = res.statusMessage
                    )
                }
                showToast(res.statusMessage)
            }
        } else {
            val updatedAsset = UUID.randomUUID()
            mutateWorldManagement { wm ->
                val targetTitle = wm.notecards.firstOrNull { it.itemId == itemId }?.title ?: "Notecard"
                wm.copy(
                    isSavingNotecard = false,
                    notecards = wm.notecards.map { n ->
                        if (n.itemId == itemId) {
                            n.copy(
                                bodyText = bodyText,
                                assetId = updatedAsset,
                                lastSavedStatus = "Saved (Linden text v2)"
                            )
                        } else n
                    },
                    lastManagementStatus = "Saved notecard: $targetTitle"
                )
            }
            showToast("Saved notecard (Linden text version 2)")
        }
    }

    override fun saveCurrentOutfit(outfitName: String) {
        val cleanName = outfitName.trim().ifBlank { "Saved Outfit ${_state.value.worldManagement.savedOutfits.size + 1}" }
        val entries = _state.value.inventoryEntries
        val wornItems = entries.filter { !it.isFolder && it.isWorn }
        val myOutfitsFolderId = entries.firstOrNull {
            it.isFolder && (it.assetType == OutfitInventoryConstants.FT_MY_OUTFITS || it.name.contains("Outfit", ignoreCase = true))
        }?.id ?: entries.firstOrNull { it.isFolder }?.id ?: UUID.randomUUID()
        val cofId = entries.firstOrNull {
            it.isFolder && it.assetType == OutfitInventoryConstants.FT_CURRENT_OUTFIT
        }?.id

        val plan = OutfitFolderPlanner.buildSaveOutfitPlan(
            outfitName = cleanName,
            wornItems = wornItems,
            myOutfitsFolderId = myOutfitsFolderId,
            currentOutfitFolderId = cofId
        )

        val isLive = _state.value.connection is ConnectionState.Connected
        val outfitFolderEntry = InventoryEntry(
            id = plan.outfitFolderId,
            parentId = plan.parentMyOutfitsId,
            name = plan.outfitName,
            isFolder = true,
            assetType = OutfitInventoryConstants.FT_OUTFIT
        )
        val linkEntries = plan.linksToCreate
            .filter { it.targetFolderId == plan.outfitFolderId }
            .map { link ->
                InventoryEntry(
                    id = UUID.randomUUID(),
                    parentId = plan.outfitFolderId,
                    name = "${link.name} (link)",
                    isFolder = false,
                    assetType = link.assetType
                )
            }

        val record = SavedOutfitRecord(
            folderId = plan.outfitFolderId,
            name = plan.outfitName,
            linkedItemIds = wornItems.map { it.id },
            createdAtLabel = "${wornItems.size} worn links"
        )
        _state.update { s ->
            s.copy(
                inventoryEntries = s.inventoryEntries + outfitFolderEntry + linkEntries,
                expandedFolderIds = s.expandedFolderIds + plan.parentMyOutfitsId + plan.outfitFolderId,
                worldManagement = s.worldManagement.copy(
                    savedOutfits = listOf(record) + s.worldManagement.savedOutfits,
                    lastManagementStatus = "Saved outfit '${plan.outfitName}' (${wornItems.size} AT_LINK items)"
                )
            )
        }

        if (isLive) {
            viewModelScope.launch {
                val saveRes = OutfitSaveCoordinator.executeSaveOutfit(
                    plan = plan,
                    capabilityManager = capabilityManager,
                    onUdpFallback = { fallbackPlan ->
                        lludpEngine.sendCreateInventoryFolder(
                            folderId = fallbackPlan.outfitFolderId,
                            parentId = fallbackPlan.parentMyOutfitsId,
                            type = OutfitInventoryConstants.FT_OUTFIT,
                            name = fallbackPlan.outfitName
                        )
                        fallbackPlan.linksToCreate.forEachIndexed { idx, link ->
                            lludpEngine.sendLinkInventoryItem(
                                callbackId = idx + 1,
                                folderId = link.targetFolderId,
                                oldItemId = link.oldItemId,
                                assetType = link.assetType,
                                invType = link.inventoryType,
                                name = link.name,
                                description = link.description
                            )
                        }
                    }
                )
                mutateWorldManagement { wm ->
                    wm.copy(
                        savedOutfits = wm.savedOutfits.map { o ->
                            if (o.folderId == plan.outfitFolderId) {
                                o.copy(folderId = saveRes.outfitFolderId)
                            } else o
                        },
                        lastManagementStatus = saveRes.statusMessage
                    )
                }
            }
        }
        showToast("Saved outfit: ${plan.outfitName} (${wornItems.size} items)")
    }

    override fun syncMuteList() {
        if (_state.value.connection is ConnectionState.Connected) {
            lludpEngine.sendMuteListRequest()
            mutateWorldManagement { wm ->
                wm.copy(lastManagementStatus = "Requested server MuteList sync...")
            }
            showToast("Syncing server mute list...")
        } else {
            mutateWorldManagement { wm ->
                wm.copy(lastManagementStatus = "Mute list synced (${wm.muteList.size} entries)")
            }
            showToast("Mute list synced (${_state.value.worldManagement.muteList.size} entries)")
        }
    }

    override fun muteEntity(muteId: UUID, name: String, type: MuteType) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        val resolvedId = if (type == MuteType.BY_NAME) UUID(0L, 0L) else muteId
        val entry = MuteEntry(
            muteId = resolvedId,
            name = cleanName,
            type = type,
            flags = MuteFlags.ALL
        )
        if (_state.value.connection is ConnectionState.Connected) {
            lludpEngine.sendUpdateMuteListEntry(entry)
        }
        mutateWorldManagement { wm ->
            val deduplicated = wm.muteList.filterNot {
                (resolvedId != UUID(0L, 0L) && it.muteId == resolvedId) ||
                    it.name.equals(cleanName, ignoreCase = true)
            }
            wm.copy(
                muteList = listOf(entry) + deduplicated,
                lastManagementStatus = "Muted ${type.label.lowercase()}: $cleanName"
            )
        }
        showToast("Muted $cleanName")
    }

    override fun unmuteEntity(muteId: UUID, name: String) {
        if (_state.value.connection is ConnectionState.Connected) {
            lludpEngine.sendRemoveMuteListEntry(muteId, name)
        }
        mutateWorldManagement { wm ->
            wm.copy(
                muteList = wm.muteList.filterNot {
                    (muteId != UUID(0L, 0L) && it.muteId == muteId) ||
                        it.name.equals(name, ignoreCase = true)
                },
                lastManagementStatus = "Unmuted $name"
            )
        }
        showToast("Unmuted $name")
    }

    override fun requestObjectPayPrice(objectId: UUID) {
        if (_state.value.connection is ConnectionState.Connected) {
            lludpEngine.sendRequestPayPrice(objectId)
        }
    }

    override fun payObject(objectId: UUID, objectName: String, amount: Int) {
        if (amount <= 0) {
            showToast("Enter a positive L$ amount")
            return
        }
        if (_state.value.connection is ConnectionState.Connected) {
            lludpEngine.sendMoneyTransferRequest(
                destId = objectId,
                amount = amount,
                description = "Pay $objectName"
            )
        }
        _state.update { s ->
            s.copy(
                lindenBalance = (s.lindenBalance - amount).coerceAtLeast(0),
                localChat = (s.localChat + ChatMessage(
                    speaker = "L$ Transaction",
                    text = "Paid L$$amount to $objectName",
                    isSystem = true
                )).takeLast(120),
                worldManagement = s.worldManagement.copy(
                    lastManagementStatus = "Paid L$$amount to $objectName"
                )
            )
        }
        showToast("Paid L$$amount to $objectName")
    }

    private fun applyAgentGroupMemberships(groups: List<GroupMembershipInfo>, sourceLabel: String) {
        if (groups.isEmpty()) return
        mutateWorldManagement { wm ->
            val mergedGroups = groups.map { incoming ->
                if (incoming.activeTitle.isNotBlank()) {
                    incoming
                } else {
                    val prevTitle = wm.groups.firstOrNull { it.groupId == incoming.groupId }?.activeTitle.orEmpty()
                    incoming.copy(activeTitle = prevTitle)
                }
            }
            val nextActive = wm.activeGroupId.takeIf { id -> mergedGroups.any { it.groupId == id } }
                ?: mergedGroups.firstOrNull()?.groupId
                ?: wm.activeGroupId
            val nextSelected = wm.selectedGroupId.takeIf { id -> mergedGroups.any { it.groupId == id } }
                ?: nextActive
            wm.copy(
                groups = mergedGroups,
                activeGroupId = nextActive,
                selectedGroupId = nextSelected,
                lastManagementStatus = "Synced ${mergedGroups.size} group membership(s) ($sourceLabel)"
            )
        }
    }

    internal fun dispatchEventQueueXmlForTesting(xml: String) {
        capabilityManager.dispatchEventQueuePayloadForTesting(xml)
    }

    internal fun dispatchUdpPacketForTesting(framedPacket: ByteArray) {
        lludpEngine.decodeAndDispatchForTesting(framedPacket)
    }

    private fun mutateWorldManagement(transform: (WorldManagementState) -> WorldManagementState) {
        _state.update { s ->
            s.copy(worldManagement = transform(s.worldManagement))
        }
    }

    private fun sandboxDirectoryCatalog(): List<DirectorySearchResult> = listOf(
        DirectorySearchResult(
            id = "place-welcome",
            targetUuid = UUID.fromString("20202020-0001-4001-8001-000000000001"),
            category = DirectoryCategory.PLACES,
            title = "Linkpoint Welcome Plaza",
            subtitle = "Linkpoint Archipelago (128, 128, 25) • General",
            metricLabel = "1,420 dwell",
            dwell = 1420f,
            maturity = "General",
            regionName = "Linkpoint Archipelago"
        ),
        DirectorySearchResult(
            id = "place-harbor",
            targetUuid = UUID.fromString("20202020-0002-4002-8002-000000000002"),
            category = DirectoryCategory.PLACES,
            title = "Harbor Signal Marina & Vendors",
            subtitle = "Harbor Reach (156, 150, 24) • General",
            metricLabel = "890 dwell",
            dwell = 890f,
            forSale = true,
            maturity = "General",
            regionName = "Harbor Reach"
        ),
        DirectorySearchResult(
            id = "place-spire",
            targetUuid = UUID.fromString("20202020-0003-4003-8003-000000000003"),
            category = DirectoryCategory.PLACES,
            title = "Obsidian Synth Club & Gallery",
            subtitle = "Obsidian Spire (96, 144, 38) • Moderate",
            metricLabel = "2,310 dwell",
            dwell = 2310f,
            maturity = "Moderate",
            regionName = "Obsidian Spire"
        ),
        DirectorySearchResult(
            id = "person-aria",
            targetUuid = UUID.fromString("22222222-2222-4222-8222-222222222222"),
            category = DirectoryCategory.PEOPLE,
            title = "Aria Vance",
            subtitle = "Mesh & Shader Creator • Online",
            metricLabel = "Online",
            online = true,
            regionName = "Linkpoint Archipelago"
        ),
        DirectorySearchResult(
            id = "person-kaito",
            targetUuid = UUID.fromString("33333333-3333-4333-8333-333333333333"),
            category = DirectoryCategory.PEOPLE,
            title = "Kaito Solis",
            subtitle = "LSL Scripter & Estate Manager • Online",
            metricLabel = "Online",
            online = true,
            regionName = "Harbor Reach"
        ),
        DirectorySearchResult(
            id = "group-pioneers",
            targetUuid = UUID.fromString("55555555-1111-4111-8111-111111111111"),
            category = DirectoryCategory.GROUPS,
            title = "Linkpoint Pioneers",
            subtitle = "Open Enrollment • Builders, testers & mobile creators",
            metricLabel = "348 members",
            memberCount = 348
        ),
        DirectorySearchResult(
            id = "group-sailors",
            targetUuid = UUID.fromString("55555555-2222-4222-8222-222222222222"),
            category = DirectoryCategory.GROUPS,
            title = "Blake Sea & Archipelago Yacht Club",
            subtitle = "Open Enrollment • Regattas & region-crossing cruises",
            metricLabel = "612 members",
            memberCount = 612
        ),
        DirectorySearchResult(
            id = "event-jazz",
            targetUuid = UUID.fromString("66666666-1111-4111-8111-111111111111"),
            category = DirectoryCategory.EVENTS,
            title = "Live Sunset Jazz @ Harbor Pier",
            subtitle = "Harbor Reach • Live Music",
            metricLabel = "18:00 SLT",
            eventId = 4102,
            eventDate = "Today 18:00 SLT",
            maturity = "General",
            regionName = "Harbor Reach"
        ),
        DirectorySearchResult(
            id = "event-ktheme",
            targetUuid = UUID.fromString("66666666-2222-4222-8222-222222222222"),
            category = DirectoryCategory.EVENTS,
            title = "Ktheme & Mesh HUD Creator Workshop",
            subtitle = "Linkpoint Archipelago • Education & Building",
            metricLabel = "20:00 SLT",
            eventId = 4109,
            eventDate = "Today 20:00 SLT",
            maturity = "General",
            regionName = "Linkpoint Archipelago"
        )
    )

    private fun buildSandboxWorldManagement(
        selfId: UUID,
        selfName: String,
        welcomeNoteId: UUID,
        builderChecklistId: UUID,
        wornItems: List<InventoryEntry>
    ): WorldManagementState {
        val pioneersGroupId = UUID.fromString("55555555-1111-4111-8111-111111111111")
        val yachtGroupId = UUID.fromString("55555555-2222-4222-8222-222222222222")
        val creatorsGroupId = UUID.fromString("55555555-3333-4333-8333-333333333333")

        val architectRoleId = UUID.fromString("55555555-1111-4111-8111-aaaaaaaaaaaa")
        val everyoneRoleId = UUID.fromString("55555555-1111-4111-8111-bbbbbbbbbbbb")
        val commodoreRoleId = UUID.fromString("55555555-2222-4222-8222-aaaaaaaaaaaa")

        val allPowers = GroupPowers.GP_NOTICES_SEND or
            GroupPowers.GP_NOTICES_RECEIVE or
            GroupPowers.GP_MEMBER_INVITE or
            GroupPowers.GP_LAND_RETURN_GROUP_SET or
            GroupPowers.GP_LAND_RETURN_NON_GROUP

        val groups = listOf(
            GroupMembershipInfo(
                groupId = pioneersGroupId,
                name = "Linkpoint Pioneers",
                powers = allPowers,
                acceptNotices = true,
                contribution = 1024,
                activeTitle = "Grid Architect"
            ),
            GroupMembershipInfo(
                groupId = yachtGroupId,
                name = "Archipelago Yacht Club",
                powers = GroupPowers.GP_NOTICES_RECEIVE or GroupPowers.GP_NOTICES_SEND,
                acceptNotices = true,
                contribution = 512,
                activeTitle = "Skipper"
            ),
            GroupMembershipInfo(
                groupId = creatorsGroupId,
                name = "Mesh & Shader Guild",
                powers = GroupPowers.GP_NOTICES_RECEIVE,
                acceptNotices = true,
                contribution = 0,
                activeTitle = "Shader Artisan"
            )
        )

        val profiles = mapOf(
            pioneersGroupId to GroupProfileInfo(
                groupId = pioneersGroupId,
                name = "Linkpoint Pioneers",
                charter = "Official mobile Second Life & OpenSim pioneers testing modern Ktheme chrome, LLUDP telemetry, and 3D scene tools.",
                memberTitle = "Grid Architect",
                powersMask = allPowers,
                founderId = selfId,
                membershipFee = 0,
                openEnrollment = true,
                memberCount = 348,
                roleCount = 3
            ),
            yachtGroupId to GroupProfileInfo(
                groupId = yachtGroupId,
                name = "Archipelago Yacht Club",
                charter = "Open-water sailing, Blake Sea navigation, and Harbor Reach dock slips.",
                memberTitle = "Skipper",
                powersMask = GroupPowers.GP_NOTICES_RECEIVE or GroupPowers.GP_NOTICES_SEND,
                founderId = selfId,
                membershipFee = 25,
                openEnrollment = true,
                memberCount = 612,
                roleCount = 2
            )
        )

        val titles = mapOf(
            pioneersGroupId to listOf(
                GroupTitleInfo(architectRoleId, "Grid Architect", selected = true),
                GroupTitleInfo(everyoneRoleId, "Pioneer Member", selected = false)
            ),
            yachtGroupId to listOf(
                GroupTitleInfo(commodoreRoleId, "Skipper", selected = true)
            )
        )

        val roles = mapOf(
            pioneersGroupId to listOf(
                GroupRoleInfo(
                    roleId = architectRoleId,
                    name = "Architects",
                    title = "Grid Architect",
                    description = "Full parcel management, group notices, and build rights",
                    powers = allPowers,
                    memberCount = 14
                ),
                GroupRoleInfo(
                    roleId = everyoneRoleId,
                    name = "Everyone",
                    title = "Pioneer Member",
                    description = "Standard rezzing & group chat access",
                    powers = GroupPowers.GP_NOTICES_RECEIVE,
                    memberCount = 348
                )
            )
        )

        val notices = listOf(
            GroupNoticeRecord(
                id = "notice-1",
                groupId = pioneersGroupId,
                groupName = "Linkpoint Pioneers",
                subject = "Phase 10 Ktheme & World Tools Live",
                message = "Try all 6 layout languages (including Rule & Rail and Press) plus 32 WCAG-verified Kthemes!",
                senderName = "Aria Vance",
                timestampLabel = "12m ago"
            )
        )

        val parcel = ParcelManagementInfo(
            parcelId = UUID.fromString("90909090-1111-4111-8111-111111111111"),
            localId = 1,
            name = "Linkpoint Welcome Deck",
            description = "Central arrival plaza, HUD test deck & L$ quick-pay vendor showcase.",
            ownerId = selfId,
            ownerName = selfName,
            groupId = pioneersGroupId,
            groupName = "Linkpoint Pioneers",
            isGroupOwned = true,
            maturity = "General",
            areaSqm = 4096,
            maxPrims = 1406,
            totalPrims = 412,
            ownerPrims = 280,
            groupPrims = 94,
            otherPrims = 38,
            otherCleanTimeMinutes = 15,
            parcelFlags = ParcelFlags.PF_ALLOW_FLY or
                ParcelFlags.PF_ALLOW_OTHER_SCRIPTS or
                ParcelFlags.PF_CREATE_OBJECTS or
                ParcelFlags.PF_ALLOW_LANDMARK or
                ParcelFlags.PF_USE_PASS_LIST,
            passPrice = 25,
            passHours = 2.0f,
            simName = "Linkpoint Archipelago",
            dwell = 1420f
        )

        val notecards = listOf(
            EditableNotecard(
                itemId = welcomeNoteId,
                assetId = UUID.fromString("71717171-1111-4111-8111-111111111111"),
                title = "Linkpoint Welcome Guide",
                description = "Onboarding & viewer controls",
                bodyText = "Welcome to Linkpoint!\n\n- Switch 6 Design Languages & 32 Ktheme palettes in Design Studio.\n- Manage Groups, Land Prims, Outfits & Mute List in the World floater.\n- Inspect any in-world vendor prim to use L$ Quick-Pay buttons.",
                lastSavedStatus = "Synced"
            ),
            EditableNotecard(
                itemId = builderChecklistId,
                assetId = UUID.fromString("71717171-2222-4222-8222-222222222222"),
                title = "Parcel & Vendor Quick-Pay Notes",
                description = "Builder reference",
                bodyText = "Parcel Land Impact headroom: 994 prims free.\nAether Nexus Beacon configured with custom llSetPayPrice(100, [25, 100, PAY_HIDE, 500]).",
                lastSavedStatus = "Synced"
            )
        )

        val payPrices = buildMap {
            allSceneObjects.values.forEachIndexed { idx, obj ->
                when (idx) {
                    1 -> put(
                        obj.uuid,
                        PayPriceInfo(
                            objectId = obj.uuid,
                            defaultPayPrice = 100,
                            buttonPrices = listOf(25, 100, PayPriceInfo.PAY_HIDE, 500)
                        )
                    )
                    2 -> put(
                        obj.uuid,
                        PayPriceInfo(
                            objectId = obj.uuid,
                            defaultPayPrice = 50,
                            buttonPrices = listOf(PayPriceInfo.PAY_DEFAULT, PayPriceInfo.PAY_DEFAULT, 50, 250)
                        )
                    )
                    else -> put(
                        obj.uuid,
                        PayPriceInfo(
                            objectId = obj.uuid,
                            defaultPayPrice = PayPriceInfo.PAY_DEFAULT,
                            buttonPrices = listOf(
                                PayPriceInfo.PAY_DEFAULT,
                                PayPriceInfo.PAY_DEFAULT,
                                PayPriceInfo.PAY_DEFAULT,
                                PayPriceInfo.PAY_DEFAULT
                            )
                        )
                    )
                }
            }
        }

        val initialOutfit = SavedOutfitRecord(
            folderId = UUID.fromString("dddddddd-1111-4111-8111-111111111111"),
            name = "Default Explorer Look",
            linkedItemIds = wornItems.map { it.id },
            createdAtLabel = "${wornItems.size} worn links"
        )

        val sampleMute = MuteEntry(
            muteId = UUID.fromString("88888888-9999-4999-8999-999999999999"),
            name = "Noisy AdBoard Spammer",
            type = MuteType.OBJECT,
            flags = MuteFlags.ALL
        )

        return WorldManagementState(
            searchQuery = "",
            searchCategory = DirectoryCategory.PLACES,
            searchResults = sandboxDirectoryCatalog().filter { it.category == DirectoryCategory.PLACES },
            groups = groups,
            activeGroupId = pioneersGroupId,
            selectedGroupId = pioneersGroupId,
            groupProfiles = profiles,
            groupTitles = titles,
            groupRoles = roles,
            groupNotices = notices,
            currentParcel = parcel,
            notecards = notecards,
            activeNotecardId = welcomeNoteId,
            savedOutfits = listOf(initialOutfit),
            muteList = listOf(sampleMute),
            payPrices = payPrices,
            lastManagementStatus = "Sandbox world management ready"
        )
    }

    // --- Internal Helpers ---

    private fun mutateDesign(transform: (PersonalDesignState) -> PersonalDesignState) {
        val next = transform(_state.value.design)
        _state.update { it.copy(design = next) }
        pendingDesignSaves.incrementAndGet()
        viewModelScope.launch {
            try {
                prefsRepo.saveDesignState(next)
            } finally {
                pendingDesignSaves.decrementAndGet()
            }
        }
        pushSceneSnapshot()
    }

    private fun isPlausibleJointLocalOffset(pos: Vec3): Boolean =
        kotlin.math.abs(pos.x) <= 16f && kotlin.math.abs(pos.y) <= 16f && kotlin.math.abs(pos.z) <= 16f

    private fun sessionElapsedSec(): Float =
        ((System.nanoTime() - sessionStartNs) / 1_000_000_000.0).toFloat()

    private fun reconcileSignaledAnimations(
        existing: List<PlayingAvatarAnimation>,
        signaled: List<SignaledAnimation>,
        nowSec: Float
    ): List<PlayingAvatarAnimation> {
        val next = ArrayList<PlayingAvatarAnimation>(signaled.size + existing.size)
        val matchedExistingIndices = HashSet<Int>()
        for (sig in signaled) {
            val idx = existing.indexOfFirst {
                it.animId == sig.animId && it.sequenceId == sig.sequenceId && it.stoppedAtSec == null
            }.takeIf { it >= 0 } ?: existing.indexOfFirst {
                it.animId == sig.animId && it.stoppedAtSec == null
            }
            if (idx >= 0) {
                matchedExistingIndices.add(idx)
                next.add(existing[idx].copy(sequenceId = sig.sequenceId, stoppedAtSec = null))
            } else {
                next.add(
                    PlayingAvatarAnimation(
                        animId = sig.animId,
                        sequenceId = sig.sequenceId,
                        startedAtSec = nowSec
                    )
                )
            }
        }
        existing.forEachIndexed { idx, prev ->
            if (!matchedExistingIndices.contains(idx)) {
                if (prev.stoppedAtSec == null) {
                    next.add(prev.copy(stoppedAtSec = nowSec))
                } else if (nowSec - prev.stoppedAtSec < 3.0f) {
                    next.add(prev)
                }
            }
        }
        return next
    }

    private fun recomputeAvatarAnimations(agentId: UUID, nowSec: Float): Boolean {
        val av = avatars[agentId] ?: return false
        if (av.playingAnimations.isEmpty()) {
            if (av.jointPoses.isEmpty()) return false
            avatars[agentId] = av.copy(jointPoses = emptyMap())
            return true
        }
        val animAssets = assetManager.snapshotAnimations()
        val pruned = av.playingAnimations.filter { playing ->
            val stopped = playing.stoppedAtSec ?: return@filter true
            val asset = animAssets[playing.animId]
            val maxEaseOut = (asset?.easeOutTime ?: 0.5f).coerceAtLeast(0.05f) + 0.05f
            nowSec - stopped <= maxEaseOut
        }
        val poses = LindenAnimBinaryDecoder.blendAnimations(pruned, animAssets, nowSec)
        if (pruned == av.playingAnimations && poses == av.jointPoses) return false
        avatars[agentId] = av.copy(playingAnimations = pruned, jointPoses = poses)
        return true
    private fun requestPbrMaterialTextures(mat: FaceMaterialParams, highPriority: Boolean) {
        mat.baseColorTextureId?.let { assetManager.requestTexture(it, highPriority = highPriority) }
        mat.metallicRoughnessTextureId?.let { assetManager.requestTexture(it, highPriority = highPriority) }
        mat.normalTextureId?.let { assetManager.requestTexture(it, highPriority = highPriority) }
        mat.emissiveTextureId?.let { assetManager.requestTexture(it, highPriority = highPriority) }
        mat.occlusionTextureId?.let { assetManager.requestTexture(it, highPriority = highPriority) }
    private fun requestUnresolvedRenderMaterials(obj: SceneObject) {
        if (!capabilityManager.hasCapability("RenderMaterials")) return
        val zeroUuid = UUID(0L, 0L)
        val candidates = LinkedHashSet<UUID>()
        obj.defaultMaterial.renderMaterialId?.let { candidates.add(it) }
        obj.faceMaterials.values.forEach { fm -> fm.renderMaterialId?.let { candidates.add(it) } }
        obj.renderMaterialIds.values.forEach { candidates.add(it) }
        val toFetch = candidates.filter { id ->
            id != zeroUuid &&
                !resolvedRenderMaterials.containsKey(id) &&
                requestedRenderMaterialIds.add(id)
        if (toFetch.isNotEmpty()) {
            viewModelScope.launch {
                capabilityManager.fetchRenderMaterials(toFetch)
    }

    private fun mergeIncomingObjectWithCaps(incoming: SceneObject): SceneObject {
        val caps = capsAttachmentOverridesByUuid[incoming.uuid]
            ?: capsAttachmentOverridesByLocalId[incoming.localId]
            ?: return incoming
        return applyCapsToSceneObject(incoming, caps, preferIncomingLocalOffsets = incoming.parentId != 0 && isPlausibleJointLocalOffset(incoming.position))
    }

    private fun applyCapsToSceneObject(
        base: SceneObject,
        caps: CapsAttachmentTransform,
        preferIncomingLocalOffsets: Boolean = false
    ): SceneObject {
        val resolvedAttachPoint = when {
            caps.attachmentPoint in 1..56 -> caps.attachmentPoint
            base.attachmentPoint in 1..56 -> base.attachmentPoint
            else -> 0
        }
        val resolvedAgentId = caps.agentId ?: base.attachedAvatarId
        val avatarLocalId = resolvedAgentId?.let { avatars[it]?.localId }?.takeIf { it != 0 } ?: 0
        val resolvedParentId = when {
            base.parentId != 0 -> base.parentId
            caps.parentId != 0 -> caps.parentId
            avatarLocalId != 0 -> avatarLocalId
            else -> 0
        }
        val resolvedPos = when {
            caps.positionOffset != null && (!preferIncomingLocalOffsets || !isPlausibleJointLocalOffset(base.position)) ->
                caps.positionOffset
            else -> base.position
        }
        val resolvedRot = when {
            caps.rotationOffset != null && !preferIncomingLocalOffsets -> caps.rotationOffset.normalized()
            else -> base.rotation.normalized()
        }
        return base.copy(
            parentId = resolvedParentId,
            name = caps.name?.takeIf { it.isNotBlank() } ?: base.name,
            position = resolvedPos,
            rotation = resolvedRot,
            scale = caps.scale ?: base.scale,
            itemId = caps.itemId ?: base.itemId,
            meshAssetId = caps.meshAssetId ?: base.meshAssetId,
            isMesh = base.isMesh || caps.meshAssetId != null,
            attachmentPoint = resolvedAttachPoint,
            attachedAvatarId = resolvedAgentId,
            isCapsTransform = true
        )
    }

    private fun applyCapsAttachmentUpdates(updates: List<CapsAttachmentTransform>) {
        if (updates.isEmpty()) return
        for (upd in updates) {
            upd.objectId?.let { capsAttachmentOverridesByUuid[it] = upd }
            if (upd.localId != 0) capsAttachmentOverridesByLocalId[upd.localId] = upd
            upd.meshAssetId?.let { assetManager.requestMesh(it, highPriority = true, itemId = upd.itemId) }
            upd.sculptTextureId?.let { assetManager.requestSculptMap(it, highPriority = true, itemId = upd.itemId) }
            upd.particleTextureId?.let { assetManager.requestParticleTexture(it, itemId = upd.itemId) }
            upd.animAssetId?.let { assetManager.requestAnimation(it, itemId = upd.itemId) }

            val existing = (if (upd.localId != 0) allSceneObjects[upd.localId] else null)
                ?: upd.objectId?.let { id -> allSceneObjects.values.firstOrNull { it.uuid == id } }
                ?: upd.itemId?.let { iid -> allSceneObjects.values.firstOrNull { it.itemId == iid } }

            if (existing != null) {
                allSceneObjects[existing.localId] = applyCapsToSceneObject(existing, upd, preferIncomingLocalOffsets = false)
            } else {
                val targetAgentId = upd.agentId ?: selfAgentId
                val targetAvatarLocalId = avatars[targetAgentId]?.localId ?: 0
                val identitySeed = upd.objectId ?: upd.itemId
                val effectiveLocalId = when {
                    upd.localId != 0 -> upd.localId
                    identitySeed != null -> -((identitySeed.hashCode() and 0x3FFFFFFF) + 1)
                    else -> continue
                }
                val effectiveParentId = if (upd.parentId != 0) upd.parentId else targetAvatarLocalId
                val pointId = if (upd.attachmentPoint in 1..56) upd.attachmentPoint else 40
                val obj = SceneObject(
                    localId = effectiveLocalId,
                    uuid = upd.objectId ?: UUID.randomUUID(),
                    itemId = upd.itemId,
                    parentId = effectiveParentId,
                    name = upd.name?.takeIf { it.isNotBlank() } ?: SlBinaryParsers.attachmentPointName(pointId),
                    position = upd.positionOffset ?: Vec3(0f, 0f, 0f),
                    rotation = upd.rotationOffset?.normalized() ?: Quat.IDENTITY,
                    scale = upd.scale ?: Vec3(0.25f, 0.25f, 0.25f),
                    meshAssetId = upd.meshAssetId,
                    isMesh = upd.meshAssetId != null,
                    attachmentPoint = pointId,
                    attachedAvatarId = targetAgentId,
                    isCapsTransform = true
                )
                allSceneObjects[effectiveLocalId] = obj
            }
        }
        pushSceneSnapshot()
    }

    private fun pushSceneSnapshot(flashLocalId: Int? = null, syncUiState: Boolean = true) {
        val s = _state.value
        val safeRect = AdaptiveHudCoordinator.computeSafeRect(s.design, s.activeFloater, isWideScreen)

        val avatarByLocalId = avatars.values.filter { it.localId != 0 }.associateBy { it.localId }
        val selfLocalId = avatars[selfAgentId]?.localId ?: 0

        val resolvedWorldObjects = ArrayList<SceneObject>(allSceneObjects.size)
        val resolvedHudAttachments = LinkedHashMap<Int, SceneObject>(manualHudAttachments)
        val attachmentsByAvatarId = HashMap<UUID, MutableList<SceneObject>>()

        // Helper to resolve which avatar (if any) directly owns a root attachment via LLUDP parentId OR CAPS attachedAvatarId
        fun resolveDirectOwnerAvatar(obj: SceneObject): AvatarEntity? {
            if (obj.parentId != 0) {
                avatarByLocalId[obj.parentId]?.let { return it }
            }
            obj.attachedAvatarId?.let { agentId ->
                avatars[agentId]?.let { return it }
            }
            return null
        }

        // Resolve full Second Life parent-child hierarchy (root attachments, child prims of attachment linksets,
        // CAPS joint-relative attachments, self-only HUD attachments, and world linkset children) regardless of arrival order!
        for (obj in allSceneObjects.values) {
            // Case 1: Direct root attachment on an avatar (via LLUDP parentId OR CAPS attachedAvatarId)
            val directAvatar = resolveDirectOwnerAvatar(obj)
            if (directAvatar != null) {
                val effectivePoint = if (obj.attachmentPoint in 1..56) obj.attachmentPoint else 40
                val normalized = obj.copy(
                    attachmentPoint = effectivePoint,
                    attachedAvatarId = directAvatar.agentId,
                    parentId = if (obj.parentId != 0) obj.parentId else directAvatar.localId
                )
                if (effectivePoint in 31..38) {
                    // Only render the LOCAL user's worn HUD attachments in Pass 2
                    if (directAvatar.isSelf || directAvatar.localId == selfLocalId) {
                        resolvedHudAttachments[normalized.localId] = normalized
                    }
                } else {
                    attachmentsByAvatarId.getOrPut(directAvatar.agentId) { mutableListOf() }.add(normalized)
                }
                continue
            }

            val pid = obj.parentId
            if (pid == 0) {
                if (obj.isHudAttachment) {
                    resolvedHudAttachments[obj.localId] = obj
                } else if (obj.isCapsTransform || obj.attachmentPoint in 1..56) {
                    // Hold unbound CAPS/attachment objects until their target avatar spawns — NEVER leak into global world space
                    continue
                } else {
                    resolvedWorldObjects.add(obj)
                }
                continue
            }

            // Case 2: Child prim whose parent is another SceneObject (world linkset OR multi-prim avatar attachment!)
            val parentObj = allSceneObjects[pid]
            if (parentObj != null) {
                val grandParentAvatar = resolveDirectOwnerAvatar(parentObj)
                if (grandParentAvatar != null) {
                    // Multi-prim attachment child (e.g. rigged mesh body/head/hair/outfit child prim under an invisible root!)
                    val rootPoint = if (parentObj.attachmentPoint in 1..56) parentObj.attachmentPoint
                    else if (obj.attachmentPoint in 1..56) obj.attachmentPoint
                    else 40
                    if (rootPoint in 31..38) {
                        // Child prim of a HUD attachment — never leak into 3D world space
                        continue
                    }
                    val childAttachment = obj.copy(
                        attachmentPoint = rootPoint,
                        attachedAvatarId = grandParentAvatar.agentId,
                        parentAttachmentOffset = parentObj.position,
                        parentAttachmentRotation = parentObj.rotation
                    )
                    attachmentsByAvatarId.getOrPut(grandParentAvatar.agentId) { mutableListOf() }.add(childAttachment)
                } else if (parentObj.parentId == 0 && !parentObj.isHudAttachment && !parentObj.isCapsTransform && parentObj.attachmentPoint == 0) {
                    // World linkset child prim: compose into true world coordinates
                    val worldPos = parentObj.position + parentObj.rotation.rotate(obj.position)
                    val worldRot = (parentObj.rotation * obj.rotation).normalized()
                    resolvedWorldObjects.add(obj.copy(position = worldPos, rotation = worldRot))
                }
                // Otherwise wait until root parent arrives (never dump orphan child prims at 0,0,0)
            }
        }

        // Compose world-space transforms for any avatars seated (`parentId != 0`) on world prims or linkset child cushions
        val avatarIterator = avatars.entries.iterator()
        while (avatarIterator.hasNext()) {
            val entry = avatarIterator.next()
            val av = entry.value
            if (av.parentId != 0) {
                val seatedWorld = SeatedAvatarTransformResolver.resolveSeatedWorldTransform(
                    localSitPosition = av.localPosition,
                    localSitRotation = av.localRotation,
                    parentId = av.parentId,
                    sceneObjectsByLocalId = allSceneObjects
                )
                if (seatedWorld != null) {
                    val nextYaw = SeatedAvatarTransformResolver.extractYawRadians(seatedWorld.rotation)
                    val nextAnim = if (av.animState == AvatarAnimState.STAND) AvatarAnimState.SIT else av.animState
                    val updatedSeated = av.copy(
                        position = seatedWorld.position,
                        worldRotation = seatedWorld.rotation,
                        yaw = nextYaw,
                        isSitting = true,
                        isFlying = false,
                        animState = nextAnim
                    )
                    entry.setValue(updatedSeated)
                    if (updatedSeated.isSelf) {
                        lludpEngine.avatarPos = updatedSeated.position
                        lludpEngine.avatarYaw = nextYaw
                    }
                }
            }
        }

        val assembledAvatars = avatars.values.map { av ->
            val worn = attachmentsByAvatarId[av.agentId].orEmpty()
            if (worn.isEmpty() && av.attachments.isEmpty()) av else av.copy(attachments = worn)
        }
        val snap = RenderSceneSnapshot(
            terrain = terrain,
            worldObjects = resolvedWorldObjects,
            hudAttachments = resolvedHudAttachments.values.toList(),
            avatars = assembledAvatars,
            selectedLocalId = s.selectedObject?.localId,
            selectedAvatarId = s.selectedAvatarId,
            environment = s.design.environmentPreset,
            regionEnvironment = liveRegionEnvironment,
            cameraMode = s.cameraMode,
            drawDistance = s.design.drawDistance,
            hudSafeRect = safeRect,
            hudSlotStates = s.hudSlotStates,
            hudGlobalScale = s.design.hudGlobalScale,
            hudTouchFlashLocalId = flashLocalId ?: s.sceneSnapshot.hudTouchFlashLocalId,
            hudTouchFlashUntilMs = if (flashLocalId != null) System.currentTimeMillis() + 340L else s.sceneSnapshot.hudTouchFlashUntilMs
        )
        renderer.sceneSnapshot = snap
        val nowMs = System.currentTimeMillis()
        if (syncUiState || flashLocalId != null || nowMs - lastUiSnapshotSyncMs >= 160L) {
            lastUiSnapshotSyncMs = nowMs
            audioEngine.syncSceneObjects(
                objects = resolvedWorldObjects + resolvedHudAttachments.values,
                avatars = assembledAvatars,
                selfAgentId = selfAgentId,
                selfPosition = avatars[selfAgentId]?.position
            )
            _state.update { it.copy(sceneSnapshot = snap) }
        }
    }

    private fun refreshNearbyRadar() {
        val selfPos = avatars[selfAgentId]?.position ?: Vec3(128f, 128f, 25f)
        val list = avatars.values
            .filterNot { it.isSelf }
            .map { av ->
                val dx = av.position.x - selfPos.x
                val dy = av.position.y - selfPos.y
                val deg = ((atan2(dx.toDouble(), dy.toDouble()) * 180.0 / PI) + 360.0).toInt() % 360
                NearbyAvatarInfo(
                    agentId = av.agentId,
                    localId = av.localId,
                    name = av.displayName,
                    position = av.position,
                    distanceMeters = av.position.distanceTo(selfPos),
                    altitudeDelta = av.position.z - selfPos.z,
                    bearingDeg = deg,
                    isFlying = av.isFlying
                )
            }
            .sortedBy { it.distanceMeters }
        _state.update { it.copy(nearbyAvatars = list) }
    }

    private fun appendLocalChat(msg: ChatMessage) {
        if (isAgentMuted(msg.sourceAgentId)) return
        _state.update { s -> s.copy(localChat = (s.localChat + msg).takeLast(120)) }
    }

    private fun appendImMessage(
        sessionId: UUID,
        peerId: UUID,
        peerName: String,
        speaker: String,
        text: String,
        sourceAgentId: UUID? = null
    ) {
        if (isAgentMuted(sourceAgentId)) return
        val msg = ChatMessage(speaker = speaker, text = text, sourceAgentId = sourceAgentId)
        _state.update { s ->
            val targetConvo = s.imConversations.firstOrNull { it.sessionId == sessionId || it.peerAgentId == peerId }
            val updated = if (targetConvo != null) {
                s.imConversations.map { c ->
                    if (c.sessionId == targetConvo.sessionId) {
                        val isActiveView = s.activeImSessionId == c.sessionId && s.activeFloater == DockToolId.CHAT
                        val unread = if (isActiveView || sourceAgentId == selfAgentId) 0 else c.unreadCount + 1
                        c.copy(
                            peerName = if (c.peerName.startsWith("Resident ") && !peerName.startsWith("Resident ")) peerName else c.peerName,
                            messages = (c.messages + msg).takeLast(100),
                            unreadCount = unread
                        )
                    } else c
                }
            } else {
                s.imConversations + ImConversation(sessionId, peerId, peerName, listOf(msg), unreadCount = 1)
            }
            s.copy(imConversations = updated)
        }
    }

    internal fun isAgentMuted(agentId: UUID?): Boolean {
        return agentId != null &&
            agentId != UUID(0L, 0L) &&
            agentId != selfAgentId &&
            agentId in _state.value.mutedAgentIds
    }

    private fun resolveKnownName(agentId: UUID, fallback: String): String {
        val cleaned = fallback.trim()
        if (cleaned.isNotBlank() && cleaned != "Resident") {
            knownNames[agentId] = cleaned
            return cleaned
        }
        val cached = knownNames[agentId]
        if (!cached.isNullOrBlank()) return cached
        if (_state.value.connection is ConnectionState.Connected && agentId != UUID(0L, 0L)) {
            assetManager.requestDisplayNames(listOf(agentId))
            lludpEngine.requestUuidNames(listOf(agentId))
        }
        return if (cleaned.isNotBlank()) cleaned else "Resident ${agentId.toString().take(8)}"
    }

    private fun applyResolvedSocialNames(names: Map<UUID, String>) {
        if (names.isEmpty()) return
        _state.update { s ->
            val updatedFriends = s.friends.map { f ->
                val resolved = names[f.agentId]
                if (!resolved.isNullOrBlank()) f.copy(name = resolved) else f
            }
            val updatedIms = s.imConversations.map { c ->
                val resolved = names[c.peerAgentId]
                if (!resolved.isNullOrBlank() && (c.peerName.startsWith("Resident") || c.peerName.isBlank())) {
                    c.copy(peerName = resolved)
                } else c
            }
            val updatedTp = s.incomingTeleportOffer?.let { tp ->
                val resolved = names[tp.fromAgentId]
                if (!resolved.isNullOrBlank()) tp.copy(fromName = resolved) else tp
            }
            val updatedFr = s.incomingFriendshipOffer?.let { fr ->
                val resolved = names[fr.fromAgentId]
                if (!resolved.isNullOrBlank()) fr.copy(fromName = resolved) else fr
            }
            s.copy(
                friends = updatedFriends,
                imConversations = updatedIms,
                incomingTeleportOffer = updatedTp,
                incomingFriendshipOffer = updatedFr
            )
        }
    }

    private fun handleFriendOnlineStatusChanged(agentIds: List<UUID>, isOnline: Boolean) {
        val idSet = agentIds.filter { it != UUID(0L, 0L) && it != selfAgentId }.toSet()
        if (idSet.isEmpty()) return
        val unresolvedIds = mutableListOf<UUID>()
        idSet.forEach { id ->
            avatars[id]?.let { av -> avatars[id] = av.copy(isOnline = isOnline) }
            if (!knownNames.containsKey(id)) unresolvedIds.add(id)
        }
        if (unresolvedIds.isNotEmpty() && _state.value.connection is ConnectionState.Connected) {
            assetManager.requestDisplayNames(unresolvedIds)
            lludpEngine.requestUuidNames(unresolvedIds)
        }
        var statusAnnouncement: String? = null
        _state.update { s ->
            val existingById = s.friends.associateBy { it.agentId }.toMutableMap()
            for (id in idSet) {
                val prev = existingById[id]
                val name = knownNames[id] ?: prev?.name ?: "Resident ${id.toString().take(8)}"
                if (prev != null && prev.isOnline != isOnline && !name.startsWith("Resident ")) {
                    statusAnnouncement = "$name is ${if (isOnline) "online" else "offline"}"
                }
                existingById[id] = (prev ?: FriendEntry(agentId = id, name = name)).copy(
                    name = name,
                    isOnline = isOnline
                )
            }
            s.copy(friends = existingById.values.sortedWith(compareByDescending<FriendEntry> { it.isOnline }.thenBy { it.name }))
        }
        statusAnnouncement?.let { showToast(it) }
    }

    private fun upsertFriend(agentId: UUID, name: String, isOnline: Boolean) {
        if (agentId == UUID(0L, 0L) || agentId == selfAgentId) return
        knownNames[agentId] = name
        _state.update { s ->
            val exists = s.friends.any { it.agentId == agentId }
            val next = if (exists) {
                s.friends.map { f ->
                    if (f.agentId == agentId) f.copy(name = name.ifBlank { f.name }, isOnline = isOnline) else f
                }
            } else {
                s.friends + FriendEntry(agentId = agentId, name = name, isOnline = isOnline)
            }
            s.copy(friends = next.sortedWith(compareByDescending<FriendEntry> { it.isOnline }.thenBy { it.name }))
        }
    }

    private fun setInboundPeerTyping(peerId: UUID, imSessionId: UUID, peerName: String, isTyping: Boolean) {
        inboundTypingExpiryJobs.remove(peerId)?.cancel()
        if (isTyping) {
            inboundTypingExpiryJobs[peerId] = viewModelScope.launch {
                delay(12_000L)
                setInboundPeerTyping(peerId, imSessionId, peerName, isTyping = false)
            }
        }
        _state.update { s ->
            val target = s.imConversations.firstOrNull { it.peerAgentId == peerId || it.sessionId == imSessionId }
            val updated = if (target != null) {
                s.imConversations.map { c ->
                    if (c.sessionId == target.sessionId) c.copy(isPeerTyping = isTyping) else c
                }
            } else if (isTyping) {
                val sid = if (imSessionId != UUID(0L, 0L)) imSessionId else SocialProtocolPackets.computeDirectImSessionId(selfAgentId, peerId)
                s.imConversations + ImConversation(sid, peerId, peerName, isPeerTyping = true)
            } else {
                s.imConversations
            }
            s.copy(imConversations = updated)
        }
    }

    private fun stopOutboundTyping(sessionId: UUID, peerAgentId: UUID) {
        outboundTypingJobs.remove(sessionId)?.cancel()
        if (activeOutboundTypingSessions.remove(sessionId)) {
            if (_state.value.connection is ConnectionState.Connected) {
                lludpEngine.sendTypingIndicator(peerAgentId, sessionId, selfAvatarName, isTyping = false)
            }
        }
    }

    private fun clearTypingTimers() {
        outboundTypingJobs.values.forEach { it.cancel() }
        outboundTypingJobs.clear()
        inboundTypingExpiryJobs.values.forEach { it.cancel() }
        inboundTypingExpiryJobs.clear()
        activeOutboundTypingSessions.clear()
    }

    private fun appendIncomingGroupChat(
        sessionId: UUID,
        groupName: String,
        fromAgentId: UUID?,
        fromName: String,
        message: String,
        isNotice: Boolean = false
    ) {
        val nowMs = System.currentTimeMillis()
        val msg = ChatMessage(
            speaker = fromName,
            text = message,
            isSystem = isNotice,
            sourceAgentId = fromAgentId,
            timestampMs = nowMs
        )
        _state.update { s ->
            val existing = s.groupChats.firstOrNull { it.sessionId == sessionId }
            if (fromAgentId == selfAgentId && existing != null) {
                val recentEcho = existing.messages.lastOrNull {
                    it.sourceAgentId == selfAgentId &&
                        it.text == message &&
                        nowMs - it.timestampMs < 4000L
                }
                if (recentEcho != null) return@update s
            }
            val isActiveGroup = s.activeFloater == DockToolId.CHAT && s.activeGroupSessionId == sessionId
            val updatedGroups = if (existing != null) {
                s.groupChats.map { g ->
                    if (g.sessionId == sessionId) {
                        val bestName = if ((g.groupName == "Group Chat" || g.groupName.isBlank()) &&
                            groupName != "Group Chat" && groupName != "Group Notice"
                        ) groupName else g.groupName
                        g.copy(
                            groupName = bestName,
                            messages = (g.messages + msg).takeLast(120),
                            unreadCount = if (isActiveGroup) 0 else g.unreadCount + 1
                        )
                    } else g
                }
            } else {
                val initialName = groupName.takeUnless { it == "Group Notice" || it.isBlank() } ?: "Group Chat"
                s.groupChats + GroupChatSession(
                    sessionId = sessionId,
                    groupName = initialName,
                    messages = listOf(msg),
                    unreadCount = if (isActiveGroup) 0 else 1,
                    isJoined = true
                )
            }
            s.copy(groupChats = updatedGroups)
        }
    }

    private fun handleChatterBoxInvitation(evt: CapsEvent.ChatterBoxInvitationReceived) {
        val initialMessages = if (evt.message.isNotBlank()) {
            listOf(
                ChatMessage(
                    speaker = evt.fromName,
                    text = evt.message,
                    sourceAgentId = evt.fromAgentId
                )
            )
        } else emptyList()

        _state.update { s ->
            val existing = s.groupChats.firstOrNull { it.sessionId == evt.sessionId }
            val isActiveGroup = s.activeFloater == DockToolId.CHAT && s.activeGroupSessionId == evt.sessionId
            val nextGroups = if (existing != null) {
                s.groupChats.map { g ->
                    if (g.sessionId == evt.sessionId) {
                        g.copy(
                            groupName = evt.sessionName.ifBlank { g.groupName },
                            messages = (g.messages + initialMessages).takeLast(120),
                            unreadCount = if (isActiveGroup || initialMessages.isEmpty()) g.unreadCount else g.unreadCount + 1
                        )
                    } else g
                }
            } else {
                s.groupChats + GroupChatSession(
                    sessionId = evt.sessionId,
                    groupName = evt.sessionName.ifBlank { "Group Chat" },
                    messages = initialMessages,
                    unreadCount = 1,
                    isJoined = false,
                    isPendingInvite = true
                )
            }
            s.copy(groupChats = nextGroups)
        }
        showToast("Group chat invite: ${evt.sessionName}")
    }

    private fun handleChatterBoxSessionEvent(evt: CapsEvent.ChatterBoxSessionEventReceived) {
        if (evt.success) {
            startedGroupSessions.add(evt.sessionId)
        }
        _state.update { s ->
            val existing = s.groupChats.firstOrNull { it.sessionId == evt.sessionId }
            val nextGroups = if (existing != null) {
                s.groupChats.map { g ->
                    if (g.sessionId == evt.sessionId) {
                        g.copy(
                            groupName = if (g.groupName == "Group Chat" && evt.sessionName.isNotBlank()) evt.sessionName else g.groupName,
                            isJoined = evt.success || g.isJoined,
                            isPendingInvite = false
                        )
                    } else g
                }
            } else if (evt.success) {
                s.groupChats + GroupChatSession(
                    sessionId = evt.sessionId,
                    groupName = evt.sessionName.ifBlank { "Group Chat" },
                    isJoined = true,
                    isPendingInvite = false
                )
            } else s.groupChats
            s.copy(groupChats = nextGroups)
        }
        if (!evt.chatMessage.isNullOrBlank() && !isAgentMuted(evt.fromAgentId)) {
            val senderName = evt.fromName?.takeIf { it.isNotBlank() }
                ?: evt.fromAgentId?.let { resolveKnownName(it, "") }
                ?: evt.sessionName
            appendIncomingGroupChat(
                sessionId = evt.sessionId,
                groupName = evt.sessionName,
                fromAgentId = evt.fromAgentId,
                fromName = senderName,
                message = evt.chatMessage
            )
        }
    }

    private fun currentRegionName(): String = when (val c = _state.value.connection) {
        is ConnectionState.Connected -> c.regionName
        is ConnectionState.LocalSandbox -> c.regionName
        else -> "Offline"
    }

    private fun showToast(text: String) {
        _state.update { it.copy(toastMessage = text) }
        viewModelScope.launch {
            delay(2800)
            _state.update { if (it.toastMessage == text) it.copy(toastMessage = null) else it }
        }
    }

    // --- Phase 6: WebRTC Voice, Parcel Streams & Audio Mixer Commands ---

    override fun toggleAudioMixer() {
        audioEngine.toggleAudioMixer()
    }

    override fun toggleVoiceChannel() {
        val current = audioEngine.state.value
        if (current.voiceConnected) {
            val session = current.viewerSessionId
            audioEngine.onVoiceSessionDisconnected()
            if (_state.value.connection is ConnectionState.Connected && session.isNotBlank()) {
                viewModelScope.launch {
                    capabilityManager.logoutVoiceAccount(session)
                }
            }
            showToast("Disconnected from voice channel")
            return
        }

        when (_state.value.connection) {
            is ConnectionState.LocalSandbox -> {
                audioEngine.onVoiceSessionConnected(
                    viewerSession = "sandbox-webrtc-local-${current.parcelLocalId.takeIf { it != 0 } ?: 101}",
                    channelName = current.parcelName.ifBlank { "Linkpoint Archipelago Local Voice" },
                    channelType = "local",
                    primary = true
                )
                showToast("Joined spatial sandbox voice")
            }
            is ConnectionState.Connected -> {
                audioEngine.setVoiceConnecting(true)
                viewModelScope.launch {
                    val fallbackLocalId = current.parcelLocalId.takeIf { it != 0 }
                    val initResult = capabilityManager.initializeVoiceSession(
                        channelRequest = SlVoiceWebRtcProtocol.VoiceChannelRequest.Local(parcelLocalId = fallbackLocalId),
                        offerSdpProvider = {
                            buildString {
                                append("v=0\r\n")
                                append("o=- 1 2 IN IP4 127.0.0.1\r\n")
                                append("s=-\r\n")
                                append("t=0 0\r\n")
                                append("m=audio 9 UDP/TLS/RTP/SAVPF 111\r\n")
                                append("a=rtpmap:111 opus/48000/2\r\n")
                                append("a=fmtp:111 minptime=10;useinbandfec=1\r\n")
                                append("m=application 9 UDP/DTLS/SCTP webrtc-datachannel\r\n")
                            }
                        },
                        mungeOpusFmtp = true
                    )
                    when (initResult) {
                        is SlVoiceWebRtcProtocol.VoiceInitializationResult.WebRtcInitialized -> {
                            capabilityManager.sendVoiceSignalingCompleted(initResult.provision.viewerSession)
                            audioEngine.onVoiceSessionConnected(
                                viewerSession = initResult.provision.viewerSession,
                                channelName = initResult.parcelVoiceInfo?.regionName?.ifBlank { null } ?: currentRegionName(),
                                channelType = "local",
                                primary = true
                            )
                            showToast("Connected to WebRTC spatial voice")
                        }
                        is SlVoiceWebRtcProtocol.VoiceInitializationResult.LegacyVivoxNegotiated -> {
                            audioEngine.onSimulatorVoiceFeatures(
                                SlVoiceWebRtcProtocol.SimulatorVoiceFeatures(
                                    voiceProvider = SlVoiceWebRtcProtocol.VoiceProvider.VIVOX,
                                    rawVoiceServerType = SlVoiceWebRtcProtocol.VOICE_SERVER_TYPE_VIVOX
                                )
                            )
                            showToast("Region uses legacy Vivox voice (WebRTC unavailable here)")
                        }
                        is SlVoiceWebRtcProtocol.VoiceInitializationResult.DisabledOrUnsupported -> {
                            audioEngine.setVoiceConnecting(false)
                            showToast("Voice capability unavailable in this region")
                        }
                    }
                }
            }
            else -> Unit
        }
    }

    override fun toggleMicMuted() {
        val current = audioEngine.state.value
        if (!current.voiceConnected) {
            toggleVoiceChannel()
            audioEngine.setMicMuted(false)
            return
        }
        val muted = audioEngine.toggleMicMuted()
        showToast(if (muted) "Microphone muted" else "Microphone live")
    }

    override fun setEarLocation(location: SlVoiceWebRtcProtocol.EarLocation) {
        audioEngine.setEarLocation(location)
    }

    override fun toggleParcelMusicPlayback() {
        val current = audioEngine.state.value
        if (current.parcelMusicUrl.isBlank()) {
            showToast("No parcel audio stream set on this parcel")
            return
        }
        val playing = audioEngine.toggleParcelMusicPlayback()
        showToast(if (playing) "Playing parcel audio stream" else "Stopped parcel audio stream")
    }

    override fun toggleMasterMute() {
        val muted = audioEngine.toggleMasterMute()
        showToast(if (muted) "Master audio muted" else "Master audio unmuted")
    }

    override fun setAudioCategoryVolume(category: AudioCategory, volume: Float) {
        audioEngine.setCategoryVolume(category, volume)
    }

    override fun setVoiceParticipantVolume(agentId: UUID, volume: Float) {
        audioEngine.setVoiceParticipantVolume(agentId, volume)
    }

    override fun toggleVoiceParticipantMute(agentId: UUID) {
        audioEngine.toggleVoiceParticipantMute(agentId)
    }

    override fun onCleared() {
        super.onCleared()
        simLoopJob?.cancel()
        audioEngine.shutdown()
        lludpEngine.disconnect(sendLogout = false)
        capabilityManager.shutdown()
        assetManager.clearSession()
    }

    companion object {
        private const val COARSE_RADAR_MSB = 0x52414441L
    }
}
