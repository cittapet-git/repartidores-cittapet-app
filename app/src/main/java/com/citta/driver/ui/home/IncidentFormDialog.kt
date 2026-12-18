package com.citta.driver.ui.home

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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

/**
 * Incident form for one order. `tipo` is required and free-form; `descripcion` is optional.
 * Allowed before trip start because the backend only checks assignment.
 */
@OptIn(ExperimentalMaterial3Api::class)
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
            Column {
                OutlinedTextField(
                    value = tipo,
                    onValueChange = onTipoChange,
                    label = { Text("Tipo (obligatorio)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                FilterChip(
                    selected = tipo == "lluvia",
                    onClick = { onTipoChange(if (tipo == "lluvia") "" else "lluvia") },
                    label = { Text("Lluvia") },
                )
                OutlinedTextField(
                    value = descripcion,
                    onValueChange = onDescripcionChange,
                    label = { Text("Descripción (opcional)") },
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
            Button(onClick = { onSubmit(photo?.let(IncidentPhoto::encode)) }, enabled = !inFlight && tipo.isNotBlank()) { Text("Enviar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !inFlight) { Text("Cancelar") }
        },
    )
}
