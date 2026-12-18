package com.citta.driver.domain.tracking

import kotlin.coroutines.cancellation.CancellationException

/**
 * Tells the tracker once that the driver turned the location off, and once that it is back, so staff
 * can tell it apart from a lost connection. A report that fails is tried again on the next check.
 */
class LocationStatusReporter(
    private val send: suspend (enabled: Boolean) -> Unit,
) {
    private var reportedOff = false

    suspend fun check(locationOn: Boolean) {
        val off = !locationOn
        if (off == reportedOff) return
        try {
            send(locationOn)
            reportedOff = off
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Not reported; the next check retries.
        }
    }
}
