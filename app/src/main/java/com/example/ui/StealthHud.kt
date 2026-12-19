package com.example.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.ContextPrompt
import com.example.game.GameEngine
import com.example.game.GameSettings
import com.example.game.HudSnapshot
import com.example.game.PlayerActionState
import com.example.game.StealthLevel
import com.example.ui.theme.BrassContainer
import com.example.ui.theme.BrassPrimary
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.ClimbCyan
import com.example.ui.theme.CoverDashYellow
import com.example.ui.theme.DustSand
import com.example.ui.theme.MistText
import com.example.ui.theme.ParchmentText
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.StealthCaution
import com.example.ui.theme.StealthDetected
import com.example.ui.theme.StealthHidden
import com.example.ui.theme.StealthShadow
import java.util.Locale
import kotlin.math.hypot

private val JOYSTICK_TICK_DIRS = arrayOf(
    Offset(0f, -1f),
    Offset(0f, 1f),
    Offset(-1f, 0f),
    Offset(1f, 0f)
)

@Composable
fun StealthHud(
    engine: GameEngine,
    snapshot: HudSnapshot,
    settings: GameSettings,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    var sprintHeld by remember { mutableStateOf(false) }
    var activeLookPos by remember { mutableStateOf<Offset?>(null) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val compactWidth = maxWidth < 520.dp
        val joystickSize = if (compactWidth) 114.dp else 132.dp
        val primaryBtnSize = if (compactWidth) 60.dp else 70.dp
        val secondaryBtnSize = if (compactWidth) 50.dp else 56.dp
        val camCd = stringResource(R.string.cd_camera_pad)

        // Full-screen true MULTI-TOUCH camera look layer:
        // Tracks every unconsumed pointer independently so movement joystick + action buttons + camera look
        // all work simultaneously with zero stolen touches!
        Box(
            modifier = Modifier
                .fillMaxSize()
                .semantics { contentDescription = camCd }
                .testTag("camera_drag_surface")
                .pointerInput(Unit) {
                    val activeCamPointers = mutableSetOf<PointerId>()
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            var primaryLook: Offset? = null
                            val midX = size.width * 0.5f
                            for (change in event.changes) {
                                if (change.isConsumed) {
                                    activeCamPointers.remove(change.id)
                                    continue
                                }
                                if (change.pressed) {
                                    if (activeCamPointers.contains(change.id)) {
                                        val delta = change.positionChange()
                                        if (delta.x != 0f || delta.y != 0f) {
                                            engine.addCameraDrag(delta.x, delta.y)
                                            change.consume()
                                        }
                                        primaryLook = change.position
                                    } else {
                                        // Standard camera orbit: right half and upper screen
                                        val onCameraSide = change.position.x >= midX * 0.65f || change.position.y <= size.height * 0.65f
                                        if (onCameraSide) {
                                            activeCamPointers.add(change.id)
                                            primaryLook = change.position
                                        }
                                    }
                                } else {
                                    activeCamPointers.remove(change.id)
                                }
                            }
                            activeLookPos = if (activeCamPointers.isEmpty()) null else primaryLook
                        }
                    }
                }
        )

        // Subtle floating touch-look reticle ring while dragging the camera
        val lookOffset = activeLookPos
        if (lookOffset != null) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    color = BrassPrimary.copy(alpha = 0.22f),
                    radius = 28.dp.toPx(),
                    center = lookOffset,
                    style = Stroke(width = 1.6.dp.toPx())
                )
                drawCircle(
                    color = BrassPrimary.copy(alpha = 0.45f),
                    radius = 4.dp.toPx(),
                    center = lookOffset
                )
            }
        }

        // Subtle vignette edge framing around top/bottom for readability over twilight sky
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0x660B0D12), Color.Transparent)
                    )
                )
        )

        // Safe-area HUD chrome
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            // ===== TOP BAR =====
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Top-Left: Compact title & optional live telemetry
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        color = CharcoalSurface,
                        shape = RoundedCornerShape(10.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, SlateBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(BrassPrimary)
                            )
                            Text(
                                text = stringResource(R.string.app_name).uppercase(Locale.getDefault()),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = com.example.ui.theme.CinzelFontFamily,
                                    letterSpacing = 1.4.sp
                                ),
                                color = ParchmentText
                            )
                        }
                    }

                    if (settings.showTelemetry) {
                        TelemetryChip(snapshot = snapshot)
                    }
                }

                // Top-Center: Stealth Visibility Eye Pill
                StealthIndicatorPill(
                    stealthLevel = snapshot.stealthLevel,
                    detectionProgress = snapshot.detectionProgress,
                    isLowCeiling = snapshot.isLowCeiling,
                    modifier = Modifier.testTag("stealth_indicator_pill")
                )

                // Top-Right: Shoulder Swap, Recenter, Reset, Settings
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TopIconControl(
                        icon = StealthIcons.SwapHoriz,
                        contentDescription = stringResource(R.string.action_shoulder),
                        badgeText = if (snapshot.shoulderRight) "R" else "L",
                        onClick = { engine.toggleShoulder() },
                        testTag = "shoulder_swap_button"
                    )
                    if (!compactWidth) {
                        TopIconControl(
                            icon = StealthIcons.CenterFocusStrong,
                            contentDescription = stringResource(R.string.action_recenter),
                            onClick = { engine.recenterCamera() },
                            testTag = "recenter_camera_button"
                        )
                    }
                    TopIconControl(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.action_reset),
                        onClick = { engine.resetPlayer() },
                        testTag = "reset_position_button"
                    )
                    TopIconControl(
                        icon = Icons.Rounded.Settings,
                        contentDescription = stringResource(R.string.action_settings),
                        onClick = onOpenSettings,
                        testTag = "settings_button"
                    )
                }
            }

            // Subtle over-the-shoulder center focus dot (yellow ring on cover dash lock, sand/red when aiming dust bag)
            when {
                snapshot.isAimingDustBag -> {
                    val aimTint = if (snapshot.dustAimHitEnemy) StealthDetected else DustSand
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(22.dp)
                            .clip(CircleShape)
                            .border(1.8.dp, aimTint.copy(alpha = 0.90f), CircleShape)
                    )
                }
                snapshot.canCoverDash -> {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(20.dp)
                            .clip(CircleShape)
                            .border(1.8.dp, CoverDashYellow.copy(alpha = 0.92f), CircleShape)
                    )
                }
                else -> {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(Color(0x55F3ECE0))
                    )
                }
            }

            // Subtle aiming banner floating cleanly at lower center while holding Dust Bomb
            if (snapshot.isAimingDustBag) {
                val aimAccent = if (snapshot.dustAimHitEnemy) StealthDetected else DustSand
                Surface(
                    color = CharcoalSurface,
                    shape = RoundedCornerShape(16.dp),
                    border = androidx.compose.foundation.BorderStroke(1.2.dp, aimAccent),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 26.dp)
                        .minimumInteractiveComponentSize()
                        .clickable { engine.cancelDustBagAim() }
                        .testTag("cancel_aim_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.hud_dust_cancel),
                            tint = aimAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.hud_dust_cancel),
                            style = MaterialTheme.typography.labelLarge,
                            color = aimAccent
                        )
                    }
                }
            } else if (snapshot.contextPrompt != ContextPrompt.NONE) {
                // Context Climb/Vault/Cover/Dash/Turn hint chip floating gently near lower center
                val promptAccent = when (snapshot.contextPrompt) {
                    ContextPrompt.COVER, ContextPrompt.CORNER_TURN -> BrassPrimary
                    ContextPrompt.COVER_DASH -> CoverDashYellow
                    else -> ClimbCyan
                }
                val promptIcon = when (snapshot.contextPrompt) {
                    ContextPrompt.COVER -> StealthIcons.Shield
                    ContextPrompt.CORNER_TURN -> if (snapshot.cornerTurnRight) StealthIcons.TurnRight else StealthIcons.TurnLeft
                    ContextPrompt.COVER_DASH -> Icons.AutoMirrored.Rounded.ArrowForward
                    else -> StealthIcons.FilterHdr
                }
                val promptText = when (snapshot.contextPrompt) {
                    ContextPrompt.VAULT -> stringResource(R.string.hud_vault_prompt)
                    ContextPrompt.CLIMB -> stringResource(R.string.hud_climb_prompt)
                    ContextPrompt.COVER -> stringResource(R.string.hud_cover_prompt)
                    ContextPrompt.CORNER_TURN -> stringResource(R.string.hud_corner_turn_prompt)
                    ContextPrompt.COVER_DASH -> stringResource(R.string.hud_cover_dash_prompt, snapshot.coverDashDistMeters)
                    ContextPrompt.NONE -> ""
                }
                val chipClickable = snapshot.contextPrompt == ContextPrompt.COVER_DASH ||
                    snapshot.contextPrompt == ContextPrompt.CORNER_TURN
                Surface(
                    color = CharcoalSurface,
                    shape = RoundedCornerShape(16.dp),
                    border = androidx.compose.foundation.BorderStroke(1.2.dp, promptAccent),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 26.dp)
                        .then(
                            if (chipClickable) {
                                Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable {
                                        if (snapshot.contextPrompt == ContextPrompt.CORNER_TURN) {
                                            engine.triggerCornerTurn()
                                        } else {
                                            engine.triggerCoverDash()
                                        }
                                    }
                            } else Modifier
                        )
                        .testTag("context_prompt_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = promptIcon,
                            contentDescription = null,
                            tint = promptAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = promptText,
                            style = MaterialTheme.typography.labelLarge,
                            color = promptAccent
                        )
                    }
                }
            }

            val isClimbContext = snapshot.contextPrompt == ContextPrompt.CLIMB ||
                snapshot.contextPrompt == ContextPrompt.VAULT ||
                snapshot.actionState == PlayerActionState.CLIMB
            val isAimingBomb = snapshot.isAimingDustBag
            val showCoverButton = isAimingBomb ||
                snapshot.isWallLeaning ||
                snapshot.canWallLean ||
                snapshot.canCoverDash ||
                snapshot.canCornerTurn
            val isCoverHighlighted = isAimingBomb ||
                snapshot.isWallLeaning ||
                snapshot.canWallLean ||
                snapshot.canCoverDash ||
                snapshot.canCornerTurn
            val coverBtnIcon = when {
                isAimingBomb -> StealthIcons.BlurOn
                snapshot.canCornerTurn -> if (snapshot.cornerTurnRight) StealthIcons.TurnRight else StealthIcons.TurnLeft
                snapshot.canCoverDash -> Icons.AutoMirrored.Rounded.ArrowForward
                else -> StealthIcons.Shield
            }
            val coverBtnLabel = when {
                isAimingBomb -> stringResource(R.string.action_fire)
                snapshot.canCornerTurn -> stringResource(R.string.action_turn)
                snapshot.canCoverDash -> stringResource(R.string.action_dash)
                else -> stringResource(R.string.action_cover)
            }
            val coverBtnColor = when {
                isAimingBomb && snapshot.dustAimHitEnemy -> StealthDetected
                isAimingBomb -> DustSand
                snapshot.canCornerTurn -> BrassPrimary
                snapshot.canCoverDash -> CoverDashYellow
                snapshot.isWallLeaning -> BrassPrimary
                else -> StealthHidden
            }
            val dustBtnIcon = if (isAimingBomb) Icons.Rounded.Close else StealthIcons.BlurOn
            val dustBtnLabel = if (isAimingBomb) {
                stringResource(R.string.hud_dust_cancel)
            } else {
                stringResource(R.string.action_dust)
            }
            val dustBtnColor = if (isAimingBomb) MistText else DustSand

            // ===== CLASSIC CONTROLS: Left Movement Joystick + Right Action Arc, open screen orbits camera =====
            VirtualJoystick(
                size = joystickSize,
                isCrouching = snapshot.isCrouching,
                isSprinting = snapshot.isSprinting,
                onMove = { x, y -> engine.setJoystick(x, y) },
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 6.dp, bottom = 8.dp)
                    .testTag("movement_joystick")
            )

            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 6.dp, bottom = 8.dp)
                    .width(if (compactWidth) 216.dp else 244.dp)
                    .height(if (compactWidth) 142.dp else 160.dp)
            ) {
                TapActionButton(
                    icon = dustBtnIcon,
                    label = dustBtnLabel,
                    size = secondaryBtnSize,
                    active = snapshot.isAimingDustBag,
                    activeColor = dustBtnColor,
                    onClick = { engine.toggleDustBagAimOrThrow() },
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 6.dp, top = 18.dp)
                        .testTag("dust_bag_button")
                )

                if (showCoverButton) {
                    TapActionButton(
                        icon = coverBtnIcon,
                        label = coverBtnLabel,
                        size = secondaryBtnSize,
                        active = isCoverHighlighted,
                        activeColor = coverBtnColor,
                        onClick = { engine.toggleWallCover() },
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(start = 8.dp)
                            .testTag("cover_button")
                    )
                }

                HoldActionButton(
                    icon = StealthIcons.DirectionsRun,
                    label = stringResource(R.string.action_sprint),
                    size = secondaryBtnSize,
                    active = sprintHeld || snapshot.isSprinting,
                    activeColor = BrassPrimary,
                    onHeldChange = { held ->
                        sprintHeld = held
                        engine.setSprintHeld(held)
                    },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 4.dp)
                        .testTag("sprint_button")
                )

                TapActionButton(
                    icon = if (snapshot.isLowCeiling) StealthIcons.Lock else StealthIcons.AccessibilityNew,
                    label = stringResource(R.string.action_crouch),
                    size = secondaryBtnSize,
                    active = snapshot.isCrouching,
                    activeColor = StealthHidden,
                    onClick = { engine.toggleCrouch() },
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(bottom = 2.dp, start = 48.dp)
                        .testTag("crouch_button")
                )

                if (isClimbContext) {
                    TapActionButton(
                        icon = StealthIcons.FilterHdr,
                        label = when (snapshot.contextPrompt) {
                            ContextPrompt.CLIMB -> stringResource(R.string.action_climb)
                            else -> stringResource(R.string.hud_vault_prompt)
                        },
                        size = primaryBtnSize,
                        active = true,
                        activeColor = ClimbCyan,
                        emphasized = true,
                        onClick = { engine.triggerJumpOrClimb() },
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .testTag("jump_climb_button")
                    )
                }
            }
        }
    }
}

@Composable
private fun TelemetryChip(snapshot: HudSnapshot) {
    val stateLabel = when (snapshot.actionState) {
        PlayerActionState.IDLE -> stringResource(R.string.hud_state_idle)
        PlayerActionState.WALK -> stringResource(R.string.hud_state_walk)
        PlayerActionState.RUN -> stringResource(R.string.hud_state_run)
        PlayerActionState.CROUCH_IDLE -> stringResource(R.string.hud_state_crouch)
        PlayerActionState.CROUCH_WALK -> stringResource(R.string.hud_state_sneak)
        PlayerActionState.CLIMB -> stringResource(R.string.hud_state_climb)
        PlayerActionState.MANTLE -> stringResource(R.string.hud_state_mantle)
        PlayerActionState.WALL_LEAN -> stringResource(R.string.hud_state_cover)
        PlayerActionState.WALL_LEAN_CROUCH -> stringResource(R.string.hud_state_cover_crouch)
        PlayerActionState.COVER_DASH -> stringResource(R.string.hud_state_cover_dash)
        PlayerActionState.JUMP, PlayerActionState.FALL -> stringResource(R.string.hud_state_air)
    }
    Surface(
        color = Color(0xAA14181F),
        shape = RoundedCornerShape(8.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x388B94A3))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stateLabel,
                style = MaterialTheme.typography.labelSmall,
                color = when (snapshot.actionState) {
                    PlayerActionState.RUN, PlayerActionState.WALL_LEAN -> BrassPrimary
                    PlayerActionState.COVER_DASH -> CoverDashYellow
                    PlayerActionState.CLIMB, PlayerActionState.MANTLE -> ClimbCyan
                    PlayerActionState.CROUCH_IDLE, PlayerActionState.CROUCH_WALK, PlayerActionState.WALL_LEAN_CROUCH -> StealthHidden
                    else -> ParchmentText
                }
            )
            Text(
                text = String.format(Locale.US, "%.1f m/s", snapshot.speedMps),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = MistText
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = StealthIcons.Height,
                    contentDescription = null,
                    tint = MistText,
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = String.format(Locale.US, "%.1fm", snapshot.heightMeters),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = MistText
                )
            }
        }
    }
}

@Composable
private fun StealthIndicatorPill(
    stealthLevel: StealthLevel,
    detectionProgress: Float,
    isLowCeiling: Boolean,
    modifier: Modifier = Modifier
) {
    val targetColor = when (stealthLevel) {
        StealthLevel.HIDDEN -> StealthHidden
        StealthLevel.LOW_PROFILE -> StealthShadow
        StealthLevel.EXPOSED -> ParchmentText
        StealthLevel.CAUTION -> StealthCaution
        StealthLevel.DETECTED -> StealthDetected
    }
    val accent by animateColorAsState(targetColor, label = "stealth_color")
    val openness by animateFloatAsState(
        targetValue = when (stealthLevel) {
            StealthLevel.HIDDEN -> 0.14f
            StealthLevel.LOW_PROFILE -> 0.42f
            StealthLevel.EXPOSED -> 0.78f
            StealthLevel.CAUTION -> 0.92f
            StealthLevel.DETECTED -> 1.0f
        },
        animationSpec = spring(),
        label = "eye_openness"
    )
    val label = when {
        isLowCeiling && stealthLevel != StealthLevel.DETECTED -> stringResource(R.string.hud_crouch_locked)
        stealthLevel == StealthLevel.HIDDEN -> stringResource(R.string.hud_stealth_hidden)
        stealthLevel == StealthLevel.LOW_PROFILE -> stringResource(R.string.hud_stealth_shadow)
        stealthLevel == StealthLevel.EXPOSED -> stringResource(R.string.hud_stealth_exposed)
        stealthLevel == StealthLevel.CAUTION -> stringResource(R.string.hud_stealth_caution)
        else -> stringResource(R.string.hud_stealth_detected)
    }

    Surface(
        color = CharcoalSurface,
        shape = RoundedCornerShape(20.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val eyePath = remember { Path() }
                Canvas(modifier = Modifier.size(width = 24.dp, height = 14.dp)) {
                    val w = size.width
                    val h = size.height
                    val cy = h * 0.5f
                    val halfOpen = (h * 0.46f) * openness
                    eyePath.reset()
                    eyePath.moveTo(0f, cy)
                    eyePath.quadraticTo(w * 0.5f, cy - halfOpen * 2f, w, cy)
                    eyePath.quadraticTo(w * 0.5f, cy + halfOpen * 2f, 0f, cy)
                    eyePath.close()
                    drawPath(eyePath, color = accent, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
                    if (openness > 0.25f) {
                        drawCircle(
                            color = accent,
                            radius = (2.4f + openness * 1.4f).dp.toPx(),
                            center = Offset(w * 0.5f, cy)
                        )
                    }
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = accent
                )
            }
            if (detectionProgress > 0.04f) {
                Spacer(modifier = Modifier.height(3.dp))
                Canvas(modifier = Modifier.width(84.dp).height(3.dp)) {
                    drawRect(color = Color(0x44FFFFFF))
                    drawRect(
                        color = accent,
                        size = Size(size.width * detectionProgress.coerceIn(0f, 1f), size.height)
                    )
                }
            }
        }
    }
}

@Composable
private fun TopIconControl(
    icon: ImageVector,
    contentDescription: String,
    badgeText: String? = null,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        color = CharcoalSurface,
        shape = CircleShape,
        border = androidx.compose.foundation.BorderStroke(1.dp, SlateBorder)
    ) {
        Box(contentAlignment = Alignment.Center) {
            IconButton(
                onClick = onClick,
                modifier = Modifier.testTag(testTag)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = ParchmentText,
                    modifier = Modifier.size(20.dp)
                )
            }
            if (badgeText != null) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = BrassPrimary,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 6.dp, bottom = 5.dp)
                )
            }
        }
    }
}

@Composable
private fun VirtualJoystick(
    size: Dp,
    isCrouching: Boolean,
    isSprinting: Boolean,
    onMove: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val maxRadiusPx = with(density) { (size * 0.36f).toPx() }
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    val ringAccent by animateColorAsState(
        when {
            isSprinting -> BrassPrimary
            isCrouching -> StealthHidden
            else -> ParchmentText.copy(alpha = 0.72f)
        },
        label = "joy_accent"
    )
    val cdText = stringResource(R.string.cd_joystick)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .semantics { contentDescription = cdText }
            .pointerInput(maxRadiusPx) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = true)
                    val center = Offset(this.size.width * 0.5f, this.size.height * 0.5f)
                    fun emit(pos: Offset) {
                        val delta = pos - center
                        val dist = hypot(delta.x, delta.y)
                        val clamped = if (dist > maxRadiusPx && dist > 0f) {
                            delta * (maxRadiusPx / dist)
                        } else delta
                        knobOffset = clamped
                        onMove(clamped.x / maxRadiusPx, -clamped.y / maxRadiusPx)
                    }
                    emit(down.position)
                    down.consume()
                    drag(down.id) { change ->
                        emit(change.position)
                        change.consume()
                    }
                    knobOffset = Offset.Zero
                    onMove(0f, 0f)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(this.size.width * 0.5f, this.size.height * 0.5f)
            val outerR = this.size.minDimension * 0.48f
            drawCircle(color = Color(0x78141820), radius = outerR, center = c)
            drawCircle(
                color = ringAccent.copy(alpha = 0.42f),
                radius = outerR,
                center = c,
                style = Stroke(width = 1.6.dp.toPx())
            )
            drawCircle(
                color = Color(0x30F3ECE0),
                radius = outerR * 0.62f,
                center = c,
                style = Stroke(width = 1.dp.toPx())
            )
            for (i in JOYSTICK_TICK_DIRS.indices) {
                val dir = JOYSTICK_TICK_DIRS[i]
                drawLine(
                    color = ringAccent.copy(alpha = 0.45f),
                    start = c + dir * (outerR * 0.80f),
                    end = c + dir * (outerR * 0.94f),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
            val knobCenter = c + knobOffset
            drawCircle(color = Color(0xAA11141A), radius = outerR * 0.34f, center = knobCenter)
            drawCircle(
                color = ringAccent,
                radius = outerR * 0.34f,
                center = knobCenter,
                style = Stroke(width = 2.2.dp.toPx())
            )
            drawCircle(
                color = ringAccent.copy(alpha = 0.25f),
                radius = outerR * 0.22f,
                center = knobCenter
            )
        }
    }
}

@Composable
private fun TapActionButton(
    icon: ImageVector,
    label: String,
    size: Dp,
    active: Boolean,
    activeColor: Color,
    emphasized: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor by animateColorAsState(
        if (active) activeColor.copy(alpha = 0.28f) else CharcoalSurface,
        label = "btn_bg"
    )
    val borderColor by animateColorAsState(
        if (active) activeColor else if (emphasized) BrassPrimary.copy(alpha = 0.65f) else SlateBorder,
        label = "btn_border"
    )
    val tint by animateColorAsState(
        if (active) activeColor else ParchmentText,
        label = "btn_tint"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(bgColor)
            .border(width = if (emphasized || active) 2.dp else 1.2.dp, color = borderColor, shape = CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = androidx.compose.material3.ripple(bounded = true, color = activeColor),
                onClick = onClick
            )
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(if (emphasized) 26.dp else 21.dp)
            )
            Text(
                text = label.uppercase(Locale.getDefault()),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = if (emphasized) 9.sp else 8.sp),
                color = tint.copy(alpha = 0.92f)
            )
        }
    }
}

@Composable
private fun HoldActionButton(
    icon: ImageVector,
    label: String,
    size: Dp,
    active: Boolean,
    activeColor: Color,
    onHeldChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor by animateColorAsState(
        if (active) BrassContainer.copy(alpha = 0.6f) else CharcoalSurface,
        label = "hold_bg"
    )
    val borderColor by animateColorAsState(
        if (active) activeColor else SlateBorder,
        label = "hold_border"
    )
    val tint by animateColorAsState(
        if (active) activeColor else ParchmentText,
        label = "hold_tint"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(bgColor)
            .border(width = if (active) 2.dp else 1.2.dp, color = borderColor, shape = CircleShape)
            .semantics { contentDescription = label }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = true)
                    down.consume()
                    onHeldChange(true)
                    waitForUpOrCancellation()
                    onHeldChange(false)
                }
            }
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(21.dp)
            )
            Text(
                text = label.uppercase(Locale.getDefault()),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                color = tint.copy(alpha = 0.92f)
            )
        }
    }
}
