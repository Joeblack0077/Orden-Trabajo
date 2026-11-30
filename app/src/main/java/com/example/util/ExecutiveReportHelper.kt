package com.example.util

import com.example.data.model.SparePart
import com.example.data.model.WorkOrder
import java.util.Locale

data class OrderExecutiveReport(
    val orderNumber: String,
    val status: String,
    val staName: String,
    val cityDepartment: String,
    val attentionDate: String,
    val deliveryDate: String,
    val registrationTime: String,
    val technicianName: String,
    val technicianEmail: String,
    val clientName: String,
    val clientDniRuc: String,
    val clientPhone: String,
    val clientAddress: String,
    val clientEmail: String,
    val vehicleBrand: String,
    val vehicleModel: String,
    val vehicleType: String,
    val plateNumber: String,
    val chassisNumber: String,
    val engineNumber: String,
    val mileage: String,
    val displacement: String,
    val serviceType: String,
    val clientObservations: String,
    val staObservations: String,
    val diagnosisAndWorkDone: String,
    val spareParts: List<SparePart>,
    val totalPartsUnits: Int,
    val totalPartsCostSoles: Double,
    val fuelPercent: Int,
    val inventoryCheckedCount: Int,
    val hasGps: Boolean,
    val gpsCoordinatesText: String,
    val geoAddress: String,
    val signaturesCount: Int,
    val declarationPersonName: String,
    val declarationPersonDni: String
)

object ExecutiveReportHelper {

    fun filterCompletedOrders(orders: List<WorkOrder>): List<WorkOrder> {
        return orders.filter { it.status == "COMPLETADO" }
    }

    fun parseSparePartsSafe(sparePartsJson: String): List<SparePart> {
        if (sparePartsJson.isBlank()) return emptyList()
        return try {
            val list = mutableListOf<SparePart>()
            val arr = org.json.JSONArray(sparePartsJson)
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                list.add(
                    SparePart(
                        id = o.optString("id", "$i"),
                        description = o.optString("description", ""),
                        code = o.optString("code", ""),
                        quantity = o.optInt("quantity", 1).coerceAtLeast(0),
                        unitPrice = o.optDouble("unitPrice", 0.0).let { if (it.isNaN() || it < 0.0) 0.0 else it }
                    )
                )
            }
            list
        } catch (_: Throwable) {
            parseSparePartsFallback(sparePartsJson)
        }
    }

    internal fun parseSparePartsFallback(json: String): List<SparePart> {
        val objectRegex = Regex("""\{[^{}]*\}""")
        val idRegex = Regex(""""id"\s*:\s*"([^"]*)"""")
        val descRegex = Regex(""""description"\s*:\s*"([^"]*)"""")
        val codeRegex = Regex(""""code"\s*:\s*"([^"]*)"""")
        val qtyRegex = Regex(""""quantity"\s*:\s*(-?\d+)""")
        val priceRegex = Regex(""""unitPrice"\s*:\s*(-?\d+(?:\.\d+)?)""")

        val list = mutableListOf<SparePart>()
        var idx = 0
        for (match in objectRegex.findAll(json)) {
            val objText = match.value
            val id = idRegex.find(objText)?.groupValues?.get(1) ?: "$idx"
            val desc = descRegex.find(objText)?.groupValues?.get(1) ?: ""
            val code = codeRegex.find(objText)?.groupValues?.get(1) ?: ""
            val qty = qtyRegex.find(objText)?.groupValues?.get(1)?.toIntOrNull()?.coerceAtLeast(0) ?: 1
            val price = priceRegex.find(objText)?.groupValues?.get(1)?.toDoubleOrNull()?.let {
                if (it.isNaN() || it < 0.0) 0.0 else it
            } ?: 0.0
            list.add(SparePart(id = id, description = desc, code = code, quantity = qty, unitPrice = price))
            idx++
        }
        return list
    }

    fun buildOrderExecutiveReport(order: WorkOrder): OrderExecutiveReport {
        val parts = parseSparePartsSafe(order.sparePartsJson)
        val totalPartsUnits = parts.sumOf { it.quantity.coerceAtLeast(0) }
        val totalPartsCost = parts.sumOf { it.quantity.coerceAtLeast(0) * it.unitPrice.coerceAtLeast(0.0) }

        val inventoryChecks = listOf(
            order.invPropertyCard,
            order.invSoat,
            order.invHelmet,
            order.invBattery,
            order.invFuelCap,
            order.invContactKey,
            order.invSeat,
            order.invOwnerManual,
            order.invLeftMirror,
            order.invRightMirror,
            order.invFrontLight,
            order.invTurnSignals,
            order.invKickStarter,
            order.invGearPedal,
            order.invHorn,
            order.invVideoRecord
        ).count { it }

        val signaturesCount = listOf(
            order.mechanicReceptionSignature,
            order.clientReceptionSignature,
            order.mechanicDeliverySignature,
            order.clientDeliverySignature
        ).count { !it.isNullOrBlank() }

        val hasGps = order.latitude != null && order.longitude != null
        val gpsText = if (hasGps) {
            String.format(Locale.US, "%.5f, %.5f", order.latitude, order.longitude)
        } else {
            "Sin coordenadas GPS"
        }

        val cityDept = listOf(order.city.trim(), order.province.trim(), order.department.trim())
            .filter { it.isNotBlank() }
            .joinToString(", ")
            .ifBlank { "No especificado" }

        return OrderExecutiveReport(
            orderNumber = order.orderNumber,
            status = order.status,
            staName = order.staName.ifBlank { "SERVICIO TÉCNICO AUTORIZADO (STA)" },
            cityDepartment = cityDept,
            attentionDate = order.attentionDate.ifBlank { "-" },
            deliveryDate = order.deliveryDate.ifBlank { "-" },
            registrationTime = order.registrationTime.ifBlank { "-" },
            technicianName = order.mechanicDeliveryName.ifBlank {
                order.mechanicReceptionName.ifBlank { order.technicianEmail }
            },
            technicianEmail = order.technicianEmail,
            clientName = order.clientName.ifBlank { "Cliente no especificado" },
            clientDniRuc = order.clientDniRuc.ifBlank { "-" },
            clientPhone = order.clientPhone.ifBlank { "-" },
            clientAddress = order.clientAddress.ifBlank { "-" },
            clientEmail = order.clientEmail.ifBlank { "-" },
            vehicleBrand = order.brand.ifBlank { "-" },
            vehicleModel = order.model.ifBlank { "-" },
            vehicleType = order.vehicleType.ifBlank { "-" },
            plateNumber = order.plateNumber.ifBlank { "S/P" },
            chassisNumber = order.chassisNumber.ifBlank { "-" },
            engineNumber = order.engineNumber.ifBlank { "-" },
            mileage = if (order.mileage.isNotBlank()) "${order.mileage} km" else "-",
            displacement = order.displacement.ifBlank { "-" },
            serviceType = order.serviceTypes.ifBlank { "No especificado" },
            clientObservations = order.clientObservations.ifBlank { "Sin observaciones" },
            staObservations = order.staObservations.ifBlank { "Sin observaciones" },
            diagnosisAndWorkDone = order.diagnosisAndWorkDone.ifBlank { "Sin detalle registrado" },
            spareParts = parts,
            totalPartsUnits = totalPartsUnits,
            totalPartsCostSoles = totalPartsCost,
            fuelPercent = (order.fuelLevel.coerceIn(0f, 1f) * 100f).toInt(),
            inventoryCheckedCount = inventoryChecks,
            hasGps = hasGps,
            gpsCoordinatesText = gpsText,
            geoAddress = order.geoAddress,
            signaturesCount = signaturesCount,
            declarationPersonName = order.declarationPersonName.ifBlank { order.clientName.ifBlank { "-" } },
            declarationPersonDni = order.declarationPersonDni.ifBlank { order.clientDniRuc.ifBlank { "-" } }
        )
    }

    fun formatExecutiveReportText(order: WorkOrder): String {
        val r = buildOrderExecutiveReport(order)
        return buildString {
            appendLine("📊 REPORTE EJECUTIVO DE ORDEN DE TRABAJO Nº ${r.orderNumber}")
            appendLine("====================================================")
            appendLine("• Estado: ${r.status}")
            appendLine("• STA: ${r.staName}")
            appendLine("• Ubicación: ${r.cityDepartment}")
            appendLine("• Fecha Atención: ${r.attentionDate} | Hora: ${r.registrationTime}")
            appendLine("• Fecha Entrega: ${r.deliveryDate}")
            appendLine("• Técnico Responsable: ${r.technicianName} (${r.technicianEmail})")
            appendLine()
            appendLine("👤 CLIENTE Y UNIDAD")
            appendLine("• Cliente: ${r.clientName} (DNI/RUC: ${r.clientDniRuc})")
            appendLine("• Teléfono: ${r.clientPhone} | Correo: ${r.clientEmail}")
            appendLine("• Unidad: ${r.vehicleBrand} ${r.vehicleModel} (${r.vehicleType})")
            appendLine("• Placa: ${r.plateNumber} | Chasis: ${r.chassisNumber} | Km: ${r.mileage}")
            appendLine()
            appendLine("🔧 SERVICIO Y DIAGNÓSTICO")
            appendLine("• Tipo de Servicio: ${r.serviceType}")
            appendLine("• Obs. Cliente: ${r.clientObservations}")
            appendLine("• Obs. STA: ${r.staObservations}")
            appendLine("• Diagnóstico y Trabajo Realizado: ${r.diagnosisAndWorkDone}")
            appendLine()
            appendLine("💰 REPUESTOS UTILIZADOS (SOLES)")
            if (r.spareParts.isEmpty()) {
                appendLine("• Sin repuestos registrados")
            } else {
                r.spareParts.forEach { part ->
                    val sub = part.quantity.coerceAtLeast(0) * part.unitPrice.coerceAtLeast(0.0)
                    appendLine(
                        "• ${part.quantity}x ${part.description} (${part.code.ifBlank { "S/C" }}): " +
                            "P.U. S/ ${String.format(Locale.US, "%.2f", part.unitPrice)} -> " +
                            "S/ ${String.format(Locale.US, "%.2f", sub)}"
                    )
                }
            }
            appendLine("• Repuestos Total: S/ ${String.format(Locale.US, "%.2f", r.totalPartsCostSoles)}")
            appendLine()
            appendLine("✅ TRAZABILIDAD Y CONFORMIDAD")
            appendLine("• Combustible ingreso: ${r.fuelPercent}% | Inventario: ${r.inventoryCheckedCount}/16 ítems")
            appendLine("• GPS: ${r.gpsCoordinatesText}${if (r.geoAddress.isNotBlank()) " (${r.geoAddress})" else ""}")
            appendLine("• Conformidad: ${r.declarationPersonName} (DNI: ${r.declarationPersonDni})")
            appendLine("• Firmas digitales registradas: ${r.signaturesCount}/4")
        }
    }
}
