package com.example.linkpoint.protocol

import com.example.linkpoint.management.Ais3OutfitProtocol
import com.example.linkpoint.management.Ais3OutfitSaveResult
import com.example.linkpoint.management.GroupMembershipInfo
import com.example.linkpoint.management.LindenNotecardCodec
import com.example.linkpoint.management.NotecardCapProtocol
import com.example.linkpoint.management.NotecardUploadResult
import com.example.linkpoint.management.OutfitSavePlan
import com.example.linkpoint.management.WorldManagementPackets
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
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.URI
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

data class CapsAttachmentTransform(
    val objectId: UUID? = null,
    val itemId: UUID? = null,
    val localId: Int = 0,
    val agentId: UUID? = null,
    val parentId: Int = 0,
    val attachmentPoint: Int = 0,
    val positionOffset: com.example.linkpoint.scene.Vec3? = null,
    val rotationOffset: com.example.linkpoint.scene.Quat? = null,
    val scale: com.example.linkpoint.scene.Vec3? = null,
    val name: String? = null,
    val meshAssetId: UUID? = null,
    val sculptTextureId: UUID? = null,
    val particleTextureId: UUID? = null,
    val animAssetId: UUID? = null
)

/**
 * Per-region capability flags advertised by a Second Life or OpenSimulator region's
 * `SimulatorFeatures` HTTP capability. Must be cleared and re-fetched on every region change.
 */
data class SimulatorFeatures(
    val meshRezEnabled: Boolean = false,
    val meshUploadEnabled: Boolean = false,
    val physicsShapeTypes: Set<String> = emptySet(),
    val pbrMaterialEnabled: Boolean = false,
    val renderMaterialsEnabled: Boolean = false,
    val voiceServerType: String = "",
    val maxMaterialsPerTransaction: Int = 0,
    val bakesOnMeshEnabled: Boolean = false,
    val animatedObjectsAllowed: Boolean = false,
    val regionSizeX: Int = 256,
    val regionSizeY: Int = 256
) {
    val isWebRtcVoice: Boolean
        get() = voiceServerType.equals("webrtc", ignoreCase = true)
}
 * Request descriptor for creating an AISv3 symbolic link (`AT_LINK = 24` or `AT_LINK_FOLDER = 25`)
 * inside an inventory folder such as the `Current Outfit` (`COF`) folder via `InventoryAPIv3`.
data class AisLinkRequest(
    val linkedId: UUID,
    val assetType: SlAssetType = SlAssetType.LINK,
    val inventoryType: SlInventoryType = SlInventoryType.WEARABLE,
    val name: String,
    val description: String = ""
)

/**
 * Result of an AISv3 (`InventoryAPIv3`) mutation (`CreateInventory`, `RemoveItem`, `SlamFolder`).
data class AisMutationResult(
    val success: Boolean,
    val createdLinks: List<FetchedInventoryLink> = emptyList(),
    val categoryVersions: Map<UUID, Int> = emptyMap(),
    val statusCode: Int = 0
 * Result of synchronizing an outfit change through Agni AISv3 (`InventoryAPIv3` + `IncrementCOFVersion`)
 * or falling back to OpenSimulator LLUDP `AgentIsNowWearing` (`0xFFFF017F`).
data class OutfitCofSyncResult(
    val usedAis3Cof: Boolean,
    val usedUdpFallback: Boolean,
    val createdLinkItemId: UUID? = null,
    val removedLinkItemIds: List<UUID> = emptyList(),
    val updatedCofVersion: Int? = null

sealed class CapsEvent {
    data class TeleportFinish(val simIp: String, val simPort: Int, val seedCap: String, val regionHandle: Long) : CapsEvent()
    data class SimulatorFeaturesUpdated(
        val features: com.example.linkpoint.audio.SlVoiceWebRtcProtocol.SimulatorVoiceFeatures,
        val rawFeatures: LlsdValue.MapVal
    ) : CapsEvent()
    data class ParcelProperties(
        val parcelName: String,
        val parcelDesc: String,
        val localId: Int = 0,
        val musicUrl: String = "",
        val mediaUrl: String = "",
        val sequenceId: Int = 0
    ) : CapsEvent()
    data class ParcelVoiceInfoUpdate(
        val info: com.example.linkpoint.audio.SlVoiceWebRtcProtocol.ParcelVoiceInfo
    ) : CapsEvent()
    data class ScriptDialog(val objectName: String, val message: String, val buttons: List<String>, val channel: Int) : CapsEvent()
    data class SimulatorFeaturesReceived(val features: SimulatorFeatures) : CapsEvent()
    data class TeleportFinish(
        val simIp: String,
        val simPort: Int,
        val seedCap: String,
        val regionHandle: Long,
        val locationId: Int = 0,
        val teleportFlags: Int = 0
    data class CrossedRegion(
        val position: com.example.linkpoint.scene.Vec3? = null,
        val lookAt: com.example.linkpoint.scene.Vec3? = null
    data class TeleportFailed(val reason: String) : CapsEvent()
    data class ParcelProperties(val parcelName: String, val parcelDesc: String) : CapsEvent()
    data class ScriptDialog(
        val objectName: String,
        val message: String,
        val buttons: List<String>,
        val channel: Int,
        val isTextBox: Boolean = false,
        val objectId: UUID? = null,
        val ownerName: String = ""
    data class MoneyBalanceUpdated(
        val moneyBalance: Int,
        val transactionSuccess: Boolean = true,
        val description: String = ""
    data class AttachmentsUpdated(val updates: List<CapsAttachmentTransform>) : CapsEvent()
    data class AgentGroupDataUpdate(val agentId: UUID?, val groups: List<GroupMembershipInfo>) : CapsEvent()
    data class ChatterBoxInvitationReceived(
        val sessionId: UUID,
        val sessionName: String,
        val fromAgentId: UUID?,
        val fromName: String,
        val message: String
    ) : CapsEvent()
    data class ChatterBoxSessionEventReceived(
        val success: Boolean,
        val fromAgentId: UUID? = null,
        val fromName: String? = null,
        val chatMessage: String? = null
    data class EnvironmentUpdated(val settings: com.example.linkpoint.scene.RegionEnvironmentSettings) : CapsEvent()
    data class RenderMaterialsUpdated(val materials: Map<UUID, com.example.linkpoint.scene.FaceMaterialParams>) : CapsEvent()
    data class GenericNotice(val title: String, val message: String) : CapsEvent()
    data class HealthChanged(
        val status: LayerHealthStatus,
        val detail: String,
        val resolvedCount: Int,
        val errorCategory: NetworkErrorCategory? = null
    ) : CapsEvent()
    data class CapsError(
        val layer: ProtocolLayer,
        val category: NetworkErrorCategory,
        val message: String,
        val technicalDetail: String
    ) : CapsEvent()
}

data class CapsNegotiationResult(
    val capabilities: Map<String, String>,
    val errorCategory: NetworkErrorCategory? = null,
    val errorMessage: String? = null,
    val attemptsUsed: Int = 1,
    val diagnostics: List<String> = emptyList()
)

data class FetchedInventoryItem(
    val itemId: UUID,
    val parentId: UUID,
    val name: String,
    val assetType: Int,
    val description: String,
    val assetId: UUID? = null,
    val inventoryType: Int = -1
)

/**
 * Manages Second Life & OpenSimulator HTTP Capabilities (CAPS) with AISv3 (`InventoryAPIv3` /
 * `LibraryAPIv3`), `IncrementCOFVersion`, exponential-backoff retries, live `EventQueueGet`
 * health tracking, and OpenSim capability fallbacks.
 */
class CapabilityManager(
    private val httpClient: OkHttpClient = NetworkResilience.buildResilientOkHttpClient(
        http1Only = true,
        followRedirects = true,
        connectTimeoutSec = 15,
        readTimeoutSec = 42,
        writeTimeoutSec = 15
    ),
    private val seedHttpClient: OkHttpClient = NetworkResilience.buildResilientOkHttpClient(
        http1Only = true,
        followRedirects = false,
        connectTimeoutSec = 10,
        readTimeoutSec = 12,
        writeTimeoutSec = 10
    )
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _capsEvents = MutableSharedFlow<CapsEvent>(extraBufferCapacity = 64)
    val capsEvents: SharedFlow<CapsEvent> = _capsEvents.asSharedFlow()

    private val capabilities = ConcurrentHashMap<String, String>()
    private var eventQueueJob: Job? = null
    @Volatile private var lastSeedUrl: String = ""
    @Volatile private var cachedSimulatorFeatures: LlsdValue.MapVal? = null
    @Volatile private var _simulatorFeatures: SimulatorFeatures? = null

    val simulatorFeatures: SimulatorFeatures?
        get() = _simulatorFeatures

    companion object {
        const val CAP_SIMULATOR_FEATURES = "SimulatorFeatures"
        const val CAP_PROVISION_VOICE_ACCOUNT = "ProvisionVoiceAccountRequest"
        const val CAP_PARCEL_VOICE_INFO = "ParcelVoiceInfoRequest"
        const val CAP_VOICE_SIGNALING = "VoiceSignalingRequest"
        const val CAP_SL_VOICE_WEBRTC = "SLVoiceWebRTC"

        private val LLSD_XML_MEDIA = "application/llsd+xml; charset=utf-8".toMediaType()
        val REQUESTED_CAPS = listOf(
            "EventQueueGet",
            "InventoryAPIv3",
            "LibraryAPIv3",
            "IncrementCOFVersion",
        val REQUESTED_CAPS: List<String> = listOf(
            CAP_SIMULATOR_FEATURES,
        internal val REQUESTED_CAPS = listOf(

        const val CAP_INVENTORY_API_V3 = "InventoryAPIv3"
        const val CAP_LIBRARY_API_V3 = "LibraryAPIv3"
        const val CAP_FETCH_LIB_2 = "FetchLib2"
        const val CAP_FETCH_LIB_DESCENDENTS_2 = "FetchLibDescendents2"
        const val CAP_INCREMENT_COF_VERSION = "IncrementCOFVersion"
            "SimulatorFeatures",
            "RenderMaterials",
            "FetchInventoryDescendents2",
            "FetchInventory2",
            CAP_FETCH_LIB_2,
            CAP_FETCH_LIB_DESCENDENTS_2,
            CAP_INVENTORY_API_V3,
            CAP_LIBRARY_API_V3,
            CAP_INCREMENT_COF_VERSION,
            "ViewerAsset",
            "GetTexture",
            "GetMesh2",
            "GetMesh",
            "RenderMaterials",
            "GetDisplayNames",
            "AvatarRenderInfo",
            "AgentProfile",
            "UpdateAvatarAppearance",
            "AttachmentResources",
            "UpdateAgentInformation",
            "GroupAPIv1",
            "GroupMemberData",
            "ChatSessionRequest",
            "GroupAPIv1",
            "GroupMemberData",
            "AcceptFriendship",
            "DeclineFriendship",
            "MapLayer",
            "EnvironmentSettings",
            "SimulatorFeatures",
            "UpdateNotecardAgentInventory",
            "UpdateNotecardTaskInventory",
            "CopyInventoryFromNotecard",
            "ParcelPropertiesUpdate"
            CAP_PROVISION_VOICE_ACCOUNT,
            CAP_PARCEL_VOICE_INFO,
            CAP_VOICE_SIGNALING,
            CAP_SL_VOICE_WEBRTC
        )

        /**
         * Parses an `EventQueueGet` LLSD `ParcelProperties` event body (`ParcelData` array/map or flat map),
         * extracting `LocalID`, `SequenceID`, `Name`, `Desc`, `MusicURL`, and `MediaURL` (supporting LLSD
         * `string`, `uri`, and UTF-8 `binary` representations).
         */
        fun parseCapsParcelProperties(body: LlsdValue): CapsEvent.ParcelProperties? {
            val parcelNode = when (val pd = body["ParcelData"]) {
                is LlsdValue.ArrayVal -> pd.items.firstOrNull() as? LlsdValue.MapVal
                is LlsdValue.MapVal -> pd
                else -> body as? LlsdValue.MapVal
            } ?: return null

            val recognizedKeys = setOf(
                "LocalID", "local_id",
                "Name", "name", "parcel_name",
                "Desc", "desc",
                "MusicURL", "music_url",
                "MediaURL", "media_url",
                "SequenceID", "sequence_id"
            )
            if (parcelNode.entries.keys.none { it in recognizedKeys }) return null

            fun extractText(vararg keys: String): String {
                for (key in keys) {
                    val v = parcelNode.entries[key] ?: continue
                    val raw = when (v) {
                        is LlsdValue.Str -> v.value
                        is LlsdValue.Uri -> v.value
                        is LlsdValue.Binary -> {
                            val n = v.bytes.indexOf(0.toByte()).let { if (it >= 0) it else v.bytes.size }
                            String(v.bytes, 0, n, Charsets.UTF_8)
                        }
                        is LlsdValue.Undef -> continue
                        else -> v.asString()
                    }
                    return raw.trim()
                }
                return ""
            }

            fun extractSignedInt(default: Int = 0, vararg keys: String): Int {
                for (key in keys) {
                    val v = parcelNode.entries[key] ?: continue
                    if (v !is LlsdValue.Undef) return v.asInt(default)
                }
                return default
            }

            return CapsEvent.ParcelProperties(
                parcelName = extractText("Name", "name", "parcel_name"),
                parcelDesc = extractText("Desc", "desc", "description"),
                localId = extractSignedInt(0, "LocalID", "local_id"),
                musicUrl = extractText("MusicURL", "music_url"),
                mediaUrl = extractText("MediaURL", "media_url"),
                sequenceId = extractSignedInt(0, "SequenceID", "sequence_id")
            )
        }

            "RenderMaterials",
            "ExtEnvironment"
         * Parses a Second Life / OpenSimulator `SimulatorFeatures` LLSD map into typed
         * per-region capability flags (`MeshRezEnabled`, `PhysicsShapeTypes`,
         * `PBRMaterialEnabled` / `RenderMaterials`, `VoiceServerType`, `MaxMaterialsPerTransaction`).
        fun parseSimulatorFeatures(
            body: LlsdValue,
            negotiatedCapabilities: Map<String, String> = emptyMap()
        ): SimulatorFeatures? {
            if (body !is LlsdValue.MapVal) return null
            val meshRez = firstDefined(body, "MeshRezEnabled", "mesh_rez_enabled")?.asBool(false) ?: false
            val meshUpload = firstDefined(body, "MeshUploadEnabled", "mesh_upload_enabled")?.asBool(false) ?: false
            val physNode = firstDefined(body, "PhysicsShapeTypes", "physics_shape_types") ?: LlsdValue.Undef
            val physicsShapes: Set<String> = when (physNode) {
                is LlsdValue.MapVal -> physNode.entries
                    .filter { (_, v) -> v.asBool(false) }
                    .keys
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .toSet()
                is LlsdValue.ArrayVal -> physNode.items
                    .map { it.asString().trim() }
                is LlsdValue.Bool -> if (physNode.value) setOf("prim", "convex", "none") else emptySet()
                is LlsdValue.Str -> physNode.value
                    .split(',')
                else -> emptySet()
            val pbrEnabled = firstDefined(
                body,
                "PBRMaterialEnabled",
                "PBRMaterialsEnabled",
                "pbr_materials",
                "ModifyMaterialEnabled"
            )?.asBool(false) ?: false
            val renderMatNode = firstDefined(body, "RenderMaterials", "RenderMaterialsCapability") ?: LlsdValue.Undef
            val renderMatFlag = when (renderMatNode) {
                is LlsdValue.Bool -> renderMatNode.value
                is LlsdValue.IntVal -> renderMatNode.value > 0
                is LlsdValue.LongVal -> renderMatNode.value > 0L
                is LlsdValue.Real -> renderMatNode.value > 0.0
                is LlsdValue.MapVal -> renderMatNode.entries.isNotEmpty()
                is LlsdValue.Str -> renderMatNode.asBool(false) || (renderMatNode.value.trim().toDoubleOrNull() ?: 0.0) > 0.0
                else -> false
            val renderMaterialsEnabled = renderMatFlag || pbrEnabled || negotiatedCapabilities.containsKey("RenderMaterials")
            val voiceType = firstString(body, "VoiceServerType", "voice_server_type", "voice-server-type").orEmpty()
            val maxMatDirect = firstDefined(body, "MaxMaterialsPerTransaction", "max_materials_per_transaction")
                ?: (body["RenderMaterials"] as? LlsdValue.MapVal)?.get("MaxMaterialsPerTransaction")?.takeIf { it !is LlsdValue.Undef }
            val maxMaterialsPerTx = (maxMatDirect?.asInt(0) ?: 0).coerceAtLeast(0)
            val bomEnabled = firstDefined(body, "BakesOnMeshEnabled", "bakes_on_mesh_enabled")?.asBool(false) ?: false
            val animNode = body["AnimatedObjects"]
            val animAllowed = when (animNode) {
                is LlsdValue.MapVal -> animNode["AllowedAnimatedObjects"].asBool(false)
                else -> animNode.asBool(false)
            val sizeX = (firstDefined(body, "RegionSizeX")?.asInt(256) ?: 256).coerceIn(256, 4096)
            val sizeY = (firstDefined(body, "RegionSizeY")?.asInt(256) ?: 256).coerceIn(256, 4096)
            return SimulatorFeatures(
                meshRezEnabled = meshRez,
                meshUploadEnabled = meshUpload,
                physicsShapeTypes = physicsShapes,
                pbrMaterialEnabled = pbrEnabled,
                renderMaterialsEnabled = renderMaterialsEnabled,
                voiceServerType = voiceType,
                maxMaterialsPerTransaction = maxMaterialsPerTx,
                bakesOnMeshEnabled = bomEnabled,
                animatedObjectsAllowed = animAllowed,
                regionSizeX = sizeX,
                regionSizeY = sizeY
        private fun firstDefined(node: LlsdValue, vararg keys: String): LlsdValue? {
            for (k in keys) {
                val v = node[k]
                if (v !is LlsdValue.Undef) return v
            return null
         * Formats the canonical COF clothing layer order description string (`@<type><index>`, e.g. `@800`)
         * matching `build_order_string` in `indra/newview/llappearancemgr.cpp`.
        fun buildCofOrderDescription(wearableTypeCode: Int, layerIndex: Int = 0): String =
            "@%d%02d".format(wearableTypeCode.coerceAtLeast(0), layerIndex.coerceIn(0, 99))
        /**
         * Parses Second Life / OpenSimulator CAPS LLSD attachment payloads (EventQueueGet or HTTP CAPS)
         * extracting joint-relative position and rotation offsets, attachment point IDs (by integer,
         * nibble-swapped state byte, or joint/point name), and parent/avatar bindings.
         */
        fun parseCapsAttachmentUpdates(body: LlsdValue): List<CapsAttachmentTransform> {
            val topAgentId = firstUuid(body, "agent_id", "avatar_id", "AgentID", "AvatarID")
            val entries = mutableListOf<LlsdValue>()
            val listKeys = listOf("attachments", "AttachmentData", "ObjectData", "objects", "items", "entries")
            for (k in listKeys) {
                val sub = body[k]
                if (sub is LlsdValue.ArrayVal && sub.items.isNotEmpty()) {
                    entries.addAll(sub.items)
                }
            }
            if (entries.isEmpty()) {
                when (body) {
                    is LlsdValue.ArrayVal -> entries.addAll(body.items)
                    is LlsdValue.MapVal -> entries.add(body)
                    else -> Unit
                }
            }

            val results = mutableListOf<CapsAttachmentTransform>()
            val zeroUuid = UUID(0L, 0L)
            for (entry in entries) {
                if (entry !is LlsdValue.MapVal) continue
                // Keep in-world objectId, inventory itemId, and underlying asset UUIDs strictly separate
                val objId = firstUuid(entry, "object_id", "id", "FullID", "ObjectID", "uuid")
                    ?.takeIf { it != zeroUuid }
                val itemId = firstUuid(entry, "item_id", "ItemID", "attach_item_id")
                    ?.takeIf { it != zeroUuid }
                val localId = firstInt(entry, "local_id", "LocalID")
                val agentId = firstUuid(entry, "agent_id", "avatar_id", "AgentID", "AvatarID") ?: topAgentId
                val parentId = firstInt(entry, "parent_id", "ParentID")
                val attachPoint = extractAttachmentPoint(entry, parentId)
                val posOffset = firstVec3(entry, "position", "offset", "pos", "Position", "attach_pos", "attachment_offset")
                val rotOffset = firstQuat(entry, "rotation", "rot", "quat", "Rotation", "attach_rot", "attachment_rotation")
                val scale = firstVec3(entry, "scale", "Scale")
                val name = firstString(entry, "name", "Name", "object_name")
                val meshId = firstUuid(entry, "mesh_id", "mesh_asset_id", "MeshID")
                    ?.takeIf { it != zeroUuid && it != itemId }
                val sculptTexId = firstUuid(entry, "sculpt_texture_id", "sculpt_id", "SculptTextureID")
                    ?.takeIf { it != zeroUuid && it != itemId }
                val partTexId = firstUuid(entry, "particle_texture_id", "ParticleTextureID")
                    ?.takeIf { it != zeroUuid && it != itemId }
                val animId = firstUuid(entry, "anim_id", "animation_id", "AnimID")
                    ?.takeIf { it != zeroUuid && it != itemId }

                // Only emit records that identify an attachment or carry a valid attachment point
                val hasAttachmentIdentity = attachPoint in 1..56 || (agentId != null && (posOffset != null || rotOffset != null))
                if (hasAttachmentIdentity && (objId != null || itemId != null || localId != 0)) {
                    results.add(
                        CapsAttachmentTransform(
                            objectId = objId,
                            itemId = itemId,
                            localId = localId,
                            agentId = agentId,
                            parentId = parentId,
                            attachmentPoint = attachPoint,
                            positionOffset = posOffset,
                            rotationOffset = rotOffset,
                            scale = scale,
                            name = name,
                            meshAssetId = meshId,
                            sculptTextureId = sculptTexId,
                            particleTextureId = partTexId,
                            animAssetId = animId
                        )
                    )
                }
            }
            return results
        }

        /**
         * Parses `FetchInventoryDescendents2` LLSD XML keeping `item_id`, `parent_id` (`folder_id`),
         * and `asset_id` as distinct UUIDs alongside separate `type` (`AssetType`) and `inv_type` (`InventoryType`).
         */
        internal fun parseFetchInventoryDescendentsResponse(
            xmlBody: String,
            fallbackFolderId: UUID
        ): List<FetchedInventoryItem> {
            val zeroUuid = UUID(0L, 0L)
            val items = mutableListOf<FetchedInventoryItem>()
            val parsed = LlsdCodec.parseXml(xmlBody)
            parsed["folders"].asList().forEach { folder ->
                val resolvedFolderId = folder["folder_id"].asUuidOrNull()?.takeIf { it != zeroUuid } ?: fallbackFolderId
                folder["items"].asList().forEach { item ->
                    val itemId = item["item_id"].asUuidOrNull()?.takeIf { it != zeroUuid } ?: return@forEach
                    val parentId = item["parent_id"].asUuidOrNull()?.takeIf { it != zeroUuid } ?: resolvedFolderId
                    val assetId = item["asset_id"].asUuidOrNull()?.takeIf { it != zeroUuid && it != itemId }
                    items.add(
                        FetchedInventoryItem(
                            itemId = itemId,
                            parentId = parentId,
                            name = item["name"].asString("Unnamed Item"),
                            assetType = item["type"].asInt(0),
                            description = item["desc"].asString(),
                            assetId = assetId,
                            inventoryType = item["inv_type"].asInt(-1)
                        )
                    )
                }
            }
            return items
        }

        private fun extractAttachmentPoint(entry: LlsdValue, parentId: Int): Int {
            val keys = listOf("attachment_point", "attach_point", "point_id", "AttachmentPoint", "point", "joint", "joint_name")
            for (k in keys) {
                val v = entry[k]
                if (v is LlsdValue.Undef) continue
                when (v) {
                    is LlsdValue.IntVal -> if (v.value in 1..56) return v.value
                    is LlsdValue.Real -> {
                        val iv = v.value.toInt()
                        if (iv in 1..56) return iv
                    }
                    is LlsdValue.Str -> {
                        val resolved = com.example.linkpoint.scene.AvatarSkeletonHierarchy.resolveAttachmentPointIdByName(v.value)
                        if (resolved in 1..56) return resolved
                    }
                    else -> Unit
                }
            }
            val stateVal = entry["state"].takeIf { it !is LlsdValue.Undef } ?: entry["State"]
            if (stateVal is LlsdValue.IntVal) {
                val decoded = SlBinaryParsers.decodeAttachmentPoint(stateVal.value, if (parentId != 0) parentId else 1)
                if (decoded in 1..56) return decoded
            }
            return 0
        }

        private fun firstUuid(node: LlsdValue, vararg keys: String): UUID? {
            for (k in keys) {
                node[k].asUuidOrNull()?.let { return it }
            }
            return null
        }

        private fun firstInt(node: LlsdValue, vararg keys: String): Int {
            for (k in keys) {
                val v = node[k]
                if (v !is LlsdValue.Undef) {
                    val parsed = v.asInt(0)
                    if (parsed != 0) return parsed
                }
            }
            return 0
        }

        private fun firstString(node: LlsdValue, vararg keys: String): String? {
            for (k in keys) {
                val v = node[k]
                if (v is LlsdValue.Str && v.value.isNotBlank()) return v.value.trim()
            }
            return null
        }

        private fun firstVec3(node: LlsdValue, vararg keys: String): com.example.linkpoint.scene.Vec3? {
            for (k in keys) {
                node[k].asVec3OrNull()?.let { return it }
            }
            return null
        }

        private fun firstQuat(node: LlsdValue, vararg keys: String): com.example.linkpoint.scene.Quat? {
            for (k in keys) {
                node[k].asQuatOrNull()?.let { return it }
            }
            return null
        }

        /**
         * Builds a canonical Second Life `RenderMaterials` POST request LLSD payload containing
         * `"Zipped"` (zlib-compressed binary LLSD array of 16-byte material UUIDs) and `"MaterialIDs"`
         * for cross-grid SL + OpenSimulator compatibility.
         */
        fun buildRenderMaterialsRequestLlsd(materialIds: Collection<UUID>): LlsdValue {
            val unique = materialIds.filter { it != UUID(0L, 0L) }.distinct()
            val binItems = unique.map { id ->
                val bb = java.nio.ByteBuffer.allocate(16).order(java.nio.ByteOrder.BIG_ENDIAN)
                bb.putLong(id.mostSignificantBits)
                bb.putLong(id.leastSignificantBits)
                LlsdValue.Binary(bb.array())
            }
            val rawBinLlsd = LlsdCodec.toBinary(LlsdValue.ArrayVal(binItems), includeHeader = false)
            val deflated = java.io.ByteArrayOutputStream().use { baos ->
                java.util.zip.DeflaterOutputStream(baos).use { dos -> dos.write(rawBinLlsd) }
                baos.toByteArray()
            }
            return LlsdValue.MapVal(
                linkedMapOf(
                    "Zipped" to LlsdValue.Binary(deflated),
                    "MaterialIDs" to LlsdValue.ArrayVal(unique.map { LlsdValue.Uuid(it) })
                )
            )
        }

        /**
         * Parses a Second Life / OpenSimulator `RenderMaterials` capability response into a map of
         * material UUID -> [com.example.linkpoint.scene.FaceMaterialParams], supporting:
         * - `"Zipped"` zlib-compressed binary/XML LLSD arrays (`[{ "ID": <16B|UUID>, "Material": <glTF JSON|LLSD> }]`),
         * - Uncompressed `"entries"` / `"materials"` / `"RenderMaterials"` arrays, and
         * - Direct UUID-keyed LLSD maps (`{ "<uuid>": <glTF 2.0 JSON string or LLSD map> }`).
         */
        fun parseRenderMaterialsResponse(body: LlsdValue): Map<UUID, com.example.linkpoint.scene.FaceMaterialParams> {
            val resolved = LinkedHashMap<UUID, com.example.linkpoint.scene.FaceMaterialParams>()
            val zeroUuid = UUID(0L, 0L)

            fun decodeUuidNode(node: LlsdValue?): UUID? {
                if (node == null || node is LlsdValue.Undef) return null
                node.asUuidOrNull()?.let { return it }
                if (node is LlsdValue.Binary && node.bytes.size == 16) {
                    val bb = java.nio.ByteBuffer.wrap(node.bytes).order(java.nio.ByteOrder.BIG_ENDIAN)
                    return UUID(bb.long, bb.long).takeIf { it != zeroUuid }
                }
                return null
            }

            fun decodeMaterialPayload(
                matNode: LlsdValue?,
                materialId: UUID
            ): com.example.linkpoint.scene.FaceMaterialParams? {
                if (matNode == null || matNode is LlsdValue.Undef) return null
                val base = com.example.linkpoint.scene.FaceMaterialParams(renderMaterialId = materialId)
                return when (matNode) {
                    is LlsdValue.Str -> {
                        val trimmed = matNode.value.trim()
                        if (trimmed.startsWith("<")) {
                            SlBinaryParsers.parseGltfMaterialOverride(LlsdCodec.parseXml(trimmed), base)
                        } else {
                            SlBinaryParsers.parseGltfMaterialJson(trimmed, base)
                        }
                    }
                    is LlsdValue.Binary -> {
                        val utf8 = String(matNode.bytes, Charsets.UTF_8).trim()
                        if (utf8.startsWith("{")) {
                            SlBinaryParsers.parseGltfMaterialJson(utf8, base)
                        } else if (utf8.startsWith("<")) {
                            SlBinaryParsers.parseGltfMaterialOverride(LlsdCodec.parseXml(utf8), base)
                        } else {
                            SlBinaryParsers.parseGltfMaterialOverride(LlsdCodec.parseBinary(matNode.bytes), base)
                        }
                    }
                    is LlsdValue.MapVal -> {
                        // Check if this map wraps an inner glTF JSON string under "Data" / "gltf_json" / "data" / "Override" / "Material"
                        val innerJson = firstString(
                            matNode,
                            "Data", "data", "gltf_json", "GLTF", "gltf", "JSON", "json", "Override", "override"
                        )?.trim()
                        if (innerJson != null && innerJson.startsWith("{")) {
                            SlBinaryParsers.parseGltfMaterialJson(innerJson, base)
                        } else {
                            SlBinaryParsers.parseGltfMaterialOverride(matNode, base)
                        }
                    }
                    else -> null
                }?.copy(renderMaterialId = materialId)
            }

            fun consumeNode(node: LlsdValue) {
                when (node) {
                    is LlsdValue.ArrayVal -> {
                        for (item in node.items) {
                            if (item !is LlsdValue.MapVal) continue
                            val id = decodeUuidNode(item["ID"])
                                ?: decodeUuidNode(item["id"])
                                ?: decodeUuidNode(item["material_id"])
                                ?: decodeUuidNode(item["MaterialID"])
                                ?: continue
                            val matPayload = item["Material"].takeIf { it !is LlsdValue.Undef }
                                ?: item["material"].takeIf { it !is LlsdValue.Undef }
                                ?: item["Override"].takeIf { it !is LlsdValue.Undef }
                                ?: item["data"].takeIf { it !is LlsdValue.Undef }
                                ?: item["gltf_json"].takeIf { it !is LlsdValue.Undef }
                                ?: item
                            decodeMaterialPayload(matPayload, id)?.let { resolved[id] = it }
                        }
                    }
                    is LlsdValue.MapVal -> {
                        val zipped = node["Zipped"]
                        if (zipped is LlsdValue.Binary && zipped.bytes.isNotEmpty()) {
                            val inflated = runCatching {
                                java.util.zip.InflaterInputStream(java.io.ByteArrayInputStream(zipped.bytes)).use { it.readBytes() }
                            }.getOrNull()
                            if (inflated != null && inflated.isNotEmpty()) {
                                val textPrefix = String(inflated, 0, minOf(inflated.size, 24), Charsets.ISO_8859_1).trimStart()
                                val unzippedLlsd = when {
                                    textPrefix.startsWith("<?xml") || textPrefix.startsWith("<llsd") || textPrefix.startsWith("<array") || textPrefix.startsWith("<map") ->
                                        LlsdCodec.parseXml(String(inflated, Charsets.UTF_8))
                                    textPrefix.startsWith("{") && textPrefix.contains("\"") ->
                                        LlsdCodec.parseJson(String(inflated, Charsets.UTF_8))
                                    else ->
                                        LlsdCodec.parseBinary(inflated)
                                }
                                if (unzippedLlsd !is LlsdValue.Undef) {
                                    consumeNode(unzippedLlsd)
                                }
                            }
                        }

                        for (listKey in listOf("entries", "materials", "Materials", "RenderMaterials")) {
                            val sub = node[listKey]
                            if (sub is LlsdValue.ArrayVal) consumeNode(sub)
                            else if (sub is LlsdValue.MapVal) consumeNode(sub)
                        }

                        // Direct single-entry map `{ "ID": <uuid>, "Material": ... }`
                        val singleId = decodeUuidNode(node["ID"])
                            ?: decodeUuidNode(node["id"])
                            ?: decodeUuidNode(node["material_id"])
                        if (singleId != null) {
                            val payload = node["Material"].takeIf { it !is LlsdValue.Undef }
                                ?: node["material"].takeIf { it !is LlsdValue.Undef }
                                ?: node["gltf_json"].takeIf { it !is LlsdValue.Undef }
                                ?: node
                            decodeMaterialPayload(payload, singleId)?.let { resolved[singleId] = it }
                        }

                        // Map keyed directly by material UUID string: `{ "aaaaaaaa-...": <map | glTF JSON string> }`
                        for ((k, v) in node.entries) {
                            val keyUuid = runCatching { UUID.fromString(k.trim()) }.getOrNull()
                                ?.takeIf { it != zeroUuid } ?: continue
                            decodeMaterialPayload(v, keyUuid)?.let { resolved[keyUuid] = it }
                        }
                    }
                    else -> Unit
                }
            }

            consumeNode(body)
            return resolved
        }
    }

    /**
     * Clears all cached region capability URLs, resets cached `SimulatorFeatures`,
     * and cancels any active `EventQueueGet` poll before region re-seeding
     * (`TeleportFinish` / `CrossedRegion`) or session shutdown.
     */
    fun clearRegionCapabilities() {
        eventQueueJob?.cancel()
        eventQueueJob = null
        capabilities.clear()
        _simulatorFeatures = null
    }

    /** Populates capability URLs directly (used on region handoff or isolated protocol tests). */
    fun configureCapabilities(caps: Map<String, String>) {
        caps.forEach { (name, url) ->
            if (url.isNotBlank()) {
                capabilities[name] = url.trim().trimEnd('/')
            }
        }
    fun hasAis3Support(): Boolean = !capabilities[CAP_INVENTORY_API_V3].isNullOrBlank()
    fun hasLibraryAis3Support(): Boolean = !capabilities[CAP_LIBRARY_API_V3].isNullOrBlank()
    fun hasCofVersionSupport(): Boolean = !capabilities[CAP_INCREMENT_COF_VERSION].isNullOrBlank()
    suspend fun requestSeedCapabilities(
        seedUrl: String,
        retryPolicy: RetryPolicy = RetryPolicy(maxAttempts = 2, initialDelayMs = 800L, maxDelayMs = 2500L),
        onAttemptStatus: suspend (attempt: Int, maxAttempts: Int, detail: String) -> Unit = { _, _, _ -> }
    ): CapsNegotiationResult = withContext(Dispatchers.IO) {
        capabilities.clear()
        cachedSimulatorFeatures = null
        clearRegionCapabilities()
        lastSeedUrl = seedUrl.trim()
        val diagnostics = mutableListOf<String>()

        if (!XmlRpcLoginClient.isValidGridUri(lastSeedUrl)) {
            val msg = "Seed capability URL missing or invalid"
            diagnostics.add("[CAPS] $msg")
            _capsEvents.tryEmit(CapsEvent.HealthChanged(LayerHealthStatus.DEGRADED, msg, 0, NetworkErrorCategory.HTTP_CLIENT_ERROR))
            return@withContext CapsNegotiationResult(
                capabilities = emptyMap(),
                errorCategory = NetworkErrorCategory.HTTP_CLIENT_ERROR,
                errorMessage = msg,
                diagnostics = diagnostics
            )
        }

        _capsEvents.tryEmit(CapsEvent.HealthChanged(LayerHealthStatus.CONNECTING, "Negotiating seed CAPS...", 0))
        val llsdReq = LlsdValue.ArrayVal(REQUESTED_CAPS.map { LlsdValue.Str(it) })
        val reqBodyXml = LlsdCodec.toXml(llsdReq)
        val outLine = "[CAPS OUT] POST ${ProtocolAuditLogger.redactCapabilityUrl(lastSeedUrl)} " +
            "[token=${ProtocolAuditLogger.classifyCapabilityToken(lastSeedUrl)}] " +
            "requesting ${REQUESTED_CAPS.size} caps: ${REQUESTED_CAPS.joinToString(", ")}"
        diagnostics.add(outLine)
        ProtocolAuditLogger.logInfo(outLine)

        val result = NetworkResilience.executeWithRetry(
            policy = retryPolicy,
            onRetryScheduled = { attempt, maxAttempts, delayMs, reason ->
                val sec = "%.1f".format(delayMs / 1000f)
                val line = "[CAPS] Attempt $attempt/$maxAttempts failed ($reason); retrying in ${sec}s..."
                diagnostics.add(line)
                ProtocolAuditLogger.logWarn(line)
                _capsEvents.tryEmit(
                    CapsEvent.HealthChanged(LayerHealthStatus.RETRYING, "Retrying CAPS ($attempt/$maxAttempts)...", 0)
                )
                onAttemptStatus(attempt + 1, maxAttempts, "Retrying Seed CAPS ($reason) [${attempt + 1}/$maxAttempts]...")
            },
            shouldRetry = { res ->
                val retry = res.capabilities.isEmpty() && (res.errorCategory?.isRetryable == true)
                retry to (res.errorCategory?.label ?: "CAPS error")
            },
            block = { attempt ->
                executeSeedCapsCall(lastSeedUrl, reqBodyXml, attempt, diagnostics, redirectsRemaining = 3)
            }
        )

        val eqUrl = capabilities["EventQueueGet"]
        if (eqUrl != null) {
            startEventQueuePolling(eqUrl)
        }
        if (capabilities.containsKey(CAP_SIMULATOR_FEATURES)) {
            fetchSimulatorFeatures()
        }

        if (capabilities.isNotEmpty()) {
            _capsEvents.tryEmit(
                CapsEvent.HealthChanged(
                    status = LayerHealthStatus.HEALTHY,
                    detail = "${capabilities.size}/${REQUESTED_CAPS.size} CAPS active",
                    resolvedCount = capabilities.size
                )
            )
        } else {
            val cat = result.errorCategory ?: NetworkErrorCategory.UNKNOWN
            val msg = result.errorMessage ?: "Seed CAPS negotiation returned 0 capabilities"
            _capsEvents.tryEmit(CapsEvent.HealthChanged(LayerHealthStatus.DEGRADED, msg, 0, cat))
            _capsEvents.tryEmit(CapsEvent.CapsError(ProtocolLayer.CAPS_SEED, cat, msg, diagnostics.lastOrNull() ?: msg))
        }

        return@withContext result.copy(diagnostics = diagnostics.toList())
    }

    internal fun parseAndAuditSeedCapabilitiesResponse(
        seedUrl: String,
        body: String
    ): Pair<Map<String, String>, ProtocolAuditLogger.SeedCapsVerificationReport> {
        val parsed = LlsdCodec.parseXml(body)
        val rawMap = parsed.asMap()
        val resolved = LinkedHashMap<String, String>()
        val rejected = mutableListOf<String>()

        rawMap.forEach { (k, v) ->
            val rawUrl = v.asString().trim()
            val candidateUrl = if (rawUrl.startsWith("/")) {
                runCatching { URI(seedUrl).resolve(rawUrl).toString() }.getOrDefault(rawUrl)
            } else {
                rawUrl
            }
            if (XmlRpcLoginClient.isValidGridUri(candidateUrl)) {
                resolved[k] = candidateUrl
            } else {
                rejected.add("$k='${rawUrl.take(48)}' (type=${v.javaClass.simpleName})")
            }
        }

        val audit = ProtocolAuditLogger.auditSeedCapabilities(
            seedUrl = seedUrl,
            requestedCaps = REQUESTED_CAPS,
            rawMap = rawMap,
            resolvedCaps = resolved,
            rejectedEntries = rejected
        )
        return resolved to audit
    }

    private fun executeSeedCapsCall(
        seedUrl: String,
        reqBodyXml: String,
        attempt: Int,
        diagnostics: MutableList<String>,
        redirectsRemaining: Int
    ): CapsNegotiationResult {
        val req = Request.Builder()
            .url(seedUrl)
            .header("User-Agent", XmlRpcLoginClient.VIEWER_USER_AGENT)
            .header("Accept", "application/llsd+xml, text/xml")
            .header("Connection", "close")
            .post(reqBodyXml.toRequestBody(LLSD_XML_MEDIA))
            .build()

        val startMs = System.currentTimeMillis()
        return try {
            seedHttpClient.newCall(req).execute().use { resp ->
                val elapsed = System.currentTimeMillis() - startMs
                val code = resp.code

                if (code in setOf(301, 302, 303, 307, 308) && redirectsRemaining > 0) {
                    val location = resp.header("Location")?.trim().orEmpty()
                    val resolvedRedirect = runCatching { URI(seedUrl).resolve(location).toString() }.getOrNull()
                    if (resolvedRedirect != null && XmlRpcLoginClient.isValidGridUri(resolvedRedirect)) {
                        val redirLine = "[CAPS OUT] HTTP $code redirect -> POST ${ProtocolAuditLogger.redactCapabilityUrl(resolvedRedirect)} (preserving LLSD POST)"
                        diagnostics.add(redirLine)
                        ProtocolAuditLogger.logInfo(redirLine)
                        return executeSeedCapsCall(
                            seedUrl = resolvedRedirect,
                            reqBodyXml = reqBodyXml,
                            attempt = attempt,
                            diagnostics = diagnostics,
                            redirectsRemaining = redirectsRemaining - 1
                        )
                    }
                }

                val body = resp.body?.string().orEmpty()
                val contentType = resp.header("Content-Type") ?: "unknown"
                val statusLine = "[CAPS IN] Seed attempt #$attempt HTTP $code in ${elapsed}ms ($contentType, ${body.length}B)"
                diagnostics.add(statusLine)
                ProtocolAuditLogger.logInfo(statusLine)

                if (!resp.isSuccessful) {
                    val excerpt = body.take(160).replace("\n", " ").replace("\r", " ")
                    if (excerpt.isNotBlank()) {
                        val errBodyLine = "[CAPS IN ERROR] $excerpt"
                        diagnostics.add(errBodyLine)
                        ProtocolAuditLogger.logWarn(errBodyLine)
                    }
                    val classified = NetworkResilience.classifyHttpStatus(ProtocolLayer.CAPS_SEED, code, "Seed CAPS")
                    return CapsNegotiationResult(
                        capabilities = emptyMap(),
                        errorCategory = classified.category,
                        errorMessage = classified.userMessage,
                        attemptsUsed = attempt,
                        diagnostics = diagnostics
                    )
                }

                val (resolved, audit) = parseAndAuditSeedCapabilitiesResponse(seedUrl, body)
                diagnostics.addAll(audit.logLines)

                if (resolved.isEmpty()) {
                    val excerpt = body.take(180).replace("\n", " ").replace("\r", " ")
                    val emptyLine = "[CAPS IN] Seed response parsed empty LLSD map (preview: $excerpt)"
                    diagnostics.add(emptyLine)
                    ProtocolAuditLogger.logWarn(emptyLine)
                    return CapsNegotiationResult(
                        capabilities = emptyMap(),
                        errorCategory = NetworkErrorCategory.PROTOCOL_PARSE,
                        errorMessage = "Seed CAPS returned empty LLSD map",
                        attemptsUsed = attempt,
                        diagnostics = diagnostics
                    )
                }

                capabilities.putAll(resolved)
                CapsNegotiationResult(
                    capabilities = capabilities.toMap(),
                    attemptsUsed = attempt,
                    diagnostics = diagnostics
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val classified = NetworkResilience.classifyException(ProtocolLayer.CAPS_SEED, "Seed CAPS", e)
            diagnostics.add(classified.technicalDetail)
            ProtocolAuditLogger.logError(classified.technicalDetail)
            CapsNegotiationResult(
                capabilities = emptyMap(),
                errorCategory = classified.category,
                errorMessage = classified.userMessage,
                attemptsUsed = attempt,
                diagnostics = diagnostics
            )
        }
    }

    suspend fun retryCapabilities(): CapsNegotiationResult {
        if (lastSeedUrl.isBlank()) {
            return CapsNegotiationResult(emptyMap(), NetworkErrorCategory.HTTP_CLIENT_ERROR, "No active Seed CAPS URL")
        }
        return requestSeedCapabilities(lastSeedUrl)
    }

    private fun startEventQueuePolling(eqUrl: String) {
        eventQueueJob?.cancel()
        eventQueueJob = scope.launch {
            var ackId: Int? = null
            var consecutiveErrors = 0
            val backoff = RetryPolicy(maxAttempts = 8, initialDelayMs = 1500L, maxDelayMs = 20000L)

            while (isActive && consecutiveErrors < 8) {
                val map = LinkedHashMap<String, LlsdValue>()
                map["ack"] = ackId?.let { LlsdValue.IntVal(it) } ?: LlsdValue.Undef
                map["done"] = LlsdValue.Bool(false)

                val req = Request.Builder()
                    .url(eqUrl)
                    .header("User-Agent", XmlRpcLoginClient.VIEWER_USER_AGENT)
                    .post(LlsdCodec.toXml(LlsdValue.MapVal(map)).toRequestBody(LLSD_XML_MEDIA))
                    .build()

                try {
                    httpClient.newCall(req).execute().use { resp ->
                        when {
                            resp.isSuccessful -> {
                                if (consecutiveErrors > 0) {
                                    _capsEvents.tryEmit(
                                        CapsEvent.HealthChanged(
                                            LayerHealthStatus.HEALTHY,
                                            "${capabilities.size} CAPS • EventQueue recovered",
                                            capabilities.size
                                        )
                                    )
                                }
                                consecutiveErrors = 0
                                val parsed = LlsdCodec.parseXml(resp.body?.string().orEmpty())
                                val idVal = parsed["id"]
                                if (idVal is LlsdValue.IntVal) ackId = idVal.value
                                dispatchEventQueuePayload(parsed)
                            }
                            resp.code == 502 || resp.code == 504 -> {
                                // Normal SL/OpenSim EventQueueGet long-poll timeout (no events within 30s)
                                consecutiveErrors = 0
                            }
                            else -> {
                                consecutiveErrors++
                                val classified = NetworkResilience.classifyHttpStatus(
                                    ProtocolLayer.CAPS_EVENT_QUEUE,
                                    resp.code,
                                    "EventQueueGet"
                                )
                                val waitMs = backoff.delayForAttempt(consecutiveErrors)
                                _capsEvents.tryEmit(
                                    CapsEvent.HealthChanged(
                                        status = if (consecutiveErrors >= 8) LayerHealthStatus.DEGRADED else LayerHealthStatus.RETRYING,
                                        detail = "EventQueue HTTP ${resp.code} (retry $consecutiveErrors/8)",
                                        resolvedCount = capabilities.size,
                                        errorCategory = classified.category
                                    )
                                )
                                delay(waitMs)
                            }
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    consecutiveErrors++
                    val classified = NetworkResilience.classifyException(ProtocolLayer.CAPS_EVENT_QUEUE, "EventQueueGet", e)
                    val waitMs = backoff.delayForAttempt(consecutiveErrors)
                    _capsEvents.tryEmit(
                        CapsEvent.HealthChanged(
                            status = if (consecutiveErrors >= 8) LayerHealthStatus.DEGRADED else LayerHealthStatus.RETRYING,
                            detail = "EventQueue ${classified.category.label} ($consecutiveErrors/8)",
                            resolvedCount = capabilities.size,
                            errorCategory = classified.category
                        )
                    )
                    if (consecutiveErrors == 1 || consecutiveErrors >= 8) {
                        _capsEvents.tryEmit(
                            CapsEvent.CapsError(
                                ProtocolLayer.CAPS_EVENT_QUEUE,
                                classified.category,
                                classified.userMessage,
                                classified.technicalDetail
                            )
                        )
                    }
                    delay(waitMs)
                }
            }
        }
    }

    internal fun dispatchEventQueuePayload(parsed: LlsdValue) {
        parsed["events"].asList().forEach { evt ->
            runCatching { dispatchCapsEvent(evt["message"].asString(), evt["body"]) }
        }
    }

    internal fun dispatchEventQueuePayloadForTesting(xml: String) {
        val parsed = LlsdCodec.parseXml(xml)
        dispatchEventQueuePayload(parsed)
    }

    internal fun dispatchCapsEvent(message: String, body: LlsdValue) {
    internal fun dispatchCapsEventForTesting(message: String, body: LlsdValue) {
        dispatchCapsEvent(message, body)
    private fun extractSimIp(node: LlsdValue): String {
        val raw = node["SimIP"].takeIf { it !is LlsdValue.Undef } ?: node["sim_ip"]
        val ipBytes = (raw as? LlsdValue.Binary)?.bytes
        return when {
            ipBytes != null && ipBytes.size == 4 ->
                ipBytes.joinToString(".") { (it.toInt() and 0xFF).toString() }
            raw !is LlsdValue.Undef -> raw.asString().trim()
            else -> ""
    private fun extractRegionHandle(node: LlsdValue): Long {
        val handleVal = node["RegionHandle"].takeIf { it !is LlsdValue.Undef } ?: node["region_handle"]
        return handleVal.asLong(0L)
    private fun dispatchCapsEvent(message: String, body: LlsdValue) {
        when (message) {
            "AgentGroupDataUpdate" -> {
                val agentDataNode = body["AgentData"]
                val agentBlock = when (agentDataNode) {
                    is LlsdValue.ArrayVal -> agentDataNode.items.firstOrNull()
                    is LlsdValue.MapVal -> agentDataNode
                    else -> null
                }
                val agentId = agentBlock?.let { firstUuid(it, "AgentID", "agent_id") }
                    ?: firstUuid(body, "AgentID", "agent_id")
                val groups = WorldManagementPackets.parseAgentGroupDataUpdateLlsd(body)
                _capsEvents.tryEmit(CapsEvent.AgentGroupDataUpdate(agentId = agentId, groups = groups))
            }
            "TeleportFinish" -> {
                val info = body["Info"].asList().firstOrNull()
                    ?: body["Info"].takeIf { it is LlsdValue.MapVal }
                    ?: body.takeIf { it is LlsdValue.MapVal }
                    ?: return
                val seed = info["SeedCapability"].asString().trim()
                val port = info["SimPort"].asInt(13000)
                val ip = extractSimIp(info)
                val regionHandle = extractRegionHandle(info)
                val locationId = info["LocationID"].asInt(0)
                val teleportFlags = info["TeleportFlags"].asInt(0)
                if (ip.isNotBlank() && port in 1..65535) {
                    _capsEvents.tryEmit(
                        CapsEvent.TeleportFinish(
                            simIp = ip,
                            simPort = port,
                            seedCap = seed,
                            regionHandle = regionHandle,
                            locationId = locationId,
                            teleportFlags = teleportFlags
                        )
                    )
                }
            }
            "SimulatorFeatures" -> {
                val map = body as? LlsdValue.MapVal ?: return
                cachedSimulatorFeatures = map
                val features = com.example.linkpoint.audio.SlVoiceWebRtcProtocol.parseSimulatorVoiceFeatures(
                    simulatorFeatures = map,
                    availableCapabilities = capabilities.keys
                )
                _capsEvents.tryEmit(CapsEvent.SimulatorFeaturesUpdated(features, map))
            "CrossedRegion" -> {
                val regionData = body["RegionData"].asList().firstOrNull()
                    ?: body["RegionData"].takeIf { it is LlsdValue.MapVal }
                    ?: body.takeIf { it is LlsdValue.MapVal }
                    ?: return
                val info = body["Info"].asList().firstOrNull()
                    ?: body["Info"].takeIf { it is LlsdValue.MapVal }
                    ?: LlsdValue.Undef
                val seed = regionData["SeedCapability"].asString().trim()
                val port = regionData["SimPort"].asInt(13000)
                val ip = extractSimIp(regionData)
                val regionHandle = extractRegionHandle(regionData)
                val position = info["Position"].asVec3OrNull()
                val lookAt = info["LookAt"].asVec3OrNull()
                if (ip.isNotBlank() && port in 1..65535) {
                    _capsEvents.tryEmit(
                        CapsEvent.CrossedRegion(
                            simIp = ip,
                            simPort = port,
                            seedCap = seed,
                            regionHandle = regionHandle,
                            position = position,
                            lookAt = lookAt
                }
            "TeleportFailed" -> {
                    ?: body
                val alertMsg = body["AlertInfo"].asList().firstOrNull()?.get("Message")?.asString().orEmpty()
                val reason = info["Reason"].asString().trim()
                    .ifBlank { alertMsg.trim().ifBlank { "Teleport failed" } }
                _capsEvents.tryEmit(CapsEvent.TeleportFailed(reason))
            }
            "ParcelProperties" -> {
                val parsed = parseCapsParcelProperties(body) ?: return
                _capsEvents.tryEmit(parsed)
            }
            "ParcelVoiceInfoRequest",
            "ParcelVoiceInfoUpdate" -> {
                val parsed = com.example.linkpoint.audio.SlVoiceWebRtcProtocol.parseParcelVoiceInfoResponse(body)
                if (parsed != null) {
                    _capsEvents.tryEmit(CapsEvent.ParcelVoiceInfoUpdate(parsed))
                }
            }
            "ScriptDialog" -> {
                val data = body["Data"].asList().firstOrNull()
                    ?: (body["Data"] as? LlsdValue.MapVal)
                    ?: return
                val rawLabels = body["Buttons"].asList().map { entry ->
                    entry["ButtonLabel"].asString().ifBlank { entry.asString() }
                }
                val (buttons, isTextBox) = ScriptAndEconomyProtocol.extractScriptDialogButtons(rawLabels)
                val firstName = data["FirstName"].asString()
                val lastName = data["LastName"].asString()
                val ownerName = "$firstName $lastName".trim()
                _capsEvents.tryEmit(
                    CapsEvent.ScriptDialog(
                        objectName = data["ObjectName"].asString("Scripted Object").ifBlank { "Scripted Object" },
                        message = data["Message"].asString(),
                        buttons = buttons,
                        channel = data["ChatChannel"].asInt(0),
                        isTextBox = isTextBox,
                        objectId = data["ObjectID"].asUuidOrNull(),
                        ownerName = ownerName
                    )
                )
            }
            "ChatterBoxInvitation",
            "ChatterBoxSessionEventReply",
            "ChatterBoxSessionStartReply",
            "ChatterBoxSessionEvent" -> {
                when (val parsed = SocialProtocolPackets.parseChatterBoxEvent(message, body)) {
                    is SocialProtocolPackets.ParsedChatterBoxEvent.Invitation -> {
                        _capsEvents.tryEmit(
                            CapsEvent.ChatterBoxInvitationReceived(
                                sessionId = parsed.sessionId,
                                sessionName = parsed.sessionName,
                                fromAgentId = parsed.fromAgentId,
                                fromName = parsed.fromName,
                                message = parsed.message
                            )
                        )
                    }
                    is SocialProtocolPackets.ParsedChatterBoxEvent.SessionEventReply -> {
                        _capsEvents.tryEmit(
                            CapsEvent.ChatterBoxSessionEventReceived(
                                sessionId = parsed.sessionId,
                                sessionName = parsed.sessionName,
                                success = parsed.success,
                                fromAgentId = parsed.fromAgentId,
                                fromName = parsed.fromName,
                                chatMessage = parsed.chatMessage
                            )
                        )
                    }
                    null -> {
                        val sessionName = body["session_name"].asString("Group Chat")
                        _capsEvents.tryEmit(CapsEvent.GenericNotice("Chat Invitation", sessionName))
                    }
                }
            "MoneyBalanceReply" -> {
                val moneyData = body["MoneyData"].asList().firstOrNull()
                    ?: (body["MoneyData"] as? LlsdValue.MapVal)
                    ?: return
                val balance = moneyData["MoneyBalance"].asInt(Int.MIN_VALUE)
                if (balance != Int.MIN_VALUE) {
                        CapsEvent.MoneyBalanceUpdated(
                            moneyBalance = balance,
                            transactionSuccess = moneyData["TransactionSuccess"].asBool(true),
                            description = moneyData["Description"].asString().trim()
            "ChatterBoxInvitation" -> {
            }
            "AgentAttachments",
            "AvatarAttachments",
            "AttachmentUpdate",
            "UpdateAttachment",
            "ObjectAttachmentUpdate",
            "AttachmentResources",
            "AvatarAppearance",
            "ObjectUpdate",
            "ObjectUpdateCached" -> {
                val updates = parseCapsAttachmentUpdates(body)
                if (updates.isNotEmpty()) {
                    _capsEvents.tryEmit(CapsEvent.AttachmentsUpdated(updates))
                }
            }
            "RegionEnvironment",
            "EnvironmentSettings",
            "ExtEnvironment",
            "ParcelEnvironment",
            "WindLight" -> {
                val settings = EepEnvironmentParser.parse(body)
                if (settings != null) {
                    _capsEvents.tryEmit(CapsEvent.EnvironmentUpdated(settings))
                }
            }
            "RenderMaterials" -> {
                val materials = parseRenderMaterialsResponse(body)
                if (materials.isNotEmpty()) {
                    _capsEvents.tryEmit(CapsEvent.RenderMaterialsUpdated(materials))
                }
            }
        }
    }

    internal fun dispatchCapsEventForTesting(message: String, body: LlsdValue) {
        dispatchCapsEvent(message, body)
    }

    /**
     * Fetches the live region `EnvironmentSettings` (or `ExtEnvironment`) HTTP capability via GET,
     * parses LLSD sky/water day-cycle parameters, and emits [CapsEvent.EnvironmentUpdated].
     */
    suspend fun fetchEnvironmentSettings(): com.example.linkpoint.scene.RegionEnvironmentSettings? =
        withContext(Dispatchers.IO) {
            val url = capabilities["EnvironmentSettings"]
                ?: capabilities["ExtEnvironment"]
                ?: return@withContext null
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", XmlRpcLoginClient.VIEWER_USER_AGENT)
                .header("Accept", "application/llsd+xml, application/llsd+binary, text/xml, */*")
                .get()
                .build()
            try {
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@withContext null
                    val rawBytes = resp.body?.bytes() ?: return@withContext null
                    if (rawBytes.isEmpty()) return@withContext null
                    val contentType = resp.header("Content-Type").orEmpty().lowercase()
                    val isBinary = contentType.contains("binary") ||
                        (rawBytes.size >= 18 && String(rawBytes, 0, 18, Charsets.ISO_8859_1).startsWith("<? llsd/binary")) ||
                        (rawBytes[0] == '{'.code.toByte())
                    val parsedLlsd = if (isBinary) {
                        LlsdCodec.parseBinary(rawBytes)
                    } else {
                        LlsdCodec.parseXml(String(rawBytes, Charsets.UTF_8))
                    }
                    val settings = EepEnvironmentParser.parse(parsedLlsd)
                    if (settings != null) {
                        _capsEvents.tryEmit(CapsEvent.EnvironmentUpdated(settings))
                    }
                    settings
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
        }

    /**
     * Queries the negotiated `AttachmentResources` HTTP capability (if supported by the region)
     * and emits parsed joint-relative attachment metadata.
     */
    suspend fun fetchAttachmentResources(): List<CapsAttachmentTransform> = withContext(Dispatchers.IO) {
        val url = capabilities["AttachmentResources"] ?: return@withContext emptyList()
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", XmlRpcLoginClient.VIEWER_USER_AGENT)
            .header("Accept", "application/llsd+xml, text/xml")
            .get()
            .build()
        try {
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext emptyList()
                val parsed = LlsdCodec.parseXml(resp.body?.string().orEmpty())
                val updates = parseCapsAttachmentUpdates(parsed)
                if (updates.isNotEmpty()) {
                    _capsEvents.tryEmit(CapsEvent.AttachmentsUpdated(updates))
                }
                updates
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun fetchFolderContents(folderId: UUID, ownerId: UUID): FetchedInventoryContents =
        withContext(Dispatchers.IO) {
            // Prefer AISv3 (`InventoryAPIv3`) category children when granted and FetchInventoryDescendents2 is absent
            val descUrl = capabilities["FetchInventoryDescendents2"]
            if (descUrl == null) {
                val aisCap = capabilities[CAP_INVENTORY_API_V3]?.trimEnd('/')
                if (aisCap != null) {
                    return@withContext fetchAisCategoryChildren(aisCap, folderId)
                }
                return@withContext FetchedInventoryContents()
            }
            fetchDescendentsViaCap(descUrl, "FetchInventoryDescendents2", folderId, ownerId)
        }

            var lastError: ClassifiedNetworkError? = null
            for (attempt in 1..2) {
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", XmlRpcLoginClient.VIEWER_USER_AGENT)
                    .post(xmlPayload.toRequestBody(LLSD_XML_MEDIA))
                    .build()
                try {
                    httpClient.newCall(req).execute().use { resp ->
                        if (resp.isSuccessful) {
                            return@withContext parseFetchInventoryDescendentsResponse(
                                xmlBody = resp.body?.string().orEmpty(),
                                fallbackFolderId = folderId
                            )
                            val items = mutableListOf<FetchedInventoryItem>()
                            val parsed = LlsdCodec.parseXml(resp.body?.string().orEmpty())
                            parsed["folders"].asList().forEach { folder ->
                                folder["items"].asList().forEach { item ->
                                    val id = (item["item_id"] as? LlsdValue.Uuid)?.value ?: return@forEach
                                    items.add(
                                        FetchedInventoryItem(
                                            itemId = id,
                                            parentId = folderId,
                                            name = item["name"].asString("Unnamed Item"),
                                            assetType = item["type"].asInt(0),
                                            description = item["desc"].asString(),
                                            assetId = item["asset_id"].asUuidOrNull()
                                }
                            return@withContext items
                        }
                        lastError = NetworkResilience.classifyHttpStatus(
                            ProtocolLayer.CAPS_SEED,
                            resp.code,
                            "FetchInventoryDescendents2"
                        )
    /**
     * Fetches Second Life Library folder contents via `LibraryAPIv3` when available, falling back
     * to `FetchLibDescendents2` (`POST` LLSD).
     */
    suspend fun fetchLibraryFolderContents(folderId: UUID, ownerId: UUID): FetchedInventoryContents =
        withContext(Dispatchers.IO) {
            val libAisCap = capabilities[CAP_LIBRARY_API_V3]?.trimEnd('/')
            if (libAisCap != null) {
                val aisContents = fetchAisCategoryChildren(libAisCap, folderId)
                if (aisContents.isNotEmpty()) return@withContext aisContents
            }
            val descUrl = capabilities[CAP_FETCH_LIB_DESCENDENTS_2] ?: return@withContext FetchedInventoryContents()
            fetchDescendentsViaCap(descUrl, CAP_FETCH_LIB_DESCENDENTS_2, folderId, ownerId)
        }

    /**
     * Two-stage Second Life `UpdateNotecardAgentInventory` (or `UpdateNotecardTaskInventory`)
     * Seed CAP upload:
     * 1. POST LLSD XML `{ item_id: <uuid> }` to capability URL to obtain `uploader` URL.
     * 2. POST `Linden text version 2` payload (`application/vnd.ll.notecard`) to `uploader` URL
     *    and parse `{ state: "complete", new_asset: <uuid> }`.
     */
    suspend fun updateNotecardAgentInventory(
        itemId: UUID,
        bodyText: String,
        taskId: UUID? = null
    ): NotecardUploadResult = withContext(Dispatchers.IO) {
        val capName = if (taskId == null) {
            NotecardCapProtocol.CAP_UPDATE_NOTECARD_AGENT
        } else {
            NotecardCapProtocol.CAP_UPDATE_NOTECARD_TASK
        }
        val capUrl = capabilities[capName]
            ?: return@withContext NotecardUploadResult(
                success = false,
                newAssetId = null,
                statusMessage = "Capability $capName not negotiated on region"
            )

        try {
            val initXml = NotecardCapProtocol.buildRequestXml(itemId = itemId, taskId = taskId)
            val initReq = Request.Builder()
                .url(capUrl)
                .header("Accept", "application/llsd+xml")
                .post(initXml.toRequestBody(LLSD_XML_MEDIA))
                .build()

            val uploaderUrl = httpClient.newCall(initReq).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext NotecardUploadResult(
                        success = false,
                        newAssetId = null,
                        statusMessage = "Notecard uploader init HTTP ${resp.code}"
                    )
                }
                val xml = resp.body?.string().orEmpty()
                NotecardCapProtocol.parseUploaderUrl(xml, lastSeedUrl.ifBlank { capUrl })
            } ?: return@withContext NotecardUploadResult(
                success = false,
                newAssetId = null,
                statusMessage = "Missing uploader URL in $capName reply"
            )

            val notecardBytes = LindenNotecardCodec.encode(bodyText)
            val uploadMedia = LindenNotecardCodec.MIME_TYPE.toMediaType()
            val uploadReq = Request.Builder()
                .url(uploaderUrl)
                .header("Accept", "application/llsd+xml")
                .post(notecardBytes.toRequestBody(uploadMedia))
                .build()

            httpClient.newCall(uploadReq).execute().use { uploadResp ->
                if (!uploadResp.isSuccessful) {
                    return@withContext NotecardUploadResult(
                        success = false,
                        newAssetId = null,
                        statusMessage = "Notecard asset upload HTTP ${uploadResp.code}"
                    )
                }
                NotecardCapProtocol.parseUploadReply(uploadResp.body?.string().orEmpty())
    private suspend fun fetchAisCategoryChildren(baseCapUrl: String, folderId: UUID): FetchedInventoryContents {
        val url = "$baseCapUrl/category/$folderId/children"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", XmlRpcLoginClient.VIEWER_USER_AGENT)
            .header("Accept", "application/llsd+xml, text/xml")
            .get()
        return try {
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return FetchedInventoryContents()
                val parsed = LlsdCodec.parseXml(resp.body?.string().orEmpty())
                InventoryDescendentsParser.parse(parsed, folderId)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            FetchedInventoryContents()
    private suspend fun fetchDescendentsViaCap(
        url: String,
        capName: String,
        folderId: UUID,
        ownerId: UUID
    ): FetchedInventoryContents {
        val folderReq = LlsdValue.MapVal(
            mapOf(
                "folder_id" to LlsdValue.Uuid(folderId),
                "owner_id" to LlsdValue.Uuid(ownerId),
                "fetch_folders" to LlsdValue.Bool(true),
                "fetch_items" to LlsdValue.Bool(true),
                "sort_order" to LlsdValue.IntVal(0)
        val payload = LlsdValue.MapVal(mapOf("folders" to LlsdValue.ArrayVal(listOf(folderReq))))
        val xmlPayload = LlsdCodec.toXml(payload)
        var lastError: ClassifiedNetworkError? = null
        for (attempt in 1..2) {
                .post(xmlPayload.toRequestBody(LLSD_XML_MEDIA))
                    if (resp.isSuccessful) {
                        return InventoryDescendentsParser.parse(parsed, folderId)
                    lastError = NetworkResilience.classifyHttpStatus(
                        ProtocolLayer.CAPS_SEED,
                        resp.code,
                        capName,
            } catch (e: Exception) {
                lastError = NetworkResilience.classifyException(
                    e
            if (attempt == 1 && lastError?.category?.isRetryable == true) {
                delay(800L)
            } else break
        lastError?.let {
            _capsEvents.tryEmit(CapsEvent.CapsError(it.layer, it.category, it.userMessage, it.technicalDetail))
        return FetchedInventoryContents()
     * AISv3 `AISAPI::FetchCOF` / `AISAPI::FetchCategoryLinks` (`indra/newview/llaisapi.cpp`):
     * `GET <InventoryAPIv3>/category/<cofFolderId ?: "current">/links`.
    suspend fun fetchCofLinks(cofFolderId: UUID? = null): FetchedInventoryContents =
        withContext(Dispatchers.IO) {
            val invCap = capabilities[CAP_INVENTORY_API_V3]?.trimEnd('/')
                ?: return@withContext FetchedInventoryContents()
            val selector = cofFolderId?.toString() ?: "current"
            val url = "$invCap/category/$selector/links"
                    if (!resp.isSuccessful) return@withContext FetchedInventoryContents()
                    InventoryDescendentsParser.parse(parsed, cofFolderId ?: UUID(0L, 0L))
     * AISv3 `AISAPI::CreateInventory` (`indra/newview/llaisapi.cpp`):
     * `POST <InventoryAPIv3>/category/<parentFolderId>?tid=<uuid>` with LLSD `{"links": [...]}`
     * where each link carries `linked_id`, `type` (`AT_LINK = 24` or `AT_LINK_FOLDER = 25`),
     * `inv_type` (`SlInventoryType`), `name`, and `desc`.
    suspend fun createInventoryLinks(
        parentFolderId: UUID,
        links: List<AisLinkRequest>,
        transactionId: UUID = UUID.randomUUID()
    ): AisMutationResult = withContext(Dispatchers.IO) {
        if (links.isEmpty()) return@withContext AisMutationResult(success = true, statusCode = 200)
            ?: return@withContext AisMutationResult(success = false)
        val url = "$invCap/category/$parentFolderId?tid=$transactionId"
        val payload = buildLinksPayload(links)
            .post(LlsdCodec.toXml(payload).toRequestBody(LLSD_XML_MEDIA))
                    ProtocolAuditLogger.logWarn(
                        "[AIS3] CreateInventory links failed HTTP ${resp.code} on ${ProtocolAuditLogger.redactCapabilityUrl(url)} (parent=$parentFolderId)"
                    return@withContext AisMutationResult(success = false, statusCode = resp.code)
                val body = resp.body?.string().orEmpty()
                val parsed = if (body.isNotBlank()) LlsdCodec.parseXml(body) else LlsdValue.Undef
                val contents = InventoryDescendentsParser.parse(parsed, parentFolderId)
                AisMutationResult(
                    success = true,
                    createdLinks = contents.links,
                    categoryVersions = contents.categoryVersions,
                    statusCode = resp.code
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val classified = NetworkResilience.classifyException(ProtocolLayer.CAPS_SEED, capName, e)
            _capsEvents.tryEmit(
                CapsEvent.CapsError(
                    classified.layer,
                    classified.category,
                    classified.userMessage,
                    classified.technicalDetail
                )
            )
            NotecardUploadResult(
                success = false,
                newAssetId = null,
                statusMessage = classified.userMessage
            )
            ProtocolAuditLogger.logWarn(
                "[AIS3] CreateInventory links exception on ${ProtocolAuditLogger.redactCapabilityUrl(url)}: ${e.message}"
            AisMutationResult(success = false)
        }
    }

    /**
     * Increments the simulator Current Outfit Folder (COF) version via `IncrementCOFVersion`
     * HTTP GET capability (`indra/newview/llappearancemgr.cpp`).
     */
    suspend fun incrementCofVersion(): Pair<Boolean, Int?> = withContext(Dispatchers.IO) {
        val capUrl = capabilities[Ais3OutfitProtocol.CAP_INCREMENT_COF_VERSION]
            ?: return@withContext false to null
        val req = Request.Builder()
            .url(capUrl)
     * Convenience helper for adding a single item link (`AT_LINK = 24`) to the Current Outfit Folder (`COF`).
    suspend fun createCofLink(
        cofFolderId: UUID,
        targetItemId: UUID,
        inventoryType: SlInventoryType = SlInventoryType.WEARABLE,
        name: String,
        description: String = ""
    ): AisMutationResult = createInventoryLinks(
        parentFolderId = cofFolderId,
        links = listOf(
            AisLinkRequest(
                linkedId = targetItemId,
                assetType = SlAssetType.LINK,
                inventoryType = inventoryType,
                name = name,
                description = description
            )

    /**
     * AISv3 `AISAPI::SlamFolder` (`indra/newview/llaisapi.cpp`):
     * `PUT <InventoryAPIv3>/category/<cofFolderId>/links?tid=<uuid>` replacing all links in `cofFolderId`.
    suspend fun slamCofLinks(
        links: List<AisLinkRequest>,
        transactionId: UUID = UUID.randomUUID()
    ): AisMutationResult = withContext(Dispatchers.IO) {
        val invCap = capabilities[CAP_INVENTORY_API_V3]?.trimEnd('/')
            ?: return@withContext AisMutationResult(success = false)
        val url = "$invCap/category/$cofFolderId/links?tid=$transactionId"
        val payload = buildLinksPayload(links)
            .url(url)
            .header("User-Agent", XmlRpcLoginClient.VIEWER_USER_AGENT)
            .header("Accept", "application/llsd+xml, text/xml")
            .put(LlsdCodec.toXml(payload).toRequestBody(LLSD_XML_MEDIA))
            .build()
        try {
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext AisMutationResult(success = false, statusCode = resp.code)
                }
                val body = resp.body?.string().orEmpty()
                val parsed = if (body.isNotBlank()) LlsdCodec.parseXml(body) else LlsdValue.Undef
                val contents = InventoryDescendentsParser.parse(parsed, cofFolderId)
                AisMutationResult(
                    success = true,
                    createdLinks = contents.links,
                    categoryVersions = contents.categoryVersions,
                    statusCode = resp.code
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            AisMutationResult(success = false)
     * AISv3 `AISAPI::RemoveItem` (`indra/newview/llaisapi.cpp`):
     * `DELETE <InventoryAPIv3>/item/<itemId>` (treats HTTP `2xx` and `410 Gone` as success).
    suspend fun removeInventoryItem(itemId: UUID): AisMutationResult = withContext(Dispatchers.IO) {
        val url = "$invCap/item/$itemId"
            .delete()
                val ok = resp.isSuccessful || resp.code == 410
                if (!ok) {
                    ProtocolAuditLogger.logWarn(
                        "[AIS3] RemoveItem failed HTTP ${resp.code} on ${ProtocolAuditLogger.redactCapabilityUrl(url)} (item=$itemId)"
                val contents = InventoryDescendentsParser.parse(parsed, UUID(0L, 0L))
     * Bumps the Current Outfit Folder (`COF`) version on Agni via `GET <IncrementCOFVersion>`
     * (`llappearancemgr.cpp` / LibreMetaverse `AppearanceManager`), returning the updated version.
    suspend fun incrementCofVersion(): Int? = withContext(Dispatchers.IO) {
        val url = capabilities[CAP_INCREMENT_COF_VERSION]?.trim()
            ?: return@withContext null
            .header("User-Agent", XmlRpcLoginClient.VIEWER_USER_AGENT)
            .header("Accept", "application/llsd+xml, text/xml")
            .get()
            .build()
        try {
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext false to null
                val raw = resp.body?.string().orEmpty()
                val parsed = runCatching { LlsdCodec.parseXml(raw) }.getOrNull()
                val ver = parsed?.let { Ais3OutfitProtocol.parseCofVersion(it) }
                true to ver
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false to null
                if (!resp.isSuccessful) {
                    ProtocolAuditLogger.logWarn(
                        "[COF] IncrementCOFVersion failed HTTP ${resp.code} on ${ProtocolAuditLogger.redactCapabilityUrl(url)}"
                    )
                    return@withContext null
                val body = resp.body?.string().orEmpty()
                if (body.isBlank()) return@withContext null
                val parsed = LlsdCodec.parseXml(body)
                when {
                    parsed["version"] != LlsdValue.Undef -> parsed["version"].asInt(0)
                    parsed["folder_version"] != LlsdValue.Undef -> parsed["folder_version"].asInt(0)
                    parsed is LlsdValue.IntVal -> parsed.value
                    else -> {
                        val updatedMap = parsed["_updated_category_versions"].asMap()
                        updatedMap.values.firstOrNull()?.asInt(0)
        } catch (e: Exception) {
                "[COF] IncrementCOFVersion exception on ${ProtocolAuditLogger.redactCapabilityUrl(url)}: ${e.message}"
            null
        }
    }

    /**
     * Saves an outfit and updates Current Outfit Folder (`FT_CURRENT_OUTFIT`) symbolic links
     * via Second Life AISv3 (`InventoryAPIv3` + `IncrementCOFVersion` per `llaisapi.cpp`).
     */
    suspend fun saveOutfitViaAis3(plan: OutfitSavePlan): Ais3OutfitSaveResult = withContext(Dispatchers.IO) {
        val aisBase = capabilities[Ais3OutfitProtocol.CAP_INVENTORY_API_V3]?.trimEnd('/')
            ?: return@withContext Ais3OutfitSaveResult(
                success = false,
                usedAis3 = false,
                outfitFolderId = plan.outfitFolderId,
                statusMessage = "Capability ${Ais3OutfitProtocol.CAP_INVENTORY_API_V3} not negotiated"
            )

        try {
            val createCatUrl = "$aisBase/category/${plan.parentMyOutfitsId}?tid=${UUID.randomUUID()}"
            val createCatXml = Ais3OutfitProtocol.buildCreateOutfitCategoryXml(plan)
            val createCatReq = Request.Builder()
                .url(createCatUrl)
                .header("User-Agent", XmlRpcLoginClient.VIEWER_USER_AGENT)
                .header("Accept", "application/llsd+xml")
                .post(createCatXml.toRequestBody(LLSD_XML_MEDIA))
                .build()

            var resolvedOutfitId = plan.outfitFolderId
            val createdLinks = mutableListOf<UUID>()

            httpClient.newCall(createCatReq).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext Ais3OutfitSaveResult(
                        success = false,
                        usedAis3 = false,
                        outfitFolderId = plan.outfitFolderId,
                        statusMessage = "AISv3 category creation HTTP ${resp.code}"
                    )
                }
                val parsed = runCatching { LlsdCodec.parseXml(resp.body?.string().orEmpty()) }.getOrNull()
                if (parsed != null) {
                    Ais3OutfitProtocol.parseEmbeddedCategoryId(parsed)?.let { resolvedOutfitId = it }
                    createdLinks += Ais3OutfitProtocol.parseEmbeddedLinkIds(parsed)
                }
            }

            val cofId = plan.currentOutfitFolderId
            if (cofId != null) {
                val cofLinks = plan.linksToCreate.filter { it.targetFolderId == cofId }
                if (cofLinks.isNotEmpty()) {
                    val cofUrl = "$aisBase/category/$cofId?tid=${UUID.randomUUID()}"
                    val cofXml = Ais3OutfitProtocol.buildCreateLinksXml(
                        links = cofLinks,
                        outfitFolderIdOverride = resolvedOutfitId
                    )
                    val cofReq = Request.Builder()
                        .url(cofUrl)
                        .header("User-Agent", XmlRpcLoginClient.VIEWER_USER_AGENT)
                        .header("Accept", "application/llsd+xml")
                        .post(cofXml.toRequestBody(LLSD_XML_MEDIA))
                        .build()

                    httpClient.newCall(cofReq).execute().use { cofResp ->
                        if (!cofResp.isSuccessful) {
                            return@withContext Ais3OutfitSaveResult(
                                success = false,
                                usedAis3 = false,
                                outfitFolderId = resolvedOutfitId,
                                statusMessage = "AISv3 COF link update HTTP ${cofResp.code}"
                            )
                        }
                        val parsed = runCatching { LlsdCodec.parseXml(cofResp.body?.string().orEmpty()) }.getOrNull()
                        if (parsed != null) {
                            createdLinks += Ais3OutfitProtocol.parseEmbeddedLinkIds(parsed)
                        }
                    }
                }
            }

            val (cofInc, cofVer) = if (hasCapability(Ais3OutfitProtocol.CAP_INCREMENT_COF_VERSION)) {
                incrementCofVersion()
            } else {
                false to null
            }

            val verSuffix = cofVer?.let { " • COF v$it" }.orEmpty()
            Ais3OutfitSaveResult(
                success = true,
                usedAis3 = true,
                outfitFolderId = resolvedOutfitId,
                createdLinkIds = createdLinks,
                cofVersion = cofVer,
                cofVersionIncremented = cofInc,
                statusMessage = "Saved outfit '${plan.outfitName}' via AISv3$verSuffix"
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val classified = NetworkResilience.classifyException(
                ProtocolLayer.CAPS_SEED,
                Ais3OutfitProtocol.CAP_INVENTORY_API_V3,
                e
            )
            Ais3OutfitSaveResult(
                success = false,
                usedAis3 = false,
                outfitFolderId = plan.outfitFolderId,
                statusMessage = classified.userMessage
            )
        }
     * Synchronizes a wearable outfit change using Agni AISv3 (`InventoryAPIv3` link creation/removal in
     * `Current Outfit` + `IncrementCOFVersion` bump) when granted, or falls back to OpenSim UDP
     * `AgentIsNowWearing` (`0xFFFF017F`) via [onUdpFallback].
    suspend fun syncWearableCofOrFallback(
        cofFolderId: UUID?,
        linkToCreate: AisLinkRequest? = null,
        linkItemIdsToRemove: List<UUID> = emptyList(),
        onUdpFallback: () -> Unit
    ): OutfitCofSyncResult {
        if (!hasAis3Support() || cofFolderId == null) {
            onUdpFallback()
            return OutfitCofSyncResult(usedAis3Cof = false, usedUdpFallback = true)
        val removed = mutableListOf<UUID>()
        for (linkItemId in linkItemIdsToRemove) {
            val delRes = removeInventoryItem(linkItemId)
            if (!delRes.success) {
                return OutfitCofSyncResult(
                    usedAis3Cof = false,
                    usedUdpFallback = true,
                    removedLinkItemIds = removed,
            removed.add(linkItemId)
        var createdLinkId: UUID? = null
        var nextVersion: Int? = null
        if (linkToCreate != null) {
            val createRes = createInventoryLinks(cofFolderId, listOf(linkToCreate))
            if (!createRes.success) {
            createdLinkId = createRes.createdLinks.firstOrNull { it.linkedId == linkToCreate.linkedId }?.linkItemId
                ?: createRes.createdLinks.firstOrNull()?.linkItemId
            nextVersion = createRes.categoryVersions[cofFolderId]
        if (hasCofVersionSupport()) {
            val bumped = incrementCofVersion()
            if (bumped != null) {
                nextVersion = bumped
            usedAis3Cof = true,
            usedUdpFallback = false,
            createdLinkItemId = createdLinkId,
            updatedCofVersion = nextVersion
    private fun buildLinksPayload(links: List<AisLinkRequest>): LlsdValue.MapVal {
        val arrayItems = links.map { link ->
            val linkType = if (link.assetType == SlAssetType.LINK_FOLDER) {
                SlAssetType.LINK_FOLDER
                SlAssetType.LINK
            LlsdValue.MapVal(
                linkedMapOf(
                    "linked_id" to LlsdValue.Uuid(link.linkedId),
                    "type" to LlsdValue.IntVal(linkType.code),
                    "inv_type" to LlsdValue.IntVal(link.inventoryType.code),
                    "name" to LlsdValue.Str(link.name),
                    "desc" to LlsdValue.Str(link.description)
        return LlsdValue.MapVal(mapOf("links" to LlsdValue.ArrayVal(arrayItems)))
    /**
     * Queries the current region's negotiated `SimulatorFeatures` HTTP capability via GET,
     * parses key region capability flags (`MeshRezEnabled`, `PhysicsShapeTypes`,
     * `PBRMaterialEnabled` / `RenderMaterials`, `VoiceServerType`, `MaxMaterialsPerTransaction`),
     * caches the per-region snapshot, and emits [CapsEvent.SimulatorFeaturesReceived].
    suspend fun fetchSimulatorFeatures(): SimulatorFeatures? = withContext(Dispatchers.IO) {
        val url = capabilities["SimulatorFeatures"] ?: return@withContext null
        val req = Request.Builder()
            .url(url)
            .header("Accept", "application/llsd+xml, application/llsd+binary, text/xml")
            .get()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext null
                val contentType = resp.header("Content-Type").orEmpty().lowercase()
                val rawBytes = resp.body?.bytes() ?: return@withContext null
                if (rawBytes.isEmpty()) return@withContext null
                val parsed = if (contentType.contains("llsd+binary") ||
                    (rawBytes.size >= 18 && String(rawBytes, 0, 18, Charsets.US_ASCII).startsWith("<? llsd/binary ?>"))
                ) {
                    LlsdCodec.parseBinary(rawBytes)
                    LlsdCodec.parseXml(String(rawBytes, Charsets.UTF_8))
                val features = parseSimulatorFeatures(parsed, capabilities.toMap()) ?: return@withContext null
                _simulatorFeatures = features
                ProtocolAuditLogger.logInfo(
                    "[CAPS IN] SimulatorFeatures -> meshRez=${features.meshRezEnabled}, " +
                        "physics=${features.physicsShapeTypes}, pbr=${features.pbrMaterialEnabled}, " +
                        "renderMat=${features.renderMaterialsEnabled}, voice=${features.voiceServerType.ifBlank { "default" }}, " +
                        "maxMatTx=${features.maxMaterialsPerTransaction}"
                _capsEvents.tryEmit(CapsEvent.SimulatorFeaturesReceived(features))
                features
        } catch (_: Exception) {
            null
     * Fetches glTF 2.0 / PBR material entries by material UUID(s) from the negotiated `RenderMaterials`
     * HTTP capability via POST, parses LLSD / `"Zipped"` / glTF 2.0 JSON definitions, and emits
     * [CapsEvent.RenderMaterialsUpdated].
    suspend fun fetchRenderMaterials(
        materialIds: Collection<UUID>
    ): Map<UUID, com.example.linkpoint.scene.FaceMaterialParams> = withContext(Dispatchers.IO) {
        val uniqueIds = materialIds.filter { it != UUID(0L, 0L) }.distinct()
        if (uniqueIds.isEmpty()) return@withContext emptyMap()
        val url = capabilities["RenderMaterials"] ?: return@withContext emptyMap()
        val reqLlsd = buildRenderMaterialsRequestLlsd(uniqueIds)
        val reqXml = LlsdCodec.toXml(reqLlsd)
            .header("Accept", "application/llsd+xml, application/llsd+binary, application/json, text/xml, */*")
            .post(reqXml.toRequestBody(LLSD_XML_MEDIA))
                if (!resp.isSuccessful) return@withContext emptyMap()
                val rawBytes = resp.body?.bytes() ?: return@withContext emptyMap()
                if (rawBytes.isEmpty()) return@withContext emptyMap()
                val prefix = String(rawBytes, 0, minOf(rawBytes.size, 24), Charsets.ISO_8859_1).trimStart()
                val parsedLlsd = when {
                    contentType.contains("binary") || prefix.startsWith("<? llsd/binary") ->
                    contentType.contains("json") || (prefix.startsWith("{") && prefix.contains("\"")) ->
                        LlsdCodec.parseJson(String(rawBytes, Charsets.UTF_8))
                    prefix.startsWith("{") || prefix.startsWith("[") ->
                    else ->
                val materials = parseRenderMaterialsResponse(parsedLlsd)
                if (materials.isNotEmpty()) {
                    _capsEvents.tryEmit(CapsEvent.RenderMaterialsUpdated(materials))
                materials
            emptyMap()
    suspend fun fetchRenderMaterial(materialId: UUID): com.example.linkpoint.scene.FaceMaterialParams? =
        fetchRenderMaterials(listOf(materialId))[materialId]
    internal fun setCapabilityUrlForTesting(name: String, url: String) {
        capabilities[name] = url
    }

    fun hasCapability(name: String): Boolean = capabilities.containsKey(name)

    fun registerCapabilityUrl(name: String, url: String) {
        capabilities[name] = url
    internal fun dispatchCapsEventForTest(message: String, body: LlsdValue) {
        dispatchCapsEvent(message, body)
    }

    /**
     * Invokes the Second Life `ChatSessionRequest` HTTP capability (`StartSession` or `AcceptInvitation`).
     */
    suspend fun requestChatSession(
        method: SocialProtocolPackets.ChatSessionRequestMethod,
        sessionId: UUID
    ): Boolean = withContext(Dispatchers.IO) {
        val url = capabilities["ChatSessionRequest"] ?: return@withContext false
        val payload = SocialProtocolPackets.buildChatSessionRequestLlsd(method, sessionId)
        val xmlPayload = LlsdCodec.toXml(payload)
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", XmlRpcLoginClient.VIEWER_USER_AGENT)
            .header("Accept", "application/llsd+xml, text/xml")
            .post(xmlPayload.toRequestBody(LLSD_XML_MEDIA))
            .build()
        try {
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext false
                val respText = resp.body?.string().orEmpty()
                if (respText.isNotBlank()) {
                    val parsed = LlsdCodec.parseXml(respText)
                    val sessionEvent = SocialProtocolPackets.parseChatterBoxEvent("ChatterBoxSessionEventReply", parsed)
                    if (sessionEvent is SocialProtocolPackets.ParsedChatterBoxEvent.SessionEventReply) {
                        _capsEvents.tryEmit(
                            CapsEvent.ChatterBoxSessionEventReceived(
                                sessionId = sessionEvent.sessionId,
                                sessionName = sessionEvent.sessionName,
                                success = sessionEvent.success,
                                fromAgentId = sessionEvent.fromAgentId,
                                fromName = sessionEvent.fromName,
                                chatMessage = sessionEvent.chatMessage
                            )
                true
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
    suspend fun startGroupChatSession(sessionId: UUID): Boolean =
        requestChatSession(SocialProtocolPackets.ChatSessionRequestMethod.StartSession, sessionId)
    suspend fun acceptGroupChatInvitation(sessionId: UUID): Boolean =
        requestChatSession(SocialProtocolPackets.ChatSessionRequestMethod.AcceptInvitation, sessionId)
     * Invokes the Second Life `AcceptFriendship` HTTP capability (`?transaction=<imSessionId>`
     * with LLSD XML `POST`) when granted by the region. Returns `false` when the capability is
     * absent (e.g. OpenSimulator) or fails so callers automatically fall back to UDP `0xFFFF0129`.
    suspend fun acceptFriendship(
        transactionId: UUID,
        fromAgentId: UUID? = null,
        callingCardFolderId: UUID = UUID(0L, 0L),
        agentName: String = ""
        val baseUrl = capabilities["AcceptFriendship"]?.takeIf { it.isNotBlank() } ?: return@withContext false
        val targetUrl = SocialProtocolPackets.buildFriendshipCapabilityUrl(
            baseUrl = baseUrl,
            transactionId = transactionId,
            fromAgentId = fromAgentId,
            agentName = agentName
        val xmlPayload = LlsdCodec.toXml(
            SocialProtocolPackets.buildAcceptFriendshipLlsd(
                callingCardFolderId = callingCardFolderId
            .url(targetUrl)
                SocialProtocolPackets.parseFriendshipCapabilityResponse(resp.body?.string().orEmpty())
     * Invokes the Second Life `DeclineFriendship` HTTP capability (`?transaction=<imSessionId>`
     * absent (e.g. OpenSimulator) or fails so callers automatically fall back to UDP `0xFFFF012A`.
    suspend fun declineFriendship(
        val baseUrl = capabilities["DeclineFriendship"]?.takeIf { it.isNotBlank() } ?: return@withContext false
            SocialProtocolPackets.buildDeclineFriendshipLlsd(
    internal fun dispatchCapsEventForTesting(message: String, body: LlsdValue) {
    internal fun dispatchEventQueuePayloadForTesting(llsd: LlsdValue) {
        llsd["events"].asList().forEach { evt ->
            dispatchCapsEvent(evt["message"].asString(), evt["body"])
    }

    fun getCapabilityUrl(name: String): String? = capabilities[name]

    fun setCapabilityUrlForTesting(name: String, url: String) {
        capabilities[name] = url
    }

    fun setSimulatorFeaturesForTesting(features: LlsdValue.MapVal?) {
        cachedSimulatorFeatures = features
    }

    /**
     * Fetches and parses an LLSD XML capability resource via HTTP GET (e.g. `SimulatorFeatures`).
     */
    suspend fun getLlsdCapability(capName: String): LlsdValue? =
        withContext(Dispatchers.IO) {
            val url = capabilities[capName] ?: return@withContext null
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", XmlRpcLoginClient.VIEWER_USER_AGENT)
                .header("Accept", "application/llsd+xml, text/xml")
                .get()
                .build()
            try {
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@withContext null
                    val raw = resp.body?.string().orEmpty()
                    if (raw.isBlank()) LlsdValue.MapVal(emptyMap()) else LlsdCodec.parseXml(raw)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
        }

    /**
     * Queries the region's `SimulatorFeatures` capability (`GET`) and caches the parsed
     * `VoiceServerType` (`"webrtc"` primary since viewer 7.1.9 vs. legacy `"vivox"`).
     */
    suspend fun fetchSimulatorFeatures(): com.example.linkpoint.audio.SlVoiceWebRtcProtocol.SimulatorVoiceFeatures? {
        val response = getLlsdCapability(CAP_SIMULATOR_FEATURES) as? LlsdValue.MapVal ?: return null
        cachedSimulatorFeatures = response
        val features = com.example.linkpoint.audio.SlVoiceWebRtcProtocol.parseSimulatorVoiceFeatures(
            simulatorFeatures = response,
            availableCapabilities = capabilities.keys
        )
        _capsEvents.tryEmit(CapsEvent.SimulatorFeaturesUpdated(features, response))
        return features
    }

    /**
     * Resolves the region's active [com.example.linkpoint.audio.SlVoiceWebRtcProtocol.VoiceProvider]
     * strictly from `SimulatorFeatures` (fetching `SimulatorFeatures` on demand if negotiated).
     */
    suspend fun resolveRegionVoiceProvider(
        forceRefresh: Boolean = false
    ): com.example.linkpoint.audio.SlVoiceWebRtcProtocol.VoiceProvider {
        if ((forceRefresh || cachedSimulatorFeatures == null) && capabilities.containsKey(CAP_SIMULATOR_FEATURES)) {
            fetchSimulatorFeatures()
        }
        return com.example.linkpoint.audio.SlVoiceWebRtcProtocol.parseSimulatorVoiceFeatures(
            simulatorFeatures = cachedSimulatorFeatures,
            availableCapabilities = capabilities.keys
        ).voiceProvider
    }

    /**
     * Posts an LLSD XML request body to a resolved capability URL and parses the LLSD XML response.
     */
    suspend fun postLlsdCapability(capName: String, payload: LlsdValue): LlsdValue? =
        withContext(Dispatchers.IO) {
            val url = capabilities[capName] ?: return@withContext null
            val xmlPayload = LlsdCodec.toXml(payload)
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", XmlRpcLoginClient.VIEWER_USER_AGENT)
                .header("Accept", "application/llsd+xml, text/xml")
                .post(xmlPayload.toRequestBody(LLSD_XML_MEDIA))
                .build()
            try {
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@withContext null
                    val raw = resp.body?.string().orEmpty()
                    if (raw.isBlank()) LlsdValue.MapVal(emptyMap()) else LlsdCodec.parseXml(raw)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
        }

    /**
     * Strictly branches voice initialization on region `SimulatorFeatures["VoiceServerType"]`:
     * - `VoiceProvider.WEBRTC` (`"webrtc"`): creates the SDP offer, munges Opus 48 kHz stereo `fmtp`,
     *   and negotiates WebRTC via `ProvisionVoiceAccountRequest` — never touching legacy Vivox.
     * - `VoiceProvider.VIVOX` (`"vivox"`): delegates strictly to `onLegacyVivoxSelected` (if provided)
     *   and NEVER generates a WebRTC SDP offer or posts `voice_server_type = "webrtc"`.
     * - `VoiceProvider.NONE`: initializes neither stack.
     */
    suspend fun initializeVoiceSession(
        channelRequest: com.example.linkpoint.audio.SlVoiceWebRtcProtocol.VoiceChannelRequest,
        offerSdpProvider: () -> String,
        mungeOpusFmtp: Boolean = true,
        onLegacyVivoxSelected: (suspend (com.example.linkpoint.audio.SlVoiceWebRtcProtocol.ParcelVoiceInfo?) -> com.example.linkpoint.audio.SlVoiceWebRtcProtocol.VivoxLegacyAccountInfo?)? = null
    ): com.example.linkpoint.audio.SlVoiceWebRtcProtocol.VoiceInitializationResult {
        return when (val provider = resolveRegionVoiceProvider()) {
            com.example.linkpoint.audio.SlVoiceWebRtcProtocol.VoiceProvider.WEBRTC -> {
                val parcelVoice = if (capabilities.containsKey(CAP_PARCEL_VOICE_INFO)) {
                    requestParcelVoiceInfo()
                } else null
                val effectiveChannel = if (
                    channelRequest is com.example.linkpoint.audio.SlVoiceWebRtcProtocol.VoiceChannelRequest.Local &&
                    channelRequest.parcelLocalId == null &&
                    parcelVoice != null &&
                    parcelVoice.localId != 0
                ) {
                    com.example.linkpoint.audio.SlVoiceWebRtcProtocol.VoiceChannelRequest.Local(parcelVoice.localId)
                } else {
                    channelRequest
                }
                val provisioned = requestProvisionVoiceAccount(
                    channelRequest = effectiveChannel,
                    offerSdp = offerSdpProvider(),
                    mungeOpusFmtp = mungeOpusFmtp
                )
                if (provisioned != null) {
                    com.example.linkpoint.audio.SlVoiceWebRtcProtocol.VoiceInitializationResult.WebRtcInitialized(
                        provision = provisioned,
                        parcelVoiceInfo = parcelVoice
                    )
                } else {
                    com.example.linkpoint.audio.SlVoiceWebRtcProtocol.VoiceInitializationResult.DisabledOrUnsupported(
                        provider = provider,
                        reason = "WebRTC ProvisionVoiceAccountRequest failed"
                    )
                }
            }
            com.example.linkpoint.audio.SlVoiceWebRtcProtocol.VoiceProvider.VIVOX -> {
                val vivoxAccount = onLegacyVivoxSelected?.invoke(null)
                com.example.linkpoint.audio.SlVoiceWebRtcProtocol.VoiceInitializationResult.LegacyVivoxNegotiated(
                    accountInfo = vivoxAccount
                )
            }
            com.example.linkpoint.audio.SlVoiceWebRtcProtocol.VoiceProvider.NONE -> {
                com.example.linkpoint.audio.SlVoiceWebRtcProtocol.VoiceInitializationResult.DisabledOrUnsupported(
                    provider = provider,
                    reason = "Region SimulatorFeatures does not enable voice"
                )
            }
        }
    }

    /**
     * Provisions a legacy Vivox account (`VoiceServerType == "vivox"`) ONLY when the region's
     * `SimulatorFeatures` resolved to `VoiceProvider.VIVOX` (never called on WebRTC regions).
     */
    suspend fun requestLegacyVivoxProvisionAccount(): com.example.linkpoint.audio.SlVoiceWebRtcProtocol.VivoxLegacyAccountInfo? {
        if (resolveRegionVoiceProvider() != com.example.linkpoint.audio.SlVoiceWebRtcProtocol.VoiceProvider.VIVOX) {
            return null
        }
        val response = postLlsdCapability(CAP_PROVISION_VOICE_ACCOUNT, LlsdValue.MapVal(emptyMap()))
            ?: return null
        return com.example.linkpoint.audio.SlVoiceWebRtcProtocol.parseVivoxLegacyProvisionResponse(response)
    }

    /**
     * Negotiates a Second Life WebRTC voice session via `ProvisionVoiceAccountRequest`
     * (or `SLVoiceWebRTC` if advertised by the simulator), munging the Opus SDP fmtp line.
     * Strictly gated on `resolveRegionVoiceProvider() == VoiceProvider.WEBRTC`.
     */
    suspend fun requestProvisionVoiceAccount(
        channelRequest: com.example.linkpoint.audio.SlVoiceWebRtcProtocol.VoiceChannelRequest,
        offerSdp: String,
        mungeOpusFmtp: Boolean = true
    ): com.example.linkpoint.audio.SlVoiceWebRtcProtocol.ProvisionVoiceResponse? {
        if (resolveRegionVoiceProvider() != com.example.linkpoint.audio.SlVoiceWebRtcProtocol.VoiceProvider.WEBRTC) {
            return null
        }
        val body = com.example.linkpoint.audio.SlVoiceWebRtcProtocol.buildProvisionVoiceOfferRequest(
            channelRequest = channelRequest,
            offerSdp = offerSdp,
            mungeOpusFmtp = mungeOpusFmtp
        )
        val primaryCap = if (capabilities.containsKey(CAP_PROVISION_VOICE_ACCOUNT)) {
            CAP_PROVISION_VOICE_ACCOUNT
        } else {
            CAP_SL_VOICE_WEBRTC
        }
        val response = postLlsdCapability(primaryCap, body)
            ?: (if (primaryCap != CAP_SL_VOICE_WEBRTC) postLlsdCapability(CAP_SL_VOICE_WEBRTC, body) else null)
            ?: return null
        return com.example.linkpoint.audio.SlVoiceWebRtcProtocol.parseProvisionVoiceResponse(response)
    }

    /**
     * Tears down an active WebRTC voice session via `ProvisionVoiceAccountRequest` (`logout = true`).
     */
    suspend fun logoutVoiceAccount(viewerSession: String): Boolean {
        if (viewerSession.isBlank()) return false
        val body = com.example.linkpoint.audio.SlVoiceWebRtcProtocol.buildProvisionVoiceLogoutRequest(viewerSession)
        val primaryCap = if (capabilities.containsKey(CAP_PROVISION_VOICE_ACCOUNT)) {
            CAP_PROVISION_VOICE_ACCOUNT
        } else {
            CAP_SL_VOICE_WEBRTC
        }
        return postLlsdCapability(primaryCap, body) != null
    }

    /**
     * Queries `ParcelVoiceInfoRequest` for the current parcel's voice channel URI and credentials.
     */
    suspend fun requestParcelVoiceInfo(): com.example.linkpoint.audio.SlVoiceWebRtcProtocol.ParcelVoiceInfo? {
        val body = com.example.linkpoint.audio.SlVoiceWebRtcProtocol.buildParcelVoiceInfoRequest()
        val response = postLlsdCapability(CAP_PARCEL_VOICE_INFO, body) ?: return null
        val info = com.example.linkpoint.audio.SlVoiceWebRtcProtocol.parseParcelVoiceInfoResponse(response)
        if (info != null) {
            _capsEvents.tryEmit(CapsEvent.ParcelVoiceInfoUpdate(info))
        }
        return info
    }

    /**
     * Sends trickled WebRTC ICE candidates or the gather-complete sentinel via `VoiceSignalingRequest`.
     */
    suspend fun sendVoiceSignaling(
        viewerSession: String,
        payload: com.example.linkpoint.audio.SlVoiceWebRtcProtocol.VoiceSignalingPayload
    ): Boolean {
        val body = com.example.linkpoint.audio.SlVoiceWebRtcProtocol.buildVoiceSignalingRequest(
            viewerSession = viewerSession,
            payload = payload
        )
        return postLlsdCapability(CAP_VOICE_SIGNALING, body) != null
    }

    suspend fun sendVoiceSignalingCandidates(
        viewerSession: String,
        candidates: List<com.example.linkpoint.audio.SlVoiceWebRtcProtocol.VoiceIceCandidate>
    ): Boolean {
        if (candidates.isEmpty()) return false
        return sendVoiceSignaling(
            viewerSession = viewerSession,
            payload = com.example.linkpoint.audio.SlVoiceWebRtcProtocol.VoiceSignalingPayload.CandidatesBatch(candidates)
        )
    }

    suspend fun sendVoiceSignalingCompleted(viewerSession: String): Boolean =
        sendVoiceSignaling(
            viewerSession = viewerSession,
            payload = com.example.linkpoint.audio.SlVoiceWebRtcProtocol.VoiceSignalingPayload.GatheringComplete
        )

    fun shutdown() {
        eventQueueJob?.cancel()
        capabilities.clear()
        cachedSimulatorFeatures = null
    internal fun setCapabilityUrlForTesting(name: String, url: String) {
    internal fun dispatchCapsEventForTesting(message: String, body: LlsdValue) {
        dispatchCapsEvent(message, body)
    fun snapshotCapabilities(): Map<String, String> = capabilities.toMap()
        clearRegionCapabilities()
        lastSeedUrl = ""
    }
}
