package com.example.util

import com.example.data.model.SparePart
import com.example.data.model.WorkOrder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object AutocompleteHelper {

    val BRANDS = listOf("Hero", "Lifan", "Honda", "Yamaha", "Bajaj", "Wanxin", "Ronco", "Italika")
    val VEHICLE_TYPES = listOf("Motocicleta Lineal", "Mototaxi", "Carguero", "Motor", "Otros")
    val CITIES = listOf("Lima", "Trujillo", "Arequipa", "Chiclayo", "Piura", "Huancayo", "Cusco", "Tarapoto", "Iquitos", "Pucallpa")
    val DEPARTMENTS = listOf("Lima", "La Libertad", "Arequipa", "Lambayeque", "Piura", "Junín", "Cusco", "San Martín", "Loreto", "Ucayali")
    
    val SERVICE_TYPES = listOf(
        "Mantenimiento Preventivo",
        "Reparación",
        "Atención por Garantía",
        "Auxilio Mecánico",
        "Activación",
        "Recuperación",
        "Ensamblaje / PDI"
    )

    fun todayDate(): String {
        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        return sdf.format(Date())
    }

    fun currentTime(): String {
        val sdf = SimpleDateFormat("hh:mm a", Locale.getDefault())
        return sdf.format(Date())
    }

    /**
     * Generates a fully populated, realistic WorkOrder for rapid autocompletion during testing or fast filing.
     */
    fun createSampleWorkOrder(
        orderNumber: String,
        userId: Long,
        technicianEmail: String,
        technicianName: String,
        technicianDni: String,
        staName: String,
        templateIndex: Int = 0
    ): WorkOrder {
        val today = todayDate()

        return when (templateIndex % 2) {
            0 -> WorkOrder(
                orderNumber = orderNumber,
                userId = userId,
                technicianEmail = technicianEmail,
                status = "COMPLETADO",
                
                // Bloque 1
                attentionDate = today,
                city = "Cercado de Lima",
                province = "Lima",
                department = "Lima",
                staName = staName.ifBlank { "SERVICIO TÉCNICO AUTORIZADO (STA)" },
                latitude = -12.046374,
                longitude = -77.042793,
                geoAddress = "Av. Nicolás de Piérola 742, Cercado de Lima, Lima",
                registrationTime = currentTime(),
                clientName = "Juan Carlos Paredes Huamán",
                clientAddress = "Av. Nicolás de Piérola 742, Cercado de Lima",
                clientEmail = "j.paredes@gmail.com",
                clientPhone = "987654321",
                clientDniRuc = "42879512",
                vehicleType = "Motocicleta Lineal",
                brand = "Hero",
                model = "Hunk 160R Fi",
                chassisNumber = "9F6K160R8NB045812",
                engineNumber = "HK160E45892",
                color = "Rojo Deportivo / Negro",
                plateNumber = "7845-8B",
                mileage = "12500",
                displacement = "163 cc",
                purchaseDate = "15/03/2023",

                // Bloque 2
                fuelLevel = 0.5f,
                inventoryMileage = "12500",
                inventoryModel = "Hunk 160R Fi",
                inventoryPlate = "7845-8B",
                inventoryObservations = "Unidad con leves rayaduras superficiales en protector de escape. Espejos y faros en óptimo estado.",
                invPropertyCard = true,
                invSoat = true,
                invHelmet = true,
                invBattery = true,
                invFuelCap = true,
                invContactKey = true,
                invSeat = true,
                invOwnerManual = true,
                invLeftMirror = true,
                invRightMirror = true,
                invFrontLight = true,
                invTurnSignals = true,
                invKickStarter = true,
                invGearPedal = true,
                invHorn = true,
                invVideoRecord = true,
                mechanicReceptionName = technicianName,
                mechanicReceptionDni = technicianDni,
                clientReceptionName = "Juan Carlos Paredes Huamán",
                clientReceptionDni = "42879512",
                receptionDate = today,

                // Bloque 3
                serviceTypes = "Mantenimiento Preventivo",
                clientObservations = "Cliente reporta que el freno trasero hace un chillido al frenar y solicita afinamiento general y cambio de aceite de los 12,000 km.",
                staObservations = "Vehículo ingresa operativo. Pastillas de freno con desgaste de 70%. Filtro de aire saturado de polvo.",
                diagnosisAndWorkDone = "Afinamiento mayor: limpieza y calibración de cuerpo de aceleración, cambio de bujía iridium, cambio de aceite 10W-30 Hero Genuine, purga y cambio de pastillas de freno traseras, regulación de cadena de transmisión.",
                sparePartsJson = """[
                    {"id":"1","description":"Aceite Sintético Hero 4T 10W-30","code":"HER-OIL-10W30","quantity":1,"unitPrice":38.0},
                    {"id":"2","description":"Filtro de Aire Hunk 160R","code":"HER-17211-HK","quantity":1,"unitPrice":28.0},
                    {"id":"3","description":"Pastillas de Freno Traseras","code":"HER-43105-DK","quantity":1,"unitPrice":45.0},
                    {"id":"4","description":"Bujía NGK CPR8EA-9","code":"NGK-CPR8EA","quantity":1,"unitPrice":22.0}
                ]""",

                // Bloque 4
                declarationPersonName = "Juan Carlos Paredes Huamán",
                declarationPersonDni = "42879512",
                mechanicDeliveryName = technicianName,
                mechanicDeliveryDni = technicianDni,
                deliveryDate = today
            )
            else -> WorkOrder(
                orderNumber = orderNumber,
                userId = userId,
                technicianEmail = technicianEmail,
                status = "COMPLETADO",
                
                // Bloque 1
                attentionDate = today,
                city = "El Porvenir",
                province = "Trujillo",
                department = "La Libertad",
                staName = staName.ifBlank { "SERVICIO TÉCNICO AUTORIZADO (STA)" },
                latitude = -8.111777,
                longitude = -79.028668,
                geoAddress = "Calle Los Diamantes 340, El Porvenir, Trujillo, La Libertad",
                registrationTime = currentTime(),
                clientName = "Distribuidora del Norte S.A.C.",
                clientAddress = "Calle Los Diamantes 340, El Porvenir",
                clientEmail = "logistica@distnorte.pe",
                clientPhone = "944112233",
                clientDniRuc = "20608974512",
                vehicleType = "Carguero",
                brand = "Lifan",
                model = "LF200ZH-3 Cargo",
                chassisNumber = "LF8200ZH3MK012944",
                engineNumber = "LF163FML-78901",
                color = "Azul Industrial",
                plateNumber = "5621-3T",
                mileage = "24800",
                displacement = "200 cc",
                purchaseDate = "10/08/2022",

                // Bloque 2
                fuelLevel = 0.75f,
                inventoryMileage = "24800",
                inventoryModel = "LF200ZH-3 Cargo",
                inventoryPlate = "5621-3T",
                inventoryObservations = "Tolva de carga con desgaste de pintura habitual de trabajo. Corona y cardán operativos.",
                invPropertyCard = true,
                invSoat = true,
                invHelmet = false,
                invBattery = true,
                invFuelCap = true,
                invContactKey = true,
                invSeat = true,
                invOwnerManual = false,
                invLeftMirror = true,
                invRightMirror = true,
                invFrontLight = true,
                invTurnSignals = true,
                invKickStarter = true,
                invGearPedal = true,
                invHorn = true,
                invVideoRecord = true,
                mechanicReceptionName = technicianName,
                mechanicReceptionDni = technicianDni,
                clientReceptionName = "Marcos Soto Aguilar (Conductor)",
                clientReceptionDni = "47651290",
                receptionDate = today,

                // Bloque 3
                serviceTypes = "Reparación",
                clientObservations = "Dificultad para entrar en tercera velocidad, clutch patina en subidas cargadas. Fuga de aceite en reten de selector.",
                staObservations = "Discos de embrague cristalizados por sobreesfuerzo. Reten de eje de cambios cuarteado.",
                diagnosisAndWorkDone = "Desarme de tapa de embrague, cambio de juego completo de discos de embrague y resortes, reemplazo de empaque y retén de selector, cambio de valvulina en corona y aceite de motor.",
                sparePartsJson = """[
                    {"id":"1","description":"Kit Discos Embrague Lifan 200cc","code":"LIF-CLUTCH-200","quantity":1,"unitPrice":85.0},
                    {"id":"2","description":"Empaque Tapa Embrague","code":"LIF-GASK-01","quantity":1,"unitPrice":15.0},
                    {"id":"3","description":"Retén Selector de Cambios","code":"OIL-SEAL-14X28","quantity":1,"unitPrice":12.0},
                    {"id":"4","description":"Aceite Mineral 20W-50 4T Lifan","code":"LIF-OIL-20W50","quantity":2,"unitPrice":28.0}
                ]""",

                // Bloque 4
                declarationPersonName = "Marcos Soto Aguilar",
                declarationPersonDni = "47651290",
                mechanicDeliveryName = technicianName,
                mechanicDeliveryDni = technicianDni,
                deliveryDate = today
            )
        }
    }
}
