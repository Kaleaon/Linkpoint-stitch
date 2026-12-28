package com.example.linkpoint.ui

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Chair
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.linkpoint.client.ViewerClient
import com.example.linkpoint.designsystem.AccentPreset
import com.example.linkpoint.designsystem.DesignLanguage
import com.example.linkpoint.designsystem.DesignPresets
import com.example.linkpoint.designsystem.DockPosition
import com.example.linkpoint.designsystem.DockToolId
import com.example.linkpoint.designsystem.JoystickSide
import com.example.linkpoint.designsystem.KthemeCatalog
import com.example.linkpoint.designsystem.KthemeFamily
import com.example.linkpoint.designsystem.LcarsUnboxedReadout
import com.example.linkpoint.designsystem.LinkpointActionButton
import com.example.linkpoint.designsystem.LinkpointContrast
import com.example.linkpoint.designsystem.LinkpointFloaterHeader
import com.example.linkpoint.designsystem.LinkpointStatusChip
import com.example.linkpoint.designsystem.LocalLinkpointDesign
import com.example.linkpoint.designsystem.TelemetryPosition
import com.example.linkpoint.designsystem.UiDensity
import com.example.linkpoint.management.PayPriceInfo
import com.example.linkpoint.scene.AvatarHudSlotState
import com.example.linkpoint.scene.EnvironmentPreset
import com.example.linkpoint.scene.HudAttachmentPoint
import com.example.linkpoint.store.ViewerState
import com.example.linkpoint.ui.floaters.RlvStatusPanel

@Composable
fun ObjectInspectorContent(
    state: ViewerState,
    client: ViewerClient,
    onClose: () -> Unit
) {
    val tokens = LocalLinkpointDesign.current
    val clipboard = LocalClipboardManager.current
    val obj = state.selectedObject
    var showPayDialog by remember(obj?.uuid) { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth()) {
        LinkpointFloaterHeader(
            title = "Object Inspector",
            subtitle = obj?.let { "LocalID #${it.localId} • ${it.shape.name}" } ?: "Tap any 3D prim in the viewport",
            lcarsCode = "05-OBJ",
            onClose = onClose
        )

        if (obj == null) {
            Text(
                text = "Tap any 3D primitive in the world viewport to inspect its UUID, shape parameters, coordinates, flags, or trigger scripted touch/sit actions.",
                style = MaterialTheme.typography.bodySmall.copy(color = tokens.textMuted),
                modifier = Modifier.padding(vertical = 12.dp)
            )
            return
        }

        val shape = RoundedCornerShape(tokens.buttonRadius.coerceAtMost(12.dp))
        val payPrice = state.worldManagement.payPrices[obj.uuid] ?: PayPriceInfo(obj.uuid)
        val quickButtons = payPrice.resolvedQuickButtons()
        var customPayText by remember(obj.uuid, payPrice.effectiveDefaultPrice) {
            mutableStateOf((payPrice.effectiveDefaultPrice ?: 10).toString())
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 320.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(tokens.surfaceElevated.copy(alpha = 0.78f))
                    .border(1.dp, tokens.borderHairline, shape)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = obj.name,
                        style = MaterialTheme.typography.titleMedium.copy(color = tokens.textPrimary),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { clipboard.setText(AnnotatedString(obj.uuid.toString())) }) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "Copy Object UUID", tint = tokens.accentPrimary)
                    }
                }
                if (obj.description.isNotBlank()) {
                    Text(
                        text = obj.description,
                        style = MaterialTheme.typography.bodySmall.copy(color = tokens.textSecondary)
                    )
                }
                Text(
                    text = "UUID: ${obj.uuid}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, color = tokens.textMuted)
                )
                Text(
                    text = "POS: <${"%.2f".format(obj.position.x)}, ${"%.2f".format(obj.position.y)}, ${"%.2f".format(obj.position.z)}>  •  SIZE: <${"%.2f".format(obj.scale.x)}, ${"%.2f".format(obj.scale.y)}, ${"%.2f".format(obj.scale.z)}>",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, color = tokens.accentSecondary)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (obj.isScripted) LinkpointStatusChip("Scripted", tokens.accentTertiary)
                    if (obj.isFullbright) LinkpointStatusChip("Fullbright", tokens.accentPrimary)
                    if (obj.isPhantom) LinkpointStatusChip("Phantom", tokens.textSecondary)
                    if (obj.isHudAttachment) LinkpointStatusChip("HUD Slot ${obj.attachmentPoint}", tokens.statusOnline)
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LinkpointActionButton(
                    text = "Touch",
                    icon = Icons.Default.TouchApp,
                    onClick = client::touchSelectedObject,
                    primary = true,
                    testTag = "inspector_touch_button",
                    modifier = Modifier.weight(1f)
                )
                LinkpointActionButton(
                    text = if (state.isSitting) "Stand" else "Sit",
                    icon = Icons.Default.Chair,
                    onClick = client::toggleSitOnSelected,
                    primary = false,
                    modifier = Modifier.weight(0.9f)
                )
                LinkpointActionButton(
                    text = "Focus",
                    icon = Icons.Default.CenterFocusStrong,
                    onClick = { client.focusCameraOn(obj.position) },
                    primary = false,
                    modifier = Modifier.weight(0.9f)
                )
            }

            // Vendor / Object Quick-Pay (PayPriceReply + MoneyTransferRequest)
            if (quickButtons.isNotEmpty() || payPrice.allowCustomAmount) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(tokens.surfaceElevated.copy(alpha = 0.76f))
                        .border(1.dp, tokens.borderHairline, shape)
                        .padding(10.dp)
                        .testTag("vendor_quick_pay_panel"),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Vendor Quick-Pay",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = tokens.textPrimary
                            )
                        )
                        Text(
                            text = "Balance: L$${state.lindenBalance}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                color = tokens.statusOnline
                            )
                        )
                    }

                    if (quickButtons.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            quickButtons.forEach { amount ->
                                LinkpointStatusChip(
                                    label = "L$$amount",
                                    color = tokens.accentPrimary,
                                    onClick = { client.payObject(obj.uuid, obj.name, amount) },
                                    modifier = Modifier.testTag("quick_pay_$amount")
                                )
                            }
                        }
                    }

                    if (payPrice.allowCustomAmount) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = customPayText,
                                onValueChange = { customPayText = it.filter { ch -> ch.isDigit() } },
                                singleLine = true,
                                placeholder = { Text("L$ amount", color = tokens.textMuted) },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = tokens.textPrimary,
                                    unfocusedTextColor = tokens.textPrimary,
                                    focusedBorderColor = tokens.accentPrimary,
                                    unfocusedBorderColor = tokens.borderHairline
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("custom_pay_input")
                            )
                            LinkpointActionButton(
                                text = "Pay L$",
                                icon = Icons.Default.Payments,
                                onClick = {
                                    val amt = customPayText.toIntOrNull() ?: 0
                                    client.payObject(obj.uuid, obj.name, amt)
                                },
                                primary = true,
                                testTag = "custom_pay_button"
                            )
                        }
                    }
                }
            }
        }
                text = "UUID: ${obj.uuid}",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, color = tokens.textMuted)
                text = "POS: <${"%.2f".format(obj.position.x)}, ${"%.2f".format(obj.position.y)}, ${"%.2f".format(obj.position.z)}>  •  SIZE: <${"%.2f".format(obj.scale.x)}, ${"%.2f".format(obj.scale.y)}, ${"%.2f".format(obj.scale.z)}>",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, color = tokens.accentSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (obj.isScripted) LinkpointStatusChip("Scripted", tokens.accentTertiary)
                if (obj.isFullbright) LinkpointStatusChip("Fullbright", tokens.accentPrimary)
                if (obj.isPhantom) LinkpointStatusChip("Phantom", tokens.textSecondary)
                if (obj.isHudAttachment) LinkpointStatusChip("HUD Slot ${obj.attachmentPoint}", tokens.statusOnline)
                if (state.rlvSnapshot.editRestricted) LinkpointStatusChip("RLVa @edit=n", tokens.statusWarning)
        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                text = "Touch",
                icon = Icons.Default.TouchApp,
                onClick = client::touchSelectedObject,
                testTag = "inspector_touch_button",
                modifier = Modifier.weight(1f)
                text = when {
                    state.isSitting && state.rlvSnapshot.unsitRestricted -> "Stand (Locked)"
                    state.isSitting -> "Stand"
                    else -> "Sit"
                onClick = { showPayDialog = true },
                primary = false,
                testTag = "inspector_pay_button",
        Spacer(Modifier.height(6.dp))
                text = if (state.isSitting) "Stand" else "Sit",
                icon = Icons.Default.Chair,
                onClick = client::toggleSitOnSelected,
                text = "Focus",
                icon = Icons.Default.CenterFocusStrong,
                onClick = { client.focusCameraOn(obj.position) },
        if (showPayDialog) {
            QuickPayModal(
                recipientName = obj.name,
                isObjectPayment = true,
                currentBalance = state.lindenBalance,
                client = client,
                onConfirmPayment = { amount, note -> client.payObject(obj, amount, note) },
                onDismiss = { showPayDialog = false }
    }
}

@Composable
fun AvatarHudManagerContent(
    state: ViewerState,
    client: ViewerClient,
    onClose: () -> Unit
) {
    val tokens = LocalLinkpointDesign.current
    val huds = state.sceneSnapshot.hudAttachments
    val safe = state.sceneSnapshot.hudSafeRect

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 360.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        LinkpointFloaterHeader(
            title = "Avatar Attachment HUDs",
            subtitle = "SL Slots 31–38 • Adaptive Safe Rect (${(safe.left * 100).toInt()}%–${(safe.right * 100).toInt()}%)",
            lcarsCode = "06-HUD",
            onClose = onClose
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("HUD Touch Capture (UV STCoord)", style = MaterialTheme.typography.bodyMedium.copy(color = tokens.textPrimary))
                Text("Route taps on slots 31–38 to LSL ObjectGrab before camera orbit", style = MaterialTheme.typography.labelSmall.copy(color = tokens.textSecondary))
            }
            Switch(
                checked = state.design.hudTouchCaptureEnabled,
                onCheckedChange = { client.toggleHudTouchCapture() },
                colors = SwitchDefaults.colors(checkedThumbColor = tokens.onAccent, checkedTrackColor = tokens.accentPrimary)
            )
        }

        Column {
            Text(
                text = "Global Attachment HUD Scale: ${(state.design.hudGlobalScale * 100).toInt()}%",
                style = MaterialTheme.typography.labelMedium.copy(color = tokens.textSecondary)
            )
            Slider(
                value = state.design.hudGlobalScale,
                onValueChange = client::setHudGlobalScale,
                valueRange = 0.55f..1.45f,
                colors = SliderDefaults.colors(thumbColor = tokens.accentPrimary, activeTrackColor = tokens.accentPrimary)
            )
        }

        if (huds.isEmpty()) {
            Text(
                text = "No Avatar HUD attachments worn right now. Open Inventory -> Worn & HUDs to attach a HUD to slots 31–38.",
                style = MaterialTheme.typography.bodySmall.copy(color = tokens.textMuted)
            )
        } else {
            huds.forEach { hud ->
                val slot = HudAttachmentPoint.fromSlotId(hud.attachmentPoint)
                val slotState = state.hudSlotStates[hud.attachmentPoint] ?: AvatarHudSlotState(hud.attachmentPoint)
                val cardShape = RoundedCornerShape(tokens.buttonRadius.coerceAtMost(12.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(cardShape)
                        .background(tokens.surfaceElevated.copy(alpha = 0.8f))
                        .border(1.dp, tokens.borderHairline, cardShape)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(hud.name, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold, color = tokens.textPrimary))
                            Text(
                                text = "Slot ${hud.attachmentPoint} (${slot?.label ?: "HUD"}) • Scale ${(slotState.scale * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, color = tokens.accentSecondary)
                            )
                        }
                        IconButton(onClick = { client.toggleHudSlotVisible(hud.attachmentPoint) }) {
                            Icon(
                                imageVector = if (slotState.visible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                contentDescription = "Toggle HUD visibility",
                                tint = if (slotState.visible) tokens.accentPrimary else tokens.textMuted
                            )
                        }
                        LinkpointStatusChip(
                            label = if (slotState.minimized) "Expand" else "Minimize",
                            color = if (slotState.minimized) tokens.accentTertiary else tokens.accentPrimary,
                            onClick = { client.toggleHudSlotMinimized(hud.attachmentPoint) }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Slider(
                            value = slotState.scale,
                            onValueChange = { client.updateHudSlotScale(hud.attachmentPoint, it) },
                            valueRange = 0.55f..1.45f,
                            colors = SliderDefaults.colors(thumbColor = tokens.accentSecondary, activeTrackColor = tokens.accentSecondary),
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { client.nudgeHudSlot(hud.attachmentPoint, -0.04f, 0f) }, modifier = Modifier.size(34.dp)) {
                            Text("←", color = tokens.accentPrimary, fontWeight = FontWeight.Bold)
                        }
                        IconButton(onClick = { client.nudgeHudSlot(hud.attachmentPoint, 0.04f, 0f) }, modifier = Modifier.size(34.dp)) {
                            Text("→", color = tokens.accentPrimary, fontWeight = FontWeight.Bold)
                        }
                        IconButton(onClick = { client.nudgeHudSlot(hud.attachmentPoint, 0f, -0.04f) }, modifier = Modifier.size(34.dp)) {
                            Text("↑", color = tokens.accentPrimary, fontWeight = FontWeight.Bold)
                        }
                        IconButton(onClick = { client.nudgeHudSlot(hud.attachmentPoint, 0f, 0.04f) }, modifier = Modifier.size(34.dp)) {
                            Text("↓", color = tokens.accentPrimary, fontWeight = FontWeight.Bold)
                        }
                        IconButton(onClick = { client.resetHudSlot(hud.attachmentPoint) }, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Default.RestartAlt, contentDescription = "Reset HUD slot", tint = tokens.textSecondary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DesignStudioContent(
    state: ViewerState,
    client: ViewerClient,
    onClose: () -> Unit
) = LayoutDesignStudioContent(state = state, client = client, onClose = onClose)

/**
 * Live Personal Layout & Design Studio — lets residents switch between all 6
 * `linkpoint-design` layout packs (Polished, Terminal, Sweep Console / LCARS, Metro,
 * Rule & Rail, and Press), browse 32 WCAG-verified Ktheme palettes across 4 aesthetic
 * families, edit chrome placement, reorder pinned Dock tools, and save personal presets.
 */
@Composable
fun LayoutDesignStudioContent(
    state: ViewerState,
    client: ViewerClient,
    onClose: () -> Unit
) {
    val tokens = LocalLinkpointDesign.current
    var tab by remember { mutableIntStateOf(0) } // 0 = Layouts & Kthemes, 1 = Layout & Chrome, 2 = Tools & World
    val audit = remember(tokens) { LinkpointContrast.auditTokens(tokens) }
    val activeKtheme = remember(state.design.kthemeId) { KthemeCatalog.findById(state.design.kthemeId) }
    val bodyScroll = remember(tab) { ScrollState(0) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 395.dp)
            .testTag("design_studio_floater"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        LinkpointFloaterHeader(
            title = "Personal Layout & Design Studio",
            subtitle = "${state.design.designLanguage.displayName} • ${activeKtheme?.name ?: state.design.accentPreset.label} • WCAG ${"%.1f".format(audit.textOnFloater)}:1",
            lcarsCode = "07-SYS",
            onClose = onClose
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LinkpointStatusChip("Layouts & Kthemes", if (tab == 0) tokens.accentPrimary else tokens.textMuted, onClick = { tab = 0 })
            LinkpointStatusChip("Layout & Ergonomics", if (tab == 1) tokens.accentPrimary else tokens.textMuted, onClick = { tab = 1 })
            LinkpointStatusChip("Dock Tools & Sky", if (tab == 2) tokens.accentPrimary else tokens.textMuted, onClick = { tab = 2 })
            LinkpointStatusChip("Theme", if (tab == 0) tokens.accentPrimary else tokens.textMuted, onClick = { tab = 0 })
            LinkpointStatusChip("Layout", if (tab == 1) tokens.accentPrimary else tokens.textMuted, onClick = { tab = 1 })
            LinkpointStatusChip("Dock & Sky", if (tab == 2) tokens.accentPrimary else tokens.textMuted, onClick = { tab = 2 })
            LinkpointStatusChip(
                label = if (state.rlvSnapshot.activeRuleCount > 0) "RLVa (${state.rlvSnapshot.activeRuleCount})" else "RLVa",
                color = when {
                    tab == 3 -> tokens.accentPrimary
                    state.rlvSnapshot.activeRuleCount > 0 -> tokens.statusWarning
                    else -> tokens.textMuted
                },
                onClick = { tab = 3 },
                modifier = Modifier.testTag("studio_tab_rlva")
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(bodyScroll),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (tab) {
            0 -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("6 Layout Languages", style = MaterialTheme.typography.titleSmall.copy(color = tokens.textPrimary))
                    LinkpointStatusChip(
                        label = if (audit.passesAllAA) "WCAG AA PASS (${"%.1f".format(audit.textOnFloater)}:1)" else "Contrast ${"%.1f".format(audit.textOnFloater)}:1",
                        color = if (audit.passesAllAA) tokens.statusOnline else tokens.statusWarning,
                        modifier = Modifier.testTag("wcag_audit_badge")
                    )
                }

                if (tokens.language == DesignLanguage.LCARS) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        LcarsUnboxedReadout(label = "FIELD", value = "#000000", accentColor = tokens.accentPrimary)
                        LcarsUnboxedReadout(label = "CONTRAST", value = "${"%.1f".format(audit.textOnCanvas)}:1", accentColor = tokens.accentSecondary)
                        LcarsUnboxedReadout(label = "KTHEME", value = (activeKtheme?.id ?: "DEFAULT").take(10).uppercase(), accentColor = tokens.accentTertiary)
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    DesignLanguage.entries.forEach { lang ->
                        val active = state.design.designLanguage == lang
                        val shape = RoundedCornerShape(tokens.buttonRadius.coerceAtMost(10.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(shape)
                                .background(if (active) tokens.accentPrimary.copy(alpha = 0.18f) else tokens.surfaceElevated.copy(alpha = 0.7f))
                                .border(if (active) 1.5.dp else 1.dp, if (active) tokens.accentPrimary else tokens.borderHairline, shape)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(lang.displayName, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold, color = tokens.textPrimary))
                                Text(lang.tagline, style = MaterialTheme.typography.labelSmall.copy(color = tokens.textSecondary))
                            }
                            LinkpointStatusChip(
                                label = if (active) "Active" else "Apply",
                                color = if (active) tokens.statusOnline else tokens.accentPrimary,
                                onClick = { client.setDesignLanguage(lang) },
                                modifier = Modifier.testTag("studio_lang_${lang.name.lowercase()}")
                            )
                        }
                    }
                }

                Text(
                    text = "Ktheme Palettes (${KthemeCatalog.ALL.size} across 4 Families)",
                    style = MaterialTheme.typography.titleSmall.copy(color = tokens.textPrimary)
                )
                KthemeFamily.entries.forEach { family ->
                    val familyPalettes = KthemeCatalog.byFamily(family)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "${family.displayName} — ${family.subtitle}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = tokens.monoFont,
                                color = tokens.accentSecondary,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            familyPalettes.forEach { palette ->
                                val selected = state.design.kthemeId.equals(palette.id, ignoreCase = true)
                                LinkpointStatusChip(
                                    label = palette.name,
                                    color = if (selected) tokens.statusOnline else palette.accentPrimary,
                                    onClick = { client.setKthemePalette(palette.id) },
                                    modifier = Modifier.testTag("ktheme_chip_${palette.id}")
                                )
                            }
                        }
                    }
                }

                Text("Quick Accent Override", style = MaterialTheme.typography.titleSmall.copy(color = tokens.textPrimary))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AccentPreset.entries.forEach { preset ->
                        LinkpointStatusChip(
                            label = preset.label,
                            color = if (state.design.kthemeId.isBlank() && state.design.accentPreset == preset) tokens.accentPrimary else tokens.textMuted,
                            onClick = { client.setAccentPreset(preset) }
                        )
                    }
                }

                if (state.design.designLanguage != DesignLanguage.LCARS) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Daylight Light Posture", style = MaterialTheme.typography.bodyMedium.copy(color = tokens.textPrimary))
                        Switch(
                            checked = state.design.useLightPosture,
                            onCheckedChange = client::setLightPosture,
                            colors = SwitchDefaults.colors(checkedTrackColor = tokens.accentPrimary)
                        )
                    }
                }

                Text("Starter & Personal Presets", style = MaterialTheme.typography.titleSmall.copy(color = tokens.textPrimary))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DesignPresets.STARTERS.forEach { preset ->
                        LinkpointStatusChip(
                            label = preset.name,
                            color = tokens.accentSecondary,
                            onClick = { client.applyStarterPreset(preset) }
                        )
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LinkpointActionButton(
                        text = "Save Mine",
                        icon = Icons.Default.Save,
                        onClick = client::saveAsCustomPreset,
                        primary = true,
                        modifier = Modifier.weight(1f)
                    )
                    if (state.hasCustomPreset) {
                        LinkpointActionButton(
                            text = "Load Mine",
                            onClick = client::loadCustomPreset,
                            primary = false,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    LinkpointActionButton(
                        text = "Reset",
                        icon = Icons.Default.RestartAlt,
                        onClick = client::resetDesignToDefault,
                        primary = false,
                        modifier = Modifier.weight(0.85f)
                    )
                }
            }

            1 -> {
                Text("Action Dock Edge", style = MaterialTheme.typography.titleSmall.copy(color = tokens.textPrimary))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DockPosition.entries.forEach { pos ->
                        LinkpointStatusChip(
                            label = pos.label,
                            color = if (state.design.dockPosition == pos) tokens.accentPrimary else tokens.textMuted,
                            onClick = { client.setDockPosition(pos) }
                        )
                    }
                }

                Text("Telemetry Bar Placement", style = MaterialTheme.typography.titleSmall.copy(color = tokens.textPrimary))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TelemetryPosition.entries.forEach { pos ->
                        LinkpointStatusChip(
                            label = pos.label,
                            color = if (state.design.telemetryPosition == pos) tokens.accentPrimary else tokens.textMuted,
                            onClick = { client.setTelemetryPosition(pos) }
                        )
                    }
                }

                Text("Movement Pad Handedness", style = MaterialTheme.typography.titleSmall.copy(color = tokens.textPrimary))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    JoystickSide.entries.forEach { side ->
                        LinkpointStatusChip(
                            label = side.label,
                            color = if (state.design.joystickSide == side) tokens.accentPrimary else tokens.textMuted,
                            onClick = { client.setJoystickSide(side) }
                        )
                    }
                }

                Text("UI Density", style = MaterialTheme.typography.titleSmall.copy(color = tokens.textPrimary))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    UiDensity.entries.forEach { d ->
                        LinkpointStatusChip(
                            label = d.label,
                            color = if (state.design.uiDensity == d) tokens.accentPrimary else tokens.textMuted,
                            onClick = { client.setUiDensity(d) }
                        )
                    }
                }

                Text("Panel Glass Opacity: ${(state.design.panelOpacity * 100).toInt()}%", style = MaterialTheme.typography.labelMedium.copy(color = tokens.textSecondary))
                Slider(
                    value = state.design.panelOpacity,
                    onValueChange = client::setPanelOpacity,
                    valueRange = 0.55f..1.0f,
                    colors = SliderDefaults.colors(thumbColor = tokens.accentPrimary, activeTrackColor = tokens.accentPrimary)
                )

                Text("Joystick Scale: ${(state.design.joystickScale * 100).toInt()}%", style = MaterialTheme.typography.labelMedium.copy(color = tokens.textSecondary))
                Slider(
                    value = state.design.joystickScale,
                    onValueChange = client::setJoystickScale,
                    valueRange = 0.75f..1.35f,
                    colors = SliderDefaults.colors(thumbColor = tokens.accentSecondary, activeTrackColor = tokens.accentSecondary)
                )
            }

            2 -> {
                Text("WindLight / EEP Atmosphere", style = MaterialTheme.typography.titleSmall.copy(color = tokens.textPrimary))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EnvironmentPreset.entries.forEach { env ->
                        LinkpointStatusChip(
                            label = env.label,
                            color = if (state.design.environmentPreset == env) tokens.accentTertiary else tokens.textMuted,
                            onClick = { client.setEnvironmentPreset(env) }
                        )
                    }
                }

                Text("Draw Distance: ${state.design.drawDistance.toInt()}m", style = MaterialTheme.typography.labelMedium.copy(color = tokens.textSecondary))
                Slider(
                    value = state.design.drawDistance,
                    onValueChange = client::setDrawDistance,
                    valueRange = 48f..256f,
                    colors = SliderDefaults.colors(thumbColor = tokens.accentPrimary, activeTrackColor = tokens.accentPrimary)
                )

                Text("Pinned Dock Tools & Order", style = MaterialTheme.typography.titleSmall.copy(color = tokens.textPrimary))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    DockToolId.entries.forEach { tool ->
                        val pinned = tool in state.design.pinnedTools
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(tokens.surfaceElevated.copy(alpha = 0.72f))
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${tool.shortLabel} (${tool.lcarsCode})",
                                style = MaterialTheme.typography.bodySmall.copy(color = tokens.textPrimary)
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (pinned) {
                                    IconButton(onClick = { client.movePinnedTool(tool, -1) }, modifier = Modifier.size(36.dp)) {
                                        Icon(Icons.Default.ArrowUpward, contentDescription = "Move tool up", tint = tokens.accentPrimary, modifier = Modifier.size(16.dp))
                                    }
                                    IconButton(onClick = { client.movePinnedTool(tool, 1) }, modifier = Modifier.size(36.dp)) {
                                        Icon(Icons.Default.ArrowDownward, contentDescription = "Move tool down", tint = tokens.accentPrimary, modifier = Modifier.size(16.dp))
                                    }
                                }
                                Spacer(Modifier.width(4.dp))
                                LinkpointStatusChip(
                                    label = if (pinned) "Pinned" else "Hidden",
                                    color = if (pinned) tokens.statusOnline else tokens.textMuted,
                                    onClick = { client.togglePinnedTool(tool) }
                                )
                            }
                        }
                    }
                }
            }

            3 -> {
                RlvStatusPanel(state = state, client = client)
            }
        }
    }
}
