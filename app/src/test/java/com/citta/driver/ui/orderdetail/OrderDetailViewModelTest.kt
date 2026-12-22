package com.citta.driver.ui.orderdetail

import com.citta.driver.domain.driver.DriverMetrics
import com.citta.driver.domain.driver.DriverRepository
import com.citta.driver.domain.driver.DriverStatus
import com.citta.driver.domain.driver.HistorialTrip
import com.citta.driver.domain.driver.ShiftState
import com.citta.driver.domain.messaging.PushEventBus
import com.citta.driver.domain.messaging.PushMessage
import com.citta.driver.domain.messaging.PushType
import com.citta.driver.domain.orders.ActiveOrder
import com.citta.driver.domain.orders.DeadlineStage
import com.citta.driver.domain.orders.DriverDeadline
import com.citta.driver.domain.orders.GeoPoint
import com.citta.driver.domain.orders.IncidentInput
import com.citta.driver.domain.orders.OrderStatus
import com.citta.driver.domain.auth.DriverUser
import com.citta.driver.domain.profile.FakeDriverProfileStore
import com.citta.driver.util.MainDispatcherRule
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.HttpException
import retrofit2.Response
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class OrderDetailViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun order(mapsLink: String?, delivered: List<Int> = emptyList(), status: OrderStatus = OrderStatus.ASSIGNED) = ActiveOrder(
        id = 1,
        sourceRef = "CIT-1",
        status = status,
        customerName = "Ana",
        customerPhone = "+58000",
        deliveryAddress = "Av 1",
        deliveryNotes = null,
        mapsLink = mapsLink,
        itemCount = 1,
        packageWeightKg = 1.0,
        totalAmount = 10.0,
        pagoDoble = false,
        requiresSignedSheet = false,
        assignedDriverUserIds = listOf(7, 9),
        deliveredDriverUserIds = delivered,
    )

    private class FakeDriverRepository(
        val detail: ActiveOrder,
        val resolved: GeoPoint? = null,
    ) : DriverRepository {
        val resolveCalls = mutableListOf<String>()

        override suspend fun getOrderDetail(orderId: Int): ActiveOrder = detail

        override suspend fun resolveMapsLinkCoordinates(url: String): GeoPoint? {
            resolveCalls += url
            return resolved
        }

        override suspend fun getStatus(): DriverStatus = throw NotImplementedError()
        override suspend fun setShift(state: ShiftState): DriverStatus = throw NotImplementedError()
        override suspend fun getActiveOrders(): List<ActiveOrder> = throw NotImplementedError()
        override suspend fun getRecentOrders(): List<ActiveOrder> = throw NotImplementedError()
        override suspend fun getMetrics(monthOffset: Int): DriverMetrics = throw NotImplementedError()
        override suspend fun getHistorial(year: Int, month: Int): List<HistorialTrip> = throw NotImplementedError()
        override suspend fun searchHistorial(query: String): List<HistorialTrip> = throw NotImplementedError()
        override suspend fun startTrip(orderId: Int): ActiveOrder = throw NotImplementedError()
        override suspend fun markDelivered(orderId: Int): ActiveOrder = throw NotImplementedError()
        override suspend fun reportIncident(orderId: Int, input: IncidentInput) = throw NotImplementedError()
    }

    @Test
    fun `parses inline coordinates on-device without hitting the backend`() = runTest {
        val repo = FakeDriverRepository(order("https://maps.google.com/?q=10.5,-66.9"))
        val vm = OrderDetailViewModel(repo, FakeDriverProfileStore(DriverUser(7, "Ana", null, "repartidor", null)))

        vm.load(1)
        advanceUntilIdle()

        assertEquals(GeoPoint(10.5, -66.9), vm.destination)
        assertTrue(repo.resolveCalls.isEmpty())
    }

    @Test
    fun `falls back to the backend resolver for a shortened link`() = runTest {
        val repo = FakeDriverRepository(
            detail = order("https://maps.app.goo.gl/abc123"),
            resolved = GeoPoint(9.1, -63.2),
        )
        val vm = OrderDetailViewModel(repo, FakeDriverProfileStore(DriverUser(7, "Ana", null, "repartidor", null)))

        vm.load(1)
        advanceUntilIdle()

        assertEquals(listOf("https://maps.app.goo.gl/abc123"), repo.resolveCalls)
        assertEquals(GeoPoint(9.1, -63.2), vm.destination)
    }

    @Test
    fun `leaves destination null when neither the parser nor the backend can resolve it`() = runTest {
        val repo = FakeDriverRepository(detail = order("https://maps.app.goo.gl/nope"), resolved = null)
        val vm = OrderDetailViewModel(repo, FakeDriverProfileStore(DriverUser(7, "Ana", null, "repartidor", null)))

        vm.load(1)
        advanceUntilIdle()

        assertNull(vm.destination)
        assertEquals(1, vm.order?.id)
        assertNull(vm.error)
    }

    @Test
    fun `does not call the resolver when the order has no maps link`() = runTest {
        val repo = FakeDriverRepository(order(mapsLink = null))
        val vm = OrderDetailViewModel(repo, FakeDriverProfileStore(DriverUser(7, "Ana", null, "repartidor", null)))

        vm.load(1)
        advanceUntilIdle()

        assertNull(vm.destination)
        assertTrue(repo.resolveCalls.isEmpty())
    }

    // ── Pedido completado: el repartidor se entera cuando el staff lo completa en el tracker ─────

    private fun orderWith(status: OrderStatus) = order("https://maps.google.com/?q=10.5,-66.9").copy(status = status)

    /** Answers each `getOrderDetail` with the next order in the list; the last one repeats. */
    private class SequenceDriverRepository(orders: List<ActiveOrder>) : DriverRepository by FakeDriverRepository(orders.first()) {
        private val queue = ArrayDeque(orders)
        var calls = 0
            private set
        var failNext = false
        var failWith: Throwable? = null

        override suspend fun getOrderDetail(orderId: Int): ActiveOrder {
            calls += 1
            failWith?.let { throw it }
            if (failNext) {
                failNext = false
                throw RuntimeException("offline")
            }
            return if (queue.size > 1) queue.removeFirst() else queue.first()
        }
    }

    @Test
    fun `announces the completion when the staff completes the order while the screen is open`() = runTest {
        val repo = SequenceDriverRepository(listOf(orderWith(OrderStatus.DELIVERED), orderWith(OrderStatus.DELIVERED), orderWith(OrderStatus.COMPLETED)))
        val vm = OrderDetailViewModel(repo, FakeDriverProfileStore(DriverUser(7, "Ana", null, "repartidor", null)))
        vm.load(1)
        advanceUntilIdle()
        val watcher = launch { vm.watchForCompletion(intervalMs = 1_000) }

        advanceTimeBy(1_100)
        assertFalse("still delivered: nothing to announce yet", vm.completionAnnounced)

        advanceTimeBy(1_000)
        assertTrue(vm.completionAnnounced)
        assertEquals(OrderStatus.COMPLETED, vm.order?.status)
        watcher.cancel()
    }

    @Test
    fun `does not announce an order that was already completed when the screen was opened`() = runTest {
        val repo = SequenceDriverRepository(listOf(orderWith(OrderStatus.COMPLETED)))
        val vm = OrderDetailViewModel(repo, FakeDriverProfileStore(DriverUser(7, "Ana", null, "repartidor", null)))
        vm.load(1)
        advanceUntilIdle()
        val watcher = launch { vm.watchForCompletion(intervalMs = 1_000) }

        advanceTimeBy(5_000)

        assertFalse(vm.completionAnnounced)
        watcher.cancel()
    }

    @Test
    fun `keeps watching after a failed refresh`() = runTest {
        val repo = SequenceDriverRepository(listOf(orderWith(OrderStatus.DELIVERED), orderWith(OrderStatus.COMPLETED)))
        val vm = OrderDetailViewModel(repo, FakeDriverProfileStore(DriverUser(7, "Ana", null, "repartidor", null)))
        vm.load(1)
        advanceUntilIdle()
        repo.failNext = true
        val watcher = launch { vm.watchForCompletion(intervalMs = 1_000) }

        advanceTimeBy(1_100)
        assertFalse("the failed refresh changes nothing on screen", vm.completionAnnounced)
        assertNull(vm.error)

        advanceTimeBy(1_000)
        assertTrue("the next refresh still sees the completion", vm.completionAnnounced)
        watcher.cancel()
    }

    private fun httpError(code: Int) = HttpException(Response.error<Unit>(code, "".toResponseBody(null)))

    @Test
    fun `a 404 refresh means the order is no longer assigned and stops the watch`() = runTest {
        val repo = SequenceDriverRepository(listOf(orderWith(OrderStatus.ASSIGNED)))
        val vm = OrderDetailViewModel(repo, FakeDriverProfileStore(DriverUser(7, "Ana", null, "repartidor", null)))
        vm.load(1)
        advanceUntilIdle()
        val watcher = launch { vm.watchForCompletion(intervalMs = 1_000) }

        repo.failWith = httpError(500)
        advanceTimeBy(1_100)
        assertFalse(vm.orderUnavailable)

        repo.failWith = httpError(404)
        advanceTimeBy(1_000)
        assertTrue(vm.orderUnavailable)
        assertTrue(watcher.isCompleted)
    }

    @Test
    fun `a 404 on the initial load reports the order as unavailable instead of an error`() = runTest {
        val repo = SequenceDriverRepository(listOf(orderWith(OrderStatus.ASSIGNED)))
        repo.failWith = httpError(404)
        val vm = OrderDetailViewModel(repo, FakeDriverProfileStore(DriverUser(7, "Ana", null, "repartidor", null)))

        vm.load(1)
        advanceUntilIdle()

        assertTrue(vm.orderUnavailable)
        assertNull(vm.error)
    }

    @Test
    fun `does not watch before the order has loaded`() = runTest {
        val repo = SequenceDriverRepository(listOf(orderWith(OrderStatus.COMPLETED)))
        val vm = OrderDetailViewModel(repo, FakeDriverProfileStore(DriverUser(7, "Ana", null, "repartidor", null)))
        val watcher = launch { vm.watchForCompletion(intervalMs = 1_000) }

        advanceTimeBy(3_000)

        assertFalse(vm.completionAnnounced)
        assertEquals(0, repo.calls)
        watcher.cancel()
    }

    @Test
    fun `a driver who already closed their part of a shared order has no delivery to make`() = runTest {
        val repo = FakeDriverRepository(order("https://maps.google.com/?q=1,2", delivered = listOf(7), status = OrderStatus.IN_TRANSIT))
        val vm = OrderDetailViewModel(repo, FakeDriverProfileStore(DriverUser(7, "Ana", null, "repartidor", null)))

        vm.load(1)
        advanceUntilIdle()

        assertTrue(vm.ownPartDelivered)
    }

    @Test
    fun `a driver whose partner already delivered still has their own delivery to make`() = runTest {
        val repo = FakeDriverRepository(order("https://maps.google.com/?q=1,2", delivered = listOf(9), status = OrderStatus.IN_TRANSIT))
        val vm = OrderDetailViewModel(repo, FakeDriverProfileStore(DriverUser(7, "Ana", null, "repartidor", null)))

        vm.load(1)
        advanceUntilIdle()

        assertFalse(vm.ownPartDelivered)
    }

    @Test
    fun `without a cached profile the screen never claims the part is delivered`() = runTest {
        val repo = FakeDriverRepository(order("https://maps.google.com/?q=1,2", delivered = listOf(7), status = OrderStatus.IN_TRANSIT))
        val vm = OrderDetailViewModel(repo, FakeDriverProfileStore(null))

        vm.load(1)
        advanceUntilIdle()

        assertFalse(vm.ownPartDelivered)
    }

    // ── Más tiempo: el aviso del staff recarga el pedido abierto al instante ─────────────────────

    private fun withClock(expiresIn: Int) = order("https://maps.google.com/?q=10.5,-66.9")
        .copy(deadlines = listOf(DriverDeadline(7, DeadlineStage.ARRIVE_STORE, expiresIn)))

    @Test
    fun `reloads the open order as soon as a push names it, without waiting for the next refresh`() = runTest {
        val repo = SequenceDriverRepository(listOf(withClock(600), withClock(900)))
        val bus = PushEventBus()
        val vm = OrderDetailViewModel(repo, FakeDriverProfileStore(DriverUser(7, "Ana", null, "repartidor", null)), bus)
        vm.load(1)
        advanceUntilIdle()
        assertEquals(600, vm.myDeadline?.expiresIn)
        val watcher = launch { vm.watchPushes() }
        runCurrent()

        bus.emit(PushMessage(PushType.ORDER_DEADLINE_EXTENDED, 1, null, null))
        runCurrent()

        assertEquals("the new time is on screen right away", 900, vm.myDeadline?.expiresIn)
        watcher.cancel()
    }

    @Test
    fun `a push for another order does not reload this one`() = runTest {
        val repo = SequenceDriverRepository(listOf(withClock(600), withClock(900)))
        val bus = PushEventBus()
        val vm = OrderDetailViewModel(repo, FakeDriverProfileStore(DriverUser(7, "Ana", null, "repartidor", null)), bus)
        vm.load(1)
        advanceUntilIdle()
        val callsAfterLoad = repo.calls
        val watcher = launch { vm.watchPushes() }
        runCurrent()

        bus.emit(PushMessage(PushType.ORDER_DEADLINE_EXTENDED, 99, null, null))
        runCurrent()

        assertEquals(callsAfterLoad, repo.calls)
        assertEquals(600, vm.myDeadline?.expiresIn)
        watcher.cancel()
    }
}
