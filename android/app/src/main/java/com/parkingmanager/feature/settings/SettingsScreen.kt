package com.parkingmanager.feature.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CardMembership
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.parkingmanager.R
import com.parkingmanager.core.ui.components.BigActionButton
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
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(stringResource(R.string.settings_language), fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = { onUpdateSettings(settings.copy(language = "hi")) },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            ) {
                Text(stringResource(R.string.select_hindi), fontSize = 16.sp)
            }
            OutlinedButton(
                onClick = { onUpdateSettings(settings.copy(language = "en")) },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            ) {
                Text(stringResource(R.string.select_english), fontSize = 16.sp)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(stringResource(R.string.settings_voice_tts), fontSize = 18.sp)
            Switch(
                checked = settings.voiceEnabled,
                onCheckedChange = { onUpdateSettings(settings.copy(voiceEnabled = it)) }
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(stringResource(R.string.settings_notifications), fontSize = 18.sp)
            Switch(
                checked = settings.notificationEnabled,
                onCheckedChange = { onUpdateSettings(settings.copy(notificationEnabled = it)) }
            )
        }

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
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(6.dp))
        BigActionButton(
            text = stringResource(R.string.settings_backup_export),
            icon = Icons.Default.Backup,
            onClick = { exportLauncher.launch("parking_backup.pmbackup") }
        )
        BigActionButton(
            text = stringResource(R.string.settings_backup_restore),
            icon = Icons.Default.Restore,
            onClick = { restoreLauncher.launch(arrayOf("*/*")) }
        )
        BigActionButton(
            text = stringResource(R.string.settings_subscription),
            icon = Icons.Default.CardMembership,
            onClick = onOpenSubscription
        )
    }
}

