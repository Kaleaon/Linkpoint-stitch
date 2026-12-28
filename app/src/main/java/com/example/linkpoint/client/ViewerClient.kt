package com.example.linkpoint.client

import android.graphics.Bitmap
import com.example.linkpoint.build.PrimBuildPackets
import com.example.linkpoint.audio.AudioCategory
import com.example.linkpoint.audio.SlVoiceWebRtcProtocol
import com.example.linkpoint.cache.SavedAccountEntity
import com.example.linkpoint.designsystem.AccentPreset
import com.example.linkpoint.designsystem.DesignLanguage
import com.example.linkpoint.designsystem.DesignStarterPreset
import com.example.linkpoint.designsystem.DockPosition
import com.example.linkpoint.designsystem.DockToolId
import com.example.linkpoint.designsystem.JoystickSide
import com.example.linkpoint.designsystem.TelemetryPosition
import com.example.linkpoint.designsystem.UiDensity
import com.example.linkpoint.management.DirectoryCategory
import com.example.linkpoint.management.MuteType
import com.example.linkpoint.management.ParcelReturnType
import com.example.linkpoint.protocol.LludpPackets.NeighborSimulatorEndpoint
import com.example.linkpoint.protocol.SimulatorFeatures
import com.example.linkpoint.scene.CameraMode
import com.example.linkpoint.scene.ColorRgba
import com.example.linkpoint.scene.EnvironmentPreset
import com.example.linkpoint.scene.HudHitResult
import com.example.linkpoint.scene.Quat
import com.example.linkpoint.scene.SceneObject
import com.example.linkpoint.scene.Vec3
import com.example.linkpoint.store.ChatRange
import java.util.UUID

/**
 * Clean ViewerClient command interface (adapted from React-Linkpoint / Linkpoint Next).
 * Compose UI components invoke only these typed commands—never raw sockets or GL calls.
 */
interface ViewerClient {
    // Grid & Session Lifecycle
    fun selectGrid(gridId: String)
    fun probeAllGrids()
    fun addCustomGrid(name: String, loginUri: String, description: String)
    fun deleteCustomGrid(gridId: String)
    fun deleteSavedAccount(accountId: Long)
    fun connectToGrid(
        firstName: String,
        lastName: String,
        password: String,
        startLocation: String,
        rememberLogin: Boolean,
        savedAccount: SavedAccountEntity? = null
    )
    fun submitMfaCode(code: String)
    fun cancelMfaChallenge()
    fun retryLastConnection()
    fun cancelConnectionAttempt()
    fun retryTransportLayers()
    fun runNetworkDiagnostics()
    fun clearDiagnosticReport()
    fun enterLocalSandbox()
    fun disconnect()

    // Movement, Camera & 3D World Interaction
    fun updateJoystickInput(forward: Float, strafe: Float, turn: Float)
    fun onKeyboardKeyEvent(keyCode: Int, isDown: Boolean): Boolean
    fun clearKeyboardMovement()
    fun setTextInputFocused(focused: Boolean)
    fun triggerJump()
    fun toggleFly()
    fun elevateAvatar(deltaZ: Float)
    fun toggleSitOnSelected()
    fun standUp() = toggleSitOnSelected()
    fun cycleCameraMode(mode: CameraMode? = null)
    fun focusCameraOn(position: Vec3?)
    fun onViewportMetricsChanged(isWideScreen: Boolean)
    fun onFpsMeasured(fps: Int)
    fun onHudAttachmentTapped(hit: HudHitResult)
    fun onWorldObjectSelected(obj: SceneObject?)
    fun touchSelectedObject()

    // Phase 7: Prim Build, Transform, Appearance & Linkset Studio
    fun rezPrim(
        preset: PrimBuildPackets.PrimPreset,
        position: Vec3? = null,
        scale: Vec3 = preset.defaultScale,
        material: PrimBuildPackets.PrimMaterial = PrimBuildPackets.PrimMaterial.WOOD
    )
    fun setEditLinkedParts(enabled: Boolean)
    fun updateObjectTransform(
        localId: Int,
        position: Vec3? = null,
        rotation: Quat? = null,
        scale: Vec3? = null,
        editLinkedParts: Boolean? = null
    )
    fun updateObjectMetadata(localId: Int, name: String? = null, description: String? = null)
    fun updateObjectFlags(
        localId: Int,
        usePhysics: Boolean,
        isPhantom: Boolean,
        isTemporary: Boolean = false,
        castsShadows: Boolean = true
    )
    fun updateObjectAppearance(
        localId: Int,
        color: ColorRgba,
        isFullbright: Boolean,
        glow: Float
    )
    fun toggleBuildQueueSelection(localId: Int)
    fun clearBuildQueueSelection()
    fun linkObjects(localIds: List<Int>)
    fun unlinkObjects(localIds: List<Int>)
    fun duplicateObject(localId: Int, offset: Vec3 = Vec3(0.5f, 0.5f, 0f))
    fun takeObjectToInventory(localId: Int)
    fun deleteObjectToTrash(localId: Int)
    fun onAvatarSelected(agentId: UUID?)
    fun requestAvatarRefresh(agentId: UUID)
    fun getCachedTextureBitmap(textureId: UUID?): Bitmap?

    // Dual-Layer Avatar Attachment HUD Controls (Slots 31..38)
    fun toggleHudSlotMinimized(slotId: Int)
    fun toggleHudSlotVisible(slotId: Int)
    fun updateHudSlotScale(slotId: Int, scale: Float)
    fun nudgeHudSlot(slotId: Int, dx: Float, dy: Float)
    fun resetHudSlot(slotId: Int)
    fun toggleHudEditMode()
    fun toggleHudTouchCapture()

    // In-World Floaters & Tools
    fun toggleFloater(tool: DockToolId?)
    fun sendLocalChat(text: String, range: ChatRange)
    fun openImWith(agentId: UUID, name: String)
    fun selectImSession(sessionId: UUID?)
    fun sendInstantMessage(sessionId: UUID, text: String)
    fun onImDraftChanged(sessionId: UUID, draftText: String)
    fun selectGroupChatSession(sessionId: UUID?)
    fun joinGroupChatSession(sessionId: UUID)
    fun sendGroupChatMessage(sessionId: UUID, text: String)
    fun offerTeleport(targetAgentId: UUID, targetName: String, message: String = "")
    fun acceptTeleportOffer()
    fun declineTeleportOffer()
    fun offerFriendship(targetAgentId: UUID, targetName: String, message: String = "")
    /**
     * Accepts the active `IM_FRIENDSHIP_OFFERED` prompt using the region's `AcceptFriendship`
     * HTTP capability (`?transaction=<imSessionId>` LLSD POST) when granted on Agni, and
     * automatically falls back to LLUDP `AcceptFriendship` (`0xFFFF0129`) on OpenSim or
     * regions without that capability.
     */
    fun acceptFriendshipOffer()
    /**
     * Declines the active `IM_FRIENDSHIP_OFFERED` prompt using the region's `DeclineFriendship`
     * HTTP capability (`?transaction=<imSessionId>` LLSD POST) when granted on Agni, and
     * automatically falls back to LLUDP `DeclineFriendship` (`0xFFFF012A`) on OpenSim or
     * regions without that capability.
     */
    fun declineFriendshipOffer()
    fun toggleMuteAvatar(agentId: UUID, avatarName: String)
    fun searchMapRegions(query: String)
    fun teleportToRegion(regionName: String, x: Int, y: Int, z: Int)
    fun teleportToLandmark(regionName: String, x: Int, y: Int, z: Int) = teleportToRegion(regionName, x, y, z)
    fun teleportHome()
    fun teleportToLandmark(itemOrAssetId: UUID, name: String = "Landmark")
    fun openSlurl(slurl: String)
    fun refreshSimulatorFeatures() {}
    fun getSimulatorFeatures(): SimulatorFeatures? = null
    fun getNeighborSimulators(): Map<Long, NeighborSimulatorEndpoint> = emptyMap()
    fun saveCurrentLandmark(name: String)
    fun deleteLandmark(landmarkId: String)
    fun toggleInventoryFolder(folderId: UUID)
    fun toggleWearInventoryItem(itemId: UUID, targetHudSlot: Int? = null)
    fun openInventoryNotecard(itemId: UUID) {}
    fun dismissNotecardPreview() {}
    fun attachObjectFromInventory(itemId: UUID, attachmentPoint: Int = 0, add: Boolean = false) {}
    fun detachInventoryItem(itemId: UUID) {}
    fun syncCurrentOutfitFolder() {}
    fun isAis3CofActive(): Boolean = false
    fun dismissNotecardViewer() {}
    fun openInventoryTexture(itemId: UUID) {}
    fun dismissTexturePreview() {}
    fun respondScriptDialog(buttonLabel: String, channel: Int)
    fun dismissScriptDialog()
    fun respondScriptPermission(grant: Boolean)
    fun dismissScriptPermission()
    fun requestBalanceRefresh()
    fun payAvatar(targetAvatarId: UUID, targetName: String, amount: Int, description: String = "")
    fun payObject(targetObject: SceneObject, amount: Int, description: String = "")
    fun dismissToast()

    // RLV / RLVa Behavioral Restriction Engine Controls
    fun setRlvaEnabled(enabled: Boolean) {}
    fun clearAllRlvRestrictions() {}
    fun clearRlvObjectRestrictions(objectId: UUID) {}
    fun triggerSandboxRlvDemo(preset: String = "lock_and_gag") {}

    // Personal Layout & Multi-Language Design Studio
    fun setDesignLanguage(language: DesignLanguage)
    fun setAccentPreset(preset: AccentPreset)
    fun setKthemePalette(kthemeId: String)
    fun setLightPosture(light: Boolean)
    fun setDockPosition(position: DockPosition)
    fun setTelemetryPosition(position: TelemetryPosition)
    fun setJoystickSide(side: JoystickSide)
    fun setJoystickScale(scale: Float)
    fun setJoystickOpacity(opacity: Float)
    fun setPanelOpacity(opacity: Float)
    fun setUiDensity(density: UiDensity)
    fun setHudGlobalScale(scale: Float)
    fun setDrawDistance(meters: Float)
    fun setEnvironmentPreset(preset: EnvironmentPreset)
    fun togglePinnedTool(tool: DockToolId)
    fun movePinnedTool(tool: DockToolId, delta: Int)
    fun applyStarterPreset(preset: DesignStarterPreset)
    fun saveAsCustomPreset()
    fun loadCustomPreset()
    fun resetDesignToDefault()

    // Phase 10: Directory Search, Group Admin, Parcel Management, Outfits/Notecards, Mute & Quick-Pay
    fun setSearchCategory(category: DirectoryCategory)
    fun searchDirectory(query: String, category: DirectoryCategory? = null)
    fun activateGroup(groupId: UUID)
    fun inspectGroup(groupId: UUID)
    fun selectGroupTitle(groupId: UUID, roleId: UUID)
    fun sendGroupNotice(groupId: UUID, subject: String, message: String)
    fun refreshParcelDetails()
    fun returnParcelObjects(returnType: ParcelReturnType)
    fun buyParcelPass()
    fun selectNotecard(itemId: UUID)
    fun createNewNotecard(title: String, initialBody: String = "")
    fun saveNotecard(itemId: UUID, bodyText: String)
    fun saveCurrentOutfit(outfitName: String)
    fun syncMuteList()
    fun muteEntity(muteId: UUID, name: String, type: MuteType = MuteType.AGENT)
    fun unmuteEntity(muteId: UUID, name: String)
    fun requestObjectPayPrice(objectId: UUID)
    fun payObject(objectId: UUID, objectName: String, amount: Int)
    // Phase 6: WebRTC Voice, Parcel Streams & Per-Category Audio Mixer
    fun toggleAudioMixer() {}
    fun toggleVoiceChannel() {}
    fun toggleMicMuted() {}
    fun setEarLocation(location: SlVoiceWebRtcProtocol.EarLocation) {}
    fun toggleParcelMusicPlayback() {}
    fun toggleMasterMute() {}
    fun setAudioCategoryVolume(category: AudioCategory, volume: Float) {}
    fun setVoiceParticipantVolume(agentId: UUID, volume: Float) {}
    fun toggleVoiceParticipantMute(agentId: UUID) {}
}
