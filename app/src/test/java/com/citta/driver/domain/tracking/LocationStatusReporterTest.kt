package com.citta.driver.domain.tracking

import java.io.IOException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class LocationStatusReporterTest {
    private val sent = mutableListOf<Boolean>()
    private var failNext = false
    private val reporter = LocationStatusReporter { enabled ->
        if (failNext) {
            failNext = false
            throw IOException("offline")
        }
        sent += enabled
    }

    @Test
    fun `says nothing while the location stays on`() = runBlocking {
        reporter.check(locationOn = true)
        reporter.check(locationOn = true)
        assertEquals(emptyList<Boolean>(), sent)
    }

    @Test
    fun `reports the location turned off once`() = runBlocking {
        reporter.check(locationOn = false)
        reporter.check(locationOn = false)
        assertEquals(listOf(false), sent)
    }

    @Test
    fun `reports the location coming back`() = runBlocking {
        reporter.check(locationOn = false)
        reporter.check(locationOn = true)
        assertEquals(listOf(false, true), sent)
    }

    @Test
    fun `a failed report is retried on the next check`() = runBlocking {
        failNext = true
        reporter.check(locationOn = false)
        reporter.check(locationOn = false)
        assertEquals(listOf(false), sent)
    }
}
