package com.example.util

import com.example.data.model.User
import com.example.data.model.WorkOrder

object OrderWorkflowHelper {

    /**
     * Determines the next block (2, 3, or 4) to continue a pending order,
     * based on which blocks have already been completed.
     */
    fun computeResumeStep(order: WorkOrder): Int {
        if (order.status == "COMPLETADO") return 4
        if (order.mechanicReceptionSignature.isNullOrBlank() || order.clientReceptionSignature.isNullOrBlank()) {
            return 2
        }
        if (order.diagnosisAndWorkDone.isBlank()) {
            return 3
        }
        return 4
    }

    /**
     * Human-readable stage description for pending work orders.
     */
    fun getPendingStageDescription(order: WorkOrder): String {
        return when (computeResumeStep(order)) {
            2 -> "Guardado en Bloque 1 • Pendiente: Bloques 2, 3 y 4"
            3 -> if (order.clientObservations.isNotBlank() || order.staObservations.isNotBlank()) {
                "Guardado en Bloque 3 • Pendiente: Diagnóstico y Bloque 4"
            } else {
                "Guardado en Bloque 2 • Pendiente: Bloques 3 y 4"
            }
            else -> "Guardado en Bloque 3 • Pendiente: Bloque 4 (Entrega)"
        }
    }

    /**
     * Calculates the total spare parts cost in Peruvian Soles (S/) for a single order's JSON array.
     */
    fun calculateOrderPartsCost(sparePartsJson: String): Double {
        if (sparePartsJson.isBlank()) return 0.0
        return try {
            var sum = 0.0
            val arr = org.json.JSONArray(sparePartsJson)
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                val qty = item.optInt("quantity", 1).coerceAtLeast(0)
                val price = item.optDouble("unitPrice", 0.0)
                if (!price.isNaN() && price >= 0.0) {
                    sum += (qty * price)
                }
            }
            sum
        } catch (_: Throwable) {
            calculateOrderPartsCostFallback(sparePartsJson)
        }
    }

    internal fun calculateOrderPartsCostFallback(json: String): Double {
        val objectRegex = Regex("""\{[^{}]*\}""")
        val qtyRegex = Regex(""""quantity"\s*:\s*(-?\d+)""")
        val priceRegex = Regex(""""unitPrice"\s*:\s*(-?\d+(?:\.\d+)?)""")
        var sum = 0.0
        for (match in objectRegex.findAll(json)) {
            val objText = match.value
            val qty = qtyRegex.find(objText)?.groupValues?.get(1)?.toIntOrNull()?.coerceAtLeast(0) ?: 1
            val price = priceRegex.find(objText)?.groupValues?.get(1)?.toDoubleOrNull() ?: 0.0
            if (!price.isNaN() && price >= 0.0) {
                sum += (qty * price)
            }
        }
        return sum
    }

    /**
     * Calculates the cumulative spare parts total in Soles (S/) across all work orders.
     */
    fun calculateTotalPartsCost(orders: List<WorkOrder>): Double {
        return orders.sumOf { calculateOrderPartsCost(it.sparePartsJson) }
    }

    /**
     * Computes the next correlative 6-digit order number taking as reference
     * the last/highest saved order in Completados or Pendientes.
     */
    fun computeNextOrderNumber(savedOrders: List<WorkOrder>): String {
        val maxNumber = savedOrders
            .filter { it.orderNumber.isNotBlank() }
            .mapNotNull { parseOrderNumberDigits(it.orderNumber) }
            .maxOrNull() ?: 0
        return String.format(java.util.Locale.US, "%06d", maxNumber + 1)
    }

    internal fun parseOrderNumberDigits(orderNumber: String): Int? {
        val trimmed = orderNumber.trim()
        if (trimmed.isEmpty()) return null
        trimmed.toIntOrNull()?.let { return it }
        val trailingDigits = Regex("""(\d+)$""").find(trimmed)?.groupValues?.get(1)
        return trailingDigits?.toIntOrNull()
    }

    /**
     * Resolves the default STA (Servicio Técnico Autorizado) name for Block 1
     * using the Name registered when creating the user account.
     */
    fun resolveDefaultStaName(user: User): String {
        return user.fullName.trim().ifBlank {
            user.staName.trim().ifBlank { "SERVICIO TÉCNICO AUTORIZADO (STA)" }
        }
    }

    data class Block1ValidationInput(
        val staName: String,
        val attentionDate: String,
        val city: String,
        val province: String,
        val department: String,
        val clientName: String,
        val clientDniRuc: String,
        val clientPhone: String,
        val clientEmail: String,
        val clientAddress: String,
        val vehicleType: String,
        val vehicleTypeOther: String,
        val brand: String,
        val model: String,
        val chassisNumber: String,
        val engineNumber: String,
        val color: String,
        val mileage: String,
        val displacement: String,
        val purchaseDate: String
    )

    /**
     * Validates that all required fields in Block 1 are completed before advancing to Block 2.
     * Note: N° Placa remains optional ("N° Placa (Opcional)").
     * Returns null if valid, or a descriptive Spanish error message for the first missing field.
     */
    fun validateBlock1(input: Block1ValidationInput): String? {
        return when {
            input.staName.isBlank() -> "Ingrese el nombre del Servicio Técnico Autorizado (STA)"
            DateInputUtils.extractDateDigits(input.attentionDate).length < 8 ->
                "Ingrese la Fecha de Atención completa (DD/MM/AAAA)"
            input.city.isBlank() -> "Ingrese el Distrito"
            input.province.isBlank() -> "Ingrese la Provincia"
            input.department.isBlank() -> "Ingrese el Departamento"
            input.clientName.isBlank() -> "Ingrese el Nombre y Apellidos del cliente"
            input.clientDniRuc.isBlank() -> "Ingrese el DNI o RUC del cliente"
            input.clientPhone.isBlank() -> "Ingrese el Teléfono del cliente"
            input.clientEmail.isBlank() -> "Ingrese el E-mail del cliente"
            input.clientAddress.isBlank() -> "Ingrese la Dirección del cliente"
            input.vehicleType.isBlank() -> "Seleccione el Tipo de Vehículo / Producto"
            input.vehicleType == "Otros" && input.vehicleTypeOther.isBlank() ->
                "Especifique el otro tipo de vehículo"
            input.brand.isBlank() -> "Ingrese la Marca del vehículo"
            input.model.isBlank() -> "Ingrese el Modelo de la unidad"
            input.chassisNumber.isBlank() -> "Ingrese el N° de Chasis de la unidad"
            input.engineNumber.isBlank() -> "Ingrese el N° de Motor de la unidad"
            input.color.isBlank() -> "Ingrese el Color de la unidad"
            input.mileage.isBlank() -> "Ingrese el Kilometraje de la unidad"
            input.displacement.isBlank() -> "Ingrese la Cilindrada de la unidad"
            DateInputUtils.extractDateDigits(input.purchaseDate).length < 8 ->
                "Ingrese la Fecha de Compra completa (DD/MM/AAAA)"
            else -> null
        }
    }

    /**
     * Returns true when both reception signatures (Firma Recepcionista STA and Firma Recepción Cliente)
     * in Block 2 are filled.
     */
    fun areBlock2SignaturesComplete(
        mechanicReceptionSignature: String?,
        clientReceptionSignature: String?
    ): Boolean {
        return !mechanicReceptionSignature.isNullOrBlank() && !clientReceptionSignature.isNullOrBlank()
    }

    /**
     * Validates Block 2 before advancing to Block 3 or saving PDF from Block 2.
     * Inventory checklist options are optional; only both reception signatures are required.
     */
    fun validateBlock2(
        mechanicReceptionSignature: String?,
        clientReceptionSignature: String?
    ): String? {
        if (mechanicReceptionSignature.isNullOrBlank()) {
            return "Complete la Firma Recepcionista STA"
        }
        if (clientReceptionSignature.isNullOrBlank()) {
            return "Complete la Firma Recepción Cliente"
        }
        return null
    }
}
