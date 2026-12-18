package com.citta.driver.domain.orders

/**
 * Incident categories offered to the driver, the same ones as the iOS app. The backend stores
 * `tipo` as free text (`VARCHAR(40)`); these stable codes are what is sent.
 */
enum class IncidentType(val code: String, val title: String) {
    ACCIDENT("accidente", "Accidente"),
    VEHICLE_BREAKDOWN("vehiculo_averiado", "Vehículo averiado"),
    CUSTOMER_ABSENT("cliente_ausente", "Cliente ausente"),
    WRONG_ADDRESS("direccion_incorrecta", "Dirección incorrecta"),
    RAIN("lluvia", "Lluvia"),
    OTHER("otro", "Otro"),
}
