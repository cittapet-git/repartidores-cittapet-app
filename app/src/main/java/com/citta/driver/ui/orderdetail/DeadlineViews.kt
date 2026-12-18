package com.citta.driver.ui.orderdetail

import android.os.SystemClock
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.citta.driver.domain.orders.DriverDeadline
import com.citta.driver.domain.orders.countdownText
import kotlinx.coroutines.delay

/** Time left for the current step, above the action buttons. */
@Composable
internal fun CountdownCard(deadline: DriverDeadline) {
    // Seconds come from the server; only the phone's monotonic clock is used to count them down.
    val end = remember(deadline) { SystemClock.elapsedRealtime() + deadline.expiresIn * 1000L }
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(end) {
        while (true) {
            now = SystemClock.elapsedRealtime()
            delay(500)
        }
    }
    val left = (end - now + 999) / 1000

    Surface(shape = RoundedCornerShape(16.dp), tonalElevation = 3.dp, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(deadline.stage.title, style = MaterialTheme.typography.bodyMedium)
            Text(
                countdownText(left),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = if (left < 180) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

/** The app's own banner at the top of the screen, once each time a new clock starts. */
@Composable
internal fun DeadlineNotice(deadline: DriverDeadline?, modifier: Modifier = Modifier) {
    var noticed by rememberSaveable { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    val stage = deadline?.stage

    LaunchedEffect(stage) {
        if (stage != null && noticed != stage.wire) {
            noticed = stage.wire
            message = stage.notice
            delay(8_000)
        }
        message = null
    }

    message?.let {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.inverseSurface,
            shadowElevation = 8.dp,
            modifier = modifier.fillMaxWidth().clickable { message = null },
        ) {
            Text(
                it,
                modifier = Modifier.padding(14.dp),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}
