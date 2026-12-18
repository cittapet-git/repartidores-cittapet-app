package com.citta.driver.domain.orders

import com.citta.driver.data.api.PedidoDto
import com.citta.driver.data.orders.toActiveOrder
import com.google.gson.Gson
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ArrivalAnnouncementTest {
    private fun order(json: String): ActiveOrder = Gson().fromJson(json, PedidoDto::class.java).toActiveOrder()

    @Test
    fun `the arrival is offered once, only on the way`() {
        val waiting = order("""{"id":1,"total_amount":5.0,"status":"in_transit","assigned_driver_user_ids":[7],"arrived_driver_user_ids":[]}""")
        val arrived = order("""{"id":1,"total_amount":5.0,"status":"in_transit","assigned_driver_user_ids":[7],"arrived_driver_user_ids":[7]}""")
        val notPickedUp = order("""{"id":1,"total_amount":5.0,"status":"assigned","assigned_driver_user_ids":[7],"arrived_driver_user_ids":[]}""")

        assertTrue(waiting.canAnnounceArrival(7))
        assertFalse(arrived.canAnnounceArrival(7))
        assertFalse(notPickedUp.canAnnounceArrival(7))
    }

    @Test
    fun `an older backend does not offer it`() {
        val order = order("""{"id":1,"total_amount":5.0,"status":"in_transit","assigned_driver_user_ids":[7]}""")

        assertFalse(order.canAnnounceArrival(7))
    }
}
