package com.citta.driver.ui.orderdetail

import com.google.maps.android.compose.CameraPositionState
import com.google.maps.android.compose.MarkerState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import androidx.hilt.navigation.compose.hiltViewModel
import com.citta.driver.domain.orders.ActiveOrder
import com.citta.driver.domain.orders.DriverDeadline
import com.citta.driver.domain.orders.diligenciaLabel
import com.citta.driver.domain.orders.formatKg
import com.citta.driver.domain.orders.myShareKg
import com.citta.driver.domain.orders.sharedLabel
import com.citta.driver.domain.orders.GeoPoint
import com.citta.driver.domain.orders.OrderLineItem
import com.citta.driver.domain.orders.photoUrl
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import coil.compose.AsyncImage
import com.citta.driver.domain.orders.OrderStatus
import com.citta.driver.ui.home.IncidentFormDialog
import com.citta.driver.ui.home.components.StatusPill
import com.citta.driver.ui.theme.CittaBackground
import com.citta.driver.ui.theme.CittaGreen
import com.citta.driver.ui.theme.CittaPanelSurface
import com.citta.driver.ui.theme.CittaPrimary
import com.citta.driver.ui.theme.CittaPrimaryText
import com.citta.driver.ui.theme.CittaSurface
import com.citta.driver.ui.theme.CittaTextPrimary
import com.citta.driver.ui.theme.CittaTextSecondary
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker

private val SHEET_PEEK_HEIGHT = 320.dp

/** How long "Pedido completado" stays on screen before going back to Home. */
private const val COMPLETED_MESSAGE_MS = 1_500L

/**
 * Order detail. While it is open it also watches for the staff completing the order in the tracker:
 * that is when the payment officially counts, so the driver sees "Pedido completado" for 2 seconds
 * and is taken back to Home ([onCompleted]). An order that stops being this driver's shows a
 * dialog that also leads back to Home.
 */
@Composable
fun OrderDetailScreen(
    orderId: Int,
    onBack: () -> Unit,
    onCompleted: () -> Unit = {},
    viewModel: OrderDetailViewModel = hiltViewModel(),
) {
    LaunchedEffect(orderId) { viewModel.watchForCompletion() }
    LaunchedEffect(orderId) { viewModel.watchPushes() }

    Box(Modifier.fillMaxSize()) {
        OrderDetailBody(orderId = orderId, onBack = onBack, viewModel = viewModel)

        if (viewModel.completionAnnounced) {
            OrderCompletedOverlay()
            LaunchedEffect(Unit) {
                delay(COMPLETED_MESSAGE_MS)
                onCompleted()
            }
        }

        if (viewModel.orderUnavailable) {
            AlertDialog(
                onDismissRequest = onCompleted,
                text = { Text("Este pedido ya no está asignado a ti.") },
                confirmButton = { TextButton(onClick = onCompleted) { Text("Aceptar") } },
            )
        }
    }
}

/** Dimmed full-screen message shown when the order was completed. Not interactive. */
@Composable
private fun OrderCompletedOverlay() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.6f)),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(24.dp))
                .background(CittaSurface)
                .padding(horizontal = 40.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = CittaGreen,
                modifier = Modifier.size(72.dp),
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = "Pedido completado",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = CittaTextPrimary,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OrderDetailBody(
    orderId: Int,
    onBack: () -> Unit,
    viewModel: OrderDetailViewModel,
) {
    LaunchedEffect(orderId) { viewModel.load(orderId) }

    val uriHandler = LocalUriHandler.current
    var openError by remember { mutableStateOf<String?>(null) }

    when {
        viewModel.isLoading -> Box(
            modifier = Modifier.fillMaxSize().background(CittaBackground),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(color = CittaPrimaryText)
        }

        viewModel.error != null -> Box(Modifier.fillMaxSize().background(CittaBackground)) {
            DetailMessageState(
                title = "No pudimos cargar el pedido",
                body = viewModel.error!!,
                actionLabel = "Volver",
                onAction = onBack,
            )
        }

        viewModel.order != null -> {
            val order = viewModel.order!!
            val mapsUrl = remember(order.mapsLink) { order.mapsLink?.takeIf { it.isNotBlank() } }
            val phoneDigits = remember(order.customerPhone) {
                order.customerPhone?.filter { it.isDigit() || it == '+' }?.takeIf { it.isNotBlank() }
            }
            val whatsappDigits = remember(order.customerPhone) {
                order.customerPhone?.filter { it.isDigit() }?.takeIf { it.isNotBlank() }
            }

            val openMaps: () -> Unit = {
                if (mapsUrl == null) {
                    openError = "Este pedido no tiene ubicación."
                } else {
                    runCatching { uriHandler.openUri(mapsUrl) }
                        .onFailure { openError = "No pudimos abrir el mapa en este dispositivo." }
                    Unit
                }
            }
            val openCall: () -> Unit = {
                if (phoneDigits == null) {
                    openError = "Este pedido no tiene teléfono."
                } else {
                    runCatching { uriHandler.openUri("tel:$phoneDigits") }
                        .onFailure { openError = "No pudimos iniciar la llamada en este dispositivo." }
                    Unit
                }
            }
            val openWhatsApp: () -> Unit = {
                if (whatsappDigits == null) {
                    openError = "Este pedido no tiene teléfono."
                } else {
                    runCatching { uriHandler.openUri("https://wa.me/$whatsappDigits") }
                        .onFailure { openError = "No pudimos abrir WhatsApp en este dispositivo." }
                    Unit
                }
            }

            val scaffoldState = rememberBottomSheetScaffoldState()

            BottomSheetScaffold(
                scaffoldState = scaffoldState,
                sheetPeekHeight = SHEET_PEEK_HEIGHT,
                sheetContainerColor = CittaSurface,
                sheetContentColor = CittaTextPrimary,
                sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                sheetTonalElevation = 0.dp,
                sheetShadowElevation = 8.dp,
                sheetDragHandle = { BottomSheetDefaults.DragHandle() },
                containerColor = CittaBackground,
                sheetContent = {
                    OrderSheet(
                        order = order,
                        deadline = viewModel.myDeadline,
                        actionInFlight = viewModel.actionInFlight,
                        actionError = viewModel.actionError,
                        incidentSubmitted = viewModel.incidentSubmitted,
                        openError = openError,
                        whatsappEnabled = whatsappDigits != null,
                        callEnabled = phoneDigits != null,
                        onStartTrip = viewModel::startTrip,
                        onMarkDelivered = viewModel::markDelivered,
                        canAnnounceArrival = viewModel.canAnnounceArrival,
                        onArrive = viewModel::arriveAtDropoff,
                        ownPartDelivered = viewModel.ownPartDelivered,
                        onReportIncident = viewModel::openIncidentForm,
                        onWhatsApp = openWhatsApp,
                        onCall = openCall,
                    )
                },
            ) {
                Box(Modifier.fillMaxSize()) {
                    MapBackground(destination = viewModel.destination, onOpenMapsLink = openMaps)
                    DeadlineNotice(
                        deadline = viewModel.myDeadline,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .padding(start = 16.dp, end = 16.dp, top = 68.dp),
                    )
                    BackButton(
                        onBack = onBack,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .padding(12.dp),
                    )
                }
            }
        }
    }

    if (viewModel.incidentFormOpen) {
        val ref = viewModel.order?.let { "#${it.sourceRef ?: it.id}" } ?: ""
        IncidentFormDialog(
            orderRef = ref,
            tipo = viewModel.incidentTipo,
            descripcion = viewModel.incidentDescripcion,
            error = viewModel.actionError,
            inFlight = viewModel.actionInFlight,
            onTipoChange = { viewModel.incidentTipo = it },
            onDescripcionChange = { viewModel.incidentDescripcion = it },
            onSubmit = viewModel::submitIncident,
            onDismiss = viewModel::dismissIncidentForm,
        )
    }
}

// ── Map background ───────────────────────────────────────────────────────────

@Composable
private fun MapBackground(destination: GeoPoint?, onOpenMapsLink: () -> Unit) {
    val target = remember(destination) { destination?.let { LatLng(it.lat, it.lng) } }

    Box(Modifier.fillMaxSize().background(CittaPanelSurface)) {
        if (target != null) {
            DestinationMap(
                destination = target,
                onMarkerClick = onOpenMapsLink,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            SimpleMapBackdrop()
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 120.dp)
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(CittaPrimary)
                    .clickable(onClick = onOpenMapsLink),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Filled.LocationOn,
                    contentDescription = "Abrir ubicación",
                    tint = CittaSurface,
                    modifier = Modifier.size(28.dp),
                )
            }
        }
    }
}

@Composable
private fun DestinationMap(
    destination: LatLng,
    onMarkerClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Keyed by the point: when the tracker changes it, marker and camera move.
    val markerState = remember(destination) { MarkerState(position = destination) }
    val cameraPositionState = remember(destination) {
        CameraPositionState(position = CameraPosition.fromLatLngZoom(destination, 16f))
    }

    GoogleMap(
        modifier = modifier,
        cameraPositionState = cameraPositionState,
        // Keep the marker + Google logo in the strip of map visible above the sheet.
        contentPadding = PaddingValues(bottom = SHEET_PEEK_HEIGHT),
        uiSettings = MapUiSettings(
            mapToolbarEnabled = false,
            zoomControlsEnabled = false,
            scrollGesturesEnabled = false,
            zoomGesturesEnabled = false,
            rotationGesturesEnabled = false,
            tiltGesturesEnabled = false,
            compassEnabled = false,
        ),
        properties = MapProperties(isMyLocationEnabled = false),
    ) {
        Marker(
            state = markerState,
            onClick = {
                onMarkerClick()
                true
            },
        )
    }
}

@Composable
private fun SimpleMapBackdrop() {
    Column(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        repeat(8) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(3) { index ->
                    Box(
                        modifier = Modifier
                            .weight(if (index == 1) 1.2f else 1f)
                            .height(if (it % 2 == 0) 34.dp else 52.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.55f)),
                    )
                }
            }
        }
    }
}

@Composable
private fun BackButton(onBack: () -> Unit, modifier: Modifier = Modifier) {
    IconButton(
        onClick = onBack,
        modifier = modifier
            .shadow(4.dp, CircleShape)
            .clip(CircleShape)
            .background(CittaSurface),
    ) {
        Icon(Icons.Filled.ArrowBack, contentDescription = "Volver", tint = CittaTextPrimary)
    }
}

// ── Sheet ───────────────────────────────────────────────────────────────────

@Composable
private fun OrderSheet(
    order: ActiveOrder,
    deadline: DriverDeadline?,
    actionInFlight: Boolean,
    actionError: String?,
    incidentSubmitted: Boolean,
    openError: String?,
    whatsappEnabled: Boolean,
    callEnabled: Boolean,
    onStartTrip: () -> Unit,
    onMarkDelivered: () -> Unit,
    canAnnounceArrival: Boolean,
    onArrive: () -> Unit,
    ownPartDelivered: Boolean,
    onReportIncident: () -> Unit,
    onWhatsApp: () -> Unit,
    onCall: () -> Unit,
) {
    val terminal = order.status == OrderStatus.DELIVERED || order.status == OrderStatus.COMPLETED

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = 18.dp, end = 18.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        deadline?.let { CountdownCard(it) }

        StatusActionButton(
            status = order.status,
            inFlight = actionInFlight,
            error = actionError,
            onStartTrip = onStartTrip,
            onMarkDelivered = onMarkDelivered,
            canAnnounceArrival = canAnnounceArrival,
            onArrive = onArrive,
            ownPartDelivered = ownPartDelivered,
        )

        ClientCard(
            order = order,
            whatsappEnabled = whatsappEnabled,
            callEnabled = callEnabled,
            onWhatsApp = onWhatsApp,
            onCall = onCall,
        )

        if (order.items.isNotEmpty()) {
            ProductosSection(items = order.items)
        }

        if (!terminal) {
            ReportIncidentButton(onClick = onReportIncident)
        }
        if (incidentSubmitted) {
            Text("Incidencia reportada", style = MaterialTheme.typography.bodyMedium, color = CittaGreen)
        }
        openError?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
        }
    }
}

@Composable
private fun StatusActionButton(
    status: OrderStatus,
    inFlight: Boolean,
    error: String?,
    onStartTrip: () -> Unit,
    onMarkDelivered: () -> Unit,
    canAnnounceArrival: Boolean,
    onArrive: () -> Unit,
    ownPartDelivered: Boolean,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        when {
            ownPartDelivered && status != OrderStatus.DELIVERED && status != OrderStatus.COMPLETED -> {
                Text(
                    text = "Tu parte está entregada",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = CittaGreen,
                )
                Text(
                    text = "El pedido se completa cuando los demás repartidores terminen la suya.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            else -> StatusButtonFor(status, inFlight, onStartTrip, onMarkDelivered, canAnnounceArrival, onArrive)
        }
        error?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
        }
    }
}

@Composable
private fun StatusButtonFor(
    status: OrderStatus,
    inFlight: Boolean,
    onStartTrip: () -> Unit,
    onMarkDelivered: () -> Unit,
    canAnnounceArrival: Boolean,
    onArrive: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        when (status) {
            OrderStatus.ASSIGNED -> StatePrimaryButton(
                label = "Recogí en tienda · Iniciar viaje",
                inFlight = inFlight,
                onClick = onStartTrip,
            )

            // "Marcar entregado" only shows up once the arrival is announced.
            OrderStatus.IN_TRANSIT -> if (canAnnounceArrival) {
                StatePrimaryButton(
                    label = "Estoy en el punto de entrega",
                    inFlight = inFlight,
                    onClick = onArrive,
                )
            } else {
                StatePrimaryButton(
                    label = "Marcar entregado",
                    inFlight = inFlight,
                    onClick = onMarkDelivered,
                )
            }

            OrderStatus.DELIVERED, OrderStatus.COMPLETED -> Text(
                text = "Pedido entregado",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = CittaGreen,
            )

            else -> Unit
        }
    }
}

@Composable
private fun StatePrimaryButton(label: String, inFlight: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = !inFlight,
        modifier = Modifier.fillMaxWidth().height(54.dp),
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = CittaPrimary,
            contentColor = CittaSurface,
            disabledContainerColor = CittaPrimary.copy(alpha = 0.6f),
            disabledContentColor = CittaSurface,
        ),
    ) {
        if (inFlight) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = CittaSurface)
            Spacer(Modifier.width(8.dp))
            Text("Procesando...")
        } else {
            Text(label)
        }
    }
}

@Composable
private fun ClientCard(
    order: ActiveOrder,
    whatsappEnabled: Boolean,
    callEnabled: Boolean,
    onWhatsApp: () -> Unit,
    onCall: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = CittaSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, CittaTextSecondary.copy(alpha = 0.15f)),
    ) {
        Row(modifier = Modifier.padding(16.dp)) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                // An errand for a boss says who it is for instead of showing a customer name.
                val errandLabel = order.diligenciaLabel
                Text(
                    text = errandLabel ?: order.customerName ?: "Cliente",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = CittaTextPrimary,
                    maxLines = if (errandLabel != null) 2 else 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = order.deliveryAddress ?: "Dirección pendiente",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CittaTextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "Nº #${order.sourceRef ?: order.id}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CittaTextSecondary,
                )
                // A heavy order is split among several drivers: say so, and how much each carries.
                order.sharedLabel?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = CittaPrimary,
                    )
                }
                // An errand carries nothing to weigh or count, so weight and items are left out.
                if (errandLabel == null) {
                    order.packageWeightKg?.let {
                        Text(
                            text = order.myShareKg?.let { share -> "Peso: $it kg · tu parte: ${formatKg(share)} kg" }
                                ?: "Peso: $it kg",
                            style = MaterialTheme.typography.bodyMedium,
                            color = CittaTextSecondary,
                        )
                    }
                    Text(
                        text = "Ítems: ${order.itemCount ?: order.items.size}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CittaTextSecondary,
                    )
                }
                // The detail is mandatory when staff create an errand: it is what the driver has to do.
                if (errandLabel != null) {
                    order.deliveryNotes?.takeIf { it.isNotBlank() }?.let {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Detalle",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = CittaTextPrimary,
                        )
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodyMedium,
                            color = CittaTextPrimary,
                        )
                    }
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .border(1.dp, CittaPrimary, RoundedCornerShape(999.dp))
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onWhatsApp, enabled = whatsappEnabled, modifier = Modifier.size(36.dp)) {
                        Icon(
                            Icons.Filled.ChatBubbleOutline,
                            contentDescription = "WhatsApp",
                            tint = if (whatsappEnabled) CittaPrimary else CittaTextSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    IconButton(onClick = onCall, enabled = callEnabled, modifier = Modifier.size(36.dp)) {
                        Icon(
                            Icons.Filled.Call,
                            contentDescription = "Llamar",
                            tint = if (callEnabled) CittaPrimary else CittaTextSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                StatusPill(order.status)
            }
        }
    }
}

@Composable
private fun ProductosSection(items: List<OrderLineItem>) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(CittaPanelSurface)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Productos:",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = CittaTextPrimary,
        )
        // Single row of fixed-width cards; scroll horizontally to see them all.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items.forEach { item ->
                ProductCard(item = item, modifier = Modifier.width(160.dp))
            }
        }
    }
}

@Composable
private fun ProductCard(item: OrderLineItem, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(CittaSurface)
            .border(1.dp, CittaTextSecondary.copy(alpha = 0.15f), RoundedCornerShape(16.dp))
            .padding(10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // The product photo from the store or the catalog; a box icon while it loads, when it fails or when there is none.
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(CittaPanelSurface)
                .border(1.dp, CittaTextSecondary.copy(alpha = 0.2f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) {
            val placeholder = rememberVectorPainter(Icons.Filled.Inventory2)
            val photo = item.photoUrl
            if (photo != null) {
                AsyncImage(
                    model = photo,
                    contentDescription = item.descripcion,
                    contentScale = ContentScale.Crop,
                    placeholder = placeholder,
                    error = placeholder,
                    colorFilter = null,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Icon(Icons.Filled.Inventory2, contentDescription = null, tint = CittaTextSecondary, modifier = Modifier.size(22.dp))
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = item.descripcion
                    ?: item.sku?.let { "SKU $it" }
                    ?: item.productId?.let { "Artículo #$it" }
                    ?: "Artículo",
                style = MaterialTheme.typography.bodyMedium,
                color = CittaTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = buildString {
                    append("x${item.quantity}")
                    item.unitWeightKg?.let { append(" · $it kg") }
                },
                style = MaterialTheme.typography.labelSmall,
                color = CittaTextSecondary,
            )
        }
    }
}

@Composable
private fun ReportIncidentButton(onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(50.dp),
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, CittaTextSecondary.copy(alpha = 0.5f)),
    ) {
        Icon(
            Icons.Filled.ReportProblem,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = CittaTextPrimary,
        )
        Spacer(Modifier.width(8.dp))
        Text("Reportar incidencia", color = CittaTextPrimary)
    }
}

// ── Shared states ───────────────────────────────────────────────────────────

@Composable
private fun DetailMessageState(
    title: String,
    body: String,
    actionLabel: String,
    onAction: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(CittaPrimary.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Filled.ReportProblem, contentDescription = null, tint = CittaPrimary)
        }
        Spacer(Modifier.height(16.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, color = CittaTextPrimary, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(body, style = MaterialTheme.typography.bodyLarge, color = CittaTextSecondary, textAlign = TextAlign.Center)
        Spacer(Modifier.height(18.dp))
        Text(
            text = actionLabel,
            color = CittaPrimaryText,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.clickable(onClick = onAction),
        )
    }
}
