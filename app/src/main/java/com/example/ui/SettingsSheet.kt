package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.GameSettings
import com.example.ui.theme.BrassPrimary
import com.example.ui.theme.CharcoalSurfaceSolid
import com.example.ui.theme.MistText
import com.example.ui.theme.ParchmentText
import com.example.ui.theme.SlateBorder
import java.util.Locale

@Composable
fun SettingsOverlay(
    settings: GameSettings,
    playerTriangleCount: Int,
    dummyTriangleCount: Int,
    onSettingsChange: (GameSettings) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xA80C0F14))
            .clickable(onClick = onDismiss)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = CharcoalSurfaceSolid,
            shape = RoundedCornerShape(18.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, SlateBorder),
            tonalElevation = 8.dp,
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .clickable(enabled = false, onClick = {})
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = ParchmentText
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_close_settings),
                            tint = ParchmentText
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.settings_controls_hint_classic),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MistText
                )

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = Color(0x288B94A3))
                Spacer(modifier = Modifier.height(12.dp))

                // Camera sensitivity slider
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.settings_sensitivity),
                        style = MaterialTheme.typography.titleMedium,
                        color = ParchmentText
                    )
                    Text(
                        text = String.format(Locale.US, "%.1fx", settings.cameraSensitivity),
                        style = MaterialTheme.typography.labelLarge,
                        color = BrassPrimary
                    )
                }
                Slider(
                    value = settings.cameraSensitivity,
                    onValueChange = { onSettingsChange(settings.copy(cameraSensitivity = it)) },
                    valueRange = 0.4f..2.0f,
                    colors = SliderDefaults.colors(
                        thumbColor = BrassPrimary,
                        activeTrackColor = BrassPrimary,
                        inactiveTrackColor = Color(0x448B94A3)
                    ),
                    modifier = Modifier.testTag("sensitivity_slider")
                )

                SettingToggleRow(
                    label = stringResource(R.string.settings_patrol_guards),
                    checked = settings.guardsEnabled,
                    onCheckedChange = { onSettingsChange(settings.copy(guardsEnabled = it)) },
                    testTag = "toggle_guards"
                )
                SettingToggleRow(
                    label = stringResource(R.string.settings_climb_guides),
                    checked = settings.highlightClimbLedges,
                    onCheckedChange = { onSettingsChange(settings.copy(highlightClimbLedges = it)) },
                    testTag = "toggle_climb_guides"
                )
                SettingToggleRow(
                    label = stringResource(R.string.settings_telemetry),
                    checked = settings.showTelemetry,
                    onCheckedChange = { onSettingsChange(settings.copy(showTelemetry = it)) },
                    testTag = "toggle_telemetry"
                )
                SettingToggleRow(
                    label = stringResource(R.string.settings_auto_recenter),
                    checked = settings.gentleCameraFollow,
                    onCheckedChange = { onSettingsChange(settings.copy(gentleCameraFollow = it)) },
                    testTag = "toggle_camera_follow"
                )
                SettingToggleRow(
                    label = stringResource(R.string.settings_draw_weapons),
                    checked = settings.weaponsDrawn,
                    onCheckedChange = { onSettingsChange(settings.copy(weaponsDrawn = it)) },
                    testTag = "toggle_draw_weapons"
                )
                SettingToggleRow(
                    label = stringResource(R.string.settings_invert_y),
                    checked = settings.invertY,
                    onCheckedChange = { onSettingsChange(settings.copy(invertY = it)) },
                    testTag = "toggle_invert_y"
                )

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = Color(0x288B94A3))
                Spacer(modifier = Modifier.height(14.dp))

                // Character reference sheet card using the attached image
                Text(
                    text = stringResource(R.string.settings_reference_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = BrassPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.settings_reference_desc, playerTriangleCount, dummyTriangleCount),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MistText
                )
                Spacer(modifier = Modifier.height(10.dp))
                Image(
                    painter = painterResource(id = R.drawable.character_reference),
                    contentDescription = stringResource(R.string.cd_character_reference),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1.38f)
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, SlateBorder, RoundedCornerShape(12.dp))
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.settings_running_ref_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = BrassPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Image(
                    painter = painterResource(id = R.drawable.running_reference),
                    contentDescription = stringResource(R.string.cd_running_reference),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1.25f)
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, SlateBorder, RoundedCornerShape(12.dp))
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.settings_wall_ref_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = BrassPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Image(
                    painter = painterResource(id = R.drawable.wall_lean_reference),
                    contentDescription = stringResource(R.string.cd_wall_reference),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(0.95f)
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, SlateBorder, RoundedCornerShape(12.dp))
                )
                Spacer(modifier = Modifier.height(4.dp))
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = ParchmentText,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFF1B140A),
                checkedTrackColor = BrassPrimary,
                uncheckedThumbColor = MistText,
                uncheckedTrackColor = Color(0x448B94A3)
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}
