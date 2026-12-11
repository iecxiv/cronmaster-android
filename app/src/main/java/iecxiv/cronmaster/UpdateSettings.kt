package iecxiv.cronmaster

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
internal fun UpdateSettingsCard() {
    val up: UpdateViewModel=viewModel()
    val context=LocalContext.current
    val uriHandler=LocalUriHandler.current
    LaunchedEffect(Unit) { up.autoCheckIfDue() }
    val busy=up.state==UpdateState.CHECKING || up.state==UpdateState.DOWNLOADING
    SharedSettingsCard {
        Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
            SettingsHeading(Icons.Default.SystemUpdate,stringResource(R.string.updates_title),large=true)
            Text(stringResource(R.string.updates_current_version,up.currentVersion.ifBlank { "?" }),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
            Row(verticalAlignment=Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.updates_auto_title))
                    Text(stringResource(R.string.updates_auto_description),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(up.auto,{up.updateAuto(it)})
            }
            when(up.state) {
                UpdateState.CHECKING -> Text(stringResource(R.string.updates_checking),style=MaterialTheme.typography.bodyMedium)
                UpdateState.UP_TO_DATE -> Text(stringResource(R.string.updates_up_to_date),style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.primary)
                UpdateState.AVAILABLE -> Text(stringResource(R.string.updates_available,up.latestVersion),style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.primary)
                UpdateState.DOWNLOADING -> {
                    Text(stringResource(R.string.updates_downloading),style=MaterialTheme.typography.bodyMedium)
                    if(up.progress in 0f..1f) LinearProgressIndicator(progress={up.progress},modifier=Modifier.fillMaxWidth())
                    else LinearProgressIndicator(Modifier.fillMaxWidth())
                }
                UpdateState.READY -> Text(stringResource(R.string.updates_ready,up.latestVersion),style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.primary)
                UpdateState.ERROR -> Text(stringResource(R.string.updates_error,up.error),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.error)
                UpdateState.IDLE -> {}
            }
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick={up.check(true)},enabled=!busy,modifier=Modifier.weight(1f)) {
                    Icon(Icons.Default.Refresh,null,Modifier.size(18.dp));Spacer(Modifier.width(6.dp));Text(stringResource(R.string.updates_check_now))
                }
                if(up.state==UpdateState.AVAILABLE) Button(onClick={up.download()},modifier=Modifier.weight(1f)) {
                    Icon(Icons.Default.Download,null,Modifier.size(18.dp));Spacer(Modifier.width(6.dp));Text(stringResource(R.string.updates_download))
                }
                if(up.state==UpdateState.READY) Button(onClick={up.install(context)},modifier=Modifier.weight(1f)) {
                    Text(stringResource(R.string.updates_install))
                }
            }
            if(up.state==UpdateState.AVAILABLE || up.state==UpdateState.READY) TextButton(onClick={try {uriHandler.openUri(up.releaseUrl)} catch(_: Exception) {}}) {
                Text(stringResource(R.string.updates_release_notes))
            }
        }
    }
}
