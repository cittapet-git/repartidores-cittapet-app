package com.citta.driver.domain.orders

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OrderLineItemPhotoTest {

    private fun line(imageUrl: String?) = OrderLineItem(quantity = 1, imageUrl = imageUrl)

    @Test
    fun `an https product photo is shown`() {
        assertEquals("https://cittapet.com/wp-content/uploads/dog.png", line("https://cittapet.com/wp-content/uploads/dog.png").photoUrl)
    }

    @Test
    fun `surrounding spaces are ignored`() {
        assertEquals("https://shop.test/a.png", line("  https://shop.test/a.png ").photoUrl)
    }

    @Test
    fun `a plain http photo is not shown, the app only loads secure images`() {
        assertNull(line("http://shop.test/a.png").photoUrl)
    }

    @Test
    fun `a missing, blank or malformed address shows the placeholder`() {
        assertNull(line(null).photoUrl)
        assertNull(line("   ").photoUrl)
        assertNull(line("no es una url").photoUrl)
        assertNull(line("https://").photoUrl)
    }
}
