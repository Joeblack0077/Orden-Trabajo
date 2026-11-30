package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "work_orders",
    indices = [
        Index(value = ["orderNumber"], unique = true),
        Index(value = ["userId"]),
        Index(value = ["createdAt"])
    ]
)
data class WorkOrder(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val orderNumber: String, // e.g. "020401"
    val userId: Long,
    val technicianEmail: String,
    val status: String = "COMPLETADO", // "BORRADOR", "RECEPCIONADO", "COMPLETADO"
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val pdfPath: String? = null,
    val isCloudSynced: Boolean = true,

    // Geolocalización GPS registrada y Hora de Registro
    val latitude: Double? = null,
    val longitude: Double? = null,
    val geoAddress: String = "",
    val locationAccuracy: Float? = null,
    val registrationTime: String = "",

    // --- BLOQUE 1: CABECERA, CLIENTE, UNIDAD ---
    val attentionDate: String = "",
    val city: String = "", // Distrito
    val province: String = "", // Provincia
    val department: String = "",
    val staName: String = "",
    
    // Datos del cliente
    val clientName: String = "",
    val clientAddress: String = "",
    val clientEmail: String = "",
    val clientPhone: String = "",
    val clientDniRuc: String = "",

    // Tipo de vehículo
    val vehicleType: String = "Motocicleta Lineal", // Motocicleta Lineal, Mototaxi, Carguero, Motor, Otros
    val vehicleTypeOther: String = "",

    // Datos de la unidad
    val brand: String = "",
    val model: String = "",
    val chassisNumber: String = "",
    val engineNumber: String = "",
    val color: String = "",
    val plateNumber: String = "", // Opcional
    val mileage: String = "",
    val displacement: String = "", // Cilindrada
    val purchaseDate: String = "",

    // --- BLOQUE 2: INVENTARIO DE RECEPCIÓN Y FIRMAS DE RECEPCIÓN ---
    val fuelLevel: Float = 0.5f, // 0.0 (E) to 1.0 (F)
    val inventoryMileage: String = "",
    val inventoryModel: String = "",
    val inventoryPlate: String = "",
    val inventoryObservations: String = "",

    // Checkboxes de inventario
    val invPropertyCard: Boolean = false,
    val invSoat: Boolean = false,
    val invHelmet: Boolean = false,
    val invBattery: Boolean = false,
    val invFuelCap: Boolean = false,
    val invContactKey: Boolean = false,
    val invSeat: Boolean = false,
    val invOwnerManual: Boolean = false,
    val invLeftMirror: Boolean = false,
    val invRightMirror: Boolean = false,
    val invFrontLight: Boolean = false,
    val invTurnSignals: Boolean = false,
    val invKickStarter: Boolean = false,
    val invGearPedal: Boolean = false,
    val invHorn: Boolean = false,
    val invVideoRecord: Boolean = false,

    // Firmas de Recepción
    val mechanicReceptionSignature: String? = null, // Base64
    val mechanicReceptionName: String = "",
    val mechanicReceptionDni: String = "",
    val clientReceptionSignature: String? = null, // Base64
    val clientReceptionName: String = "",
    val clientReceptionDni: String = "",
    val receptionDate: String = "",

    // --- BLOQUE 3: OBSERVACIONES, DIAGNÓSTICO, REPUESTOS Y TIPO DE SERVICIO ---
    val serviceTypes: String = "Mantenimiento Preventivo", // Comma-separated or selected
    val clientObservations: String = "",
    val staObservations: String = "",
    val diagnosisAndWorkDone: String = "",
    val sparePartsJson: String = "[]",

    // --- BLOQUE 4: CONFORMIDAD Y FIRMAS DE ENTREGA ---
    val declarationPersonName: String = "",
    val declarationPersonDni: String = "",
    val clientDeliverySignature: String? = null, // Base64
    val mechanicDeliverySignature: String? = null, // Base64
    val mechanicDeliveryName: String = "",
    val mechanicDeliveryDni: String = "",
    val deliveryDate: String = ""
)
