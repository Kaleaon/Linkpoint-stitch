package com.example.linkpoint.store

import com.example.linkpoint.audio.AudioVoiceState
import com.example.linkpoint.cache.GridConfigEntity
import com.example.linkpoint.cache.LandmarkCacheEntity
import com.example.linkpoint.cache.SavedAccountEntity
import com.example.linkpoint.designsystem.DockPosition
import com.example.linkpoint.designsystem.DockToolId
import com.example.linkpoint.designsystem.PersonalDesignState
import com.example.linkpoint.designsystem.TelemetryPosition
import com.example.linkpoint.management.WorldManagementState
import com.example.linkpoint.protocol.AssetStreamStats
import com.example.linkpoint.protocol.ChatEmoteFormatter
import com.example.linkpoint.protocol.ConnectionHealthSnapshot
import com.example.linkpoint.protocol.LludpPackets.NeighborSimulatorEndpoint
import com.example.linkpoint.protocol.NetworkDiagnosticReport
import com.example.linkpoint.protocol.NetworkErrorCategory
import com.example.linkpoint.protocol.ScriptAndEconomyProtocol
import com.example.linkpoint.protocol.SimulatorFeatures
import com.example.linkpoint.protocol.SlAssetType
import com.example.linkpoint.protocol.SlFolderType
import com.example.linkpoint.protocol.SlInventoryType
import com.example.linkpoint.render.RenderSceneSnapshot
import com.example.linkpoint.rlv.RlvUiSnapshot
import com.example.linkpoint.scene.AvatarHudSlotState
import com.example.linkpoint.scene.CameraMode
import com.example.linkpoint.scene.HudSafeRect
import com.example.linkpoint.scene.ProjectedNametag
import com.example.linkpoint.scene.SceneObject
import com.example.linkpoint.scene.Vec3
import java.util.UUID

sealed class ConnectionState {
    data object Disconnected : ConnectionState()
    data class Connecting(
        val stage: String,
        val progress: Float,
        val attempt: Int = 1,
        val maxAttempts: Int = 3
    ) : ConnectionState()
    data class Connected(
        val gridName: String,
        val regionName: String,
        val avatarName: String,
        val agentId: UUID,
        val simIp: String,
        val simPort: Int,
        val pingMs: Int = 42,
        val simDilation: Float = 1.0f
    ) : ConnectionState()
    data class LocalSandbox(
        val regionName: String = "Linkpoint Archipelago (Local Sandbox)",
        val avatarName: String = "Sandbox Explorer"
    ) : ConnectionState()
    data class MfaRequired(
        val gridName: String,
        val message: String,
        val mfaHash: String = "",
        val diagnostics: List<String> = emptyList()
    ) : ConnectionState()
    data class Error(
        val message: String,
        val category: NetworkErrorCategory = NetworkErrorCategory.UNKNOWN,
        val recoveryHint: String = category.recoveryHint,
        val canRetry: Boolean = true,
        val attemptsUsed: Int = 1,
        val diagnostics: List<String> = emptyList()
    ) : ConnectionState()
}

data class GridReachability(
    val isChecking: Boolean = false,
    val isReachable: Boolean? = null,
    val latencyMs: Long = -1L,
    val note: String = ""
)

enum class ChatRange(val label: String, val packetType: Byte) {
    WHISPER("Whisper", 0),
    SAY("Say", 1),
    SHOUT("Shout", 2)
}

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val speaker: String,
    val text: String,
    val channel: Int = 0,
    val isSystem: Boolean = false,
    val isFromHud: Boolean = false,
    val isEmote: Boolean = !isSystem && !isFromHud && ChatEmoteFormatter.isEmoteMessage(text),
    val sourceAgentId: UUID? = null,
    val timestampMs: Long = System.currentTimeMillis()
) {
    val displayBody: String
        get() = if (isEmote) ChatEmoteFormatter.analyze(text).displayBody else text

    fun formattedLine(): String =
        if (isSystem) text else ChatEmoteFormatter.formatLine(speaker, text, isEmote)
}

data class ImConversation(
    val sessionId: UUID,
    val peerAgentId: UUID,
    val peerName: String,
    val messages: List<ChatMessage> = emptyList(),
    val unreadCount: Int = 0,
    val isPeerTyping: Boolean = false
)

data class FriendEntry(
    val agentId: UUID,
    val name: String,
    val isOnline: Boolean = false,
    val rightsGiven: Int = 1,
    val rightsHas: Int = 1
)

data class GroupChatSession(
    val sessionId: UUID,
    val groupName: String,
    val messages: List<ChatMessage> = emptyList(),
    val unreadCount: Int = 0,
    val isJoined: Boolean = true,
    val isPendingInvite: Boolean = false
)

data class TeleportOfferPrompt(
    val fromAgentId: UUID,
    val fromName: String,
    val lureId: UUID,
    val message: String,
    val isTeleportRequest: Boolean = false
)

data class FriendshipOfferPrompt(
    val fromAgentId: UUID,
    val fromName: String,
    val sessionId: UUID,
    val message: String
)

data class NearbyAvatarInfo(
    val agentId: UUID,
    val localId: Int,
    val name: String,
    val position: Vec3,
    val distanceMeters: Float,
    val altitudeDelta: Float,
    val bearingDeg: Int,
    val isFlying: Boolean
)

data class InventoryEntry(
    val id: UUID,
    val parentId: UUID,
    val name: String,
    val isFolder: Boolean,
    val assetType: Int, // SlAssetType (llassettype.h): 0=Texture, 3=Landmark, 5=Clothing, 6=Object, 7=Notecard, 10=LSL, 13=Bodypart, 20=Anim, 49=Mesh, 57=Material
    val isWorn: Boolean = false,
    val attachmentPoint: Int = 0,
    val assetId: UUID? = null,
    val inventoryType: Int = -1 // SlInventoryType (llinventorytype.h): distinct from assetType
    val assetType: Int, // SlAssetType code for items; folder preferred type code for folders
    val description: String = "",
    val invType: Int = 0,
    val flags: Int = 0,
    val wearableType: Int? = null,
    val linkedItemId: UUID? = null,
    val folderType: Int = -1
) {
    /** Strictly the category `folder_id` when [isFolder] is true; never conflated with [itemId] or [assetId]. */
    val folderId: UUID? get() = if (isFolder) id else null

    /** Strictly the inventory `item_id` when [isFolder] is false; never conflated with [folderId] or [assetId]. */
    val itemId: UUID? get() = if (!isFolder) id else null
    val slAssetType: SlAssetType
        get() = if (isFolder) SlAssetType.CATEGORY else SlAssetType.fromCode(assetType)
    val slInventoryType: SlInventoryType
        get() = if (isFolder) SlInventoryType.CATEGORY else SlInventoryType.fromCode(invType)
    val slFolderType: SlFolderType
        get() = SlFolderType.fromCode(if (folderType != -1) folderType else assetType)
}
data class NotecardViewerState(
    val itemId: UUID,
    val assetId: UUID?,
    val title: String,
    val body: String = "",
    val isLoading: Boolean = false,
    val error: String? = null
)
data class TexturePreviewState(
    val textureId: UUID?,
)

data class MapRegionTile(
    val gridX: Int,
    val gridY: Int,
    val name: String,
    val accessLabel: String,
    val agentCount: Int
)

data class ScriptDialogPrompt(
    val objectName: String,
    val message: String,
    val buttons: List<String>,
    val channel: Int,
    val isTextBox: Boolean = false,
    val objectId: UUID? = null,
    val ownerName: String = ""
)

data class ScriptPermissionPrompt(
    val taskId: UUID,
    val itemId: UUID,
    val objectName: String,
    val ownerName: String,
    val questions: Int,
    val experienceId: UUID = UUID(0L, 0L),
    val permissions: List<ScriptAndEconomyProtocol.LslPermissionInfo> =
        ScriptAndEconomyProtocol.decodePermissionFlags(questions),
    val hasDebitPermission: Boolean = ScriptAndEconomyProtocol.hasDebitPermission(questions)
)

/**
 * Immutable ViewerStore projection consumed by Jetpack Compose screens & floaters.
 */
data class ViewerState(
    val connection: ConnectionState = ConnectionState.Disconnected,
    val connectionHealth: ConnectionHealthSnapshot = ConnectionHealthSnapshot(),
    val assetStats: AssetStreamStats = AssetStreamStats(),
    val isRunningDiagnostics: Boolean = false,
    val diagnosticReport: NetworkDiagnosticReport? = null,
    val grids: List<GridConfigEntity> = emptyList(),
    val selectedGridId: String = "sl_agni",
    val gridStatusMap: Map<String, GridReachability> = emptyMap(),
    val savedAccounts: List<SavedAccountEntity> = emptyList(),
    val savedLandmarks: List<LandmarkCacheEntity> = emptyList(),
    val design: PersonalDesignState = PersonalDesignState(),
    val hasCustomPreset: Boolean = false,

    // In-World Telemetry & Controls
    val fps: Int = 60,
    val avatarPosition: Vec3 = Vec3(128f, 124f, 25f),
    val parcelName: String = "Welcome Plaza",
    val isFlying: Boolean = false,
    val isSitting: Boolean = false,
    val sittingOnObjectId: UUID? = null,
    val cameraMode: CameraMode = CameraMode.FOLLOW,
    val rlvSnapshot: RlvUiSnapshot = RlvUiSnapshot(),

    // Active Floaters & Dual-Layer HUD state
    val activeFloater: DockToolId? = null,
    val hudEditMode: Boolean = false,
    val hudSlotStates: Map<Int, AvatarHudSlotState> = emptyMap(),
    val sceneSnapshot: RenderSceneSnapshot = RenderSceneSnapshot(),
    val selectedObject: SceneObject? = null,
    val editLinkedParts: Boolean = false,
    val buildSelectionIds: List<Int> = emptyList(),
    val selectedAvatarId: UUID? = null,
    val projectedNametags: List<ProjectedNametag> = emptyList(),
    val textureRevision: Int = 0,
    val activeKeyboardHint: String? = null,

    // Social, Map & Inventory stores
    val localChat: List<ChatMessage> = emptyList(),
    val imConversations: List<ImConversation> = emptyList(),
    val activeImSessionId: UUID? = null,
    val groupChats: List<GroupChatSession> = emptyList(),
    val activeGroupSessionId: UUID? = null,
    val friends: List<FriendEntry> = emptyList(),
    val incomingTeleportOffer: TeleportOfferPrompt? = null,
    val incomingFriendshipOffer: FriendshipOfferPrompt? = null,
    val mutedAgentIds: Set<UUID> = emptySet(),
    val nearbyAvatars: List<NearbyAvatarInfo> = emptyList(),
    val inventoryEntries: List<InventoryEntry> = emptyList(),
    val expandedFolderIds: Set<UUID> = emptySet(),
    val currentOutfitFolderId: UUID? = null,
    val cofVersion: Int = 0,
    val activeNotecard: NotecardViewerState? = null,
    val activeTexturePreview: TexturePreviewState? = null,
    val mapRegions: List<MapRegionTile> = emptyList(),
    val worldManagement: WorldManagementState = WorldManagementState(),
    val lindenBalance: Int = 2500,
    val lindenBalance: Int? = null,
    val simulatorFeatures: SimulatorFeatures? = null,
    val neighborSimulators: Map<Long, NeighborSimulatorEndpoint> = emptyMap(),
    val isTeleporting: Boolean = false,
    val teleportStatusMessage: String? = null,
    val mapTargetRegion: String = "",
    val mapTargetX: Int = 128,
    val mapTargetY: Int = 128,
    val mapTargetZ: Int = 25,
    val mapTargetRevision: Int = 0,
    val scriptDialog: ScriptDialogPrompt? = null,
    val toastMessage: String? = null,
    val audioVoice: AudioVoiceState = AudioVoiceState()
    val activeNotecardPreview: Pair<String, String>? = null,
    val scriptQuestion: ScriptPermissionPrompt? = null,
)

typealias ViewerUiState = ViewerState

/**
 * Computes the normalized unobstructed HudSafeRect [0..1] for OpenGL Avatar Attachment HUDs (slots 31..38)
 * based on user-configured DockPosition, TelemetryPosition, active Floater, and Expanded/Compact form factor.
 */
object AdaptiveHudCoordinator {
    fun computeSafeRect(
        design: PersonalDesignState,
        activeFloater: DockToolId?,
        isWideScreen: Boolean
    ): HudSafeRect {
        var left = 0.03f
        var right = 0.97f
        var top = 0.06f
        var bottom = 0.94f

        when (design.telemetryPosition) {
            TelemetryPosition.TOP -> top = 0.09f
            TelemetryPosition.BOTTOM -> bottom = 0.89f
            TelemetryPosition.COMPACT -> top = 0.08f
        }

        when (design.dockPosition) {
            DockPosition.RIGHT -> right -= if (isWideScreen) 0.07f else 0.11f
            DockPosition.LEFT -> left += if (isWideScreen) 0.07f else 0.11f
            DockPosition.BOTTOM -> bottom -= if (isWideScreen) 0.09f else 0.10f
        }

        if (activeFloater != null) {
            if (isWideScreen) {
                // Docked side floater occupies right or left pane; shrink HUD safe rect clear of it
                if (design.dockPosition == DockPosition.LEFT) {
                    left = (left + 0.36f).coerceAtMost(0.52f)
                } else {
                    right = (right - 0.36f).coerceAtLeast(0.48f)
                }
            } else {
                // Compact bottom sheet occupies lower half; keep Avatar Attachment HUDs in upper viewport
                bottom = bottom.coerceAtMost(0.46f)
            }
        }
        return HudSafeRect(
            left = left.coerceIn(0.02f, 0.55f),
            top = top.coerceIn(0.05f, 0.30f),
            right = right.coerceIn(0.45f, 0.98f),
            bottom = bottom.coerceIn(0.35f, 0.96f)
        )
    }
}
