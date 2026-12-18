package com.citta.driver.ui.home

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.citta.driver.domain.orders.IncidentType

/**
 * Incident form for one order. `tipo` is required and picked from [IncidentType]; `descripcion`
 * is optional except for "Otro".
 * Allowed before trip start because the backend only checks assignment.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun IncidentFormDialog(
    orderRef: String,
    tipo: String,
    descripcion: String,
    error: String?,
    inFlight: Boolean,
    onTipoChange: (String) -> Unit,
    onDescripcionChange: (String) -> Unit,
    onSubmit: (photo: String?) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    // Saved: the screen can be recreated while the camera is open.
    var pendingPath by rememberSaveable { mutableStateOf<String?>(null) }
    var photoPath by rememberSaveable { mutableStateOf<String?>(null) }
    val photo = remember(photoPath) { photoPath?.let(IncidentPhoto::load) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { taken ->
        if (taken) photoPath = pendingPath
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Reportar incidencia · $orderRef") },
        text = {
            // Scrolls: chips, description and photo do not fit on small screens.
            Column(Modifier.verticalScroll(rememberScrollState())) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IncidentType.entries.forEach { type ->
                        FilterChip(
                            selected = tipo == type.code,
                            onClick = { onTipoChange(type.code) },
                            label = { Text(type.title) },
                            enabled = !inFlight,
                        )
                    }
                }
                OutlinedTextField(
                    value = descripcion,
                    onValueChange = onDescripcionChange,
                    label = { Text(if (tipo == IncidentType.OTHER.code) "Descripción" else "Descripción (opcional)") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                photo?.let {
                    Image(
                        bitmap = it.asImageBitmap(),
                        contentDescription = "Foto de la incidencia",
                        modifier = Modifier.fillMaxWidth().height(160.dp),
                    )
                }
                OutlinedButton(
                    onClick = {
                        val file = IncidentPhoto.newFile(context)
                        pendingPath = file.absolutePath
                        // A new file replaces the previous photo.
                        photoPath = null
                        camera.launch(IncidentPhoto.uriFor(context, file))
                    },
                    enabled = !inFlight,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(if (photo == null) "Tomar foto" else "Tomar otra foto")
                }
                error?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(it, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSubmit(photo?.let(IncidentPhoto::encode)) }, enabled = !inFlight) { Text("Enviar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !inFlight) { Text("Cancelar") }
        },
    )
}
