package com.citta.driver.domain.orders

/** The clock the driver is running against on an order (`driver_deadlines`). */
data class DriverDeadline(val driverUserId: Int, val stage: DeadlineStage, val expiresIn: Int)

enum class DeadlineStage(val wire: String, val title: String, val notice: String) {
    ARRIVE_STORE(
        "arrive_store",
        "Para llegar a la tienda",
        "Tienes 20 min para llegar a la tienda. Si no, el pedido será reasignado.",
    ),
    LEAVE_STORE(
        "leave_store",
        "Para salir de la zona",
        "Tienes 10 min para salir de la zona. Si no, el pedido será reasignado.",
    ),
    DELIVER(
        "deliver",
        "Para entregar el pedido",
        "Entrega antes de 20 min para evitar penalizaciones.",
    ),
}

/** "18:05", or "Tiempo vencido" once it runs out. */
fun countdownText(secondsLeft: Long): String =
    if (secondsLeft <= 0) "Tiempo vencido" else "%d:%02d".format(secondsLeft / 60, secondsLeft % 60)
