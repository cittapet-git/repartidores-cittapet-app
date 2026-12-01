package com.citta.driver.ui.home.components

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

class MiniMapSizeTest {

    @Test
    fun `on a tablet the map is a square as tall as the space it has`() {
        // Wide right column (more room than height): the height decides, so the map keeps its size.
        assertEquals(250.dp, miniMapSide(availableWidth = 420.dp, availableHeight = 250.dp, endPadding = 28.dp))
    }

    @Test
    fun `on a phone the map shrinks to a square that fits the narrow column instead of stretching tall`() {
        // 131 dp of column minus the 28 dp margin leaves 103 dp: a 103 dp square, not 103 x 250.
        assertEquals(103.dp, miniMapSide(availableWidth = 131.dp, availableHeight = 250.dp, endPadding = 28.dp))
    }

    @Test
    fun `the map never gets a negative or oversized side`() {
        assertEquals(0.dp, miniMapSide(availableWidth = 20.dp, availableHeight = 250.dp, endPadding = 28.dp))
        assertEquals(0.dp, miniMapSide(availableWidth = 200.dp, availableHeight = 0.dp, endPadding = 28.dp))
    }

    @Test
    fun `it is capped so a very large screen does not blow the map up`() {
        assertEquals(MINI_MAP_MAX_SIDE, miniMapSide(availableWidth = 900.dp, availableHeight = 900.dp, endPadding = 28.dp))
    }

    @Test
    fun `on a phone the map is the same small square on every width, so it never grows with the screen`() {
        // 36% of the row, never above 120 dp: a wide phone (540 dp) gets the same map as a normal one (411 dp).
        assertEquals(PHONE_MAP_MAX_SIDE, phoneMapSide(rowWidth = 476.dp))
        assertEquals(PHONE_MAP_MAX_SIDE, phoneMapSide(rowWidth = 347.dp))
    }

    @Test
    fun `on a narrow phone the map shrinks with the row but never below a tappable size`() {
        assertEquals(90.dp, phoneMapSide(rowWidth = 250.dp))
        assertEquals(PHONE_MAP_MIN_SIDE, phoneMapSide(rowWidth = 120.dp))
    }

    @Test
    fun `only a wide window is treated as a tablet`() {
        assertEquals(true, isPhoneWidth(599.dp))
        assertEquals(false, isPhoneWidth(600.dp))
    }
}
