package com.citta.driver.ui.home.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.ReadOnlyComposable
import com.citta.driver.domain.orders.ActiveOrder
import com.citta.driver.domain.orders.diligenciaLabel
import com.citta.driver.domain.orders.formatKg
import com.citta.driver.domain.orders.myShareKg
import com.citta.driver.domain.orders.sharedLabel
import com.citta.driver.domain.orders.GeoPoint
import com.citta.driver.domain.orders.OrderStatus
import com.citta.driver.ui.theme.CittaGreen
import com.citta.driver.ui.theme.CittaPrimary
import com.citta.driver.ui.theme.CittaPrimaryText
import com.citta.driver.ui.theme.CittaSurface
import com.citta.driver.ui.theme.CittaTextPrimary
import com.citta.driver.ui.theme.CittaTextSecondary

/** Palette colour for a status tone. */
@Composable
@ReadOnlyComposable
private fun OrderStatusTone.color(): Color = when (this) {
    OrderStatusTone.IN_PROGRESS -> CittaPrimaryText
    OrderStatusTone.COMPLETED -> CittaGreen
    OrderStatusTone.NEUTRAL -> CittaTextSecondary
}

/** Outlined status pill, coloured by [orderStatusTone]. Shared by the card and the recent rows. */
@Composable
fun StatusPill(status: OrderStatus, modifier: Modifier = Modifier) {
    val color = orderStatusTone(status).color()
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .border(1.dp, color, RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 4.dp),
    ) {
        Text(
            text = orderStatusLabel(status),
            color = color,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

/**
 * One "Seguimiento actual" order, two columns:
 * - left: order number, customer, assigned date, address, then the status timeline
 * - right: status pill, and a fixed non-interactive mini map of the delivery location
 *
 * It is read-only: advancing the order state, reporting incidents and interacting with the
 * map all live in the order detail screen. Tapping the card body navigates there.
 */
@Composable
fun TrackingOrderCard(
    order: ActiveOrder,
    onOpenDetail: () -> Unit,
    modifier: Modifier = Modifier,
    resolveLink: (suspend (String) -> GeoPoint?)? = null,
) {
    TrackingOrderContent(
        order = order,
        onOpenDetail = onOpenDetail,
        modifier = modifier,
        useCardContainer = true,
        resolveLink = resolveLink,
    )
}

@Composable
fun TrackingOrderPanelContent(
    order: ActiveOrder,
    onOpenDetail: () -> Unit,
    modifier: Modifier = Modifier,
    resolveLink: (suspend (String) -> GeoPoint?)? = null,
) {
    TrackingOrderContent(
        order = order,
        onOpenDetail = onOpenDetail,
        modifier = modifier,
        useCardContainer = false,
        resolveLink = resolveLink,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TrackingOrderContent(
    order: ActiveOrder,
    onOpenDetail: () -> Unit,
    modifier: Modifier = Modifier,
    useCardContainer: Boolean,
    resolveLink: (suspend (String) -> GeoPoint?)? = null,
) {
    val content: @Composable () -> Unit = {
        BoxWithConstraints(
            modifier = if (useCardContainer) {
                Modifier.height(320.dp).padding(16.dp)
            } else {
                Modifier.fillMaxSize()
            },
        ) {
        val phone = isPhoneWidth(maxWidth)
        val phoneSide = phoneMapSide(maxWidth)
        Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Left: order info spread over the available height. On a phone it takes all the width the map leaves.
            Column(
                modifier = (if (phone) Modifier.weight(1f) else Modifier.weight(1.15f))
                    .fillMaxHeight(),
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "#${order.sourceRef ?: order.id}",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleLarge,
                        fontSize = 21.sp,
                        color = CittaTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    // An errand for a boss says who it is for instead of showing a customer name.
                    val errandLabel = order.diligenciaLabel
                    (errandLabel ?: order.customerName)?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.titleMedium,
                            fontSize = 16.sp,
                            fontWeight = if (errandLabel != null) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (errandLabel != null) CittaTextPrimary else CittaTextSecondary,
                            maxLines = if (errandLabel != null) 2 else 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    formatOrderDate(order.createdAt)?.let {
                        Text(
                            text = "Asignado $it",
                            style = MaterialTheme.typography.titleMedium,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Normal,
                            color = CittaTextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    order.deliveryAddress?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.titleMedium,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Normal,
                            color = CittaTextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    // The detail is mandatory when staff create an errand: it is what the driver has to do.
                    if (errandLabel != null) {
                        order.deliveryNotes?.takeIf { it.isNotBlank() }?.let {
                            Text(
                                text = it,
                                style = MaterialTheme.typography.bodyMedium,
                                color = CittaTextPrimary,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    // Driver payout: flat 5 USD, or 10 USD (in citta-red) when the web app
                    // has flagged the order for double pay.
                    Text(
                        text = "Pago: \$${if (order.pagoDoble) "10" else "5"}",
                        style = MaterialTheme.typography.titleMedium,
                        fontSize = 16.sp,
                        fontWeight = if (order.pagoDoble) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (order.pagoDoble) CittaPrimary else CittaTextSecondary,
                        maxLines = 1,
                    )
                    order.sharedLabel?.let { label ->
                        Text(
                            text = label,
                            color = CittaPrimaryText,
                            style = MaterialTheme.typography.titleSmall,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        order.myShareKg?.let { kg ->
                            Text(
                                text = "Tu parte: ${formatKg(kg)} kg",
                                color = CittaPrimaryText,
                                style = MaterialTheme.typography.titleSmall,
                                fontSize = 14.sp,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            // Right: status pill, then the fixed mini map with a rounded border.
            Column(
                modifier = (if (phone) Modifier.width(maxOf(phoneSide, PHONE_RIGHT_COLUMN_MIN)) else Modifier.weight(1f))
                    .fillMaxHeight(),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                StatusPill(order.status)
                val uriHandler = LocalUriHandler.current
                val mapsUrl = order.mapsLink?.takeIf { it.isNotBlank() }
                // A square sized from BOTH the width and the height the column really has. With only
                // the height deciding, a narrow phone column left the map as a tall thin strip.
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.TopEnd,
                ) {
                    val side = if (phone) minOf(phoneSide, maxHeight) else miniMapSide(maxWidth, maxHeight, MINI_MAP_END_PADDING)
                    OrderLocationMap(
                        mapsLink = order.mapsLink,
                        modifier = Modifier
                            .padding(end = if (phone) 0.dp else MINI_MAP_END_PADDING)
                            .size(side)
                            .clip(RoundedCornerShape(16.dp))
                            .border(1.dp, CittaTextSecondary.copy(alpha = 0.25f), RoundedCornerShape(16.dp)),
                        onClick = mapsUrl?.let { url -> { runCatching { uriHandler.openUri(url) } } },
                        resolveLink = resolveLink,
                    )
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        // Across the whole card, not just under the information: three labels need the width.
        StatusTimeline(status = order.status, modifier = Modifier.fillMaxWidth())
        }
        }
    }

    if (useCardContainer) {
        Card(
            onClick = onOpenDetail,
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = CittaSurface),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        ) {
            content()
        }
    } else {
        // Square-cornered content card: rounded corners here were clipping the status
        // pill and the mini map that sit against the edges.
        Column(
            modifier = modifier
                .fillMaxWidth()
                .background(Color.Transparent)
                .clickable(onClick = onOpenDetail),
        ) {
            content()
        }
    }
}

/**
 * Status timeline for the order: three nodes — Asignado, En camino, En destino — with the
 * connecting track filled up to the current step and the scooter dot resting on that node.
 * It reflects [status] only; it is not a store / address display.
 */
@Composable
private fun StatusTimeline(status: OrderStatus, modifier: Modifier = Modifier) {
    val labels = listOf("Asignado", "En camino", "En destino")
    val currentStep = statusTimelineStep(status)
    val progress = scooterRouteProgress(status)
    val delivered = currentStep == labels.lastIndex

    Column(modifier = modifier) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp),
        ) {
            val dotSize = 12.dp
            val travel = maxWidth - dotSize
            // full track
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(horizontal = dotSize / 2)
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(CittaTextSecondary.copy(alpha = 0.35f)),
            )
            // covered portion up to the current step
            if (currentStep > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = dotSize / 2)
                        .width(travel * progress)
                        .height(2.dp)
                        .background(if (delivered) CittaGreen else CittaPrimary),
                )
            }
            // step nodes
            labels.forEachIndexed { index, _ ->
                Box(
                    modifier = Modifier
                        .align(
                            when (index) {
                                0 -> Alignment.CenterStart
                                labels.lastIndex -> Alignment.CenterEnd
                                else -> Alignment.Center
                            },
                        )
                        .size(dotSize)
                        .clip(CircleShape)
                        .background(
                            when {
                                index == labels.lastIndex && delivered -> CittaGreen
                                index <= currentStep -> CittaPrimary
                                else -> CittaTextSecondary
                            },
                        ),
                )
            }
            // scooter dot resting on the current step
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = travel * progress)
                    .size(dotSize + 8.dp)
                    .clip(CircleShape)
                    .background(CittaSurface)
                    .border(1.dp, CittaPrimary, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.TwoWheeler,
                    contentDescription = null,
                    tint = CittaPrimary,
                    modifier = Modifier.size(12.dp),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            labels.forEachIndexed { index, label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    fontWeight = if (index == currentStep) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (index <= currentStep) CittaTextPrimary else CittaTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}


/** Space kept to the right of the mini map, in the card. */
internal val MINI_MAP_END_PADDING = 28.dp

/** The mini map is never bigger than this, however large the screen. */
internal val MINI_MAP_MAX_SIDE = 260.dp

/** The status pill ("En camino") needs this much width, so the right column is never narrower on a phone. */
internal val PHONE_RIGHT_COLUMN_MIN = 100.dp

/** A window narrower than this is a phone; from here on it is a tablet. */
internal val PHONE_MAX_WIDTH = 600.dp

/** On a phone the mini map is a small square that does not grow with the screen: it is a thumbnail to tap, not the content. */
internal val PHONE_MAP_MAX_SIDE = 120.dp

/** Below this the map would be too small to tap. */
internal val PHONE_MAP_MIN_SIDE = 72.dp

internal fun isPhoneWidth(width: Dp): Boolean = width < PHONE_MAX_WIDTH

/**
 * Side of the mini map on a phone: 36% of the row, between [PHONE_MAP_MIN_SIDE] and [PHONE_MAP_MAX_SIDE]. A wide
 * phone gets the same map as a normal one (the width goes to the information), and a narrow one a smaller map.
 */
internal fun phoneMapSide(rowWidth: Dp): Dp = (rowWidth * 0.36f).coerceIn(PHONE_MAP_MIN_SIDE, PHONE_MAP_MAX_SIDE)

/**
 * Side of the square mini map: the smaller of the width left (after the end margin) and the height
 * left, capped at [MINI_MAP_MAX_SIDE]. Never negative.
 */
internal fun miniMapSide(availableWidth: Dp, availableHeight: Dp, endPadding: Dp): Dp =
    minOf(availableWidth - endPadding, availableHeight, MINI_MAP_MAX_SIDE).coerceAtLeast(0.dp)
