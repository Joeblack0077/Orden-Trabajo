package com.example

import com.example.data.model.User
import com.example.data.model.WorkOrder
import com.example.util.AutocompleteHelper
import com.example.util.DateInputUtils
import com.example.util.ExecutiveReportHelper
import com.example.util.InactivityMonitor
import com.example.util.OrderWorkflowHelper
import com.example.util.SignatureUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun addition_isCorrect() {
        assertEquals(4, 2 + 2)
    }

    @Test
    fun verifySampleWorkOrderAutocomplete() {
        val sample = AutocompleteHelper.createSampleWorkOrder(
            orderNumber = "020401",
            userId = 1L,
            technicianEmail = "mecanico@sta.pe",
            technicianName = "Carlos Mendoza",
            technicianDni = "45892134",
            staName = "SERVICIO TÉCNICO AUTORIZADO (STA)",
            templateIndex = 0
        )
        assertNotNull(sample)
        assertEquals("020401", sample.orderNumber)
        assertEquals("Hero", sample.brand)
        assertTrue(sample.chassisNumber.isNotBlank())
        assertTrue(sample.clientDniRuc.isNotBlank())
        assertTrue(sample.fuelLevel in 0f..1f)
    }

    @Test
    fun verifySequentialNumberFormatting() {
        val num1 = 1
        val num2 = 2
        val num3 = 3
        val num4 = 4
        val num5 = 5
        assertEquals("000001", String.format("%06d", num1))
        assertEquals("000002", String.format("%06d", num2))
        assertEquals("000003", String.format("%06d", num3))
        assertEquals("000004", String.format("%06d", num4))
        assertEquals("000005", String.format("%06d", num5))
    }

    @Test
    fun verifyWorkOrderGeolocationFields() {
        val order = AutocompleteHelper.createSampleWorkOrder(
            orderNumber = "000001",
            userId = 1L,
            technicianEmail = "mecanico@sta.pe",
            technicianName = "Carlos Mendoza",
            technicianDni = "45892134",
            staName = "SERVICIO TÉCNICO AUTORIZADO (STA)",
            templateIndex = 0
        )
        assertNotNull(order.latitude)
        assertNotNull(order.longitude)
        assertTrue(order.latitude!! in -90.0..90.0)
        assertTrue(order.longitude!! in -180.0..180.0)
        assertTrue(order.geoAddress.isNotBlank())
        assertTrue(order.registrationTime.isNotBlank())
    }

    @Test
    fun verifyRegistrationTimeFormat() {
        val time = AutocompleteHelper.currentTime()
        assertNotNull(time)
        assertTrue(time.isNotBlank())
    }

    @Test
    fun verifySupportedBrandNames() {
        val brands = AutocompleteHelper.BRANDS
        assertTrue(brands.contains("Hero"))
        assertTrue(brands.contains("Lifan"))
        assertTrue(brands.contains("Honda"))
        assertTrue(brands.contains("Yamaha"))
        assertTrue(brands.contains("Bajaj"))
    }

    @Test
    fun verifyThreeMinuteInactivityTimeoutAndReset() {
        val start = 1_000_000L
        InactivityMonitor.reset(start)

        // Immediately after reset: not expired, not in warning
        assertFalse(InactivityMonitor.isExpired(start + 1_000L))
        assertFalse(InactivityMonitor.isWarningActive(start + 60_000L))

        // At 2m 50s (170,000 ms): warning active, not expired yet
        val at2m50s = start + 170_000L
        assertFalse(InactivityMonitor.isExpired(at2m50s))
        assertTrue(InactivityMonitor.isWarningActive(at2m50s))
        assertEquals(10_000L, InactivityMonitor.remainingMs(at2m50s))

        // User interacts at 2m 50s -> resets 3-minute timer
        InactivityMonitor.recordInteraction(at2m50s)
        assertFalse(InactivityMonitor.isWarningActive(at2m50s + 60_000L))
        assertFalse(InactivityMonitor.isExpired(at2m50s + 179_000L))

        // After full 3 minutes (180,000 ms) of inactivity -> expired
        assertTrue(InactivityMonitor.isExpired(at2m50s + 180_000L))
        assertEquals(0L, InactivityMonitor.remainingMs(at2m50s + 180_000L))
    }

    @Test
    fun verifyPendingOrderResumeStepsAfterBlocks1To3() {
        val savedAtBlock1 = WorkOrder(
            orderNumber = "000001",
            userId = 1L,
            technicianEmail = "mecanico@sta.pe",
            status = "PENDIENTE",
            clientName = "Juan Perez",
            brand = "Hero"
        )
        assertEquals(2, OrderWorkflowHelper.computeResumeStep(savedAtBlock1))
        assertTrue(OrderWorkflowHelper.getPendingStageDescription(savedAtBlock1).contains("Bloque 1"))

        val savedAtBlock2 = savedAtBlock1.copy(
            mechanicReceptionSignature = "sig_mech",
            clientReceptionSignature = "sig_client"
        )
        assertEquals(3, OrderWorkflowHelper.computeResumeStep(savedAtBlock2))
        assertTrue(OrderWorkflowHelper.getPendingStageDescription(savedAtBlock2).contains("Bloque 2"))

        val savedAtBlock3ObservationsOnly = savedAtBlock2.copy(
            serviceTypes = "Mantenimiento Preventivo",
            clientObservations = "Ruido en freno trasero",
            staObservations = "Pastillas desgastadas"
        )
        assertEquals(3, OrderWorkflowHelper.computeResumeStep(savedAtBlock3ObservationsOnly))
        assertTrue(OrderWorkflowHelper.getPendingStageDescription(savedAtBlock3ObservationsOnly).contains("Bloque 3"))

        val savedAtBlock3 = savedAtBlock2.copy(
            diagnosisAndWorkDone = "Cambio de aceite y filtro"
        )
        assertEquals(4, OrderWorkflowHelper.computeResumeStep(savedAtBlock3))
        assertTrue(OrderWorkflowHelper.getPendingStageDescription(savedAtBlock3).contains("Bloque 3"))

        val completedOrder = savedAtBlock3.copy(status = "COMPLETADO")
        assertEquals(4, OrderWorkflowHelper.computeResumeStep(completedOrder))
    }

    @Test
    fun verifySignatureFitsCompletelyInsidePdfBox() {
        val boxLeft = 30f
        val boxTop = 300f
        val boxWidth = 178f
        val boxHeight = 31.5f
        val padX = 6f
        val padY = 2f

        // Large tall signature (e.g. from high-DPI phone canvas)
        val tallFit = SignatureUtils.calculateFitRect(
            contentWidth = 500f,
            contentHeight = 400f,
            boxLeft = boxLeft,
            boxTop = boxTop,
            boxWidth = boxWidth,
            boxHeight = boxHeight,
            paddingX = padX,
            paddingY = padY
        )
        assertTrue(tallFit.left >= boxLeft + padX - 0.01f)
        assertTrue(tallFit.right <= boxLeft + boxWidth - padX + 0.01f)
        assertTrue(tallFit.top >= boxTop + padY - 0.01f)
        assertTrue(tallFit.bottom <= boxTop + boxHeight - padY + 0.01f)
        // Aspect ratio preserved (500:400 = 1.25)
        assertEquals(1.25f, tallFit.width / tallFit.height, 0.02f)

        // Very wide signature
        val wideFit = SignatureUtils.calculateFitRect(
            contentWidth = 600f,
            contentHeight = 40f,
            boxLeft = boxLeft,
            boxTop = boxTop,
            boxWidth = boxWidth,
            boxHeight = boxHeight,
            paddingX = padX,
            paddingY = padY
        )
        assertTrue(wideFit.left >= boxLeft + padX - 0.01f)
        assertTrue(wideFit.right <= boxLeft + boxWidth - padX + 0.01f)
        assertTrue(wideFit.top >= boxTop + padY - 0.01f)
        assertTrue(wideFit.bottom <= boxTop + boxHeight - padY + 0.01f)
        // Centered horizontally
        val boxCenterX = boxLeft + boxWidth / 2f
        val fitCenterX = (wideFit.left + wideFit.right) / 2f
        assertEquals(boxCenterX, fitCenterX, 0.02f)
    }

    @Test
    fun verifySparePartsTotalCostInSoles() {
        val order1 = WorkOrder(
            orderNumber = "000001",
            userId = 1L,
            technicianEmail = "mecanico@sta.pe",
            sparePartsJson = """[
                {"id":"1","description":"Aceite","code":"A1","quantity":2,"unitPrice":35.50},
                {"id":"2","description":"Filtro","code":"F1","quantity":1,"unitPrice":24.00}
            ]"""
        )
        val order2 = WorkOrder(
            orderNumber = "000002",
            userId = 1L,
            technicianEmail = "mecanico@sta.pe",
            sparePartsJson = """[
                {"id":"3","description":"Pastillas","code":"P1","quantity":1,"unitPrice":45.00}
            ]"""
        )
        val orderEmpty = WorkOrder(
            orderNumber = "000003",
            userId = 1L,
            technicianEmail = "mecanico@sta.pe",
            sparePartsJson = "[]"
        )

        assertEquals(95.0, OrderWorkflowHelper.calculateOrderPartsCost(order1.sparePartsJson), 0.001)
        assertEquals(45.0, OrderWorkflowHelper.calculateOrderPartsCost(order2.sparePartsJson), 0.001)
        assertEquals(0.0, OrderWorkflowHelper.calculateOrderPartsCost(orderEmpty.sparePartsJson), 0.001)
        assertEquals(140.0, OrderWorkflowHelper.calculateTotalPartsCost(listOf(order1, order2, orderEmpty)), 0.001)
    }

    @Test
    fun verifyPerCompletedOrderExecutiveReport() {
        val completedOrder = WorkOrder(
            orderNumber = "020499",
            userId = 1L,
            technicianEmail = "mecanico@sta.pe",
            status = "COMPLETADO",
            clientName = "María Rojas",
            clientDniRuc = "71234567",
            brand = "Hero",
            model = "Hunk 160R",
            plateNumber = "9876-AB",
            serviceTypes = "Mantenimiento Preventivo",
            diagnosisAndWorkDone = "Cambio de aceite, filtro y calibración de cadena",
            sparePartsJson = """[
                {"id":"1","description":"Aceite 10W40","code":"AC-01","quantity":2,"unitPrice":32.50},
                {"id":"2","description":"Filtro de aceite","code":"FA-02","quantity":1,"unitPrice":18.00}
            ]""",
            fuelLevel = 0.75f,
            invPropertyCard = true,
            invSoat = true,
            invHelmet = true,
            latitude = -12.0464,
            longitude = -77.0428,
            mechanicReceptionSignature = "sig1",
            clientReceptionSignature = "sig2",
            mechanicDeliverySignature = "sig3",
            clientDeliverySignature = "sig4",
            attentionDate = "14/11/2026",
            deliveryDate = "14/11/2026"
        )
        val pendingOrder = completedOrder.copy(orderNumber = "020500", status = "PENDIENTE")

        val completedOnly = ExecutiveReportHelper.filterCompletedOrders(listOf(completedOrder, pendingOrder))
        assertEquals(1, completedOnly.size)
        assertEquals("020499", completedOnly.first().orderNumber)

        val execReport = ExecutiveReportHelper.buildOrderExecutiveReport(completedOrder)
        assertEquals("020499", execReport.orderNumber)
        assertEquals(2, execReport.spareParts.size)
        assertEquals(3, execReport.totalPartsUnits)
        assertEquals(83.0, execReport.totalPartsCostSoles, 0.001)
        assertEquals(75, execReport.fuelPercent)
        assertEquals(3, execReport.inventoryCheckedCount)
        assertEquals(4, execReport.signaturesCount)
        assertTrue(execReport.hasGps)

        val formattedText = ExecutiveReportHelper.formatExecutiveReportText(completedOrder)
        assertTrue(formattedText.contains("ORDEN DE TRABAJO Nº 020499"))
        assertTrue(formattedText.contains("María Rojas"))
        assertTrue(formattedText.contains("Repuestos Total: S/ 83.00"))
        assertTrue(formattedText.contains("Firmas digitales registradas: 4/4"))
    }

    @Test
    fun verifyNextCorrelativeOrderNumberFromCompletedAndPending() {
        // Empty database -> starts at 000001
        assertEquals("000001", OrderWorkflowHelper.computeNextOrderNumber(emptyList()))

        // Last saved order in Completados (000001) -> next is 000002
        val comp1 = WorkOrder(
            orderNumber = "000001",
            userId = 1L,
            technicianEmail = "mecanico@sta.pe",
            status = "COMPLETADO"
        )
        assertEquals("000002", OrderWorkflowHelper.computeNextOrderNumber(listOf(comp1)))

        // Last saved order in Pendientes (000002) -> next is 000003
        val pend2 = WorkOrder(
            orderNumber = "000002",
            userId = 1L,
            technicianEmail = "mecanico@sta.pe",
            status = "PENDIENTE"
        )
        assertEquals("000003", OrderWorkflowHelper.computeNextOrderNumber(listOf(comp1, pend2)))

        // Higher correlative in either Completados or Pendientes -> continues from highest + 1
        val comp3 = comp1.copy(orderNumber = "000003", status = "COMPLETADO")
        val pend5 = pend2.copy(orderNumber = "000005", status = "PENDIENTE")
        assertEquals("000006", OrderWorkflowHelper.computeNextOrderNumber(listOf(comp1, pend2, comp3, pend5)))
    }

    @Test
    fun verifyAutomaticDateFormattingAndCursorOffsets() {
        assertEquals("", DateInputUtils.formatDigitsToDate(""))
        assertEquals("1", DateInputUtils.formatDigitsToDate("1"))
        assertEquals("14", DateInputUtils.formatDigitsToDate("14"))
        assertEquals("14/1", DateInputUtils.formatDigitsToDate("141"))
        assertEquals("14/11", DateInputUtils.formatDigitsToDate("1411"))
        assertEquals("14/11/2", DateInputUtils.formatDigitsToDate("14112"))
        assertEquals("14/11/2026", DateInputUtils.formatDigitsToDate("14112026"))
        // Ignores non-digit characters and caps at 8 digits (DDMMAAAA)
        assertEquals("05/08/2025", DateInputUtils.formatDigitsToDate("05-08-202599"))

        // Verify OffsetMapping stays strictly within bounds for every digit length 0..8
        for (len in 0..8) {
            val sample = "14112026".take(len)
            val transformed = DateInputUtils.formatDigitsToDate(sample)
            for (origOffset in 0..len) {
                val mapped = DateInputUtils.mapOriginalToTransformed(len, origOffset)
                assertTrue(mapped in 0..transformed.length)
            }
            for (transOffset in 0..transformed.length) {
                val mapped = DateInputUtils.mapTransformedToOriginal(len, transOffset)
                assertTrue(mapped in 0..len)
            }
        }
    }

    @Test
    fun verifyDefaultStaNameResolutionForRegisteredUsers() {
        val registeredStaUser = User(
            id = 10L,
            email = "taller@sta.pe",
            passwordHash = "1234",
            fullName = "Motos del Sur S.A.C.",
            dni = "20601234567",
            role = "STA",
            staName = "Motos del Sur S.A.C."
        )
        assertEquals("Motos del Sur S.A.C.", OrderWorkflowHelper.resolveDefaultStaName(registeredStaUser))

        val legacyRegisteredStaUser = registeredStaUser.copy(
            fullName = "Taller El Rápido STA",
            staName = "SERVICIO TÉCNICO AUTORIZADO (STA)"
        )
        assertEquals("Taller El Rápido STA", OrderWorkflowHelper.resolveDefaultStaName(legacyRegisteredStaUser))

        val defaultMechanicUser = User(
            id = 1L,
            email = "mecanico@sta.pe",
            passwordHash = "sta123",
            fullName = "Carlos Mendoza Ramos",
            dni = "45892134",
            role = "MECANICO",
            staName = "SERVICIO TÉCNICO AUTORIZADO (STA)"
        )
        assertEquals("Carlos Mendoza Ramos", OrderWorkflowHelper.resolveDefaultStaName(defaultMechanicUser))

        val supervisorUser = User(
            id = 2L,
            email = "sup@sta.pe",
            passwordHash = "1234",
            fullName = "Distribuidora Central STA",
            dni = "20555666777",
            role = "SUPERVISOR",
            staName = "SUPERVISIÓN STA PERÚ"
        )
        assertEquals("Distribuidora Central STA", OrderWorkflowHelper.resolveDefaultStaName(supervisorUser))
    }

    @Test
    fun verifyBlock1RequiresAllFieldsBeforeBlock2() {
        val validInput = OrderWorkflowHelper.Block1ValidationInput(
            staName = "Motos del Sur STA",
            attentionDate = "14/11/2026",
            city = "Cercado de Lima",
            province = "Lima",
            department = "Lima",
            clientName = "Juan Carlos Paredes",
            clientDniRuc = "42879512",
            clientPhone = "987654321",
            clientEmail = "j.paredes@gmail.com",
            clientAddress = "Av. Nicolás de Piérola 742",
            vehicleType = "Motocicleta Lineal",
            vehicleTypeOther = "",
            brand = "HERO",
            model = "HUNK 160R",
            chassisNumber = "9F6K160R8NB045812",
            engineNumber = "HK160E45892",
            color = "ROJO",
            mileage = "12500",
            displacement = "163 cc",
            purchaseDate = "15/03/2023"
        )

        // All fields completed (even without optional plateNumber) -> passes
        assertEquals(null, OrderWorkflowHelper.validateBlock1(validInput))

        // Every single required Block 1 field missing or incomplete blocks advancing to Block 2
        assertNotNull(OrderWorkflowHelper.validateBlock1(validInput.copy(staName = "")))
        assertNotNull(OrderWorkflowHelper.validateBlock1(validInput.copy(attentionDate = "14/11/20")))
        assertNotNull(OrderWorkflowHelper.validateBlock1(validInput.copy(city = "")))
        assertNotNull(OrderWorkflowHelper.validateBlock1(validInput.copy(province = "")))
        assertNotNull(OrderWorkflowHelper.validateBlock1(validInput.copy(department = "")))
        assertNotNull(OrderWorkflowHelper.validateBlock1(validInput.copy(clientName = "")))
        assertNotNull(OrderWorkflowHelper.validateBlock1(validInput.copy(clientDniRuc = "")))
        assertNotNull(OrderWorkflowHelper.validateBlock1(validInput.copy(clientPhone = "")))
        assertNotNull(OrderWorkflowHelper.validateBlock1(validInput.copy(clientEmail = "")))
        assertNotNull(OrderWorkflowHelper.validateBlock1(validInput.copy(clientAddress = "")))
        assertNotNull(OrderWorkflowHelper.validateBlock1(validInput.copy(vehicleType = "Otros", vehicleTypeOther = "")))
        assertEquals(null, OrderWorkflowHelper.validateBlock1(validInput.copy(vehicleType = "Otros", vehicleTypeOther = "Cuatrimoto")))
        assertNotNull(OrderWorkflowHelper.validateBlock1(validInput.copy(brand = "")))
        assertNotNull(OrderWorkflowHelper.validateBlock1(validInput.copy(model = "")))
        assertNotNull(OrderWorkflowHelper.validateBlock1(validInput.copy(chassisNumber = "")))
        assertNotNull(OrderWorkflowHelper.validateBlock1(validInput.copy(engineNumber = "")))
        assertNotNull(OrderWorkflowHelper.validateBlock1(validInput.copy(color = "")))
        assertNotNull(OrderWorkflowHelper.validateBlock1(validInput.copy(mileage = "")))
        assertNotNull(OrderWorkflowHelper.validateBlock1(validInput.copy(displacement = "")))
        assertNotNull(OrderWorkflowHelper.validateBlock1(validInput.copy(purchaseDate = "")))
        assertNotNull(OrderWorkflowHelper.validateBlock1(validInput.copy(purchaseDate = "15/03/20")))
    }

    @Test
    fun verifyBlock2SignaturesAndOptionalChecklist() {
        // Both signatures missing -> disabled / blocked
        assertFalse(OrderWorkflowHelper.areBlock2SignaturesComplete(null, null))
        assertFalse(OrderWorkflowHelper.areBlock2SignaturesComplete("", "   "))
        assertNotNull(OrderWorkflowHelper.validateBlock2(null, null))

        // Only STA receptionist signature -> still disabled / blocked
        assertFalse(OrderWorkflowHelper.areBlock2SignaturesComplete("base64_sta", null))
        assertNotNull(OrderWorkflowHelper.validateBlock2("base64_sta", ""))

        // Only Client reception signature -> still disabled / blocked
        assertFalse(OrderWorkflowHelper.areBlock2SignaturesComplete(null, "base64_client"))
        assertNotNull(OrderWorkflowHelper.validateBlock2("", "base64_client"))

        // Both signatures complete -> activates Guardar y Crear PDF and allows Siguiente: Bloque 3
        // regardless of whether inventory checklist options are checked or unchecked
        assertTrue(OrderWorkflowHelper.areBlock2SignaturesComplete("base64_sta", "base64_client"))
        assertEquals(null, OrderWorkflowHelper.validateBlock2("base64_sta", "base64_client"))
    }
}
