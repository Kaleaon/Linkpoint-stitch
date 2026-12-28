package com.example.linkpoint.protocol

import com.example.linkpoint.scene.ColorRgba
import com.example.linkpoint.scene.FaceMaterialParams
import com.example.linkpoint.scene.MaterialAlphaMode
import com.example.linkpoint.scene.Vec3
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.UUID

/**
 * Canonical Second Life `LLAvatarAppearanceDefines::ETextureIndex` (`0..44`) and LibreMetaverse
 * `AvatarTextureIndex` channels, covering all 11 server-composited Bakes on Mesh (BoM) channels
 * (`HeadBaked`..`Aux3Baked`) and all 11 Universal wearable tattoo channels (`HeadUniversalTattoo`..`Aux3Tattoo`).
 */
enum class AvatarTextureIndex(
    val index: Int,
    val isBaked: Boolean = false,
    val isUniversalTattoo: Boolean = false
) {
    HeadBodypaint(0),
    UpperShirt(1),
    LowerPants(2),
    EyesIris(3),
    Hair(4),
    UpperBodypaint(5),
    LowerBodypaint(6),
    LowerShoes(7),
    HeadBaked(8, isBaked = true),
    UpperBaked(9, isBaked = true),
    LowerBaked(10, isBaked = true),
    EyesBaked(11, isBaked = true),
    LowerSocks(12),
    UpperJacket(13),
    LowerJacket(14),
    UpperGloves(15),
    UpperUndershirt(16),
    LowerUnderpants(17),
    Skirt(18),
    SkirtBaked(19, isBaked = true),
    HairBaked(20, isBaked = true),
    LowerAlpha(21),
    UpperAlpha(22),
    HeadAlpha(23),
    EyesAlpha(24),
    HairAlpha(25),
    HeadTattoo(26),
    UpperTattoo(27),
    LowerTattoo(28),
    HeadUniversalTattoo(29, isUniversalTattoo = true),
    UpperUniversalTattoo(30, isUniversalTattoo = true),
    LowerUniversalTattoo(31, isUniversalTattoo = true),
    SkirtTattoo(32, isUniversalTattoo = true),
    HairTattoo(33, isUniversalTattoo = true),
    EyesTattoo(34, isUniversalTattoo = true),
    LeftArmTattoo(35, isUniversalTattoo = true),
    LeftLegTattoo(36, isUniversalTattoo = true),
    Aux1Tattoo(37, isUniversalTattoo = true),
    Aux2Tattoo(38, isUniversalTattoo = true),
    Aux3Tattoo(39, isUniversalTattoo = true),
    LeftArmBaked(40, isBaked = true),
    LegLegBaked(41, isBaked = true),
    Aux1Baked(42, isBaked = true),
    Aux2Baked(43, isBaked = true),
    Aux3Baked(44, isBaked = true);

    /**
     * Maps any bake channel or Universal wearable (`17`) tattoo channel (`29..39`) to the
     * server-composited bake channel (`HeadBaked`..`Aux3Baked`) into which the simulator bakes it.
     */
    val targetBakeChannel: AvatarTextureIndex?
        get() = when (this) {
            HeadBaked, HeadUniversalTattoo, HeadBodypaint, HeadAlpha, HeadTattoo -> HeadBaked
            UpperBaked, UpperUniversalTattoo, UpperBodypaint, UpperShirt, UpperJacket, UpperGloves, UpperUndershirt, UpperAlpha, UpperTattoo -> UpperBaked
            LowerBaked, LowerUniversalTattoo, LowerBodypaint, LowerPants, LowerShoes, LowerSocks, LowerJacket, LowerUnderpants, LowerAlpha, LowerTattoo -> LowerBaked
            EyesBaked, EyesTattoo, EyesIris, EyesAlpha -> EyesBaked
            SkirtBaked, SkirtTattoo, Skirt -> SkirtBaked
            HairBaked, HairTattoo, Hair, HairAlpha -> HairBaked
            LeftArmBaked, LeftArmTattoo -> LeftArmBaked
            LegLegBaked, LeftLegTattoo -> LegLegBaked
            Aux1Baked, Aux1Tattoo -> Aux1Baked
            Aux2Baked, Aux2Tattoo -> Aux2Baked
            Aux3Baked, Aux3Tattoo -> Aux3Baked
        }

    companion object {
        /** Canonical `MAX_TES = 45` (`0..44`) from `indra/llprimitive/llprimitive.cpp`. */
        const val MAX_TES = 45
        private val ZERO_UUID = UUID(0L, 0L)

        /** Alias for [LegLegBaked] (`TEX_LEFT_LEG_BAKED = 41`). */
        val LeftLegBaked: AvatarTextureIndex get() = LegLegBaked

        /** Default unbaked avatar placeholder texture (`DEFAULT_AVATAR_TEXTURE` in SL / LibreMetaverse). */
        val DEFAULT_AVATAR_TEXTURE: UUID = UUID.fromString("c228d1cf-4b5d-4ba8-84f4-899a0796aa97")

        /**
         * Canonical `IMG_USE_BAKED_*` sentinel UUIDs (`indra/llcommon/indra_constants.cpp`) placed on
         * mesh body / head / Aux attachment faces to project server-composited Bakes on Mesh layers.
         */
        val IMG_USE_BAKED_HEAD: UUID = UUID.fromString("5a9f4a74-30f2-821c-b88d-70499d3e7183")
        val IMG_USE_BAKED_UPPER: UUID = UUID.fromString("ae2de45c-d252-50b8-5c6e-19f39ce79317")
        val IMG_USE_BAKED_LOWER: UUID = UUID.fromString("24daea5f-0539-cfcf-047f-fbc40b2786ba")
        val IMG_USE_BAKED_EYES: UUID = UUID.fromString("52cc6bb6-2ee5-e632-d3ad-50197b1dcb8a")
        val IMG_USE_BAKED_SKIRT: UUID = UUID.fromString("43529ce8-7faa-ad92-165a-bc4078371687")
        val IMG_USE_BAKED_HAIR: UUID = UUID.fromString("09aac1fb-6bce-0bee-7d44-caac6dbb6c63")
        val IMG_USE_BAKED_LEFTARM: UUID = UUID.fromString("ff62763f-d60a-9855-890b-0c96f8f8cd98")
        val IMG_USE_BAKED_LEFTLEG: UUID = UUID.fromString("8e915e25-31d1-cc95-ae08-d58a47488251")
        val IMG_USE_BAKED_AUX1: UUID = UUID.fromString("9742065b-19b5-297c-858a-29711d539043")
        val IMG_USE_BAKED_AUX2: UUID = UUID.fromString("03642e83-2bd1-4eb9-34b4-4c47ed586d2d")
        val IMG_USE_BAKED_AUX3: UUID = UUID.fromString("edd51b77-fc10-ce7a-4b3d-011dfc349e4f")

        val BAKE_CHANNELS: List<AvatarTextureIndex> = listOf(
            HeadBaked,
            UpperBaked,
            LowerBaked,
            EyesBaked,
            SkirtBaked,
            HairBaked,
            LeftArmBaked,
            LegLegBaked,
            Aux1Baked,
            Aux2Baked,
            Aux3Baked
        )

        val UNIVERSAL_TATTOO_CHANNELS: List<AvatarTextureIndex> = listOf(
            HeadUniversalTattoo,
            UpperUniversalTattoo,
            LowerUniversalTattoo,
            SkirtTattoo,
            HairTattoo,
            EyesTattoo,
            LeftArmTattoo,
            LeftLegTattoo,
            Aux1Tattoo,
            Aux2Tattoo,
            Aux3Tattoo
        )

        val BOM_MAGIC_UUID_TO_BAKE: Map<UUID, AvatarTextureIndex> = mapOf(
            IMG_USE_BAKED_HEAD to HeadBaked,
            IMG_USE_BAKED_UPPER to UpperBaked,
            IMG_USE_BAKED_LOWER to LowerBaked,
            IMG_USE_BAKED_EYES to EyesBaked,
            IMG_USE_BAKED_SKIRT to SkirtBaked,
            IMG_USE_BAKED_HAIR to HairBaked,
            IMG_USE_BAKED_LEFTARM to LeftArmBaked,
            IMG_USE_BAKED_LEFTLEG to LegLegBaked,
            IMG_USE_BAKED_AUX1 to Aux1Baked,
            IMG_USE_BAKED_AUX2 to Aux2Baked,
            IMG_USE_BAKED_AUX3 to Aux3Baked
        )

        private val BY_INDEX: Map<Int, AvatarTextureIndex> = entries.associateBy { it.index }

        fun fromIndex(index: Int): AvatarTextureIndex? = BY_INDEX[index]

        fun isBomMagicTexture(uuid: UUID?): Boolean = uuid != null && BOM_MAGIC_UUID_TO_BAKE.containsKey(uuid)

        fun bakeChannelForMagicUuid(uuid: UUID?): AvatarTextureIndex? =
            uuid?.let { BOM_MAGIC_UUID_TO_BAKE[it] }

        /**
         * Resolves a mesh attachment face's texture UUID against the wearing avatar's baked textures.
         * If [faceTextureId] is a Bakes on Mesh `IMG_USE_BAKED_*` sentinel UUID, returns the avatar's
         * server-composited bake texture UUID for that channel (or `null` while awaiting the bake so
         * the renderer never attempts to fetch the sentinel UUID or shade the mesh dead grey).
         */
        fun resolveBomTexture(
            faceTextureId: UUID?,
            avatarBakedTextures: Map<AvatarTextureIndex, UUID>
        ): UUID? {
            if (faceTextureId == null) return null
            val bakeChannel = BOM_MAGIC_UUID_TO_BAKE[faceTextureId] ?: return faceTextureId
            return avatarBakedTextures[bakeChannel]?.takeIf {
                it != ZERO_UUID && it != DEFAULT_AVATAR_TEXTURE && !BOM_MAGIC_UUID_TO_BAKE.containsKey(it)
            }
        }

        /**
         * Extracts all valid server-composited bake texture UUIDs (`HeadBaked`..`Aux3Baked`) from an
         * `AvatarAppearance` or `ObjectUpdate` [ParsedTextureEntry], merging onto [existing].
         */
        fun extractBakedTextures(
            te: ParsedTextureEntry?,
            existing: Map<AvatarTextureIndex, UUID> = emptyMap()
        ): Map<AvatarTextureIndex, UUID> {
            if (te == null) return existing
            val merged = LinkedHashMap(existing)
            for (channel in BAKE_CHANNELS) {
                val texId = te.faceTextures[channel.index] ?: continue
                if (texId != ZERO_UUID && texId != DEFAULT_AVATAR_TEXTURE && !BOM_MAGIC_UUID_TO_BAKE.containsKey(texId)) {
                    merged[channel] = texId
                }
            }
            return merged
        }
    }
}

data class ParsedTextureEntry(
    val defaultTextureId: UUID? = null,
    val faceTextures: Map<Int, UUID> = emptyMap(),
    val defaultColor: ColorRgba = ColorRgba(0.84f, 0.86f, 0.90f, 1f),
    val faceColors: Map<Int, ColorRgba> = emptyMap(),
    val defaultFullbright: Boolean = false,
    val faceFullbright: Map<Int, Boolean> = emptyMap(),
    val defaultGlow: Float = 0f,
    val faceGlows: Map<Int, Float> = emptyMap(),
    val defaultRepeatU: Float = 1f,
    val faceRepeatU: Map<Int, Float> = emptyMap(),
    val defaultRepeatV: Float = 1f,
    val faceRepeatV: Map<Int, Float> = emptyMap()
    val defaultMaterial: FaceMaterialParams = FaceMaterialParams(),
    val faceMaterials: Map<Int, FaceMaterialParams> = emptyMap()
) {
    val isDefaultFullbright: Boolean get() = defaultMaterial.fullbright

    fun textureForFace(faceIndex: Int): UUID? = faceTextures[faceIndex] ?: defaultTextureId
    fun textureForAvatarChannel(channel: AvatarTextureIndex): UUID? = faceTextures[channel.index] ?: defaultTextureId
    fun colorForFace(faceIndex: Int): ColorRgba = faceColors[faceIndex] ?: defaultColor
    fun fullbrightForFace(faceIndex: Int): Boolean = faceFullbright[faceIndex] ?: defaultFullbright
    fun glowForFace(faceIndex: Int): Float = faceGlows[faceIndex] ?: defaultGlow
    fun repeatUForFace(faceIndex: Int): Float = faceRepeatU[faceIndex] ?: defaultRepeatU
    fun repeatVForFace(faceIndex: Int): Float = faceRepeatV[faceIndex] ?: defaultRepeatV
    fun materialForFace(faceIndex: Int): FaceMaterialParams = faceMaterials[faceIndex] ?: defaultMaterial
}

data class ParsedExtraParams(
    val meshAssetId: UUID? = null,
    val isMesh: Boolean = false,
    val sculptTextureId: UUID? = null,
    val isFlexible: Boolean = false,
    val isLight: Boolean = false,
    val isAnimatedObject: Boolean = false,
    val extendedMeshFlags: Int = 0,
    val renderMaterialIds: Map<Int, UUID> = emptyMap(),
    val defaultRenderMaterialId: UUID? = null
)

/**
 * Second Life / OpenSimulator binary parsers for:
 * - TextureEntry (compact per-face UUIDs, RGBA colors, BumpShinyFullbright, Glow, MaterialID)
 * - ExtraParams (0x0060 Mesh/Sculpt UUID & 0x0080 glTF `RenderMaterials` UUID overrides)
 * - glTF / LLSD `RenderMaterials` material override metadata
 * - TextureEntry (compact per-face UUIDs & RGBA colors across all 45 `AvatarTextureIndex` channels `0..44`)
 * - ExtraParams (0x0060 Mesh/Sculpt UUID extraction)
 * - NameValue strings (Avatar FirstName/LastName/Title)
 * - AttachmentPoint decoding from LLUDP State byte (ATTACHMENT_ID_FROM_STATE)
 * - Avatar skeleton joint anchor offsets for worn mesh attachments
 */
object SlBinaryParsers {
    private val ZERO_UUID = UUID(0L, 0L)
    val DEFAULT_PLYWOOD_UUID: UUID = UUID.fromString("89556747-24cb-43ed-920b-47caed15465f")
    val DEFAULT_BLANK_UUID: UUID = UUID.fromString("5748decc-f629-461c-9a36-a35a221fe21f")
    val DEFAULT_TRANSPARENT_UUID: UUID = UUID.fromString("8dcd4a48-2d37-4909-9f78-f7a9eb4ef903")

    // Canonical Second Life AvatarAppearance TextureEntry face indices (`AvatarTextureIndex`) for baked textures
    val BAKE_FACE_HEAD: Int = AvatarTextureIndex.HeadBaked.index
    val BAKE_FACE_UPPER: Int = AvatarTextureIndex.UpperBaked.index
    val BAKE_FACE_LOWER: Int = AvatarTextureIndex.LowerBaked.index
    val BAKE_FACE_EYES: Int = AvatarTextureIndex.EyesBaked.index
    val BAKE_FACE_SKIRT: Int = AvatarTextureIndex.SkirtBaked.index
    val BAKE_FACE_HAIR: Int = AvatarTextureIndex.HairBaked.index
    val BAKE_FACE_LEFT_ARM: Int = AvatarTextureIndex.LeftArmBaked.index
    val BAKE_FACE_LEFT_LEG: Int = AvatarTextureIndex.LegLegBaked.index
    val BAKE_FACE_AUX1: Int = AvatarTextureIndex.Aux1Baked.index
    val BAKE_FACE_AUX2: Int = AvatarTextureIndex.Aux2Baked.index
    val BAKE_FACE_AUX3: Int = AvatarTextureIndex.Aux3Baked.index

    // ExtraParams type codes & ObjectUpdate flags
    const val EXTRA_PARAM_FLEXIBLE = 0x0010
    const val EXTRA_PARAM_LIGHT = 0x0020
    const val EXTRA_PARAM_SCULPT = 0x0030
    const val EXTRA_PARAM_MESH = 0x0060
    const val EXTRA_PARAM_RENDER_MATERIAL = 0x0080
    const val EXTRA_PARAM_EXTENDED_MESH = 0x0090 // LLExtendedMeshParams (Animesh AnimatedObject flag)
    const val EXTENDED_MESH_ANIMATED_OBJECT = 0x0001 // ANIMATED_MESH_ENABLED_FLAG (bit 0)
    const val OBJECT_FLAG_ANIM_SOURCE = 0x00200000 // FLAGS_ANIM_SOURCE (1 << 21) in ObjectUpdate UpdateFlags

    /**
     * Linden Lab's canonical ATTACHMENT_ID_FROM_STATE(state) nibble-swap decoding.
     * Only meaningful when an object has a non-zero parentId (attached to an avatar).
     */
    fun decodeAttachmentPoint(state: Int, parentId: Int): Int {
        if (parentId == 0) return 0
        val swapped = ((state and 0xF0) ushr 4) or ((state and 0x0F) shl 4)
        return if (swapped in 1..56) swapped else 0
    }

    /**
     * Returns true when [uuid] represents a real downloadable grid texture asset (excluding null/zero,
     * transparent/default avatar sentinels, and `IMG_USE_BAKED_*` Bakes on Mesh sentinels which must
     * be substituted from the wearing avatar's bake channels rather than fetched from `GetTexture`).
     */
    fun isUsefulTexture(uuid: UUID?): Boolean {
        if (uuid == null || uuid == ZERO_UUID) return false
        if (uuid == DEFAULT_TRANSPARENT_UUID) return false
        if (uuid == AvatarTextureIndex.DEFAULT_AVATAR_TEXTURE) return false
        if (AvatarTextureIndex.isBomMagicTexture(uuid)) return false
        return true
    }

    /**
     * Returns true when a prim face is intentionally invisible in Second Life
     * (either textured with DEFAULT_TRANSPARENT_UUID or near-zero alpha, such as
     * attachment root anchor boxes, alpha cuts, or script-holder prims).
     */
    fun isTransparentFace(textureId: UUID?, color: ColorRgba): Boolean {
        if (color.a < 0.04f) return true
        if (textureId == DEFAULT_TRANSPARENT_UUID) return true
        return false
    }

    /**
     * Parses Second Life's compact binary TextureEntry byte array (`LLPrimitive::unpackTEMessage`).
     * Safely extracts Default + Face-override Texture UUIDs, RGBA Colors, Bumpiness, Shininess,
     * Fullbright, AlphaMode hints, Glow, and MaterialIDs with defensive bounds checks.
     * Parses Second Life's compact binary TextureEntry byte array (`MAX_TES = 45`, channels `0..44`).
     * Extracts Default + Face-override Texture UUIDs and RGBA Colors safely with strict bounds checks.
     */
    fun parseTextureEntry(bytes: ByteArray): ParsedTextureEntry {
        if (bytes.size < 16) return ParsedTextureEntry()
        val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        return try {
            // 1. Textures (16B UUIDs)
            val defaultTex = readUuidBe(buf)
            val faceTextures = LinkedHashMap<Int, UUID>()
            while (buf.hasRemaining()) {
                val faceBits = readFaceBitfield(buf)
                if (faceBits == 0L) break
                if (buf.remaining() < 16) return ParsedTextureEntry(defaultTex.takeIf { it != ZERO_UUID }, faceTextures)
                val faceUuid = readUuidBe(buf)
                for (bit in 0 until 32) {
                    if ((faceBits and (1L shl bit)) != 0L && faceUuid != ZERO_UUID) {
                        faceTextures[bit] = faceUuid
                for (bit in 0 until AvatarTextureIndex.MAX_TES) {
                    if ((faceBits and (1L shl bit)) != 0L) {
                        if (faceUuid != ZERO_UUID) faceTextures[bit] = faceUuid
                    }
                }
            }

            // 2. RGBA Colors (4B inverted transparency)
            var defaultColor = ColorRgba(0.86f, 0.88f, 0.92f, 1f)
            val faceColors = LinkedHashMap<Int, ColorRgba>()
            if (buf.remaining() >= 4) {
                defaultColor = readSlColor4U(buf)
                while (buf.hasRemaining()) {
                    val faceBits = readFaceBitfield(buf)
                    if (faceBits == 0L) break
                    if (buf.remaining() < 4) break
                    val c = readSlColor4U(buf)
                    for (bit in 0 until AvatarTextureIndex.MAX_TES) {
                        if ((faceBits and (1L shl bit)) != 0L) {
                            faceColors[bit] = c
                        }
                    }
                }
            }

            var defaultRepeatU = 1f
            val faceRepeatU = LinkedHashMap<Int, Float>()
            var defaultRepeatV = 1f
            val faceRepeatV = LinkedHashMap<Int, Float>()
            var defaultFullbright = false
            val faceFullbright = LinkedHashMap<Int, Boolean>()
            var defaultGlow = 0f
            val faceGlows = LinkedHashMap<Int, Float>()

            fun readFloatFieldBlock(targetMap: MutableMap<Int, Float>): Float? {
                if (buf.remaining() < 4) return null
                val defVal = buf.float
                while (buf.hasRemaining()) {
                    val faceBits = readFaceBitfield(buf)
                    if (faceBits == 0L) return defVal
                    if (buf.remaining() < 4) return null
                    val fVal = buf.float
                    for (bit in 0 until 32) {
                        if ((faceBits and (1L shl bit)) != 0L) {
                            targetMap[bit] = fVal
                        }
                    }
                }
                return null
            }

            fun skipFieldBlock(valueBytes: Int): Boolean {
                if (buf.remaining() < valueBytes) return false
                buf.position(buf.position() + valueBytes)
                while (buf.hasRemaining()) {
                    val faceBits = readFaceBitfield(buf)
                    if (faceBits == 0L) return true
                    if (buf.remaining() < valueBytes) return false
                    buf.position(buf.position() + valueBytes)
                }
                return false
            }

            val parsedRepU = readFloatFieldBlock(faceRepeatU)
            if (parsedRepU != null) {
                defaultRepeatU = parsedRepU
                val parsedRepV = readFloatFieldBlock(faceRepeatV)
                if (parsedRepV != null) {
                    defaultRepeatV = parsedRepV
                    // Skip OffsetU (2B), OffsetV (2B), Rotation (2B) blocks when present
                    if (skipFieldBlock(2) && skipFieldBlock(2) && skipFieldBlock(2) && buf.remaining() >= 1) {
                        // Material byte: bit 0x20 (TEM_FULLBRIGHT_MASK) indicates Fullbright
                        val matByte = buf.get().toInt() and 0xFF
                        defaultFullbright = (matByte and 0x20) != 0
                        var matTerminated = false
                        while (buf.hasRemaining()) {
                            val faceBits = readFaceBitfield(buf)
                            if (faceBits == 0L) {
                                matTerminated = true
                                break
                            }
                            if (buf.remaining() < 1) break
                            val fMat = buf.get().toInt() and 0xFF
                            val fb = (fMat and 0x20) != 0
                            for (bit in 0 until 32) {
                                if ((faceBits and (1L shl bit)) != 0L) {
                                    faceFullbright[bit] = fb
                                }
                            }
                        }
                        // Media byte block (1B) -> Glow byte block (1B, 0..255 -> 0f..1f)
                        if (matTerminated && skipFieldBlock(1) && buf.remaining() >= 1) {
                            defaultGlow = ((buf.get().toInt() and 0xFF) / 255f).coerceIn(0f, 1f)
                            while (buf.hasRemaining()) {
                                val faceBits = readFaceBitfield(buf)
                                if (faceBits == 0L) break
                                if (buf.remaining() < 1) break
                                val fg = ((buf.get().toInt() and 0xFF) / 255f).coerceIn(0f, 1f)
                                for (bit in 0 until 32) {
                                    if ((faceBits and (1L shl bit)) != 0L) {
                                        faceGlows[bit] = fg
                                    }
                                }
            // 3..7. UV Transforms: RepeatU (4B), RepeatV (4B), OffsetU (2B), OffsetV (2B), Rotation (2B)
            val hasFullUvBlock = skipTeFieldBlock(buf, 4) &&
                skipTeFieldBlock(buf, 4) &&
                skipTeFieldBlock(buf, 2) &&
                skipTeFieldBlock(buf, 2)
            var defaultBumpByte = 0
            val faceBumpBytes = HashMap<Int, Int>()
            var defaultMediaByte = 0
            val faceMediaBytes = HashMap<Int, Int>()
            val faceGlows = HashMap<Int, Float>()
            var defaultMaterialId: UUID? = null
            val faceMaterialIds = HashMap<Int, UUID>()
            if (hasFullUvBlock && buf.hasRemaining()) {
                // 8. BumpShinyFullbright (1B U8: bits 0..4 bump, bit 5 fullbright, bits 6..7 shiny)
                defaultBumpByte = buf.get().toInt() and 0xFF
                var bumpTerminated = false
                        bumpTerminated = true
                    if (!buf.hasRemaining()) break
                    val b = buf.get().toInt() and 0xFF
                        if ((faceBits and (1L shl bit)) != 0L) faceBumpBytes[bit] = b
                // 9. MediaFlags / TexGen (+ optional extended alpha-mode bits) (1B U8)
                var mediaTerminated = false
                if (bumpTerminated && buf.hasRemaining()) {
                    defaultMediaByte = buf.get().toInt() and 0xFF
                            mediaTerminated = true
                        val m = buf.get().toInt() and 0xFF
                            if ((faceBits and (1L shl bit)) != 0L) faceMediaBytes[bit] = m
                // 10. Glow (1B U8 -> 0.0..1.0)
                var glowTerminated = false
                if (mediaTerminated && buf.hasRemaining()) {
                    defaultGlow = (buf.get().toInt() and 0xFF) / 255f
                            glowTerminated = true
                        val g = (buf.get().toInt() and 0xFF) / 255f
                            if ((faceBits and (1L shl bit)) != 0L) faceGlows[bit] = g
                // 11. MaterialID (16B UUID)
                if (glowTerminated && buf.remaining() >= 16) {
                    defaultMaterialId = readUuidBe(buf).takeIf { it != ZERO_UUID }
                        if (buf.remaining() < 16) break
                        val matId = readUuidBe(buf).takeIf { it != ZERO_UUID }
                        if (matId != null) {
                                if ((faceBits and (1L shl bit)) != 0L) faceMaterialIds[bit] = matId
                            }
                        }
                    }
                }
            }

            fun buildFaceMaterial(
                bumpByte: Int,
                mediaByte: Int,
                glowVal: Float,
                matUuid: UUID?
            ): FaceMaterialParams {
                val bump = bumpByte and 0x1F
                val fullbright = ((bumpByte ushr 5) and 0x01) != 0
                val shiny = (bumpByte ushr 6) and 0x03
                // MediaFlags upper bits (bits 3..4) can carry explicit alpha-mode hints when non-zero
                val rawAlphaCode = (mediaByte ushr 3) and 0x03
                val alphaMode = if (rawAlphaCode != 0) MaterialAlphaMode.fromCode(rawAlphaCode) else MaterialAlphaMode.BLEND
                val cutoff = if (alphaMode == MaterialAlphaMode.MASK) 0.5f else 0f
                return FaceMaterialParams(
                    shininess = shiny,
                    bumpiness = bump,
                    fullbright = fullbright,
                    glow = glowVal.coerceIn(0f, 1f),
                    alphaMode = alphaMode,
                    alphaCutoff = cutoff,
                    materialId = matUuid
                )
            }

            val defaultMat = buildFaceMaterial(defaultBumpByte, defaultMediaByte, defaultGlow, defaultMaterialId)
            val allOverrideFaces = HashSet<Int>().apply {
                addAll(faceBumpBytes.keys)
                addAll(faceMediaBytes.keys)
                addAll(faceGlows.keys)
                addAll(faceMaterialIds.keys)
            }
            val faceMats = LinkedHashMap<Int, FaceMaterialParams>(allOverrideFaces.size)
            for (face in allOverrideFaces.sorted()) {
                faceMats[face] = buildFaceMaterial(
                    bumpByte = faceBumpBytes[face] ?: defaultBumpByte,
                    mediaByte = faceMediaBytes[face] ?: defaultMediaByte,
                    glowVal = faceGlows[face] ?: defaultGlow,
                    matUuid = faceMaterialIds[face] ?: defaultMaterialId
                )
            }

            ParsedTextureEntry(
                defaultTextureId = defaultTex.takeIf { it != ZERO_UUID },
                faceTextures = faceTextures,
                defaultColor = defaultColor,
                faceColors = faceColors,
                defaultFullbright = defaultFullbright,
                faceFullbright = faceFullbright,
                defaultGlow = defaultGlow,
                faceGlows = faceGlows,
                defaultRepeatU = defaultRepeatU,
                faceRepeatU = faceRepeatU,
                defaultRepeatV = defaultRepeatV,
                faceRepeatV = faceRepeatV
                defaultMaterial = defaultMat,
                faceMaterials = faceMats
            )
        } catch (_: Exception) {
            ParsedTextureEntry()
        }
    }

    private fun skipTeFieldBlock(buf: ByteBuffer, valueBytes: Int): Boolean {
        if (buf.remaining() < valueBytes) return false
        buf.position(buf.position() + valueBytes) // Default value
        while (buf.hasRemaining()) {
            val faceBits = readFaceBitfield(buf)
            if (faceBits == 0L) return true
            if (buf.remaining() < valueBytes) return false
            buf.position(buf.position() + valueBytes)
        }
        return false
    /**
     * Encodes a variable-length 64-bit Second Life `TextureEntry` face bitfield (`0..44`) matching
     * `indra/llprimitive/llprimitive.cpp` (`packTEField`).
     */
    internal fun writeFaceBitfield(out: ByteArrayOutputStream, faceBits: Long) {
        if (faceBits == 0L) {
            out.write(0)
            return
        val groups = ArrayList<Int>(10)
        var rem = faceBits
        while (rem != 0L) {
            groups.add((rem and 0x7FL).toInt())
            rem = rem ushr 7
        for (i in groups.indices.reversed()) {
            val b = if (i > 0) (groups[i] or 0x80) else groups[i]
            out.write(b)

     * Packs a compact Second Life binary `TextureEntry` block supporting all `0..44` [AvatarTextureIndex] channels.
    fun buildTextureEntryBytes(
        defaultTextureId: UUID = ZERO_UUID,
        faceTextures: Map<Int, UUID> = emptyMap(),
        defaultColor: ColorRgba = ColorRgba(1f, 1f, 1f, 1f)
    ): ByteArray {
        val out = ByteArrayOutputStream()
        writeUuidBe(out, defaultTextureId)
        val groupedByUuid = LinkedHashMap<UUID, Long>()
        for ((faceIdx, uuid) in faceTextures) {
            if (faceIdx in 0 until AvatarTextureIndex.MAX_TES && uuid != ZERO_UUID) {
                groupedByUuid[uuid] = (groupedByUuid[uuid] ?: 0L) or (1L shl faceIdx)
        for ((uuid, mask) in groupedByUuid) {
            writeFaceBitfield(out, mask)
            writeUuidBe(out, uuid)
        out.write(0) // End of texture UUID overrides
        out.write((defaultColor.r.coerceIn(0f, 1f) * 255f).toInt() and 0xFF)
        out.write((defaultColor.g.coerceIn(0f, 1f) * 255f).toInt() and 0xFF)
        out.write((defaultColor.b.coerceIn(0f, 1f) * 255f).toInt() and 0xFF)
        out.write(((1f - defaultColor.a.coerceIn(0f, 1f)) * 255f).toInt() and 0xFF)
        out.write(0) // End of face color overrides
        return out.toByteArray()
    }

    private fun readFaceBitfield(buf: ByteBuffer): Long {
        var bits = 0L
        var byteCount = 0
        // Up to 9 septets (63 bits) safely covers `MAX_TES = 45` (`0..44`, including `Aux3Baked = 44`)
        while (buf.hasRemaining() && byteCount < 9) {
            val b = buf.get().toInt() and 0xFF
            bits = (bits shl 7) or (b and 0x7F).toLong()
            byteCount++
            if ((b and 0x80) == 0) break
        }
        return bits
    }

    private fun readSlColor4U(buf: ByteBuffer): ColorRgba {
        val r = (buf.get().toInt() and 0xFF) / 255f
        val g = (buf.get().toInt() and 0xFF) / 255f
        val b = (buf.get().toInt() and 0xFF) / 255f
        // Second Life stores inverted transparency (0 = opaque, 255 = fully transparent)
        val rawTrans = buf.get().toInt() and 0xFF
        val a = ((255 - rawTrans) / 255f).coerceIn(0f, 1f)
        return ColorRgba(r, g, b, a)
    }

    /**
     * Parses LLUDP ExtraParams block to extract Mesh Asset UUID (type 0x0060), Sculpt/Flex/Light flags,
     * and glTF `RenderMaterials` per-face material asset UUIDs (type 0x0080).
     */
    fun parseExtraParams(bytes: ByteArray): ParsedExtraParams {
        if (bytes.isEmpty()) return ParsedExtraParams()
        val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        var meshId: UUID? = null
        var isMesh = false
        var sculptId: UUID? = null
        var isFlex = false
        var isLight = false
        var isAnimatedObj = false
        var extMeshFlags = 0
        val renderMats = LinkedHashMap<Int, UUID>()
        var defaultRenderMat: UUID? = null
        try {
            val count = buf.get().toInt() and 0xFF
            repeat(count.coerceAtMost(16)) {
                if (buf.remaining() < 6) return@repeat
                val type = buf.short.toInt() and 0xFFFF
                val size = buf.int
                if (size < 0 || size > buf.remaining()) return@repeat
                val nextPos = buf.position() + size
                when (type) {
                    EXTRA_PARAM_FLEXIBLE -> isFlex = true
                    EXTRA_PARAM_LIGHT -> isLight = true
                    EXTRA_PARAM_SCULPT -> { // Legacy Sculpt
                        if (size >= 17) {
                            val id = readUuidBe(buf)
                            val sculptType = buf.get().toInt() and 0x07
                            if (id != ZERO_UUID) {
                                if (sculptType == 5) {
                                    meshId = id
                                    isMesh = true
                                } else {
                                    sculptId = id
                                }
                            }
                        }
                    }
                    EXTRA_PARAM_MESH -> { // Mesh (PARAMS_MESH) — always a binary .llmesh asset
                        if (size >= 16) {
                            val id = readUuidBe(buf)
                            if (id != ZERO_UUID) {
                                meshId = id
                                isMesh = true
                            }
                        }
                    }
                    EXTRA_PARAM_RENDER_MATERIAL -> { // glTF RenderMaterials (0x0080: count U8 + [teIdx U8, UUID 16B]*)
                        if (size >= 1) {
                            val entryCount = (buf.get().toInt() and 0xFF).coerceAtMost(32)
                            repeat(entryCount) {
                                if (nextPos - buf.position() < 17) return@repeat
                                val teIdx = buf.get().toInt() and 0xFF
                                val matId = readUuidBe(buf)
                                if (matId != ZERO_UUID) {
                                    if (teIdx == 255) {
                                        defaultRenderMat = matId
                                    } else {
                                        renderMats[teIdx] = matId
                                    }
                                }
                            }
                        }
                    }
                    EXTRA_PARAM_EXTENDED_MESH -> { // ExtendedMesh (0x0090: U32 LE flags, bit 0x01 = AnimatedObject / Animesh)
                        if (size >= 4) {
                            extMeshFlags = buf.int
                            if ((extMeshFlags and EXTENDED_MESH_ANIMATED_OBJECT) != 0) {
                                isAnimatedObj = true
                            }
                        } else if (size >= 1) {
                            extMeshFlags = buf.get().toInt() and 0xFF
                            if ((extMeshFlags and EXTENDED_MESH_ANIMATED_OBJECT) != 0) {
                                isAnimatedObj = true
                            }
                        }
                    }
                }
                buf.position(nextPos)
            }
        } catch (_: Exception) {
            // Return whatever valid params were parsed before truncation
        }
        return ParsedExtraParams(
            meshAssetId = meshId,
            isMesh = isMesh,
            sculptTextureId = sculptId,
            isFlexible = isFlex,
            isLight = isLight,
            isAnimatedObject = isAnimatedObj,
            extendedMeshFlags = extMeshFlags,
            renderMaterialIds = renderMats,
            defaultRenderMaterialId = defaultRenderMat
        )
    }

    /**
     * Parses glTF 2.0 JSON (`LLGLTFMaterial`) into [FaceMaterialParams].
     */
    fun parseGltfMaterialJson(json: String, base: FaceMaterialParams = FaceMaterialParams()): FaceMaterialParams {
        val node = LlsdCodec.parseJson(json)
        if (node is LlsdValue.Undef) return base
        return parseGltfMaterialOverride(node, base)
    }

    /**
     * Parses LLSD `RenderMaterials` / glTF 2.0 material override metadata into [FaceMaterialParams]:
     * - Supports both full glTF 2.0 root documents (`materials[0]`, `textures[idx].source`, `images[src].uri`)
     *   and flat/nested LLSD material override maps.
     * - Extracts `pbrMetallicRoughness` (`baseColorFactor`, `baseColorTexture`, `metallicFactor`,
     *   `roughnessFactor`, `metallicRoughnessTexture` with `.r`=Occlusion, `.g`=Roughness, `.b`=Metalness),
     *   `normalTexture` + `scale`, `occlusionTexture` + `strength`, `emissiveTexture` + `emissiveFactor`,
     *   `doubleSided`, `alphaMode` (`OPAQUE`/`MASK`/`BLEND`/`EMISSIVE`), and `alphaCutoff`.
     */
    fun parseGltfMaterialOverride(node: LlsdValue, base: FaceMaterialParams = FaceMaterialParams()): FaceMaterialParams {
        val rootMap = node.asMap()
        if (rootMap.isEmpty()) return base

        val texturesList = rootMap["textures"]?.asList().orEmpty()
        val imagesList = rootMap["images"]?.asList().orEmpty()
        val matMap = rootMap["materials"]?.asList()?.firstOrNull()?.asMap()?.takeIf { it.isNotEmpty() }
            ?: rootMap

        fun extractUuidFromNode(v: LlsdValue?): UUID? {
            if (v == null || v is LlsdValue.Undef) return null
            v.asUuidOrNull()?.let { return it }
            if (v is LlsdValue.Binary && v.bytes.size == 16) {
                val bb = ByteBuffer.wrap(v.bytes).order(ByteOrder.BIG_ENDIAN)
                return UUID(bb.long, bb.long).takeIf { it != ZERO_UUID }
            }
            if (v is LlsdValue.MapVal) {
                for (k in listOf("uri", "uuid", "id", "texture_id", "asset_id", "image_id")) {
                    extractUuidFromNode(v[k])?.let { return it }
                }
                val extras = v["extras"]
                if (extras is LlsdValue.MapVal) {
                    extractUuidFromNode(extras)?.let { return it }
                }
                val texIdxNode = v["index"]
                if (texIdxNode !is LlsdValue.Undef) {
                    val texIdx = texIdxNode.asInt(-1)
                    if (texIdx in texturesList.indices) {
                        val texObj = texturesList[texIdx]
                        extractUuidFromNode(texObj)?.let { return it }
                        val srcIdx = texObj["source"].asInt(-1)
                        if (srcIdx in imagesList.indices) {
                            extractUuidFromNode(imagesList[srcIdx])?.let { return it }
                        }
                    }
                    if (texIdx in imagesList.indices) {
                        extractUuidFromNode(imagesList[texIdx])?.let { return it }
                    }
                }
            }
            return null
        }

        val pbr = (matMap["pbrMetallicRoughness"] ?: matMap["pbr_metallic_roughness"])?.asMap().orEmpty()

        val metallic = (pbr["metallicFactor"] ?: pbr["metallic_factor"] ?: matMap["metallicFactor"] ?: matMap["metallic_factor"])
            ?.takeIf { it !is LlsdValue.Undef }
            ?.asDouble(Double.NaN)?.toFloat()?.takeIf { it.isFinite() }?.coerceIn(0f, 1f)
            ?: base.metallicFactor
            ?: 1.0f

        val roughness = (pbr["roughnessFactor"] ?: pbr["roughness_factor"] ?: matMap["roughnessFactor"] ?: matMap["roughness_factor"])
            ?.takeIf { it !is LlsdValue.Undef }
            ?.asDouble(Double.NaN)?.toFloat()?.takeIf { it.isFinite() }?.coerceIn(0.04f, 1f)
            ?: base.roughnessFactor
            ?: 1.0f

        val baseColorFactorNode = pbr["baseColorFactor"] ?: pbr["base_color_factor"] ?: matMap["baseColorFactor"]
        val baseColorFactor = if (baseColorFactorNode is LlsdValue.ArrayVal && baseColorFactorNode.items.size >= 3) {
            val r = baseColorFactorNode.items[0].asDouble(1.0).toFloat().coerceIn(0f, 1f)
            val g = baseColorFactorNode.items[1].asDouble(1.0).toFloat().coerceIn(0f, 1f)
            val b = baseColorFactorNode.items[2].asDouble(1.0).toFloat().coerceIn(0f, 1f)
            val a = if (baseColorFactorNode.items.size >= 4) {
                baseColorFactorNode.items[3].asDouble(1.0).toFloat().coerceIn(0f, 1f)
            } else 1f
            ColorRgba(r, g, b, a)
        } else base.baseColorFactor

        val emissive = (matMap["emissiveFactor"] ?: matMap["emissive_factor"])?.asVec3OrNull() ?: base.emissiveColor

        val doubleSidedNode = matMap["doubleSided"] ?: matMap["double_sided"] ?: rootMap["doubleSided"]
        val doubleSided = if (doubleSidedNode != null && doubleSidedNode !is LlsdValue.Undef) {
            doubleSidedNode.asBool(base.doubleSided)
        } else {
            base.doubleSided
        }

        val alphaModeNode = matMap["alphaMode"] ?: matMap["alpha_mode"]
        val alphaMode = when (alphaModeNode) {
            is LlsdValue.Str -> when (alphaModeNode.value.trim().uppercase()) {
                "OPAQUE", "NONE" -> MaterialAlphaMode.NONE
                "MASK" -> MaterialAlphaMode.MASK
                "EMISSIVE" -> MaterialAlphaMode.EMISSIVE
                else -> MaterialAlphaMode.BLEND
            }
            is LlsdValue.IntVal -> MaterialAlphaMode.fromCode(alphaModeNode.value)
            else -> if (matMap !== rootMap) MaterialAlphaMode.NONE else base.alphaMode
        }

        val alphaCutoff = (matMap["alphaCutoff"] ?: matMap["alpha_cutoff"])
            ?.takeIf { it !is LlsdValue.Undef }
            ?.asDouble(Double.NaN)?.toFloat()?.takeIf { it.isFinite() }?.coerceIn(0f, 1f)
            ?: if (alphaMode == MaterialAlphaMode.MASK && base.alphaCutoff <= 0f) 0.5f else base.alphaCutoff

        val baseColorTexId = extractUuidFromNode(
            pbr["baseColorTexture"] ?: pbr["base_color_texture"] ?: matMap["baseColorTexture"] ?: matMap["base_color_texture"]
        ) ?: base.baseColorTextureId

        val ormTexId = extractUuidFromNode(
            pbr["metallicRoughnessTexture"] ?: pbr["metallic_roughness_texture"]
                ?: matMap["metallicRoughnessTexture"] ?: matMap["metallic_roughness_texture"]
                ?: matMap["ormTexture"]
        ) ?: base.metallicRoughnessTextureId

        val normalTexNode = matMap["normalTexture"] ?: matMap["normal_texture"]
        val normalTexId = extractUuidFromNode(normalTexNode) ?: base.normalTextureId
        val normalScale = (normalTexNode?.asMap()?.get("scale") ?: matMap["normalScale"] ?: matMap["normal_scale"])
            ?.takeIf { it !is LlsdValue.Undef }
            ?.asDouble(Double.NaN)?.toFloat()?.takeIf { it.isFinite() }?.coerceIn(0f, 4f)
            ?: base.normalScale

        val occlusionTexNode = matMap["occlusionTexture"] ?: matMap["occlusion_texture"]
        val occlusionTexId = extractUuidFromNode(occlusionTexNode) ?: ormTexId ?: base.occlusionTextureId
        val occlusionStrength = (occlusionTexNode?.asMap()?.get("strength") ?: matMap["occlusionStrength"] ?: matMap["occlusion_strength"])
            ?.takeIf { it !is LlsdValue.Undef }
            ?.asDouble(Double.NaN)?.toFloat()?.takeIf { it.isFinite() }?.coerceIn(0f, 1f)
            ?: base.occlusionStrength

        val emissiveTexId = extractUuidFromNode(
            matMap["emissiveTexture"] ?: matMap["emissive_texture"]
        ) ?: base.emissiveTextureId

        val renderMatId = (rootMap["id"] ?: rootMap["ID"] ?: rootMap["material_id"] ?: rootMap["render_material_id"]
            ?: matMap["id"] ?: matMap["material_id"])
            ?.let { extractUuidFromNode(it) }
            ?: base.renderMaterialId

        return base.copy(
            metallicFactor = metallic,
            roughnessFactor = roughness,
            emissiveColor = emissive,
            baseColorFactor = baseColorFactor,
            doubleSided = doubleSided,
            hasGltfMaterial = true,
            baseColorTextureId = baseColorTexId,
            metallicRoughnessTextureId = ormTexId ?: occlusionTexId,
            normalTextureId = normalTexId,
            emissiveTextureId = emissiveTexId,
            occlusionTextureId = occlusionTexId,
            normalScale = normalScale,
            occlusionStrength = occlusionStrength,
            alphaMode = alphaMode,
            alphaCutoff = alphaCutoff,
            renderMaterialId = renderMatId
        )
    }

    /**
     * Parses LLUDP NameValue string (e.g. "FirstName STRING RW SV Kaleaon\nLastName STRING RW SV Resident").
     */
    fun parseNameValues(raw: String): Map<String, String> {
        if (raw.isBlank()) return emptyMap()
        val result = LinkedHashMap<String, String>()
        raw.lineSequence().forEach { line ->
            val trimmed = line.trim()
            if (trimmed.isEmpty()) return@forEach
            val parts = trimmed.split(Regex("\\s+"), limit = 5)
            if (parts.size >= 5) {
                result[parts[0]] = parts[4].trim()
            }
        }
        return result
    }

    /**
     * Extracts avatar name from NameValue pairs ("FirstName" + "LastName").
     */
    fun extractAvatarName(nameValues: Map<String, String>): String? {
        val first = nameValues["FirstName"]?.trim().orEmpty()
        val last = nameValues["LastName"]?.trim().orEmpty()
        if (first.isBlank()) return null
        return if (last.isBlank() || last.equals("Resident", ignoreCase = true)) first else "$first $last"
    }

    /**
     * Canonical Second Life skeleton joint offsets in meters relative to `mPelvis` at (0, 0, 0),
     * resolved via the hierarchical forward-kinematics bone chain in `AvatarSkeletonHierarchy`.
     */
    fun jointOffsetFromPelvis(attachPoint: Int, avatarHeight: Float = 1.82f): Vec3 =
        com.example.linkpoint.scene.AvatarSkeletonHierarchy
            .resolveAttachmentPointPelvis(attachPoint, heightMeters = avatarHeight)
            .position

    /**
     * Feet-relative helper kept for backward compatibility (shifts pelvis-relative offset by +height/2).
     */
    fun jointOffsetForAttachmentPoint(attachPoint: Int, avatarHeight: Float = 1.82f): Vec3 {
        val p = jointOffsetFromPelvis(attachPoint, avatarHeight)
        return Vec3(p.x, p.y, p.z + avatarHeight * 0.50f)
    }

    fun attachmentPointName(attachPoint: Int): String =
        com.example.linkpoint.scene.AvatarSkeletonHierarchy.getSpec(attachPoint).name

    fun attachmentJointName(attachPoint: Int): String =
        com.example.linkpoint.scene.AvatarSkeletonHierarchy.getSpec(attachPoint).jointName

    private fun readUuidBe(buf: ByteBuffer): UUID {
        val prev = buf.order()
        buf.order(ByteOrder.BIG_ENDIAN)
        val msb = buf.long
        val lsb = buf.long
        buf.order(prev)
        return UUID(msb, lsb)
    }

    private fun writeUuidBe(out: ByteArrayOutputStream, uuid: UUID) {
        val buf = ByteBuffer.allocate(16).order(ByteOrder.BIG_ENDIAN)
        buf.putLong(uuid.mostSignificantBits)
        buf.putLong(uuid.leastSignificantBits)
        out.write(buf.array())
    }
}
