package com.parkingmanager.feature.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CardMembership
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.parkingmanager.R
import com.parkingmanager.core.ui.theme.PmColors
import com.parkingmanager.domain.model.AppSettings

@Composable
fun SettingsScreen(
    settings: AppSettings,
    onUpdateSettings: (AppSettings) -> Unit,
    onExportBackup: (Uri) -> Unit,
    onRestoreBackup: (Uri) -> Unit,
    onOpenSubscription: () -> Unit
) {
    var feeText by remember(settings.defaultMonthlyFee) {
        mutableStateOf(settings.defaultMonthlyFee.toString())
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri -> uri?.let(onExportBackup) }

    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let(onRestoreBackup) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PmColors.Bg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(stringResource(R.string.settings_language), fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = PmColors.Mute)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(PmColors.SurfaceAlt)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val hiSel = settings.language == "hi"
            Surface(
                onClick = { onUpdateSettings(settings.copy(language = "hi")) },
                shape = RoundedCornerShape(9.dp),
                color = if (hiSel) PmColors.Surface else Color.Transparent,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    stringResource(R.string.select_hindi),
                    color = if (hiSel) PmColors.Primary else PmColors.Mute,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 10.dp)
                )
            }
            val enSel = settings.language == "en"
            Surface(
                onClick = { onUpdateSettings(settings.copy(language = "en")) },
                shape = RoundedCornerShape(9.dp),
                color = if (enSel) PmColors.Surface else Color.Transparent,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    stringResource(R.string.select_english),
                    color = if (enSel) PmColors.Primary else PmColors.Mute,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 10.dp)
                )
            }
        }

        Text(stringResource(R.string.settings_preferences), fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = PmColors.Mute)
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = PmColors.Surface),
            border = BorderStroke(1.dp, PmColors.Line),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.settings_voice_tts), fontSize = 15.sp, color = PmColors.Ink)
                    Switch(
                        checked = settings.voiceEnabled,
                        onCheckedChange = { onUpdateSettings(settings.copy(voiceEnabled = it)) }
                    )
                }
                HorizontalDivider(color = PmColors.Line)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.settings_notifications), fontSize = 15.sp, color = PmColors.Ink)
                    Switch(
                        checked = settings.notificationEnabled,
                        onCheckedChange = { onUpdateSettings(settings.copy(notificationEnabled = it)) }
                    )
                }
            }
        }

        Text(stringResource(R.string.settings_billing_data), fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = PmColors.Mute)
        OutlinedTextField(
            value = feeText,
            onValueChange = {
                val filtered = it.filter(Char::isDigit)
                feeText = filtered
                filtered.toLongOrNull()?.let { fee ->
                    onUpdateSettings(settings.copy(defaultMonthlyFee = fee))
                }
            },
            label = { Text(stringResource(R.string.settings_default_fee)) },
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = PmColors.Surface,
                unfocusedContainerColor = PmColors.Surface,
                focusedBorderColor = PmColors.Primary,
                unfocusedBorderColor = PmColors.Line
            ),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = PmColors.Surface),
            border = BorderStroke(1.dp, PmColors.Line),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                SettingsActionRow(
                    icon = Icons.Default.Backup,
                    label = stringResource(R.string.settings_backup_export),
                    onClick = { exportLauncher.launch("parking_backup.pmbackup") }
                )
                HorizontalDivider(color = PmColors.Line)
                SettingsActionRow(
                    icon = Icons.Default.Restore,
                    label = stringResource(R.string.settings_backup_restore),
                    onClick = { restoreLauncher.launch(arrayOf("*/*")) }
                )
                HorizontalDivider(color = PmColors.Line)
                SettingsActionRow(
                    icon = Icons.Default.CardMembership,
                    label = stringResource(R.string.settings_subscription),
                    onClick = onOpenSubscription
                )
            }
        }
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(PmColors.SurfaceAlt),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = PmColors.Mute)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(label, fontSize = 15.sp, color = PmColors.Ink, modifier = Modifier.weight(1f))
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = PmColors.Mute)
    }
}
