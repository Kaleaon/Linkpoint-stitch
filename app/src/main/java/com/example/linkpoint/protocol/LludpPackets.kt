package com.example.linkpoint.protocol

import com.example.linkpoint.scene.Quat
import com.example.linkpoint.scene.Vec3
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.UUID

/**
 * Canonical Second Life & OpenSimulator LLUDP Packet Codecs.
 * Implements LLUDP header framing, Zero-Coding compression/decompression,
 * Reliable/ACK flags, and core high/medium/low frequency messages.
 */
object LludpPackets {
    const val FLAG_ZEROCODED: Int = 0x80
    const val FLAG_RELIABLE: Int = 0x40
    const val FLAG_RESENT: Int = 0x20
    const val FLAG_ACK: Int = 0x10

    // High frequency message IDs (1 byte)
    const val MSG_START_PING_CHECK: Int = 1
    const val MSG_COMPLETE_PING_CHECK: Int = 2
    const val MSG_AGENT_UPDATE: Int = 4
    const val MSG_LAYER_DATA: Int = 11
    const val MSG_OBJECT_UPDATE: Int = 12
    const val MSG_OBJECT_UPDATE_COMPRESSED: Int = 13
    const val MSG_OBJECT_UPDATE_CACHED: Int = 14
    const val MSG_IMPROVED_TERSE_OBJECT_UPDATE: Int = 15
    const val MSG_KILL_OBJECT: Int = 16
    const val MSG_AVATAR_ANIMATION: Int = 20
    const val MSG_OBJECT_ANIMATION: Int = 30
    const val MSG_PARCEL_PROPERTIES: Int = 0x17          // High 23, Zerocoded (UDPDeprecated on Agni; OpenSim fallback)
    const val MSG_SOUND_TRIGGER: Int = 0x1D              // High 29, Unencoded
    const val MSG_OBJECT_ANIMATION: Int = 30 // High 30 (0x1E) — Rigged Animesh ObjectAnimation (Unencoded)

    // Medium frequency message IDs (0xFF + 1 byte)
    const val MSG_REQUEST_MULTIPLE_OBJECTS: Int = 0xFF03
    const val MSG_COARSE_LOCATION_UPDATE: Int = 0xFF06
    const val MSG_PARCEL_PROPERTIES_REQUEST: Int = 0xFF0B // Medium 11, Zerocoded
    const val MSG_ATTACHED_SOUND: Int = 0xFF0D            // Medium 13, Unencoded
    const val MSG_ATTACHED_SOUND_GAIN_CHANGE: Int = 0xFF0E // Medium 14, Unencoded
    const val MSG_PRELOAD_SOUND: Int = 0xFF0F             // Medium 15, Unencoded

    /**
     * Sound UDP message IDs marked `Unencoded` in `indra/llmessage/message_template.msg`.
     * These packets MUST NEVER be zero-coded (`FLAG_ZEROCODED` / `0x80` is strictly forbidden).
     */
    val UNENCODED_SOUND_MESSAGE_IDS: Set<Int> = setOf(
        MSG_SOUND_TRIGGER,
        MSG_ATTACHED_SOUND,
        MSG_ATTACHED_SOUND_GAIN_CHANGE,
        MSG_PRELOAD_SOUND
    )

    fun isStrictlyUnencodedMessage(messageId: Int): Boolean =
        messageId in UNENCODED_SOUND_MESSAGE_IDS ||
            messageId == MSG_START_PING_CHECK ||
            messageId == MSG_COMPLETE_PING_CHECK ||
            messageId == MSG_PACKET_ACK ||
            messageId == MSG_LOGOUT_REQUEST

    // Canonical Second Life AttachedSound flags (llaudio/sound_ids.h)
    const val SOUND_PLAY: Int = 0x00
    const val SOUND_LOOP: Int = 0x01
    const val SOUND_SYNC_MASTER: Int = 0x02
    const val SOUND_SYNC_SLAVE: Int = 0x04
    const val SOUND_SYNC_PENDING: Int = 0x08
    const val SOUND_QUEUE: Int = 0x10
    const val SOUND_PRIO: Int = 0x20

    // RequestMultipleObjects CacheMissType values (message_template.msg)
    const val CACHE_MISS_TYPE_FULL: Int = 0
    const val CACHE_MISS_TYPE_CRC: Int = 1

    // Low frequency message IDs (0xFFFF + 2 bytes)
    const val MSG_USE_CIRCUIT_CODE: Int = 0xFFFF0003.toInt()
    const val MSG_OBJECT_PROPERTIES: Int = 0xFFFF0009.toInt()
    const val MSG_TELEPORT_LOCATION_REQUEST: Int = 0xFFFF003F.toInt()
    const val MSG_TELEPORT_LANDMARK_REQUEST: Int = 0xFFFF0041.toInt()
    const val MSG_START_LURE: Int = SocialProtocolPackets.MSG_START_LURE
    const val MSG_TELEPORT_LURE_REQUEST: Int = SocialProtocolPackets.MSG_TELEPORT_LURE_REQUEST
    const val MSG_TELEPORT_LOCATION_REQUEST: Int = 0xFFFF003F.toInt() // Low 63
    const val MSG_TELEPORT_LOCAL: Int = 0xFFFF0040.toInt()            // Low 64
    const val MSG_TELEPORT_LANDMARK_REQUEST: Int = 0xFFFF0041.toInt() // Low 65
    const val MSG_TELEPORT_HOME_REQUEST: Int = MSG_TELEPORT_LANDMARK_REQUEST // Low 65 with null LandmarkID
    const val MSG_TELEPORT_PROGRESS: Int = 0xFFFF0042.toInt()         // Low 66
    const val MSG_TELEPORT_START: Int = 0xFFFF0049.toInt()            // Low 73
    const val MSG_TELEPORT_FAILED: Int = 0xFFFF004A.toInt()           // Low 74
    const val MSG_CHAT_FROM_VIEWER: Int = 0xFFFF0050.toInt()
    const val MSG_AGENT_THROTTLE: Int = 0xFFFF0051.toInt()
    const val MSG_OBJECT_GRAB: Int = 0xFFFF0075.toInt()
    const val MSG_OBJECT_DEGRAB: Int = 0xFFFF0077.toInt()
    const val MSG_SCRIPT_ANSWER_YES: Int = 0xFFFF0084.toInt()        // Low 132
    const val MSG_CHAT_FROM_SIMULATOR: Int = 0xFFFF008B.toInt()
    const val MSG_REGION_HANDSHAKE: Int = 0xFFFF0094.toInt()
    const val MSG_REGION_HANDSHAKE_REPLY: Int = 0xFFFF0095.toInt()
    const val MSG_ENABLE_SIMULATOR: Int = 0xFFFF0097.toInt()          // Low 151 (Unencoded)
    const val MSG_DISABLE_SIMULATOR: Int = 0xFFFF0098.toInt()         // Low 152 (Unencoded)
    const val MSG_AVATAR_APPEARANCE: Int = 0xFFFF009E.toInt()       // Low 158
    const val MSG_AVATAR_PROPERTIES_REQUEST: Int = 0xFFFF00A9.toInt() // Low 169
    const val MSG_AVATAR_PROPERTIES_REPLY: Int = 0xFFFF00AB.toInt()   // Low 171
    const val MSG_SCRIPT_QUESTION: Int = 0xFFFF00BC.toInt()          // Low 188
    const val MSG_SCRIPT_DIALOG: Int = 0xFFFF00BE.toInt()            // Low 190
    const val MSG_AGENT_REQUEST_SIT: Int = 0xFFFF0006.toInt()
    const val MSG_OBJECT_SELECT: Int = 0xFFFF00CD.toInt()
    const val MSG_UUID_NAME_REQUEST: Int = 0xFFFF00EB.toInt()       // Low 235
    const val MSG_UUID_NAME_REPLY: Int = 0xFFFF00EC.toInt()         // Low 236
    const val MSG_COMPLETE_AGENT_MOVEMENT: Int = 0xFFFF00F9.toInt()
    const val MSG_LOGOUT_REQUEST: Int = 0xFFFF00FC.toInt()
    const val MSG_LOGOUT_REPLY: Int = 0xFFFF00FD.toInt()
    const val MSG_IMPROVED_INSTANT_MESSAGE: Int = 0xFFFF00FE.toInt()
    const val MSG_ACCEPT_FRIENDSHIP: Int = SocialProtocolPackets.MSG_ACCEPT_FRIENDSHIP
    const val MSG_DECLINE_FRIENDSHIP: Int = SocialProtocolPackets.MSG_DECLINE_FRIENDSHIP
    const val MSG_TERMINATE_FRIENDSHIP: Int = SocialProtocolPackets.MSG_TERMINATE_FRIENDSHIP
    const val MSG_ONLINE_NOTIFICATION: Int = SocialProtocolPackets.MSG_ONLINE_NOTIFICATION
    const val MSG_OFFLINE_NOTIFICATION: Int = SocialProtocolPackets.MSG_OFFLINE_NOTIFICATION
    const val MSG_MONEY_TRANSFER_REQUEST: Int = 0xFFFF0137.toInt()   // Low 311
    const val MSG_MONEY_BALANCE_REQUEST: Int = 0xFFFF0139.toInt()    // Low 313
    const val MSG_MONEY_BALANCE_REPLY: Int = 0xFFFF013A.toInt()      // Low 314
    const val MSG_ROUTED_MONEY_BALANCE_REPLY: Int = 0xFFFF013B.toInt() // Low 315
    const val MSG_AGENT_WEARABLES_REQUEST: Int = 0xFFFF017D.toInt() // Low 381
    const val MSG_AGENT_WEARABLES_UPDATE: Int = 0xFFFF017E.toInt()  // Low 382
    const val MSG_AGENT_IS_NOW_WEARING: Int = 0xFFFF017F.toInt()    // Low 383
    const val MSG_REZ_SINGLE_ATTACHMENT: Int = 0xFFFF018B.toInt()
    const val MSG_DETACH_ATTACHMENT: Int = 0xFFFF018D.toInt()

    // Attachment point bitflag instructing simulator to ADD (stack) rather than REPLACE
    const val ATTACHMENT_ADD_FLAG: Int = 0x80
    const val MSG_MAP_BLOCK_REQUEST: Int = 0xFFFF0197.toInt()
    const val MSG_MAP_NAME_REQUEST: Int = 0xFFFF0198.toInt()          // Low 408
    const val MSG_MAP_BLOCK_REPLY: Int = 0xFFFF0199.toInt()
    const val MSG_DEREZ_ACK: Int = 0xFFFF0124.toInt()            // Low 292, Unencoded
    // Fixed frequency message IDs (0xFFFFFF + 1 byte, Unencoded — never zerocoded)
    const val MSG_PACKET_ACK: Int = 0xFFFFFFFB.toInt()
    const val MSG_CLOSE_CIRCUIT: Int = 0xFFFFFFFD.toInt()

    /**
     * Messages explicitly declared `Unencoded` in `indra/llmessage/message_template.msg`.
     * Zero-coding (`FLAG_ZEROCODED = 0x80`) MUST NEVER be applied to these messages.
     */
    val UNENCODED_MESSAGE_IDS: Set<Int> = setOf(
        MSG_PACKET_ACK,
        MSG_START_PING_CHECK,
        MSG_COMPLETE_PING_CHECK,
        MSG_LAYER_DATA,
        MSG_OBJECT_UPDATE_COMPRESSED,
        MSG_IMPROVED_TERSE_OBJECT_UPDATE,
        MSG_KILL_OBJECT,
        MSG_COARSE_LOCATION_UPDATE,
        MSG_USE_CIRCUIT_CODE,
        MSG_TELEPORT_LOCATION_REQUEST,
        MSG_START_LURE,
        MSG_TELEPORT_LURE_REQUEST,
        MSG_OBJECT_DEGRAB,
        MSG_CHAT_FROM_SIMULATOR,
        MSG_AVATAR_PROPERTIES_REQUEST,
        MSG_UUID_NAME_REQUEST,
        MSG_UUID_NAME_REPLY,
        MSG_COMPLETE_AGENT_MOVEMENT,
        MSG_LOGOUT_REQUEST,
        MSG_ACCEPT_FRIENDSHIP,
        MSG_DECLINE_FRIENDSHIP,
        MSG_TERMINATE_FRIENDSHIP,
        MSG_ONLINE_NOTIFICATION,
        MSG_OFFLINE_NOTIFICATION,
        MSG_AGENT_WEARABLES_REQUEST,
        MSG_DETACH_ATTACHMENT,
        MSG_MAP_BLOCK_REQUEST,
        MSG_MAP_BLOCK_REPLY
    )

    fun isZeroCodedMessage(messageId: Int): Boolean = messageId !in UNENCODED_MESSAGE_IDS

    // RegionHandshakeReply flags (tells SL Server-Side Appearance to bake & stream self appearance)
    const val REGION_HANDSHAKE_SUPPORTS_SELF_APPEARANCE: Int = 0x00000004

    // Canonical Second Life AgentUpdate control bitflags (matching LLAgentFlags / React-Linkpoint)
    const val CONTROL_AT_POS = 1 shl 0          // 0x00000001 W / Up (Forward)
    const val CONTROL_AT_NEG = 1 shl 1          // 0x00000002 S / Down (Backward)
    const val CONTROL_LEFT_POS = 1 shl 2        // 0x00000004 Q (Strafe Left)
    const val CONTROL_LEFT_NEG = 1 shl 3        // 0x00000008 E (Strafe Right)
    const val CONTROL_UP_POS = 1 shl 4          // 0x00000010 Space / PgUp (Jump / Fly Up)
    const val CONTROL_UP_NEG = 1 shl 5          // 0x00000020 C / PgDn (Crouch / Fly Down)
    const val CONTROL_PITCH_POS = 1 shl 6       // 0x00000040
    const val CONTROL_PITCH_NEG = 1 shl 7       // 0x00000080
    const val CONTROL_YAW_POS = 1 shl 8         // 0x00000100 A / Left (Turn Left)
    const val CONTROL_YAW_NEG = 1 shl 9         // 0x00000200 D / Right (Turn Right)
    const val CONTROL_FLY = 1 shl 13            // 0x00002000 F / Home (Fly)
    const val CONTROL_MOUSELOOK = 1 shl 18      // 0x00040000
    const val CONTROL_TURN_LEFT = 1 shl 25      // 0x02000000 A / Left (Turn Left explicit)
    const val CONTROL_TURN_RIGHT = 1 shl 26     // 0x04000000 D / Right (Turn Right explicit)

    // Canonical LSL ScriptQuestion Runtime Permission Bitflags (`secondlife/lsl-definitions`)
    const val PERMISSION_DEBIT: Int = ScriptAndEconomyProtocol.PERMISSION_DEBIT
    const val PERMISSION_TAKE_CONTROLS: Int = ScriptAndEconomyProtocol.PERMISSION_TAKE_CONTROLS
    const val PERMISSION_REMAP_CONTROLS: Int = ScriptAndEconomyProtocol.PERMISSION_REMAP_CONTROLS
    const val PERMISSION_TRIGGER_ANIMATION: Int = ScriptAndEconomyProtocol.PERMISSION_TRIGGER_ANIMATION
    const val PERMISSION_ATTACH: Int = ScriptAndEconomyProtocol.PERMISSION_ATTACH
    const val PERMISSION_RELEASE_OWNERSHIP: Int = ScriptAndEconomyProtocol.PERMISSION_RELEASE_OWNERSHIP
    const val PERMISSION_CHANGE_LINKS: Int = ScriptAndEconomyProtocol.PERMISSION_CHANGE_LINKS
    const val PERMISSION_CHANGE_JOINTS: Int = ScriptAndEconomyProtocol.PERMISSION_CHANGE_JOINTS
    const val PERMISSION_CHANGE_PERMISSIONS: Int = ScriptAndEconomyProtocol.PERMISSION_CHANGE_PERMISSIONS
    const val PERMISSION_TRACK_CAMERA: Int = ScriptAndEconomyProtocol.PERMISSION_TRACK_CAMERA
    const val PERMISSION_CONTROL_CAMERA: Int = ScriptAndEconomyProtocol.PERMISSION_CONTROL_CAMERA
    const val PERMISSION_TELEPORT: Int = ScriptAndEconomyProtocol.PERMISSION_TELEPORT
    const val PERMISSION_EXPERIENCE: Int = ScriptAndEconomyProtocol.PERMISSION_EXPERIENCE
    const val PERMISSION_SILENT_ESTATE_MANAGEMENT: Int = ScriptAndEconomyProtocol.PERMISSION_SILENT_ESTATE_MANAGEMENT
    const val PERMISSION_OVERRIDE_ANIMATIONS: Int = ScriptAndEconomyProtocol.PERMISSION_OVERRIDE_ANIMATIONS
    const val PERMISSION_RETURN_OBJECTS: Int = ScriptAndEconomyProtocol.PERMISSION_RETURN_OBJECTS
    const val PERMISSION_CONTROL_MUTE_LIST: Int = ScriptAndEconomyProtocol.PERMISSION_CONTROL_MUTE_LIST

    // Standard L$ Economy Transaction Types
    const val TRANS_PAY_GIFT: Int = ScriptAndEconomyProtocol.TRANS_PAY_GIFT
    const val TRANS_PAY_OBJECT: Int = ScriptAndEconomyProtocol.TRANS_PAY_OBJECT

    data class DecodedPacket(
        val flags: Int,
        val sequenceNumber: Int,
        val messageId: Int,
        val payload: ByteBuffer,
        val acks: List<Int>
    )

    data class CachedObjectCheckEntry(
        val localId: Int,
        val crc: Int,
        val updateFlags: Int
    )

    data class DecodedObjectUpdateCached(
        val regionHandle: Long,
        val timeDilation: Int,
        val objects: List<CachedObjectCheckEntry>
    )

    data class ObjectCacheMissRequest(
        val localId: Int,
        val cacheMissType: Int = CACHE_MISS_TYPE_FULL
    )

    data class DecodedRequestMultipleObjects(
        val agentId: UUID,
        val sessionId: UUID,
        val requests: List<ObjectCacheMissRequest>
    )

    data class ParsedRegionHandshake(
        val regionFlags: Int,
        val simAccess: Int,
        val regionName: String,
        val simOwner: UUID,
        val isEstateManager: Boolean,
        val waterHeight: Float,
        val billableFactor: Float = 1f,
        val cacheId: UUID = UUID(0L, 0L),
        val regionId: UUID = UUID(0L, 0L),
        val hasRegionInfo2: Boolean = false,
        val cpuClassId: Int = 0,
        val cpuRatio: Int = 0,
        val coloName: String = "",
        val productSku: String = "",
        val productName: String = "",
        val regionFlagsExtended: Long = 0L,
        val regionProtocols: Long = 0L
    )

    /**
     * Decodes a canonical Second Life / OpenSimulator `RegionHandshake` (Low 148 / 0xFFFF0094)
     * payload including RegionInfo, RegionInfo2 (RegionID), RegionInfo3 (product/colo metadata),
     * and RegionInfo4 (extended flags & protocol bitmask).
     */
    fun parseRegionHandshake(buf: ByteBuffer): ParsedRegionHandshake? {
        if (buf.remaining() < 25) return null
        val regionFlags = buf.int
        val simAccess = buf.get().toInt() and 0xFF
        val nameLen = buf.get().toInt() and 0xFF
        val regionName = readCString(buf, nameLen)
        val simOwner = readUuid(buf)
        val isEstateManager = if (buf.remaining() >= 1) buf.get().toInt() != 0 else false
        val waterHeight = if (buf.remaining() >= 4) buf.float else 20f
        val billableFactor = if (buf.remaining() >= 4) buf.float else 1f
        val cacheId = if (buf.remaining() >= 16) readUuid(buf) else UUID(0L, 0L)

        // Skip TerrainBase0..3 (4 * 16B) + TerrainDetail0..3 (4 * 16B) = 128 bytes
        if (buf.remaining() >= 128) {
            buf.position(buf.position() + 128)
        }
        // Skip TerrainStartHeight00..11 (4 * 4B) + TerrainHeightRange00..11 (4 * 4B) = 32 bytes
        if (buf.remaining() >= 32) {
            buf.position(buf.position() + 32)
        }

        // RegionInfo2 block: RegionID (16B UUID)
        val hasRegionInfo2 = buf.remaining() >= 16
        val regionId = if (hasRegionInfo2) readUuid(buf) else UUID(0L, 0L)

        // RegionInfo3 block: CPUClassID (4B), CPURatio (4B), ColoName (Var 1), ProductSKU (Var 1), ProductName (Var 1)
        var cpuClassId = 0
        var cpuRatio = 0
        var coloName = ""
        var productSku = ""
        var productName = ""
        if (buf.remaining() >= 11) {
            cpuClassId = buf.int
            cpuRatio = buf.int
            val coloLen = buf.get().toInt() and 0xFF
            coloName = readCString(buf, coloLen)
            if (buf.remaining() >= 1) {
                val skuLen = buf.get().toInt() and 0xFF
                productSku = readCString(buf, skuLen)
            }
            if (buf.remaining() >= 1) {
                val prodLen = buf.get().toInt() and 0xFF
                productName = readCString(buf, prodLen)
            }
        }

        // RegionInfo4 variable block: count (U8) * [RegionFlagsExtended (U64), RegionProtocols (U64)]
        var regionFlagsExtended = 0L
        var regionProtocols = 0L
        if (buf.remaining() >= 1) {
            val info4Count = buf.get().toInt() and 0xFF
            if (info4Count > 0 && buf.remaining() >= 16) {
                regionFlagsExtended = buf.long
                regionProtocols = buf.long
            }
        }

        return ParsedRegionHandshake(
            regionFlags = regionFlags,
            simAccess = simAccess,
            regionName = regionName,
            simOwner = simOwner,
            isEstateManager = isEstateManager,
            waterHeight = waterHeight,
            billableFactor = billableFactor,
            cacheId = cacheId,
            regionId = regionId,
            hasRegionInfo2 = hasRegionInfo2,
            cpuClassId = cpuClassId,
            cpuRatio = cpuRatio,
            coloName = coloName,
            productSku = productSku,
            productName = productName,
            regionFlagsExtended = regionFlagsExtended,
            regionProtocols = regionProtocols
        )
    }

    fun zeroDecode(src: ByteArray, offset: Int, length: Int): ByteArray {
        val out = ByteArrayOutputStream(length * 2)
        var i = offset
        val end = (offset + length).coerceAtMost(src.size)
        while (i < end) {
            val b = src[i++].toInt() and 0xFF
            if (b == 0x00 && i < end) {
                val count = src[i++].toInt() and 0xFF
                repeat(count) { out.write(0) }
            } else {
                out.write(b)
            }
        }
        return out.toByteArray()
    }

    fun zeroEncode(body: ByteArray): ByteArray {
        val out = ByteArrayOutputStream(body.size)
        var i = 0
        while (i < body.size) {
            if (body[i] == 0.toByte()) {
                var count = 0
                while (i < body.size && body[i] == 0.toByte() && count < 255) {
                    count++
                    i++
                }
                out.write(0)
                out.write(count)
            } else {
                out.write(body[i++].toInt() and 0xFF)
            }
        }
        return out.toByteArray()
    }

    /**
     * Returns true for Second Life messages marked `Unencoded` in `message_template.msg`
     * (including all Fixed `0xFFFFFFxx` packets such as `PacketAck` and `CloseCircuit`),
     * ensuring `FLAG_ZEROCODED` is never applied to them.
     */
    fun isUnencodedMessage(messageId: Int): Boolean {
        if ((messageId and 0xFFFFFF00.toInt()) == 0xFFFFFF00.toInt()) return true
        return when (messageId) {
            MSG_START_PING_CHECK,
            MSG_COMPLETE_PING_CHECK,
            MSG_ENABLE_SIMULATOR,
            MSG_DISABLE_SIMULATOR,
            MSG_LOGOUT_REQUEST -> true
            else -> false
        }
    }

    fun framePacket(
        sequenceNumber: Int,
        reliable: Boolean,
        messageId: Int,
        body: ByteArray,
        acks: List<Int> = emptyList(),
        useZeroCoding: Boolean = false,
        forceZeroCoding: Boolean = false
    ): ByteArray {
        val rawMsg = ByteArrayOutputStream(body.size + 4)
        when {
            (messageId and 0xFFFFFF00.toInt()) == 0 -> {
                rawMsg.write(messageId and 0xFF)
            }
            (messageId and 0xFFFFFF00.toInt()) == 0x0000FF00 -> {
                rawMsg.write(0xFF)
                rawMsg.write(messageId and 0xFF)
            }
            else -> {
                rawMsg.write(0xFF)
                rawMsg.write(0xFF)
                rawMsg.write((messageId shr 8) and 0xFF)
                rawMsg.write(messageId and 0xFF)
            }
        }
        rawMsg.write(body)
        val msgBytes = rawMsg.toByteArray()
        val ackTailSize = if (acks.isNotEmpty()) acks.size * 4 + 1 else 0
        val encoded = if (useZeroCoding) zeroEncode(msgBytes) else msgBytes
        val actuallyZeroCoded = useZeroCoding && (6 + encoded.size + ackTailSize <= 1200 || encoded.size <= msgBytes.size)
        val actuallyZeroCoded = useZeroCoding && (6 + encoded.size + ackTailSize <= 1200 || encoded.size < msgBytes.size)
        val shouldZeroCode = useZeroCoding || forceZeroCoding
        val encoded = if (shouldZeroCode) zeroEncode(msgBytes) else msgBytes
        val actuallyZeroCoded = forceZeroCoding || (useZeroCoding && encoded.size < msgBytes.size)
        val allowZeroCoding = useZeroCoding && !isStrictlyUnencodedMessage(messageId)
        val payloadBytes = if (useZeroCoding) zeroEncode(msgBytes) else msgBytes
        val canZeroCode = useZeroCoding && isZeroCodedMessage(messageId)
        val encoded = if (canZeroCode) zeroEncode(msgBytes) else msgBytes
        val actuallyZeroCoded = canZeroCode && encoded.size < msgBytes.size
        // Per canonical Second Life message_template.msg, ObjectAnimation (High 30) is marked Unencoded: never zero-code it.
        val allowZeroCoding = useZeroCoding && messageId != MSG_OBJECT_ANIMATION
        val allowZeroCoding = useZeroCoding && !isUnencodedMessage(messageId)
        val encoded = if (allowZeroCoding) zeroEncode(msgBytes) else msgBytes
        val actuallyZeroCoded = allowZeroCoding && encoded.size < msgBytes.size
        val payloadBytes = if (actuallyZeroCoded) encoded else msgBytes

        var flags = 0
        if (reliable) flags = flags or FLAG_RELIABLE
        if (useZeroCoding) flags = flags or FLAG_ZEROCODED
        if (acks.isNotEmpty()) flags = flags or FLAG_ACK

        val packet = ByteBuffer.allocate(6 + payloadBytes.size + ackTailSize).order(ByteOrder.BIG_ENDIAN)
        packet.put(flags.toByte())
        packet.putInt(sequenceNumber)
        packet.put(0.toByte()) // Extra header length = 0
        packet.put(payloadBytes)
        if (acks.isNotEmpty()) {
            for (ack in acks) packet.putInt(ack)
            packet.put(acks.size.toByte())
        }
        return packet.array()
    }

    fun decodePacket(raw: ByteArray, length: Int): DecodedPacket? {
        if (length < 7) return null
        val flags = raw[0].toInt() and 0xFF
        val seq = ByteBuffer.wrap(raw, 1, 4).order(ByteOrder.BIG_ENDIAN).int
        val extraLen = raw[5].toInt() and 0xFF
        val bodyStart = 6 + extraLen
        if (bodyStart >= length) return null

        var bodyEnd = length
        val acks = mutableListOf<Int>()
        if ((flags and FLAG_ACK) != 0 && bodyEnd > bodyStart) {
            val ackCount = raw[bodyEnd - 1].toInt() and 0xFF
            val ackBytes = ackCount * 4 + 1
            if (bodyEnd - ackBytes >= bodyStart) {
                val ackBuf = ByteBuffer.wrap(raw, bodyEnd - ackBytes, ackCount * 4).order(ByteOrder.BIG_ENDIAN)
                repeat(ackCount) { acks.add(ackBuf.int) }
                bodyEnd -= ackBytes
            }
        }

        val bodyBytes = if ((flags and FLAG_ZEROCODED) != 0) {
            zeroDecode(raw, bodyStart, bodyEnd - bodyStart)
        } else {
            raw.copyOfRange(bodyStart, bodyEnd)
        }
        if (bodyBytes.isEmpty()) return null

        val b0 = bodyBytes[0].toInt() and 0xFF
        val messageId: Int
        val payloadOffset: Int
        if (b0 != 0xFF) {
            messageId = b0
            payloadOffset = 1
        } else if (bodyBytes.size >= 2 && (bodyBytes[1].toInt() and 0xFF) != 0xFF) {
            messageId = 0xFF00 or (bodyBytes[1].toInt() and 0xFF)
            payloadOffset = 2
        } else if (bodyBytes.size >= 4) {
            val hi = bodyBytes[2].toInt() and 0xFF
            val lo = bodyBytes[3].toInt() and 0xFF
            messageId = 0xFFFF0000.toInt() or (hi shl 8) or lo
            payloadOffset = 4
        } else {
            return null
        }

        if ((flags and FLAG_ZEROCODED) != 0 && messageId in UNENCODED_SOUND_MESSAGE_IDS) {
            return null
        }

        val payload = ByteBuffer.wrap(bodyBytes, payloadOffset, bodyBytes.size - payloadOffset)
            .order(ByteOrder.LITTLE_ENDIAN)
        return DecodedPacket(flags, seq, messageId, payload, acks)
    }

    // --- Outbound Message Builders ---

    fun buildUseCircuitCode(circuitCode: Int, sessionId: UUID, agentId: UUID): ByteArray {
        val buf = ByteBuffer.allocate(4 + 16 + 16).order(ByteOrder.LITTLE_ENDIAN)
        buf.putInt(circuitCode)
        putUuid(buf, sessionId)
        putUuid(buf, agentId)
        return buf.array()
    }

    fun buildCompleteAgentMovement(agentId: UUID, sessionId: UUID, circuitCode: Int): ByteArray {
        val buf = ByteBuffer.allocate(16 + 16 + 4).order(ByteOrder.LITTLE_ENDIAN)
        putUuid(buf, agentId)
        putUuid(buf, sessionId)
        buf.putInt(circuitCode)
        return buf.array()
    }

    fun buildRegionHandshakeReply(
        agentId: UUID,
        sessionId: UUID,
        flags: Int = REGION_HANDSHAKE_SUPPORTS_SELF_APPEARANCE
    ): ByteArray {
        val buf = ByteBuffer.allocate(16 + 16 + 4).order(ByteOrder.LITTLE_ENDIAN)
        putUuid(buf, agentId)
        putUuid(buf, sessionId)
        buf.putInt(flags)
        return buf.array()
    }

    fun buildAgentThrottle(agentId: UUID, sessionId: UUID, circuitCode: Int, maxKbps: Float = 500f): ByteArray {
        val throttles = ByteBuffer.allocate(28).order(ByteOrder.LITTLE_ENDIAN)
        val totalBps = maxKbps * 1024f
        throttles.putFloat(totalBps * 0.15f) // Resend
        throttles.putFloat(totalBps * 0.15f) // Land
        throttles.putFloat(totalBps * 0.05f) // Wind
        throttles.putFloat(totalBps * 0.05f) // Cloud
        throttles.putFloat(totalBps * 0.25f) // Task
        throttles.putFloat(totalBps * 0.25f) // Texture
        throttles.putFloat(totalBps * 0.10f) // Asset

        val buf = ByteBuffer.allocate(16 + 16 + 4 + 4 + 1 + 28).order(ByteOrder.LITTLE_ENDIAN)
        putUuid(buf, agentId)
        putUuid(buf, sessionId)
        buf.putInt(circuitCode)
        buf.putInt(1) // GenCounter
        buf.put(28.toByte())
        buf.put(throttles.array())
        return buf.array()
    }

    fun buildCompletePingCheck(pingId: Byte): ByteArray = byteArrayOf(pingId)

    fun buildAgentUpdate(
        agentId: UUID,
        sessionId: UUID,
        bodyRot: Quat,
        headRot: Quat,
        cameraCenter: Vec3,
        cameraAt: Vec3,
        cameraLeft: Vec3,
        cameraUp: Vec3,
        farClip: Float,
        controlFlags: Int
    ): ByteArray {
        // LLUDP LLQuaternion is 12 bytes (3 floats X, Y, Z with w >= 0) -> 114 bytes total
        val buf = ByteBuffer.allocate(16 + 16 + 12 + 12 + 1 + 12 * 4 + 4 + 4 + 1)
            .order(ByteOrder.LITTLE_ENDIAN)
        putUuid(buf, agentId)
        putUuid(buf, sessionId)
        putLlQuaternion(buf, bodyRot)
        putLlQuaternion(buf, headRot)
        buf.put(0.toByte()) // State
        putVec3(buf, cameraCenter)
        putVec3(buf, cameraAt)
        putVec3(buf, cameraLeft)
        putVec3(buf, cameraUp)
        buf.putFloat(farClip)
        buf.putInt(controlFlags)
        buf.put(0.toByte()) // Flags
        return buf.array()
    }

    fun buildChatFromViewer(
        agentId: UUID,
        sessionId: UUID,
        message: String,
        chatType: Byte = 1, // 0=Whisper, 1=Normal, 2=Shout
        channel: Int = 0
    ): ByteArray {
        val rawUtf8 = message.toByteArray(Charsets.UTF_8)
        val clampedLen = if (rawUtf8.size <= 1023) {
            rawUtf8.size
        } else {
            var end = 1023
            while (end > 0 && (rawUtf8[end].toInt() and 0xC0) == 0x80) end--
            end
        }
        val msgBytes = ByteArray(clampedLen + 1)
        System.arraycopy(rawUtf8, 0, msgBytes, 0, clampedLen)
        msgBytes[clampedLen] = 0
        val buf = ByteBuffer.allocate(16 + 16 + 2 + msgBytes.size + 1 + 4)
            .order(ByteOrder.LITTLE_ENDIAN)
        putUuid(buf, agentId)
        putUuid(buf, sessionId)
        buf.putShort(msgBytes.size.toShort())
        buf.put(msgBytes)
        buf.put(chatType)
        buf.putInt(channel)
        return buf.array()
    }

    fun buildImprovedInstantMessage(
        agentId: UUID,
        sessionId: UUID,
        toAgentId: UUID,
        imSessionId: UUID,
        fromName: String,
        message: String,
        dialog: Byte = 0,
        binaryBucket: ByteArray = ByteArray(0)
    ): ByteArray = SocialProtocolPackets.buildImprovedInstantMessage(
        agentId = agentId,
        sessionId = sessionId,
        toAgentId = toAgentId,
        imSessionId = imSessionId,
        fromName = fromName,
        message = message,
        dialog = dialog.toInt() and 0xFF,
        binaryBucket = binaryBucket
    )

    fun buildStartLure(
        agentId: UUID,
        sessionId: UUID,
        targetAgentId: UUID,
        message: String,
        lureType: Int = 0
    ): ByteArray = SocialProtocolPackets.buildStartLure(agentId, sessionId, targetAgentId, message, lureType)

    fun buildTeleportLureRequest(
        agentId: UUID,
        sessionId: UUID,
        lureId: UUID,
        teleportFlags: Int = SocialProtocolPackets.TELEPORT_FLAGS_VIA_LURE
    ): ByteArray = SocialProtocolPackets.buildTeleportLureRequest(agentId, sessionId, lureId, teleportFlags)

    fun parsePresenceNotification(buf: ByteBuffer): List<UUID> =
        SocialProtocolPackets.parsePresenceNotification(buf)

    /**
     * ObjectGrab / ObjectDeGrab — used for clicking in-world scripted objects AND
     * Avatar Attachment HUD faces (slots 31..38) with UV STCoord hit locations.
     */
    fun buildObjectGrab(
        agentId: UUID,
        sessionId: UUID,
        localId: Int,
        grabOffset: Vec3 = Vec3(0f, 0f, 0f),
        uvCoord: Vec3 = Vec3(0.5f, 0.5f, 0f),
        stCoord: Vec3 = Vec3(0.5f, 0.5f, 0f),
        faceIndex: Int = 0
    ): ByteArray {
        val buf = ByteBuffer.allocate(16 + 16 + 4 + 12 + 1 + 12 * 5 + 4)
            .order(ByteOrder.LITTLE_ENDIAN)
        putUuid(buf, agentId)
        putUuid(buf, sessionId)
        buf.putInt(localId)
        putVec3(buf, grabOffset)
        buf.put(1.toByte()) // SurfaceInfo block count
        putVec3(buf, uvCoord)
        putVec3(buf, stCoord)
        buf.putInt(faceIndex)
        putVec3(buf, Vec3(0f, 0f, 0f)) // Position
        putVec3(buf, Vec3(0f, 0f, 1f)) // Normal
        putVec3(buf, Vec3(1f, 0f, 0f)) // Binormal
        return buf.array()
    }

    fun buildObjectSelect(agentId: UUID, sessionId: UUID, localId: Int): ByteArray {
        val buf = ByteBuffer.allocate(16 + 16 + 1 + 4).order(ByteOrder.LITTLE_ENDIAN)
        putUuid(buf, agentId)
        putUuid(buf, sessionId)
        buf.put(1.toByte())
        buf.putInt(localId)
        return buf.array()
    }

    fun buildAgentRequestSit(agentId: UUID, sessionId: UUID, targetUuid: UUID, offset: Vec3 = Vec3(0f, 0f, 0.5f)): ByteArray {
        val buf = ByteBuffer.allocate(16 + 16 + 16 + 12).order(ByteOrder.LITTLE_ENDIAN)
        putUuid(buf, agentId)
        putUuid(buf, sessionId)
        putUuid(buf, targetUuid)
        putVec3(buf, offset)
        return buf.array()
    }

    /**
     * Encodes grid tile coordinates (e.g. gridX=1000, gridY=1000) into a 64-bit Second Life
     * RegionHandle: `((gridX * 256L) shl 32) or ((gridY * 256L) and 0xFFFFFFFFL)`.
     */
    fun toRegionHandle(gridX: Int, gridY: Int): Long {
        val globalX = gridX.toLong() * 256L
        val globalY = gridY.toLong() * 256L
        return (globalX shl 32) or (globalY and 0xFFFFFFFFL)
    }

    fun regionHandleToGridX(regionHandle: Long): Int = ((regionHandle ushr 32) / 256L).toInt()

    fun regionHandleToGridY(regionHandle: Long): Int = ((regionHandle and 0xFFFFFFFFL) / 256L).toInt()

    data class ParsedTeleportProgress(
        val agentId: UUID,
        val teleportFlags: Int,
        val message: String
    )

    data class ParsedTeleportFailed(
        val agentId: UUID,
        val reason: String,
        val alertMessages: List<String> = emptyList()
    )

    data class ParsedTeleportLocal(
        val agentId: UUID,
        val locationId: Int,
        val position: Vec3,
        val lookAt: Vec3,
        val teleportFlags: Int
    )

    data class ParsedEnableSimulator(
        val regionHandle: Long,
        val simIp: String,
        val simPort: Int
    ) {
        val gridX: Int
            get() = regionHandleToGridX(regionHandle)
        val gridY: Int
            get() = regionHandleToGridY(regionHandle)
    }

    data class NeighborSimulatorEndpoint(
        val regionHandle: Long,
        val simIp: String,
        val simPort: Int
    )

    /**
     * Decodes `EnableSimulator` (Low 151 / 0xFFFF0097, Unencoded):
     * SimulatorInfo block: Handle (U64 LE, 8B) + IP (IPADDR network order, 4B) + Port (IPPORT/U16 LE, 2B).
     */
    fun parseEnableSimulator(bytes: ByteArray): ParsedEnableSimulator? =
        parseEnableSimulator(ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN))

    fun parseEnableSimulator(buf: ByteBuffer): ParsedEnableSimulator? {
        buf.order(ByteOrder.LITTLE_ENDIAN)
        if (buf.remaining() < 14) return null
        val handle = buf.long
        val b0 = buf.get().toInt() and 0xFF
        val b1 = buf.get().toInt() and 0xFF
        val b2 = buf.get().toInt() and 0xFF
        val b3 = buf.get().toInt() and 0xFF
        val simIp = "$b0.$b1.$b2.$b3"
        val simPort = buf.short.toInt() and 0xFFFF
        if (simPort !in 1..65535) return null
        return ParsedEnableSimulator(regionHandle = handle, simIp = simIp, simPort = simPort)
    }

    fun buildEnableSimulator(regionHandle: Long, simIp: String, simPort: Int): ByteArray {
        val octets = simIp.trim().split('.')
        val ipBytes = ByteArray(4) { idx ->
            (octets.getOrNull(idx)?.toIntOrNull()?.coerceIn(0, 255) ?: 0).toByte()
        }
        val buf = ByteBuffer.allocate(14).order(ByteOrder.LITTLE_ENDIAN)
        buf.putLong(regionHandle)
        buf.put(ipBytes)
        buf.putShort((simPort and 0xFFFF).toShort())
        return buf.array()
    }

    fun buildDisableSimulator(): ByteArray = ByteArray(0)

    fun parseTeleportProgress(bytes: ByteArray): ParsedTeleportProgress? =
        parseTeleportProgress(ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN))

    fun parseTeleportProgress(buf: ByteBuffer): ParsedTeleportProgress? {
        buf.order(ByteOrder.LITTLE_ENDIAN)
        if (buf.remaining() < 21) return null
        val agentId = readUuid(buf)
        val teleportFlags = buf.int
        val msgLen = buf.get().toInt() and 0xFF
        val message = readCString(buf, msgLen)
        return ParsedTeleportProgress(agentId = agentId, teleportFlags = teleportFlags, message = message)
    }

    fun parseTeleportFailed(bytes: ByteArray): ParsedTeleportFailed? =
        parseTeleportFailed(ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN))

    fun parseTeleportFailed(buf: ByteBuffer): ParsedTeleportFailed? {
        buf.order(ByteOrder.LITTLE_ENDIAN)
        if (buf.remaining() < 17) return null
        val agentId = readUuid(buf)
        val reasonLen = buf.get().toInt() and 0xFF
        val reason = readCString(buf, reasonLen)
        val alerts = mutableListOf<String>()
        if (buf.remaining() >= 1) {
            val alertCount = buf.get().toInt() and 0xFF
            repeat(alertCount) {
                if (buf.remaining() >= 1) {
                    val msgLen = buf.get().toInt() and 0xFF
                    val alertMsg = readCString(buf, msgLen)
                    if (alertMsg.isNotBlank()) alerts.add(alertMsg)
                    if (buf.remaining() >= 1) {
                        val extraLen = buf.get().toInt() and 0xFF
                        readCString(buf, extraLen)
                    }
                }
            }
        }
        return ParsedTeleportFailed(
            agentId = agentId,
            reason = reason.ifBlank { alerts.firstOrNull() ?: "Teleport failed" },
            alertMessages = alerts
        )
    }

    fun parseTeleportLocal(bytes: ByteArray): ParsedTeleportLocal? =
        parseTeleportLocal(ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN))

    fun parseTeleportLocal(buf: ByteBuffer): ParsedTeleportLocal? {
        buf.order(ByteOrder.LITTLE_ENDIAN)
        if (buf.remaining() < 48) return null
        val agentId = readUuid(buf)
        val locationId = buf.int
        val position = Vec3(buf.float, buf.float, buf.float)
        val lookAt = Vec3(buf.float, buf.float, buf.float)
        val teleportFlags = buf.int
        return ParsedTeleportLocal(
            agentId = agentId,
            locationId = locationId,
            position = position,
            lookAt = lookAt,
            teleportFlags = teleportFlags
        )
    }

    fun buildTeleportLocationRequest(
        agentId: UUID,
        sessionId: UUID,
        regionHandle: Long,
        position: Vec3,
        lookAt: Vec3 = Vec3(1f, 0f, 0f)
    ): ByteArray {
        val buf = ByteBuffer.allocate(16 + 16 + 8 + 12 + 12).order(ByteOrder.LITTLE_ENDIAN)
        putUuid(buf, agentId)
        putUuid(buf, sessionId)
        buf.putLong(regionHandle)
        putVec3(buf, position)
        putVec3(buf, lookAt)
        return buf.array()
    }

    /**
     * Builds `TeleportLandmarkRequest` (Low 65 / 0xFFFF0041):
     * Info block: AgentID (16B UUID) + SessionID (16B UUID) + LandmarkID (16B UUID).
     */
    fun buildTeleportLandmarkRequest(
        agentId: UUID,
        sessionId: UUID,
        landmarkId: UUID
    ): ByteArray {
        val buf = ByteBuffer.allocate(48).order(ByteOrder.LITTLE_ENDIAN)
        putUuid(buf, agentId)
        putUuid(buf, sessionId)
        putUuid(buf, landmarkId)
        return buf.array()
    }

    /**
     * Builds a Second Life / OpenSimulator Home Teleport request (`TeleportLandmarkRequest` with
     * `UUID(0L, 0L)` as `LandmarkID`, per canonical `message_template.msg`).
     */
    fun buildTeleportHomeRequest(
        agentId: UUID,
        sessionId: UUID
    ): ByteArray = buildTeleportLandmarkRequest(agentId, sessionId, UUID(0L, 0L))

    /**
     * Builds `MapNameRequest` (Low 408 / 0xFFFF0198):
     * AgentData: AgentID (16B) + SessionID (16B) + Flags (U32 LE) + EstateID (U32 LE) + Godlike (BOOL 1B)
     * NameData: Name (Variable 1 null-terminated UTF-8 string).
     */
    fun buildMapNameRequest(
        agentId: UUID,
        sessionId: UUID,
        name: String,
        flags: Int = 0,
        estateId: Int = 0,
        godlike: Boolean = false
    ): ByteArray {
        val trimmed = name.trim()
        val rawUtf8 = trimmed.toByteArray(Charsets.UTF_8)
        val cappedLen = rawUtf8.size.coerceAtMost(254)
        val cStrLen = cappedLen + 1 // null terminator
        val buf = ByteBuffer.allocate(16 + 16 + 4 + 4 + 1 + 1 + cStrLen).order(ByteOrder.LITTLE_ENDIAN)
        putUuid(buf, agentId)
        putUuid(buf, sessionId)
        buf.putInt(flags)
        buf.putInt(estateId)
        buf.put(if (godlike) 1.toByte() else 0.toByte())
        buf.put(cStrLen.toByte())
        buf.put(rawUtf8, 0, cappedLen)
        buf.put(0.toByte())
        return buf.array()
    }

    fun buildMapBlockRequest(
        agentId: UUID,
        sessionId: UUID,
        minX: Int,
        maxX: Int,
        minY: Int,
        maxY: Int
    ): ByteArray {
        val buf = ByteBuffer.allocate(16 + 16 + 4 + 4 + 1 + 8).order(ByteOrder.LITTLE_ENDIAN)
        putUuid(buf, agentId)
        putUuid(buf, sessionId)
        buf.putInt(0) // Flags
        buf.putInt(0) // EstateID
        buf.put(0.toByte()) // Godlike
        buf.putShort(minX.toShort())
        buf.putShort(maxX.toShort())
        buf.putShort(minY.toShort())
        buf.putShort(maxY.toShort())
        return buf.array()
    }

    fun buildAgentIsNowWearing(
        agentId: UUID,
        sessionId: UUID,
        wearables: List<Pair<UUID, Int>>
    ): ByteArray {
        val capped = wearables.take(255)
        val buf = ByteBuffer.allocate(16 + 16 + 1 + capped.size * 17).order(ByteOrder.LITTLE_ENDIAN)
        putUuid(buf, agentId)
        putUuid(buf, sessionId)
        buf.put(capped.size.toByte())
        for ((itemId, wearableType) in capped) {
            putUuid(buf, itemId)
            buf.put((wearableType and 0xFF).toByte())
        }
        return buf.array()
    }

    fun buildRezSingleAttachment(
        agentId: UUID,
        sessionId: UUID,
        itemId: UUID,
        ownerId: UUID,
        attachmentPoint: Int,
        name: String,
        append: Boolean = false
    ): ByteArray {
        val nameBytes = (name + "\u0000").toByteArray(Charsets.UTF_8)
        val descBytes = byteArrayOf(0)
        val encodedPoint = if (append) {
            (attachmentPoint and 0x7F) or ATTACHMENT_ADD_FLAG
        } else {
            attachmentPoint and 0xFF
        }
        val buf = ByteBuffer.allocate(16 + 16 + 16 + 16 + 1 + 4 * 5 + 1 + nameBytes.size + 1 + descBytes.size)
            .order(ByteOrder.LITTLE_ENDIAN)
        putUuid(buf, agentId)
        putUuid(buf, sessionId)
        putUuid(buf, itemId)
        putUuid(buf, ownerId)
        buf.put(encodedPoint.toByte())
        repeat(5) { buf.putInt(0) } // Permissions & flags
        buf.put(nameBytes.size.toByte())
        buf.put(nameBytes)
        buf.put(descBytes.size.toByte())
        buf.put(descBytes)
        return buf.array()
    }

    fun buildDetachAttachment(agentId: UUID, sessionId: UUID, itemId: UUID): ByteArray {
        val buf = ByteBuffer.allocate(16 + 16 + 16).order(ByteOrder.LITTLE_ENDIAN)
        putUuid(buf, agentId)
        putUuid(buf, sessionId)
        putUuid(buf, itemId)
        return buf.array()
    }

    fun buildLogoutRequest(agentId: UUID, sessionId: UUID): ByteArray {
        val buf = ByteBuffer.allocate(32).order(ByteOrder.LITTLE_ENDIAN)
        putUuid(buf, agentId)
        putUuid(buf, sessionId)
        return buf.array()
    }

    /**
     * Builds `CloseCircuit` (Fixed `0xFFFFFFFD`, `Unencoded` — empty body, never zerocoded).
     */
    fun buildCloseCircuit(): ByteArray = ByteArray(0)

    fun buildAgentWearablesRequest(agentId: UUID, sessionId: UUID): ByteArray {
        val buf = ByteBuffer.allocate(32).order(ByteOrder.LITTLE_ENDIAN)
        putUuid(buf, agentId)
        putUuid(buf, sessionId)
        return buf.array()
    }

    fun buildUuidNameRequest(uuids: List<UUID>): ByteArray {
        val capped = uuids.take(64)
        val buf = ByteBuffer.allocate(1 + capped.size * 16).order(ByteOrder.LITTLE_ENDIAN)
        buf.put(capped.size.toByte())
        for (id in capped) putUuid(buf, id)
        return buf.array()
    }

    fun buildAvatarPropertiesRequest(agentId: UUID, sessionId: UUID, targetAvatarId: UUID): ByteArray {
        val buf = ByteBuffer.allocate(16 + 16 + 16).order(ByteOrder.LITTLE_ENDIAN)
        putUuid(buf, agentId)
        putUuid(buf, sessionId)
        putUuid(buf, targetAvatarId)
        return buf.array()
    }

    /**
     * Decodes `ObjectUpdateCached` (`High 14` = `0x0E`, `Trusted`, `Unencoded`):
     * - `RegionData Single`: `RegionHandle` (U64 LE), `TimeDilation` (U16 LE)
     * - `ObjectData Variable` (U8 count): `[ID (U32 LE), CRC (U32 LE), UpdateFlags (U32 LE)] * count`
     */
    fun parseObjectUpdateCached(buf: ByteBuffer): DecodedObjectUpdateCached? {
        if (buf.remaining() < 11) return null
        buf.order(ByteOrder.LITTLE_ENDIAN)
        val regionHandle = buf.long
        val timeDilation = buf.short.toInt() and 0xFFFF
        val count = buf.get().toInt() and 0xFF
        val entries = ArrayList<CachedObjectCheckEntry>(count)
        repeat(count) {
            if (buf.remaining() < 12) return null
            val localId = buf.int
            val crc = buf.int
            val updateFlags = buf.int
            entries.add(CachedObjectCheckEntry(localId = localId, crc = crc, updateFlags = updateFlags))
        }
        return DecodedObjectUpdateCached(
            regionHandle = regionHandle,
            timeDilation = timeDilation,
            objects = entries
    data class ParsedParcelProperties(
        val requestResult: Int,
        val sequenceId: Int,
        val snapSelection: Boolean,
        val localId: Int,
        val ownerId: UUID,
        val isGroupOwned: Boolean,
        val aabbMin: Vec3,
        val aabbMax: Vec3,
        val area: Int,
        val parcelFlags: Int,
        val name: String,
        val desc: String,
        val musicUrl: String,
        val mediaUrl: String
    )

    data class ParsedSoundTrigger(
        val soundId: UUID,
        val objectId: UUID,
        val parentId: UUID,
        val handle: Long,
        val position: Vec3,
        val gain: Float,
    data class ParsedAttachedSound(
        val flags: Int
    ) {
        val isLoop: Boolean get() = (flags and SOUND_LOOP) != 0
        val isQueue: Boolean get() = (flags and SOUND_QUEUE) != 0
        val isSyncMaster: Boolean get() = (flags and SOUND_SYNC_MASTER) != 0
        val isSyncSlave: Boolean get() = (flags and SOUND_SYNC_SLAVE) != 0
        val isSyncPending: Boolean get() = (flags and SOUND_SYNC_PENDING) != 0
        val isPlayOnce: Boolean get() = !isLoop
        val isStopSound: Boolean get() = soundId == UUID(0L, 0L)
    data class ParsedAttachedSoundGainChange(
    data class ParsedPreloadSoundEntry(
     * Decodes a canonical Second Life `ParcelProperties` (High 23, Zerocoded) payload,
     * extracting `LocalID`, parcel `Name`, `Desc`, `MusicURL`, and `MediaURL`.
    fun parseParcelProperties(buf: ByteBuffer): ParsedParcelProperties? {
        if (buf.remaining() < 84) return null
        val requestResult = buf.int
        val sequenceId = buf.int
        val snapSelection = buf.get().toInt() != 0
        buf.position(buf.position() + 12) // SelfCount, OtherCount, PublicCount (3 * S32)
        val ownerId = readUuid(buf)
        val isGroupOwned = buf.get().toInt() != 0
        buf.position(buf.position() + 16) // AuctionID, ClaimDate, ClaimPrice, RentPrice (4 * 4B)
        val aabbMin = Vec3(buf.float, buf.float, buf.float)
        val aabbMax = Vec3(buf.float, buf.float, buf.float)
        val bitmapLen = buf.short.toInt() and 0xFFFF
        if (buf.remaining() < bitmapLen + 53) return null
        buf.position(buf.position() + bitmapLen)
        val area = buf.int
        buf.get() // Status (U8)
        buf.position(buf.position() + 32) // 8 * S32 prim counts
        buf.float // ParcelPrimBonus
        buf.int // OtherCleanTime
        val parcelFlags = buf.int
        buf.int // SalePrice
        if (buf.remaining() < 1) return null
        val nameLen = buf.get().toInt() and 0xFF
        val name = readCString(buf, nameLen)
        val desc = if (buf.remaining() >= 1) {
            val len = buf.get().toInt() and 0xFF
            readCString(buf, len)
        } else ""
        val musicUrl = if (buf.remaining() >= 1) {
        val mediaUrl = if (buf.remaining() >= 1) {
        return ParsedParcelProperties(
            requestResult = requestResult,
            sequenceId = sequenceId,
            snapSelection = snapSelection,
            localId = localId,
            ownerId = ownerId,
            isGroupOwned = isGroupOwned,
            aabbMin = aabbMin,
            aabbMax = aabbMax,
            area = area,
            parcelFlags = parcelFlags,
            name = name,
            desc = desc,
            musicUrl = musicUrl,
            mediaUrl = mediaUrl
        )
    }

    /**
     * Builds an unencoded `ObjectUpdateCached` (`High 14` = `0x0E`) message body.
     */
    fun buildObjectUpdateCached(
        regionHandle: Long,
        timeDilation: Int,
        objects: List<CachedObjectCheckEntry>
    ): ByteArray {
        val capped = objects.take(255)
        val buf = ByteBuffer.allocate(8 + 2 + 1 + capped.size * 12).order(ByteOrder.LITTLE_ENDIAN)
        buf.putLong(regionHandle)
        buf.putShort((timeDilation and 0xFFFF).toShort())
        buf.put(capped.size.toByte())
        for (entry in capped) {
            buf.putInt(entry.localId)
            buf.putInt(entry.crc)
            buf.putInt(entry.updateFlags)
        }
        return buf.array()
    }

    /**
     * Frames an `Unencoded` (`FLAG_ZEROCODED` cleared) `ObjectUpdateCached` (`High 14` = `0x0E`) UDP packet
     * per `indra/llmessage/message_template.msg`.
     */
    fun frameObjectUpdateCachedPacket(
        sequenceNumber: Int,
        regionHandle: Long,
        timeDilation: Int,
        objects: List<CachedObjectCheckEntry>,
        acks: List<Int> = emptyList(),
        reliable: Boolean = false
    ): ByteArray {
        val body = buildObjectUpdateCached(regionHandle, timeDilation, objects)
        return framePacket(
            sequenceNumber = sequenceNumber,
            reliable = reliable,
            messageId = MSG_OBJECT_UPDATE_CACHED,
            body = body,
            acks = acks,
            useZeroCoding = false,
            forceZeroCoding = false
        )
    }

    /**
     * Builds `RequestMultipleObjects` (`Medium 3` = `0xFF03`, `NotTrusted`, `Zerocoded`) message body:
     * - `AgentData Single`: `AgentID` (16B UUID), `SessionID` (16B UUID)
     * - `ObjectData Variable` (U8 count, max 255): `[CacheMissType (U8), ID (U32 LE)] * count`
     */
    fun buildRequestMultipleObjects(
        agentId: UUID,
        sessionId: UUID,
        misses: List<ObjectCacheMissRequest>
    ): ByteArray {
        val capped = misses.take(255)
        val buf = ByteBuffer.allocate(16 + 16 + 1 + capped.size * 5).order(ByteOrder.LITTLE_ENDIAN)
        putUuid(buf, agentId)
        putUuid(buf, sessionId)
        buf.put(capped.size.toByte())
        for (miss in capped) {
            buf.put((miss.cacheMissType and 0xFF).toByte())
            buf.putInt(miss.localId)
        }
        return buf.array()
    }

    /**
     * Frames a complete reliable + `Zerocoded` (`FLAG_ZEROCODED = 0x80`) `RequestMultipleObjects` (`0xFF03`) UDP packet.
     */
    fun frameRequestMultipleObjectsPacket(
        sequenceNumber: Int,
        agentId: UUID,
        sessionId: UUID,
        misses: List<ObjectCacheMissRequest>,
        acks: List<Int> = emptyList(),
        reliable: Boolean = true
    ): ByteArray {
        val body = buildRequestMultipleObjects(agentId, sessionId, misses)
        return framePacket(
            sequenceNumber = sequenceNumber,
            reliable = reliable,
            messageId = MSG_REQUEST_MULTIPLE_OBJECTS,
            body = body,
            acks = acks,
            useZeroCoding = true,
            forceZeroCoding = true
        )
    }

    /**
     * Decodes a `RequestMultipleObjects` (`0xFF03`) payload (after `decodePacket` zero-decoding).
     */
    fun parseRequestMultipleObjects(buf: ByteBuffer): DecodedRequestMultipleObjects? {
        if (buf.remaining() < 33) return null
        buf.order(ByteOrder.LITTLE_ENDIAN)
        val agentId = readUuid(buf)
        val sessionId = readUuid(buf)
        val count = buf.get().toInt() and 0xFF
        val requests = ArrayList<ObjectCacheMissRequest>(count)
        repeat(count) {
            if (buf.remaining() < 5) return null
            val missType = buf.get().toInt() and 0xFF
            val localId = buf.int
            requests.add(ObjectCacheMissRequest(localId = localId, cacheMissType = missType))
        }
        return DecodedRequestMultipleObjects(
            agentId = agentId,
            sessionId = sessionId,
            requests = requests
        )
    }

     * Decodes a Second Life `SoundTrigger` (High 29, Unencoded) 88-byte payload.
    fun parseSoundTrigger(buf: ByteBuffer): ParsedSoundTrigger? {
        if (buf.remaining() < 88) return null
        val soundId = readUuid(buf)
        val ownerId = readUuid(buf)
        val objectId = readUuid(buf)
        val parentId = readUuid(buf)
        val handle = buf.long
        val pos = Vec3(buf.float, buf.float, buf.float)
        val gain = buf.float
        return ParsedSoundTrigger(
            soundId = soundId,
            ownerId = ownerId,
            objectId = objectId,
            parentId = parentId,
            handle = handle,
            position = pos,
            gain = gain,
     * Decodes a Second Life `AttachedSound` (Medium 13 / 0xFF0D, Unencoded) 53-byte payload.
    fun parseAttachedSound(buf: ByteBuffer): ParsedAttachedSound? {
        if (buf.remaining() < 53) return null
        val flags = buf.get().toInt() and 0xFF
        return ParsedAttachedSound(
            flags = flags,
     * Decodes a Second Life `AttachedSoundGainChange` (Medium 14 / 0xFF0E, Unencoded) 20-byte payload.
    fun parseAttachedSoundGainChange(buf: ByteBuffer): ParsedAttachedSoundGainChange? {
        if (buf.remaining() < 20) return null
        return ParsedAttachedSoundGainChange(
     * Decodes a Second Life `PreloadSound` (Medium 15 / 0xFF0F, Unencoded) variable payload.
    fun parsePreloadSound(buf: ByteBuffer): List<ParsedPreloadSoundEntry> {
        if (buf.remaining() < 1) return emptyList()
        if (count == 0) return emptyList()
        val entries = ArrayList<ParsedPreloadSoundEntry>(count)
            if (buf.remaining() < 48) return entries
            entries += ParsedPreloadSoundEntry(
        return entries
    // --- Sound & Parcel Builders (for protocol round-trip verification & simulation) ---
    fun buildParcelProperties(
        localId: Int,
        name: String,
        desc: String = "",
        musicUrl: String = "",
        mediaUrl: String = "",
        ownerId: UUID = UUID(0L, 0L),
        aabbMin: Vec3 = Vec3(0f, 0f, 0f),
        aabbMax: Vec3 = Vec3(256f, 256f, 64f),
        area: Int = 4096,
        parcelFlags: Int = 0,
        sequenceId: Int = 1,
        requestResult: Int = 0,
        bitmap: ByteArray = ByteArray(8)
        fun var1Bytes(s: String): ByteArray {
            val utf8 = (s + "\u0000").toByteArray(Charsets.UTF_8)
            return if (utf8.size <= 255) utf8 else utf8.copyOf(255).also { it[254] = 0 }
        val nameB = var1Bytes(name)
        val descB = var1Bytes(desc)
        val musicB = var1Bytes(musicUrl)
        val mediaB = var1Bytes(mediaUrl)
        val totalSize = 84 + bitmap.size + 53 +
            1 + nameB.size +
            1 + descB.size +
            1 + musicB.size +
            1 + mediaB.size
        val buf = ByteBuffer.allocate(totalSize).order(ByteOrder.LITTLE_ENDIAN)
        buf.putInt(requestResult)
        buf.putInt(sequenceId)
        buf.put(0.toByte()) // SnapSelection
        repeat(3) { buf.putInt(0) } // SelfCount, OtherCount, PublicCount
        buf.putInt(localId)
        putUuid(buf, ownerId)
        buf.put(0.toByte()) // IsGroupOwned
        repeat(4) { buf.putInt(0) } // AuctionID, ClaimDate, ClaimPrice, RentPrice
        putVec3(buf, aabbMin)
        putVec3(buf, aabbMax)
        buf.putShort(bitmap.size.toShort())
        buf.put(bitmap)
        buf.putInt(area)
        buf.put(0.toByte()) // Status
        repeat(8) { buf.putInt(0) } // Prim counts
        buf.putFloat(1.0f) // ParcelPrimBonus
        buf.putInt(0) // OtherCleanTime
        buf.putInt(parcelFlags)
        buf.putInt(0) // SalePrice
        buf.put(nameB.size.toByte()); buf.put(nameB)
        buf.put(descB.size.toByte()); buf.put(descB)
        buf.put(musicB.size.toByte()); buf.put(musicB)
        buf.put(mediaB.size.toByte()); buf.put(mediaB)
    fun buildSoundTrigger(
        soundId: UUID,
        ownerId: UUID,
        objectId: UUID,
        parentId: UUID = UUID(0L, 0L),
        handle: Long = 0L,
        position: Vec3,
        gain: Float,
        val buf = ByteBuffer.allocate(88).order(ByteOrder.LITTLE_ENDIAN)
        putUuid(buf, soundId)
        putUuid(buf, objectId)
        putUuid(buf, parentId)
        buf.putLong(handle)
        putVec3(buf, position)
        buf.putFloat(gain)
    fun buildAttachedSound(
        flags: Int
        val buf = ByteBuffer.allocate(53).order(ByteOrder.LITTLE_ENDIAN)
        buf.put((flags and 0xFF).toByte())
    fun buildAttachedSoundGainChange(
        val buf = ByteBuffer.allocate(20).order(ByteOrder.LITTLE_ENDIAN)
    fun buildPreloadSound(entries: List<ParsedPreloadSoundEntry>): ByteArray {
        val capped = entries.take(255)
        val buf = ByteBuffer.allocate(1 + capped.size * 48).order(ByteOrder.LITTLE_ENDIAN)
            putUuid(buf, entry.objectId)
            putUuid(buf, entry.ownerId)
            putUuid(buf, entry.soundId)
    data class AvatarAnimationEntry(
        val animId: UUID,
    data class ParsedAvatarAnimation(
        val agentId: UUID,
        val animations: List<AvatarAnimationEntry>,
        val sourceObjectIds: List<UUID> = emptyList()
     * Parses High-Frequency `AvatarAnimation` (`MSG_AVATAR_ANIMATION = 20`) payload:
     * - `Sender` block: `ID` (LLUUID, 16B)
     * - `AnimationList` block (Variable, U8 count): `[AnimID (LLUUID, 16B), AnimSequenceID (S32 LE, 4B)]`
     * - Optional `AnimationSourceList` block (Variable, U8 count): `[ObjectID (LLUUID, 16B)]`
    fun parseAvatarAnimation(payload: ByteArray): ParsedAvatarAnimation? {
        if (payload.size < 17) return null
        val buf = ByteBuffer.wrap(payload).order(ByteOrder.LITTLE_ENDIAN)
        return parseAvatarAnimation(buf)
    fun parseAvatarAnimation(buf: ByteBuffer): ParsedAvatarAnimation? {
        if (buf.remaining() < 17) return null
        val prevOrder = buf.order()
        return try {
            val animCount = (buf.get().toInt() and 0xFF).coerceAtMost(64)
            val entries = ArrayList<AvatarAnimationEntry>(animCount)
            repeat(animCount) {
                if (buf.remaining() < 20) return@repeat
                val animId = readUuid(buf)
                val seqId = buf.int
                entries.add(AvatarAnimationEntry(animId = animId, sequenceId = seqId))
            val sources = ArrayList<UUID>()
            if (buf.hasRemaining()) {
                val srcCount = (buf.get().toInt() and 0xFF).coerceAtMost(64)
                repeat(srcCount) {
                    if (buf.remaining() < 16) return@repeat
                    sources.add(readUuid(buf))
            ParsedAvatarAnimation(
                animations = entries,
                sourceObjectIds = sources
        } finally {
            buf.order(prevOrder)
    fun buildAvatarAnimationPayload(
        animations: List<AvatarAnimationEntry>,
        sourceObjectIds: List<UUID> = emptyList()
        val cappedAnims = animations.take(64)
        val cappedSources = sourceObjectIds.take(64)
        val totalSize = 16 + 1 + cappedAnims.size * 20 + 1 + cappedSources.size * 16 + 1
        buf.put(cappedAnims.size.toByte())
        for (entry in cappedAnims) {
            putUuid(buf, entry.animId)
            buf.putInt(entry.sequenceId)
        buf.put(cappedSources.size.toByte())
        for (src in cappedSources) {
            putUuid(buf, src)
        buf.put(0.toByte()) // PhysicalAvatarEventList count = 0
    data class ParsedObjectAnimation(
     * Parses High-Frequency `ObjectAnimation` (`MSG_OBJECT_ANIMATION = 30`, `Unencoded` in `message_template.msg`)
     * for rigged Animesh pseudo-avatar objects:
     * - `Sender` block: `ID` (LLUUID, 16B — Animesh object full UUID)
    fun parseObjectAnimation(payload: ByteArray): ParsedObjectAnimation? {
        return parseObjectAnimation(buf)
    fun parseObjectAnimation(buf: ByteBuffer): ParsedObjectAnimation? {
            ParsedObjectAnimation(
    fun buildObjectAnimationPayload(
        val totalSize = 16 + 1 + cappedAnims.size * 20
    fun isMessageZeroCoded(messageId: Int): Boolean =
        ScriptAndEconomyProtocol.isMessageZeroCoded(messageId)
    fun parseScriptQuestion(buf: ByteBuffer): ScriptAndEconomyProtocol.ParsedScriptQuestion? =
        ScriptAndEconomyProtocol.parseScriptQuestion(buf)
    fun buildScriptAnswerYes(
        taskId: UUID,
        itemId: UUID,
        questions: Int
    ): ByteArray = ScriptAndEconomyProtocol.buildScriptAnswerYes(agentId, sessionId, taskId, itemId, questions)
    fun parseScriptDialog(buf: ByteBuffer): ScriptAndEconomyProtocol.ParsedScriptDialog? =
        ScriptAndEconomyProtocol.parseScriptDialog(buf)
    fun buildMoneyBalanceRequest(
        transactionId: UUID = UUID(0L, 0L)
    ): ByteArray = ScriptAndEconomyProtocol.buildMoneyBalanceRequest(agentId, sessionId, transactionId)
    fun parseMoneyBalanceReply(
        buf: ByteBuffer,
        hasRoutedTargetHeader: Boolean = false
    ): ScriptAndEconomyProtocol.ParsedMoneyBalanceReply? =
        ScriptAndEconomyProtocol.parseMoneyBalanceReply(buf, hasRoutedTargetHeader)
    fun buildMoneyTransferRequest(
        sourceId: UUID = agentId,
        destId: UUID,
        amount: Int,
        transactionType: Int = TRANS_PAY_GIFT,
        flags: Int = 0,
        aggregatePermNextOwner: Int = 0,
        aggregatePermInventory: Int = 0,
        description: String = ""
    ): ByteArray = ScriptAndEconomyProtocol.buildMoneyTransferRequest(
        sourceId = sourceId,
        destId = destId,
        amount = amount,
        transactionType = transactionType,
        aggregatePermNextOwner = aggregatePermNextOwner,
        aggregatePermInventory = aggregatePermInventory,
        description = description
    // --- Binary Helpers ---

    fun putUuid(buf: ByteBuffer, uuid: UUID) {
        val prev = buf.order()
        buf.order(ByteOrder.BIG_ENDIAN)
        buf.putLong(uuid.mostSignificantBits)
        buf.putLong(uuid.leastSignificantBits)
        buf.order(prev)
    }

    fun readUuid(buf: ByteBuffer): UUID {
        if (buf.remaining() < 16) return UUID(0L, 0L)
        val prev = buf.order()
        buf.order(ByteOrder.BIG_ENDIAN)
        val msb = buf.long
        val lsb = buf.long
        buf.order(prev)
        return UUID(msb, lsb)
    }

    fun putVec3(buf: ByteBuffer, v: Vec3) {
        buf.putFloat(v.x)
        buf.putFloat(v.y)
        buf.putFloat(v.z)
    }

    fun readVec3(buf: ByteBuffer): Vec3 {
        if (buf.remaining() < 12) return Vec3()
        return Vec3(buf.float, buf.float, buf.float)
    }

    /**
     * Writes an LLUDP LLQuaternion (12 bytes: normalized X, Y, Z with W >= 0).
     */
    fun putLlQuaternion(buf: ByteBuffer, q: Quat) {
        val mag = kotlin.math.sqrt(q.x * q.x + q.y * q.y + q.z * q.z + q.w * q.w).coerceAtLeast(1e-6f)
        val sign = if (q.w < 0f) -1f else 1f
        buf.putFloat((q.x / mag) * sign)
        buf.putFloat((q.y / mag) * sign)
        buf.putFloat((q.z / mag) * sign)
    }

    /**
     * Reads a 12-byte LLUDP normalized LLQuaternion (X, Y, Z floats) and reconstructs W >= 0.
     */
    fun readLlQuaternion(buf: ByteBuffer): Quat {
        if (buf.remaining() < 12) return Quat()
        val x = buf.float
        val y = buf.float
        val z = buf.float
        val sq = (1f - (x * x + y * y + z * z)).coerceAtLeast(0f)
        val w = kotlin.math.sqrt(sq)
        return Quat(x, y, z, w).normalized()
    }

    fun putQuat(buf: ByteBuffer, q: Quat) {
        buf.putFloat(q.x)
        buf.putFloat(q.y)
        buf.putFloat(q.z)
        buf.putFloat(q.w)
    }

    fun readCString(buf: ByteBuffer, maxLen: Int): String {
        val n = maxLen.coerceIn(0, buf.remaining())
        val bytes = ByteArray(n)
        buf.get(bytes)
        val zeroIdx = bytes.indexOf(0.toByte())
        val actualLen = if (zeroIdx >= 0) zeroIdx else n
        return String(bytes, 0, actualLen, Charsets.UTF_8)
    }
}
