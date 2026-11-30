package com.example.ui.screens.order

import android.Manifest
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Pending
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.data.model.SparePart
import com.example.data.model.User
import com.example.data.model.WorkOrder
import com.example.data.repository.WorkOrderRepository
import com.example.ui.components.BlockStepBar
import com.example.ui.components.DateOutlinedTextField
import com.example.ui.components.FuelGaugeSelector
import com.example.ui.components.OrderExecutiveReportDialog
import com.example.ui.components.SignatureField
import com.example.ui.components.generateExecutiveReportPdfSafe
import com.example.util.AutocompleteHelper
import com.example.util.DateInputUtils
import com.example.util.LocationHelper
import com.example.util.OrderWorkflowHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkOrderFormScreen(
    currentUser: User,
    workOrderRepository: WorkOrderRepository,
    existingOrder: WorkOrder? = null,
    initialStep: Int = 1,
    initialMaxEnabledStep: Int = initialStep,
    onNavigateBack: () -> Unit,
    onSavedAsPending: (WorkOrder) -> Unit = { onNavigateBack() },
    onOrderCompleted: (WorkOrder) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val scrollState = rememberScrollState()

    var currentStep by remember(existingOrder?.id, initialStep) {
        mutableIntStateOf(if (existingOrder != null) initialStep.coerceIn(1, 4) else 1)
    }
    var maxReachedStep by remember(existingOrder?.id, initialStep, initialMaxEnabledStep) {
        mutableIntStateOf(
            if (existingOrder != null) maxOf(initialStep, initialMaxEnabledStep).coerceIn(1, 4) else 1
        )
    }
    var persistedOrderId by remember(existingOrder?.id) { mutableStateOf(existingOrder?.id ?: 0L) }
    val persistedCreatedAt = remember(existingOrder?.id) { existingOrder?.createdAt ?: System.currentTimeMillis() }
    var orderNumber by remember { mutableStateOf(existingOrder?.orderNumber ?: "000001") }
    var isSaving by remember { mutableStateOf(false) }
    var showBlock1Errors by remember { mutableStateOf(false) }
    var showSuccessDialog by remember { mutableStateOf(false) }
    var completedOrder by remember { mutableStateOf<WorkOrder?>(null) }
    val isPendingSavedDialog = remember { mutableStateOf(false) }

    // Geolocation state
    var latitude by remember { mutableStateOf<Double?>(existingOrder?.latitude) }
    var longitude by remember { mutableStateOf<Double?>(existingOrder?.longitude) }
    var geoAddress by remember { mutableStateOf(existingOrder?.geoAddress ?: "") }
    var isLocating by remember { mutableStateOf(false) }

    // --- BLOQUE 1 STATE ---
    var attentionDate by remember { mutableStateOf(existingOrder?.attentionDate ?: AutocompleteHelper.todayDate()) }
    var city by remember { mutableStateOf(existingOrder?.city ?: "Cercado de Lima") }
    var province by remember { mutableStateOf(existingOrder?.province ?: "Lima") }
    var department by remember { mutableStateOf(existingOrder?.department ?: "Lima") }
    val defaultStaName = remember(currentUser.id, currentUser.staName, currentUser.fullName, currentUser.role) {
        OrderWorkflowHelper.resolveDefaultStaName(currentUser)
    }
    var staName by remember(existingOrder?.id, currentUser.id) {
        mutableStateOf(existingOrder?.staName?.ifBlank { defaultStaName } ?: defaultStaName)
    }

    var clientName by remember { mutableStateOf(existingOrder?.clientName ?: "") }
    var clientAddress by remember { mutableStateOf(existingOrder?.clientAddress ?: "") }
    var clientEmail by remember { mutableStateOf(existingOrder?.clientEmail ?: "") }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                      permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            isLocating = true
            LocationHelper.requestCurrentLocation(
                context = context,
                onSuccess = { lat, lng, _, addr, resDistrict, resProvince, resDept ->
                    isLocating = false
                    latitude = lat
                    longitude = lng
                    if (!addr.isNullOrBlank()) geoAddress = addr
                    if (!resDistrict.isNullOrBlank()) city = resDistrict
                    if (!resProvince.isNullOrBlank()) province = resProvince
                    if (!resDept.isNullOrBlank()) department = resDept
                    coroutineScope.launch {
                        snackbarHostState.showSnackbar("GPS capturado: $lat, $lng")
                    }
                },
                onError = { err ->
                    isLocating = false
                    coroutineScope.launch {
                        snackbarHostState.showSnackbar(err)
                    }
                }
            )
        } else {
            coroutineScope.launch {
                snackbarHostState.showSnackbar("Permiso de ubicación denegado")
            }
        }
    }

    // Allocate / peek sequential number on load only for brand new orders
    LaunchedEffect(currentUser.id, existingOrder) {
        if (existingOrder == null) {
            val nextNum = workOrderRepository.getNextSequentialNumber(currentUser.id, currentUser.seriesPrefix)
            orderNumber = nextNum
        } else {
            orderNumber = existingOrder.orderNumber
        }
    }
    var clientPhone by remember { mutableStateOf(existingOrder?.clientPhone ?: "") }
    var clientDniRuc by remember { mutableStateOf(existingOrder?.clientDniRuc ?: "") }

    var vehicleType by remember { mutableStateOf(existingOrder?.vehicleType ?: "Motocicleta Lineal") }
    var vehicleTypeOther by remember { mutableStateOf(existingOrder?.vehicleTypeOther ?: "") }

    var brand by remember { mutableStateOf(existingOrder?.brand ?: "") }
    var model by remember { mutableStateOf(existingOrder?.model ?: "") }
    var chassisNumber by remember { mutableStateOf(existingOrder?.chassisNumber ?: "") }
    var engineNumber by remember { mutableStateOf(existingOrder?.engineNumber ?: "") }
    var color by remember { mutableStateOf(existingOrder?.color ?: "") }
    var plateNumber by remember { mutableStateOf(existingOrder?.plateNumber ?: "") } // Opcional
    var mileage by remember { mutableStateOf(existingOrder?.mileage ?: "") }
    var displacement by remember { mutableStateOf(existingOrder?.displacement ?: "") }
    var purchaseDate by remember { mutableStateOf(existingOrder?.purchaseDate ?: "") }

    // --- BLOQUE 2 STATE ---
    var fuelLevel by remember { mutableStateOf(existingOrder?.fuelLevel ?: 0.5f) }
    var inventoryMileage by remember { mutableStateOf(existingOrder?.inventoryMileage ?: "") }
    var inventoryModel by remember { mutableStateOf(existingOrder?.inventoryModel ?: "") }
    var inventoryPlate by remember { mutableStateOf(existingOrder?.inventoryPlate ?: "") }
    var inventoryObservations by remember { mutableStateOf(existingOrder?.inventoryObservations ?: "") }

    // Checkboxes (15)
    var invPropertyCard by remember { mutableStateOf(existingOrder?.invPropertyCard ?: false) }
    var invSoat by remember { mutableStateOf(existingOrder?.invSoat ?: false) }
    var invHelmet by remember { mutableStateOf(existingOrder?.invHelmet ?: false) }
    var invBattery by remember { mutableStateOf(existingOrder?.invBattery ?: true) }
    var invFuelCap by remember { mutableStateOf(existingOrder?.invFuelCap ?: true) }
    var invContactKey by remember { mutableStateOf(existingOrder?.invContactKey ?: true) }
    var invSeat by remember { mutableStateOf(existingOrder?.invSeat ?: true) }
    var invOwnerManual by remember { mutableStateOf(existingOrder?.invOwnerManual ?: false) }
    var invLeftMirror by remember { mutableStateOf(existingOrder?.invLeftMirror ?: true) }
    var invRightMirror by remember { mutableStateOf(existingOrder?.invRightMirror ?: true) }
    var invFrontLight by remember { mutableStateOf(existingOrder?.invFrontLight ?: true) }
    var invTurnSignals by remember { mutableStateOf(existingOrder?.invTurnSignals ?: true) }
    var invKickStarter by remember { mutableStateOf(existingOrder?.invKickStarter ?: true) }
    var invGearPedal by remember { mutableStateOf(existingOrder?.invGearPedal ?: true) }
    var invHorn by remember { mutableStateOf(existingOrder?.invHorn ?: true) }
    var invVideoRecord by remember { mutableStateOf(existingOrder?.invVideoRecord ?: false) }

    // Firmas Recepción
    var mechanicReceptionSignature by remember { mutableStateOf<String?>(existingOrder?.mechanicReceptionSignature) }
    var mechanicReceptionName by remember { mutableStateOf(existingOrder?.mechanicReceptionName?.ifBlank { currentUser.fullName } ?: currentUser.fullName) }
    var mechanicReceptionDni by remember { mutableStateOf(existingOrder?.mechanicReceptionDni?.ifBlank { currentUser.dni } ?: currentUser.dni) }
    var clientReceptionSignature by remember { mutableStateOf<String?>(existingOrder?.clientReceptionSignature) }
    var clientReceptionName by remember { mutableStateOf(existingOrder?.clientReceptionName ?: "") }
    var clientReceptionDni by remember { mutableStateOf(existingOrder?.clientReceptionDni ?: "") }
    var receptionDate by remember { mutableStateOf(existingOrder?.receptionDate ?: AutocompleteHelper.todayDate()) }
    var registrationTime by remember { mutableStateOf(existingOrder?.registrationTime ?: AutocompleteHelper.currentTime()) }

    // --- BLOQUE 3 STATE ---
    val selectedServiceTypes = remember {
        mutableStateListOf<String>().apply {
            val firstService = existingOrder?.serviceTypes
                ?.split(",")
                ?.map { it.trim() }
                ?.firstOrNull { it.isNotBlank() }
                ?: "Mantenimiento Preventivo"
            add(firstService)
        }
    }
    var clientObservations by remember { mutableStateOf(existingOrder?.clientObservations ?: "") }
    var staObservations by remember { mutableStateOf(existingOrder?.staObservations ?: "") }
    var diagnosisAndWorkDone by remember { mutableStateOf(existingOrder?.diagnosisAndWorkDone ?: "") }
    val sparePartsList = remember {
        mutableStateListOf<SparePart>().apply {
            if (existingOrder != null && existingOrder.sparePartsJson.isNotBlank()) {
                try {
                    val arr = JSONArray(existingOrder.sparePartsJson)
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        add(
                            SparePart(
                                id = o.optString("id", "$i"),
                                description = o.optString("description", ""),
                                code = o.optString("code", ""),
                                quantity = o.optInt("quantity", 1),
                                unitPrice = o.optDouble("unitPrice", 0.0)
                            )
                        )
                    }
                } catch (_: Exception) {}
            }
        }
    }

    // --- BLOQUE 4 STATE ---
    var declarationPersonName by remember { mutableStateOf(existingOrder?.declarationPersonName ?: "") }
    var declarationPersonDni by remember { mutableStateOf(existingOrder?.declarationPersonDni ?: "") }
    var clientDeliverySignature by remember { mutableStateOf<String?>(existingOrder?.clientDeliverySignature) }
    var mechanicDeliverySignature by remember { mutableStateOf<String?>(existingOrder?.mechanicDeliverySignature) }
    var mechanicDeliveryName by remember { mutableStateOf(existingOrder?.mechanicDeliveryName?.ifBlank { currentUser.fullName } ?: currentUser.fullName) }
    var mechanicDeliveryDni by remember { mutableStateOf(existingOrder?.mechanicDeliveryDni?.ifBlank { currentUser.dni } ?: currentUser.dni) }
    var deliveryDate by remember { mutableStateOf(existingOrder?.deliveryDate ?: AutocompleteHelper.todayDate()) }

    // Back handling between blocks
    BackHandler {
        if (currentStep > 1) {
            currentStep--
        } else {
            onNavigateBack()
        }
    }

    // Autocomplete handler
    fun applySampleData() {
        val sample = AutocompleteHelper.createSampleWorkOrder(
            orderNumber = orderNumber,
            userId = currentUser.id,
            technicianEmail = currentUser.email,
            technicianName = currentUser.fullName,
            technicianDni = currentUser.dni,
            staName = defaultStaName
        )
        // Bloque 1
        attentionDate = sample.attentionDate
        city = sample.city
        province = sample.province
        department = sample.department
        staName = sample.staName
        latitude = sample.latitude
        longitude = sample.longitude
        geoAddress = sample.geoAddress
        clientName = sample.clientName
        clientAddress = sample.clientAddress
        clientEmail = sample.clientEmail
        clientPhone = sample.clientPhone
        clientDniRuc = sample.clientDniRuc
        vehicleType = sample.vehicleType
        brand = sample.brand.uppercase(Locale.getDefault())
        model = sample.model.uppercase(Locale.getDefault())
        chassisNumber = sample.chassisNumber.uppercase(Locale.getDefault())
        engineNumber = sample.engineNumber.uppercase(Locale.getDefault())
        color = sample.color.uppercase(Locale.getDefault())
        plateNumber = sample.plateNumber.uppercase(Locale.getDefault())
        mileage = sample.mileage.uppercase(Locale.getDefault())
        displacement = sample.displacement
        purchaseDate = sample.purchaseDate

        // Bloque 2
        fuelLevel = sample.fuelLevel
        inventoryMileage = sample.inventoryMileage
        inventoryModel = sample.inventoryModel
        inventoryPlate = sample.inventoryPlate
        inventoryObservations = sample.inventoryObservations
        invPropertyCard = sample.invPropertyCard
        invSoat = sample.invSoat
        invHelmet = sample.invHelmet
        invBattery = sample.invBattery
        invFuelCap = sample.invFuelCap
        invContactKey = sample.invContactKey
        invSeat = sample.invSeat
        invOwnerManual = sample.invOwnerManual
        invLeftMirror = sample.invLeftMirror
        invRightMirror = sample.invRightMirror
        invFrontLight = sample.invFrontLight
        invTurnSignals = sample.invTurnSignals
        invKickStarter = sample.invKickStarter
        invGearPedal = sample.invGearPedal
        invHorn = sample.invHorn
        invVideoRecord = sample.invVideoRecord

        mechanicReceptionName = sample.mechanicReceptionName
        mechanicReceptionDni = sample.mechanicReceptionDni
        clientReceptionName = sample.clientReceptionName
        clientReceptionDni = sample.clientReceptionDni
        receptionDate = sample.receptionDate
        registrationTime = sample.registrationTime.ifBlank { AutocompleteHelper.currentTime() }

        // Create sample placeholder signatures for fast demo autocompletion if empty
        if (mechanicReceptionSignature == null) {
            mechanicReceptionSignature = createSampleSignatureBase64("Mecánico STA")
        }
        if (clientReceptionSignature == null) {
            clientReceptionSignature = createSampleSignatureBase64("Cliente Recepción")
        }

        // Bloque 3
        selectedServiceTypes.clear()
        val firstSampleService = sample.serviceTypes.split(",").map { it.trim() }.firstOrNull { it.isNotBlank() } ?: "Mantenimiento Preventivo"
        selectedServiceTypes.add(firstSampleService)
        clientObservations = sample.clientObservations
        staObservations = sample.staObservations
        diagnosisAndWorkDone = sample.diagnosisAndWorkDone

        sparePartsList.clear()
        try {
            val arr = JSONArray(sample.sparePartsJson)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                sparePartsList.add(
                    SparePart(
                        id = o.optString("id", "$i"),
                        description = o.optString("description", ""),
                        code = o.optString("code", ""),
                        quantity = o.optInt("quantity", 1),
                        unitPrice = o.optDouble("unitPrice", 0.0)
                    )
                )
            }
        } catch (_: Exception) {}

        // Bloque 4
        declarationPersonName = sample.declarationPersonName
        declarationPersonDni = sample.declarationPersonDni
        mechanicDeliveryName = sample.mechanicDeliveryName
        mechanicDeliveryDni = sample.mechanicDeliveryDni
        deliveryDate = sample.deliveryDate

        if (mechanicDeliverySignature == null) {
            mechanicDeliverySignature = createSampleSignatureBase64("Mecánico Entrega")
        }
        if (clientDeliverySignature == null) {
            clientDeliverySignature = createSampleSignatureBase64("Cliente Entrega")
        }

        showBlock1Errors = false

        coroutineScope.launch {
            snackbarHostState.showSnackbar("Datos autocompletados con éxito")
        }
    }

    // Validation per block (Dejar avanzar si cada bloque esta completado)
    fun validateCurrentBlock(forPendingSave: Boolean = false): Boolean {
        when (currentStep) {
            1 -> {
                val block1Error = OrderWorkflowHelper.validateBlock1(
                    OrderWorkflowHelper.Block1ValidationInput(
                        staName = staName,
                        attentionDate = attentionDate,
                        city = city,
                        province = province,
                        department = department,
                        clientName = clientName,
                        clientDniRuc = clientDniRuc,
                        clientPhone = clientPhone,
                        clientEmail = clientEmail,
                        clientAddress = clientAddress,
                        vehicleType = vehicleType,
                        vehicleTypeOther = vehicleTypeOther,
                        brand = brand,
                        model = model,
                        chassisNumber = chassisNumber,
                        engineNumber = engineNumber,
                        color = color,
                        mileage = mileage,
                        displacement = displacement,
                        purchaseDate = purchaseDate
                    )
                )
                if (block1Error != null) {
                    showBlock1Errors = true
                    coroutineScope.launch { snackbarHostState.showSnackbar(block1Error) }
                    return false
                }
                showBlock1Errors = false
                // Pre-populate inventory model and client names for next blocks
                if (inventoryModel.isBlank()) inventoryModel = model
                if (inventoryMileage.isBlank()) inventoryMileage = mileage
                if (inventoryPlate.isBlank()) inventoryPlate = plateNumber
                if (clientReceptionName.isBlank()) clientReceptionName = clientName
                if (clientReceptionDni.isBlank()) clientReceptionDni = clientDniRuc
                if (declarationPersonName.isBlank()) declarationPersonName = clientName
                if (declarationPersonDni.isBlank()) declarationPersonDni = clientDniRuc
                return true
            }
            2 -> {
                val block2Error = OrderWorkflowHelper.validateBlock2(
                    mechanicReceptionSignature = mechanicReceptionSignature,
                    clientReceptionSignature = clientReceptionSignature
                )
                if (block2Error != null) {
                    coroutineScope.launch { snackbarHostState.showSnackbar(block2Error) }
                    return false
                }
                return true
            }
            3 -> {
                if (selectedServiceTypes.size != 1) {
                    coroutineScope.launch { snackbarHostState.showSnackbar("Seleccione una opción en Tipo de Servicio") }
                    return false
                }
                if (!forPendingSave && diagnosisAndWorkDone.isBlank()) {
                    coroutineScope.launch { snackbarHostState.showSnackbar("Ingrese el Diagnóstico y Trabajo Realizado") }
                    return false
                }
                return true
            }
            4 -> {
                if (declarationPersonName.isBlank()) {
                    coroutineScope.launch { snackbarHostState.showSnackbar("Ingrese el nombre de la persona en la declaración") }
                    return false
                }
                if (clientDeliverySignature.isNullOrBlank()) {
                    coroutineScope.launch { snackbarHostState.showSnackbar("Requiere la firma de entrega del cliente") }
                    return false
                }
                if (mechanicDeliverySignature.isNullOrBlank()) {
                    coroutineScope.launch { snackbarHostState.showSnackbar("Requiere la firma de entrega del mecánico") }
                    return false
                }
                return true
            }
        }
        return true
    }

    fun buildWorkOrder(targetStatus: String): WorkOrder {
        val partsArr = JSONArray()
        for (part in sparePartsList) {
            val obj = JSONObject().apply {
                put("id", part.id)
                put("description", part.description)
                put("code", part.code)
                put("quantity", part.quantity)
                put("unitPrice", part.unitPrice)
            }
            partsArr.put(obj)
        }

        return WorkOrder(
            id = persistedOrderId,
            orderNumber = orderNumber,
            userId = currentUser.id,
            technicianEmail = currentUser.email,
            status = targetStatus,
            createdAt = persistedCreatedAt,
            latitude = latitude,
            longitude = longitude,
            geoAddress = geoAddress,
            attentionDate = attentionDate,
            city = city,
            province = province,
            department = department,
            staName = staName,
            clientName = clientName,
            clientAddress = clientAddress,
            clientEmail = clientEmail,
            clientPhone = clientPhone,
            clientDniRuc = clientDniRuc,
            vehicleType = if (vehicleType == "Otros" && vehicleTypeOther.isNotBlank()) "Otros: $vehicleTypeOther" else vehicleType,
            brand = brand.trim().uppercase(Locale.getDefault()),
            model = model.trim().uppercase(Locale.getDefault()),
            chassisNumber = chassisNumber.trim().uppercase(Locale.getDefault()),
            engineNumber = engineNumber.trim().uppercase(Locale.getDefault()),
            color = color.trim().uppercase(Locale.getDefault()),
            plateNumber = plateNumber.trim().uppercase(Locale.getDefault()),
            mileage = mileage.trim().uppercase(Locale.getDefault()),
            displacement = displacement,
            purchaseDate = purchaseDate,
            fuelLevel = fuelLevel,
            inventoryMileage = inventoryMileage.ifBlank { mileage },
            inventoryModel = inventoryModel.ifBlank { model },
            inventoryPlate = inventoryPlate.ifBlank { plateNumber },
            inventoryObservations = inventoryObservations,
            invPropertyCard = invPropertyCard,
            invSoat = invSoat,
            invHelmet = invHelmet,
            invBattery = invBattery,
            invFuelCap = invFuelCap,
            invContactKey = invContactKey,
            invSeat = invSeat,
            invOwnerManual = invOwnerManual,
            invLeftMirror = invLeftMirror,
            invRightMirror = invRightMirror,
            invFrontLight = invFrontLight,
            invTurnSignals = invTurnSignals,
            invKickStarter = invKickStarter,
            invGearPedal = invGearPedal,
            invHorn = invHorn,
            invVideoRecord = invVideoRecord,
            mechanicReceptionSignature = mechanicReceptionSignature,
            mechanicReceptionName = mechanicReceptionName,
            mechanicReceptionDni = mechanicReceptionDni,
            clientReceptionSignature = clientReceptionSignature,
            clientReceptionName = clientReceptionName,
            clientReceptionDni = clientReceptionDni,
            receptionDate = receptionDate,
            serviceTypes = selectedServiceTypes.joinToString(", "),
            clientObservations = clientObservations,
            staObservations = staObservations,
            diagnosisAndWorkDone = diagnosisAndWorkDone,
            sparePartsJson = partsArr.toString(),
            declarationPersonName = declarationPersonName.ifBlank { clientName },
            declarationPersonDni = declarationPersonDni.ifBlank { clientDniRuc },
            clientDeliverySignature = clientDeliverySignature,
            mechanicDeliverySignature = mechanicDeliverySignature,
            mechanicDeliveryName = mechanicDeliveryName,
            mechanicDeliveryDni = mechanicDeliveryDni,
            deliveryDate = deliveryDate,
            registrationTime = registrationTime
        )
    }

    fun saveOrderWithStatus(targetStatus: String) {
        if (!validateCurrentBlock(forPendingSave = (targetStatus == "PENDIENTE"))) return
        isSaving = true
        coroutineScope.launch {
            val workOrder = buildWorkOrder(targetStatus)
            val result = workOrderRepository.saveAndGeneratePdf(context, workOrder)
            isSaving = false
            result.fold(
                onSuccess = { saved ->
                    persistedOrderId = saved.id
                    completedOrder = saved
                    isPendingSavedDialog.value = (targetStatus == "PENDIENTE")
                    showSuccessDialog = true
                },
                onFailure = { err ->
                    snackbarHostState.showSnackbar("Error al guardar: ${err.message}")
                }
            )
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Orden de Trabajo Nº $orderNumber",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "Bloque $currentStep de 4 • ${getBlockTitle(currentStep)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = {
                        if (currentStep > 1) currentStep-- else onNavigateBack()
                    }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver",
                            tint = Color.White
                        )
                    }
                },
                actions = {
                    // Autocomplete button requested in prompt: "que tenga la funcion de autocompletar"
                    OutlinedButton(
                        onClick = { applySampleData() },
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color.White.copy(alpha = 0.15f),
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .testTag("autocomplete_button")
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Autocompletar", fontSize = 11.sp)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Visual step bar
            BlockStepBar(
                currentStep = currentStep,
                maxEnabledStep = maxReachedStep,
                onStepClicked = { clickedStep ->
                    if (clickedStep <= maxReachedStep && clickedStep != currentStep) {
                        if (clickedStep < currentStep || validateCurrentBlock()) {
                            currentStep = clickedStep
                        }
                    }
                }
            )

            // Scrollable Content for current block
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(scrollState)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (currentStep) {
                    1 -> {
                        Block1Content(
                            orderNumber = orderNumber,
                            attentionDate = attentionDate,
                            onAttentionDateChange = { attentionDate = it },
                            city = city,
                            onCityChange = { city = it },
                            province = province,
                            onProvinceChange = { province = it },
                            department = department,
                            onDepartmentChange = { department = it },
                            staName = staName,
                            onStaNameChange = { staName = it },
                            latitude = latitude,
                            longitude = longitude,
                            geoAddress = geoAddress,
                            isLocating = isLocating,
                            onRequestLocation = {
                                locationPermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            },
                            clientName = clientName,
                            onClientNameChange = { clientName = it },
                            clientAddress = clientAddress,
                            onClientAddressChange = { clientAddress = it },
                            clientEmail = clientEmail,
                            onClientEmailChange = { clientEmail = it },
                            clientPhone = clientPhone,
                            onClientPhoneChange = { clientPhone = it },
                            clientDniRuc = clientDniRuc,
                            onClientDniRucChange = { clientDniRuc = it },
                            vehicleType = vehicleType,
                            onVehicleTypeChange = { vehicleType = it },
                            vehicleTypeOther = vehicleTypeOther,
                            onVehicleTypeOtherChange = { vehicleTypeOther = it },
                            brand = brand,
                            onBrandChange = { brand = it },
                            model = model,
                            onModelChange = { model = it },
                            chassisNumber = chassisNumber,
                            onChassisNumberChange = { chassisNumber = it },
                            engineNumber = engineNumber,
                            onEngineNumberChange = { engineNumber = it },
                            color = color,
                            onColorChange = { color = it },
                            plateNumber = plateNumber,
                            onPlateNumberChange = { plateNumber = it },
                            mileage = mileage,
                            onMileageChange = { mileage = it },
                            displacement = displacement,
                            onDisplacementChange = { displacement = it },
                            purchaseDate = purchaseDate,
                            onPurchaseDateChange = { purchaseDate = it },
                            showErrors = showBlock1Errors
                        )
                    }
                    2 -> {
                        Block2Content(
                            fuelLevel = fuelLevel,
                            onFuelLevelChange = { fuelLevel = it },
                            inventoryMileage = inventoryMileage,
                            onInventoryMileageChange = { inventoryMileage = it },
                            inventoryModel = inventoryModel,
                            onInventoryModelChange = { inventoryModel = it },
                            inventoryPlate = inventoryPlate,
                            onInventoryPlateChange = { inventoryPlate = it },
                            inventoryObservations = inventoryObservations,
                            onInventoryObservationsChange = { inventoryObservations = it },
                            // Checklist items
                            invPropertyCard = invPropertyCard,
                            onInvPropertyCardChange = { invPropertyCard = it },
                            invSoat = invSoat,
                            onInvSoatChange = { invSoat = it },
                            invHelmet = invHelmet,
                            onInvHelmetChange = { invHelmet = it },
                            invBattery = invBattery,
                            onInvBatteryChange = { invBattery = it },
                            invFuelCap = invFuelCap,
                            onInvFuelCapChange = { invFuelCap = it },
                            invContactKey = invContactKey,
                            onInvContactKeyChange = { invContactKey = it },
                            invSeat = invSeat,
                            onInvSeatChange = { invSeat = it },
                            invOwnerManual = invOwnerManual,
                            onInvOwnerManualChange = { invOwnerManual = it },
                            invLeftMirror = invLeftMirror,
                            onInvLeftMirrorChange = { invLeftMirror = it },
                            invRightMirror = invRightMirror,
                            onInvRightMirrorChange = { invRightMirror = it },
                            invFrontLight = invFrontLight,
                            onInvFrontLightChange = { invFrontLight = it },
                            invTurnSignals = invTurnSignals,
                            onInvTurnSignalsChange = { invTurnSignals = it },
                            invKickStarter = invKickStarter,
                            onInvKickStarterChange = { invKickStarter = it },
                            invGearPedal = invGearPedal,
                            onInvGearPedalChange = { invGearPedal = it },
                            invHorn = invHorn,
                            onInvHornChange = { invHorn = it },
                            invVideoRecord = invVideoRecord,
                            onInvVideoRecordChange = { invVideoRecord = it },
                            // Signatures & Editable Identity
                            mechanicReceptionSignature = mechanicReceptionSignature,
                            onMechanicReceptionSignatureCaptured = { mechanicReceptionSignature = it },
                            mechanicReceptionName = mechanicReceptionName,
                            onMechanicReceptionNameChange = { mechanicReceptionName = it },
                            mechanicReceptionDni = mechanicReceptionDni,
                            onMechanicReceptionDniChange = { mechanicReceptionDni = it },
                            clientReceptionSignature = clientReceptionSignature,
                            onClientReceptionSignatureCaptured = { clientReceptionSignature = it },
                            clientReceptionName = clientReceptionName,
                            onClientReceptionNameChange = { clientReceptionName = it },
                            clientReceptionDni = clientReceptionDni,
                            onClientReceptionDniChange = { clientReceptionDni = it },
                            receptionDate = receptionDate,
                            onReceptionDateChange = { receptionDate = it },
                            // Foot of Inventario: GPS & Hora de Registro
                            latitude = latitude,
                            longitude = longitude,
                            geoAddress = geoAddress,
                            isLocating = isLocating,
                            onRequestLocation = {
                                locationPermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            },
                            registrationTime = registrationTime,
                            onRegistrationTimeChange = { registrationTime = it }
                        )
                    }
                    3 -> {
                        Block3Content(
                            selectedServiceTypes = selectedServiceTypes,
                            clientObservations = clientObservations,
                            onClientObservationsChange = { clientObservations = it },
                            staObservations = staObservations,
                            onStaObservationsChange = { staObservations = it },
                            diagnosisAndWorkDone = diagnosisAndWorkDone,
                            onDiagnosisAndWorkDoneChange = { diagnosisAndWorkDone = it },
                            sparePartsList = sparePartsList
                        )
                    }
                    4 -> {
                        Block4Content(
                            clientName = clientName,
                            clientDni = clientDniRuc,
                            declarationPersonName = declarationPersonName,
                            onDeclarationPersonNameChange = { declarationPersonName = it },
                            declarationPersonDni = declarationPersonDni,
                            onDeclarationPersonDniChange = { declarationPersonDni = it },
                            clientDeliverySignature = clientDeliverySignature,
                            onClientDeliverySignatureCaptured = { clientDeliverySignature = it },
                            mechanicDeliverySignature = mechanicDeliverySignature,
                            onMechanicDeliverySignatureCaptured = { mechanicDeliverySignature = it },
                            mechanicDeliveryName = mechanicDeliveryName,
                            onMechanicDeliveryNameChange = { mechanicDeliveryName = it },
                            mechanicDeliveryDni = mechanicDeliveryDni,
                            onMechanicDeliveryDniChange = { mechanicDeliveryDni = it },
                            deliveryDate = deliveryDate,
                            onDeliveryDateChange = { deliveryDate = it }
                        )
                    }
                }

                if (currentStep in 1..3) {
                    val areBlock2SignaturesComplete = OrderWorkflowHelper.areBlock2SignaturesComplete(
                        mechanicReceptionSignature = mechanicReceptionSignature,
                        clientReceptionSignature = clientReceptionSignature
                    )
                    SaveToPendingCard(
                        blockNumber = currentStep,
                        isSaving = isSaving,
                        canSave = if (currentStep == 2) areBlock2SignaturesComplete else true,
                        disabledHint = if (currentStep == 2 && !areBlock2SignaturesComplete) {
                            "Complete Firma Recepcionista STA y Firma Recepción Cliente para activar este botón."
                        } else null,
                        onSavePending = { saveOrderWithStatus("PENDIENTE") }
                    )
                }
            }

            // Bottom Navigation Controls
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (currentStep > 1) {
                        OutlinedButton(
                            onClick = { currentStep-- },
                            modifier = Modifier.testTag("prev_block_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Bloque Anterior")
                        }
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }

                    if (currentStep < 4) {
                        Button(
                            onClick = {
                                if (validateCurrentBlock()) {
                                    currentStep++
                                    maxReachedStep = maxOf(maxReachedStep, currentStep)
                                }
                            },
                            modifier = Modifier.testTag("next_block_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Text("Siguiente: Bloque ${currentStep + 1}")
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    } else {
                        // Final Block 4 Submission
                        Button(
                            onClick = { saveOrderWithStatus("COMPLETADO") },
                            enabled = !isSaving,
                            modifier = Modifier.testTag("save_and_generate_pdf_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A))
                        ) {
                            if (isSaving) {
                                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Generando PDF...")
                            } else {
                                Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Guardar y Generar PDF")
                            }
                        }
                    }
                }
            }
        }
    }

    // Success and PDF viewing dialog
    if (showSuccessDialog && completedOrder != null) {
        val order = completedOrder!!
        val isPending = order.status == "PENDIENTE"
        AlertDialog(
            onDismissRequest = {
                showSuccessDialog = false
                if (isPending) onSavedAsPending(order) else onOrderCompleted(order)
            },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (isPending) Icons.Default.Pending else Icons.Default.Check,
                        contentDescription = null,
                        tint = if (isPending) Color(0xFFD97706) else Color(0xFF16A34A),
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isPending) "¡Orden Nº ${order.orderNumber} en Pendientes!" else "¡Orden Nº ${order.orderNumber} Registrada!")
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isPending) {
                            "La orden fue guardada en SQL en 'Pendientes' y se creó el PDF preliminar. Puede abrir o compartir el archivo ahora, o ir a la pestaña 'Pendientes' para editar cualquier bloque y completar el proceso más adelante."
                        } else {
                            "La orden de trabajo fue almacenada en la base de datos SQL con número secuencial único y el archivo PDF oficial fue generado satisfactoriamente."
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (order.pdfPath != null) {
                        Text(
                            text = "Archivo: OT_${order.orderNumber}.pdf",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (isPending && order.pdfPath != null) {
                        OutlinedButton(
                            onClick = {
                                sharePdfFile(context, File(order.pdfPath), order.orderNumber)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Compartir PDF")
                        }
                    }
                    if (!isPending) {
                        var generatedExecPdf by remember { mutableStateOf<File?>(null) }
                        var showExecDialog by remember { mutableStateOf(false) }
                        Button(
                            onClick = {
                                coroutineScope.launch {
                                    val pdf = withContext(Dispatchers.IO) {
                                        generateExecutiveReportPdfSafe(context, order)
                                    }
                                    generatedExecPdf = pdf
                                    showExecDialog = true
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("completed_dialog_exec_report_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4C1D95))
                        ) {
                            Icon(Icons.Default.Assessment, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Generar Reporte Ejecutivo", fontWeight = FontWeight.Bold)
                        }
                        if (showExecDialog) {
                            OrderExecutiveReportDialog(
                                order = order,
                                reportPdfFile = generatedExecPdf,
                                onDismiss = { showExecDialog = false }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                if (isPending) {
                    Button(
                        onClick = {
                            showSuccessDialog = false
                            onSavedAsPending(order)
                        },
                        modifier = Modifier.testTag("go_to_pending_list_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706))
                    ) {
                        Icon(Icons.Default.Pending, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Ir a Pendientes")
                    }
                } else {
                    Button(
                        onClick = {
                            showSuccessDialog = false
                            if (order.pdfPath != null) {
                                openPdfFile(context, File(order.pdfPath))
                            }
                            onOrderCompleted(order)
                        },
                        modifier = Modifier.testTag("view_pdf_dialog_button")
                    ) {
                        Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Abrir PDF")
                    }
                }
            },
            dismissButton = {
                if (isPending) {
                    OutlinedButton(
                        onClick = {
                            showSuccessDialog = false
                            if (order.pdfPath != null) {
                                openPdfFile(context, File(order.pdfPath))
                            }
                            onSavedAsPending(order)
                        },
                        modifier = Modifier.testTag("view_pdf_dialog_button")
                    ) {
                        Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Abrir PDF")
                    }
                } else {
                    OutlinedButton(
                        onClick = {
                            showSuccessDialog = false
                            if (order.pdfPath != null) {
                                sharePdfFile(context, File(order.pdfPath), order.orderNumber)
                            }
                            onOrderCompleted(order)
                        }
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Compartir")
                    }
                }
            }
        )
    }
}

private fun getBlockTitle(step: Int): String {
    return when (step) {
        1 -> "Cabecera, STA, Cliente y Unidad"
        2 -> "Inventario de Recepción y Firmas"
        3 -> "Observaciones, Diagnóstico y Repuestos"
        4 -> "Conformidad y Firma de Entrega"
        else -> ""
    }
}

// ==========================================
// BLOQUE 1: CABECERA, CLIENTE, UNIDAD
// ==========================================
@Composable
private fun Block1Content(
    orderNumber: String,
    attentionDate: String,
    onAttentionDateChange: (String) -> Unit,
    city: String,
    onCityChange: (String) -> Unit,
    province: String,
    onProvinceChange: (String) -> Unit,
    department: String,
    onDepartmentChange: (String) -> Unit,
    staName: String,
    onStaNameChange: (String) -> Unit,
    latitude: Double?,
    longitude: Double?,
    geoAddress: String,
    isLocating: Boolean,
    onRequestLocation: () -> Unit,
    clientName: String,
    onClientNameChange: (String) -> Unit,
    clientAddress: String,
    onClientAddressChange: (String) -> Unit,
    clientEmail: String,
    onClientEmailChange: (String) -> Unit,
    clientPhone: String,
    onClientPhoneChange: (String) -> Unit,
    clientDniRuc: String,
    onClientDniRucChange: (String) -> Unit,
    vehicleType: String,
    onVehicleTypeChange: (String) -> Unit,
    vehicleTypeOther: String,
    onVehicleTypeOtherChange: (String) -> Unit,
    brand: String,
    onBrandChange: (String) -> Unit,
    model: String,
    onModelChange: (String) -> Unit,
    chassisNumber: String,
    onChassisNumberChange: (String) -> Unit,
    engineNumber: String,
    onEngineNumberChange: (String) -> Unit,
    color: String,
    onColorChange: (String) -> Unit,
    plateNumber: String,
    onPlateNumberChange: (String) -> Unit,
    mileage: String,
    onMileageChange: (String) -> Unit,
    displacement: String,
    onDisplacementChange: (String) -> Unit,
    purchaseDate: String,
    onPurchaseDateChange: (String) -> Unit,
    showErrors: Boolean = false
) {
    // Header & STA Info
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "1.1 Cabecera y STA",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFFDC2626))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "Nº $orderNumber",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }

            OutlinedTextField(
                value = staName,
                onValueChange = onStaNameChange,
                label = { Text("Servicio Técnico Autorizado (STA) *") },
                isError = showErrors && staName.isBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sta_name_input"),
                singleLine = true
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DateOutlinedTextField(
                    value = attentionDate,
                    onValueChange = onAttentionDateChange,
                    label = "Fecha de Atención *",
                    isError = showErrors && DateInputUtils.extractDateDigits(attentionDate).length < 8,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("attention_date_input")
                )
                OutlinedTextField(
                    value = city,
                    onValueChange = onCityChange,
                    label = { Text("Distrito *") },
                    isError = showErrors && city.isBlank(),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("district_input"),
                    singleLine = true
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = province,
                    onValueChange = onProvinceChange,
                    label = { Text("Provincia *") },
                    isError = showErrors && province.isBlank(),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("province_input"),
                    singleLine = true
                )
                OutlinedTextField(
                    value = department,
                    onValueChange = onDepartmentChange,
                    label = { Text("Departamento *") },
                    isError = showErrors && department.isBlank(),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("department_input"),
                    singleLine = true
                )
            }
        }
    }

    // 1.2 Geolocalización GPS del Servicio
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (latitude != null) Color(0xFFF0FDF4) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        ),
        border = if (latitude != null) androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF86EFAC)) else null
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MyLocation,
                        contentDescription = null,
                        tint = if (latitude != null) Color(0xFF16A34A) else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "1.2 Geolocalización del Servicio (GPS)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (latitude != null) Color(0xFF166534) else MaterialTheme.colorScheme.primary
                    )
                }

                if (latitude != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFFDCFCE7))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "GPS Activo",
                            color = Color(0xFF15803D),
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            if (latitude != null && longitude != null) {
                Text(
                    text = String.format(java.util.Locale.US, "Coordenadas: Lat %.6f, Lng %.6f", latitude, longitude),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF1E293B)
                )
                if (geoAddress.isNotBlank()) {
                    Text(
                        text = "Dirección detectada: $geoAddress",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Text(
                    text = "Capture la posición satelital del vehículo para el registro y análisis geográfico en la base de datos SQL.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Button(
                onClick = onRequestLocation,
                enabled = !isLocating,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("detect_gps_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (latitude != null) Color(0xFF16A34A) else MaterialTheme.colorScheme.primary
                )
            ) {
                if (isLocating) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Obteniendo señal GPS satelital...", fontSize = 12.sp)
                } else {
                    Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (latitude != null) "Actualizar Ubicación GPS" else "Capturar Ubicación GPS Actual",
                        fontSize = 12.sp
                    )
                }
            }
        }
    }

    // Datos del Cliente
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "1.3 Datos del Cliente",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            OutlinedTextField(
                value = clientName,
                onValueChange = onClientNameChange,
                label = { Text("Nombres y Apellidos *") },
                isError = showErrors && clientName.isBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("client_name_input"),
                singleLine = true
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = clientDniRuc,
                    onValueChange = onClientDniRucChange,
                    label = { Text("DNI o RUC *") },
                    isError = showErrors && clientDniRuc.isBlank(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("client_dni_input"),
                    singleLine = true
                )
                OutlinedTextField(
                    value = clientPhone,
                    onValueChange = onClientPhoneChange,
                    label = { Text("Teléfono *") },
                    isError = showErrors && clientPhone.isBlank(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
            }

            OutlinedTextField(
                value = clientEmail,
                onValueChange = onClientEmailChange,
                label = { Text("E-mail *") },
                isError = showErrors && clientEmail.isBlank(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            OutlinedTextField(
                value = clientAddress,
                onValueChange = onClientAddressChange,
                label = { Text("Dirección del Cliente *") },
                isError = showErrors && clientAddress.isBlank(),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
        }
    }

    // Tipo de Vehículo
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "1.3 Tipo de Vehículo / Producto",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AutocompleteHelper.VEHICLE_TYPES.take(3).forEach { vt ->
                    val isSelected = vehicleType == vt
                    FilterChip(
                        selected = isSelected,
                        onClick = { onVehicleTypeChange(vt) },
                        label = { Text(vt, fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AutocompleteHelper.VEHICLE_TYPES.drop(3).forEach { vt ->
                    val isSelected = vehicleType == vt
                    FilterChip(
                        selected = isSelected,
                        onClick = { onVehicleTypeChange(vt) },
                        label = { Text(vt, fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            if (vehicleType == "Otros") {
                OutlinedTextField(
                    value = vehicleTypeOther,
                    onValueChange = onVehicleTypeOtherChange,
                    label = { Text("Especifique otro tipo de vehículo *") },
                    isError = showErrors && vehicleTypeOther.isBlank(),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
        }
    }

    // Datos de la Unidad
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "1.4 Datos de la Unidad",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            Text(
                text = "Marca sugerida (o escriba la marca de la unidad):",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("Hero", "Lifan", "Honda", "Yamaha").forEach { b ->
                    val isSelected = brand.equals(b, ignoreCase = true)
                    FilterChip(
                        selected = isSelected,
                        onClick = { onBrandChange(b.uppercase(Locale.getDefault())) },
                        label = { Text(b, fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("Bajaj", "KTM", "Wanxin", "Ronco").forEach { b ->
                    val isSelected = brand.equals(b, ignoreCase = true)
                    FilterChip(
                        selected = isSelected,
                        onClick = { onBrandChange(b.uppercase(Locale.getDefault())) },
                        label = { Text(b, fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = brand,
                    onValueChange = { onBrandChange(it.uppercase(Locale.getDefault())) },
                    label = { Text("Marca del Vehículo *") },
                    isError = showErrors && brand.isBlank(),
                    supportingText = { Text("Se generará el logo de esta marca en el PDF", fontSize = 10.sp) },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("brand_input"),
                    singleLine = true
                )
                OutlinedTextField(
                    value = model,
                    onValueChange = { onModelChange(it.uppercase(Locale.getDefault())) },
                    label = { Text("Modelo *") },
                    isError = showErrors && model.isBlank(),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("model_input"),
                    singleLine = true
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = chassisNumber,
                    onValueChange = { onChassisNumberChange(it.uppercase(Locale.getDefault())) },
                    label = { Text("N° Chasis *") },
                    isError = showErrors && chassisNumber.isBlank(),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chassis_input"),
                    singleLine = true
                )
                OutlinedTextField(
                    value = engineNumber,
                    onValueChange = { onEngineNumberChange(it.uppercase(Locale.getDefault())) },
                    label = { Text("N° Motor *") },
                    isError = showErrors && engineNumber.isBlank(),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = color,
                    onValueChange = { onColorChange(it.uppercase(Locale.getDefault())) },
                    label = { Text("Color *") },
                    isError = showErrors && color.isBlank(),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                // Note explicit instruction: "el numero de placa es opcional"
                OutlinedTextField(
                    value = plateNumber,
                    onValueChange = { onPlateNumberChange(it.uppercase(Locale.getDefault())) },
                    label = { Text("N° Placa (Opcional)") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("plate_input"),
                    singleLine = true
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = mileage,
                    onValueChange = { onMileageChange(it.uppercase(Locale.getDefault())) },
                    label = { Text("Kilometraje (km) *") },
                    isError = showErrors && mileage.isBlank(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        capitalization = KeyboardCapitalization.Characters
                    ),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                OutlinedTextField(
                    value = displacement,
                    onValueChange = onDisplacementChange,
                    label = { Text("Cilindrada (ej: 160 cc) *") },
                    isError = showErrors && displacement.isBlank(),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
            }

            DateOutlinedTextField(
                value = purchaseDate,
                onValueChange = onPurchaseDateChange,
                label = "Fecha de Compra *",
                isError = showErrors && DateInputUtils.extractDateDigits(purchaseDate).length < 8,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("purchase_date_input")
            )
        }
    }
}

// ==========================================
// BLOQUE 2: INVENTARIO DE RECEPCIÓN Y FIRMAS
// ==========================================
@Composable
private fun Block2Content(
    fuelLevel: Float,
    onFuelLevelChange: (Float) -> Unit,
    inventoryMileage: String,
    onInventoryMileageChange: (String) -> Unit,
    inventoryModel: String,
    onInventoryModelChange: (String) -> Unit,
    inventoryPlate: String,
    onInventoryPlateChange: (String) -> Unit,
    inventoryObservations: String,
    onInventoryObservationsChange: (String) -> Unit,
    // Checklist
    invPropertyCard: Boolean,
    onInvPropertyCardChange: (Boolean) -> Unit,
    invSoat: Boolean,
    onInvSoatChange: (Boolean) -> Unit,
    invHelmet: Boolean,
    onInvHelmetChange: (Boolean) -> Unit,
    invBattery: Boolean,
    onInvBatteryChange: (Boolean) -> Unit,
    invFuelCap: Boolean,
    onInvFuelCapChange: (Boolean) -> Unit,
    invContactKey: Boolean,
    onInvContactKeyChange: (Boolean) -> Unit,
    invSeat: Boolean,
    onInvSeatChange: (Boolean) -> Unit,
    invOwnerManual: Boolean,
    onInvOwnerManualChange: (Boolean) -> Unit,
    invLeftMirror: Boolean,
    onInvLeftMirrorChange: (Boolean) -> Unit,
    invRightMirror: Boolean,
    onInvRightMirrorChange: (Boolean) -> Unit,
    invFrontLight: Boolean,
    onInvFrontLightChange: (Boolean) -> Unit,
    invTurnSignals: Boolean,
    onInvTurnSignalsChange: (Boolean) -> Unit,
    invKickStarter: Boolean,
    onInvKickStarterChange: (Boolean) -> Unit,
    invGearPedal: Boolean,
    onInvGearPedalChange: (Boolean) -> Unit,
    invHorn: Boolean,
    onInvHornChange: (Boolean) -> Unit,
    invVideoRecord: Boolean,
    onInvVideoRecordChange: (Boolean) -> Unit,
    // Signatures & Identity
    mechanicReceptionSignature: String?,
    onMechanicReceptionSignatureCaptured: (String) -> Unit,
    mechanicReceptionName: String,
    onMechanicReceptionNameChange: (String) -> Unit,
    mechanicReceptionDni: String,
    onMechanicReceptionDniChange: (String) -> Unit,
    clientReceptionSignature: String?,
    onClientReceptionSignatureCaptured: (String) -> Unit,
    clientReceptionName: String,
    onClientReceptionNameChange: (String) -> Unit,
    clientReceptionDni: String,
    onClientReceptionDniChange: (String) -> Unit,
    receptionDate: String,
    onReceptionDateChange: (String) -> Unit,
    // Foot of Inventario: GPS & Registration Time
    latitude: Double?,
    longitude: Double?,
    geoAddress: String,
    isLocating: Boolean,
    onRequestLocation: () -> Unit,
    registrationTime: String,
    onRegistrationTimeChange: (String) -> Unit
) {
    // Fuel Gauge Selector
    FuelGaugeSelector(
        fuelLevel = fuelLevel,
        onFuelLevelChanged = onFuelLevelChange
    )

    // Basic inventory fields
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Datos de Control de Recepción",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = inventoryMileage,
                    onValueChange = onInventoryMileageChange,
                    label = { Text("Kilometraje") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                OutlinedTextField(
                    value = inventoryPlate,
                    onValueChange = onInventoryPlateChange,
                    label = { Text("Placa") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
            }

            OutlinedTextField(
                value = inventoryObservations,
                onValueChange = onInventoryObservationsChange,
                label = { Text("Observaciones del Inventario") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
                maxLines = 4
            )
        }
    }

    // 15 Checklist Items Card
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Checklist de Inventario (Opcional — marcar los presentes / conformes)",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )

            val items = listOf(
                Pair("Tarjeta de Propiedad", Pair(invPropertyCard, onInvPropertyCardChange)),
                Pair("SOAT Vigente", Pair(invSoat, onInvSoatChange)),
                Pair("Casco", Pair(invHelmet, onInvHelmetChange)),
                Pair("Batería", Pair(invBattery, onInvBatteryChange)),
                Pair("Tapa Tanque Combustible", Pair(invFuelCap, onInvFuelCapChange)),
                Pair("Llave de Contacto", Pair(invContactKey, onInvContactKeyChange)),
                Pair("Asiento", Pair(invSeat, onInvSeatChange)),
                Pair("Manual de Propietario", Pair(invOwnerManual, onInvOwnerManualChange)),
                Pair("Espejo Izquierdo", Pair(invLeftMirror, onInvLeftMirrorChange)),
                Pair("Espejo Derecho", Pair(invRightMirror, onInvRightMirrorChange)),
                Pair("Faro Delantero", Pair(invFrontLight, onInvFrontLightChange)),
                Pair("Luces Direccionales", Pair(invTurnSignals, onInvTurnSignalsChange)),
                Pair("Pedal de Arranque", Pair(invKickStarter, onInvKickStarterChange)),
                Pair("Pedal de Cambio", Pair(invGearPedal, onInvGearPedalChange)),
                Pair("Claxon", Pair(invHorn, onInvHornChange)),
                Pair("Realizar Video (Estado Moto)", Pair(invVideoRecord, onInvVideoRecordChange))
            )

            // Two columns layout for checklist items
            for (i in items.indices step 2) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val item1 = items[i]
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { item1.second.second(!item1.second.first) },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = item1.second.first,
                            onCheckedChange = item1.second.second,
                            colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary)
                        )
                        Text(item1.first, fontSize = 12.sp)
                    }

                    if (i + 1 < items.size) {
                        val item2 = items[i + 1]
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { item2.second.second(!item2.second.first) },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = item2.second.first,
                                onCheckedChange = item2.second.second,
                                colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary)
                            )
                            Text(item2.first, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }

    // Firmas de Recepción (Mecánico/STA y Cliente) con Nombres y DNI Editables
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(
                text = "Firmas Digitales de Recepción",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            DateOutlinedTextField(
                value = receptionDate,
                onValueChange = onReceptionDateChange,
                label = "Fecha de Recepción",
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reception_date_input")
            )

            // 1. Firma Recepcionista STA (Nombres y DNI Editables)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Datos de Firma Recepcionista STA / Mecánico",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = mechanicReceptionName,
                            onValueChange = onMechanicReceptionNameChange,
                            label = { Text("Nombre Recepcionista STA *") },
                            modifier = Modifier
                                .weight(1.2f)
                                .testTag("mechanic_reception_name_input"),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = mechanicReceptionDni,
                            onValueChange = onMechanicReceptionDniChange,
                            label = { Text("DNI *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .weight(0.8f)
                                .testTag("mechanic_reception_dni_input"),
                            singleLine = true
                        )
                    }
                    SignatureField(
                        title = "Firma Recepcionista STA *",
                        signerName = mechanicReceptionName,
                        signerDni = mechanicReceptionDni,
                        signatureBase64 = mechanicReceptionSignature,
                        onSignatureCaptured = onMechanicReceptionSignatureCaptured,
                        testTagPrefix = "reception_mechanic_sig"
                    )
                }
            }

            // 2. Firma Recepción Cliente (Nombres y DNI Editables)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Datos de Firma Recepción Cliente",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = clientReceptionName,
                            onValueChange = onClientReceptionNameChange,
                            label = { Text("Nombre Cliente (Recepción) *") },
                            modifier = Modifier
                                .weight(1.2f)
                                .testTag("client_reception_name_input"),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = clientReceptionDni,
                            onValueChange = onClientReceptionDniChange,
                            label = { Text("DNI / RUC *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .weight(0.8f)
                                .testTag("client_reception_dni_input"),
                            singleLine = true
                        )
                    }
                    SignatureField(
                        title = "Firma Recepción Cliente *",
                        signerName = clientReceptionName,
                        signerDni = clientReceptionDni,
                        signatureBase64 = clientReceptionSignature,
                        onSignatureCaptured = onClientReceptionSignatureCaptured,
                        testTagPrefix = "reception_client_sig"
                    )
                }
            }
        }
    }

    // --- PIE DEL INVENTARIO DE RECEPCIÓN: GPS REGISTRADO Y HORA DE REGISTRO ---
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFEFF6FF)),
        border = BorderStroke(1.dp, Color(0xFF93C5FD))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = Color(0xFF1D4ED8),
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Pie del Inventario de Recepción",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1E3A8A)
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFFDBEAFE))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text("GPS & Hora", fontSize = 10.sp, color = Color(0xFF1E40AF), fontWeight = FontWeight.SemiBold)
                }
            }

            // Hora de Registro Editable
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = registrationTime,
                    onValueChange = onRegistrationTimeChange,
                    label = { Text("Hora de Registro *") },
                    leadingIcon = { Icon(Icons.Default.Schedule, contentDescription = null, tint = Color(0xFF1D4ED8)) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("registration_time_input"),
                    singleLine = true
                )

                OutlinedButton(
                    onClick = { onRegistrationTimeChange(AutocompleteHelper.currentTime()) },
                    modifier = Modifier.height(54.dp)
                ) {
                    Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Hora Actual", fontSize = 11.sp)
                }
            }

            // GPS Registrado
            if (latitude != null && longitude != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White)
                        .border(1.dp, Color(0xFFBFDBFE), RoundedCornerShape(8.dp))
                        .padding(10.dp)
                ) {
                    Text(
                        text = "GPS REGISTRADO: Lat: ${String.format(Locale.US, "%.6f", latitude)}, Lng: ${String.format(Locale.US, "%.6f", longitude)}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = Color(0xFF15803D)
                    )
                    if (geoAddress.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Dirección: $geoAddress",
                            fontSize = 11.sp,
                            color = Color(0xFF334155)
                        )
                    }
                }
            } else {
                Text(
                    text = "GPS: Coordenadas no detectadas. Toque el botón para registrar ubicación satelital:",
                    fontSize = 11.sp,
                    color = Color.Gray
                )
            }

            Button(
                onClick = onRequestLocation,
                enabled = !isLocating,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("update_gps_foot_button"),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1D4ED8))
            ) {
                if (isLocating) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Obteniendo GPS...")
                } else {
                    Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (latitude != null) "Actualizar Coordenadas GPS" else "Detectar Ubicación GPS")
                }
            }
        }
    }
}

// ==========================================
// BLOQUE 3: OBSERVACIONES, DIAGNÓSTICO, REPUESTOS
// ==========================================
@Composable
private fun Block3Content(
    selectedServiceTypes: MutableList<String>,
    clientObservations: String,
    onClientObservationsChange: (String) -> Unit,
    staObservations: String,
    onStaObservationsChange: (String) -> Unit,
    diagnosisAndWorkDone: String,
    onDiagnosisAndWorkDoneChange: (String) -> Unit,
    sparePartsList: MutableList<SparePart>
) {
    var showAddPartDialog by remember { mutableStateOf(false) }

    // Tipo de Servicio Selection Chips
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "3.1 Tipo de Servicio *",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            Text(
                text = "Seleccione una única opción de tipo de servicio:",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            AutocompleteHelper.SERVICE_TYPES.chunked(2).forEach { rowTypes ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    rowTypes.forEach { st ->
                        val isSelected = selectedServiceTypes.firstOrNull() == st
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                selectedServiceTypes.clear()
                                selectedServiceTypes.add(st)
                            },
                            label = { Text(st, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("service_type_chip_$st")
                        )
                    }
                }
            }
        }
    }

    // Observaciones del Cliente
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "3.2 Observaciones del Cliente",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "(Escribir lo manifestado por el cliente)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = clientObservations,
                onValueChange = onClientObservationsChange,
                placeholder = { Text("Ej: Cliente refiere ruido en pastillas traseras y pérdida de potencia en pendiente...") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("client_observations_input"),
                minLines = 3,
                maxLines = 6
            )
        }
    }

    // Observación del STA
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "3.3 Observación del STA",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "(Condición visual, instalación de accesorios y demás)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = staObservations,
                onValueChange = onStaObservationsChange,
                placeholder = { Text("Ej: Unidad ingresa con accesorios no homologados. Fuga leve en retén de selector...") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sta_observations_input"),
                minLines = 3,
                maxLines = 6
            )
        }
    }

    // Diagnóstico y Trabajo Realizado
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "3.4 Diagnóstico y Trabajo Realizado",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            OutlinedTextField(
                value = diagnosisAndWorkDone,
                onValueChange = onDiagnosisAndWorkDoneChange,
                placeholder = { Text("Describa detalladamente el diagnóstico técnico y el trabajo realizado...") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("diagnosis_input"),
                minLines = 4,
                maxLines = 8
            )
        }
    }

    // Repuestos Utilizados
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "3.5 Repuestos Utilizados (${sparePartsList.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                OutlinedButton(
                    onClick = { showAddPartDialog = true },
                    modifier = Modifier.testTag("add_part_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Añadir", fontSize = 12.sp)
                }
            }

            if (sparePartsList.isEmpty()) {
                Text(
                    text = "No se han agregado repuestos aún (Opcional si solo fue mano de obra).",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            } else {
                sparePartsList.forEachIndexed { index, part ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = part.description.ifBlank { "Repuesto (${part.code.ifBlank { "Sin código" }})" },
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Cant: ${part.quantity} • Código: ${part.code.ifBlank { "N/A" }} • P.U: S/ ${part.unitPrice}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { sparePartsList.removeAt(index) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Eliminar", tint = Color(0xFFEF4444))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddPartDialog) {
        AddSparePartDialog(
            onDismiss = { showAddPartDialog = false },
            onAdd = { newPart ->
                sparePartsList.add(newPart)
                showAddPartDialog = false
            }
        )
    }
}

@Composable
private fun SaveToPendingCard(
    blockNumber: Int,
    isSaving: Boolean,
    canSave: Boolean = true,
    disabledHint: String? = null,
    onSavePending: () -> Unit
) {
    val stageDescription = when (blockNumber) {
        1 -> "Guarde los datos de cabecera, cliente y unidad registrados hasta el Bloque 1 para crear el PDF preliminar y enviar la orden a 'Pendientes'. Luego podrá editar o continuar con los Bloques 2, 3 y 4."
        2 -> "Guarde el inventario de recepción y las firmas del Bloque 2 para crear el PDF preliminar y enviar la orden a 'Pendientes'. Luego podrá editar o continuar con los Bloques 3 y 4."
        else -> "Guarde el avance del Bloque 3 (Tipo de Servicio y Observaciones, o Diagnóstico y Repuestos) para crear el PDF preliminar y enviar la orden a 'Pendientes'. Luego podrá editar o completar el resto."
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF3C7)),
        border = BorderStroke(1.dp, Color(0xFFF59E0B))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.PendingActions,
                    contentDescription = null,
                    tint = Color(0xFFD97706),
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Finalizar Bloque $blockNumber: Guardar en Pendientes",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF92400E)
                )
            }
            Text(
                text = stageDescription,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF78350F)
            )
            if (!disabledHint.isNullOrBlank()) {
                Text(
                    text = disabledHint,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFB45309)
                )
            }
            Button(
                onClick = onSavePending,
                enabled = !isSaving && canSave,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("inline_save_pending_block${blockNumber}_button"),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706))
            ) {
                if (isSaving) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Generando PDF...", color = Color.White)
                } else {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color.White)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Guardar y Crear PDF", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun AddSparePartDialog(
    onDismiss: () -> Unit,
    onAdd: (SparePart) -> Unit
) {
    var desc by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var qty by remember { mutableStateOf("1") }
    var price by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Añadir Repuesto Utilizado") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = { Text("Código de Pieza") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("spare_part_code_input"),
                    singleLine = true
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("Descripción del Repuesto (Opcional)") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("spare_part_description_input"),
                    singleLine = true
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = qty,
                        onValueChange = { qty = it },
                        label = { Text("Cantidad") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = price,
                        onValueChange = { price = it },
                        label = { Text("Precio S/") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (code.isNotBlank()) {
                        val quantity = qty.toIntOrNull()?.coerceAtLeast(1) ?: 1
                        val unitPrice = price.trim().replace(",", ".").toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                        onAdd(
                            SparePart(
                                id = System.currentTimeMillis().toString(),
                                description = desc.trim(),
                                code = code.trim(),
                                quantity = quantity,
                                unitPrice = unitPrice
                            )
                        )
                    }
                },
                enabled = code.isNotBlank(),
                modifier = Modifier.testTag("spare_part_add_confirm_button")
            ) {
                Text("Agregar")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

// ==========================================
// BLOQUE 4: CONFORMIDAD Y FIRMA DE ENTREGA
// ==========================================
@Composable
private fun Block4Content(
    clientName: String,
    clientDni: String,
    declarationPersonName: String,
    onDeclarationPersonNameChange: (String) -> Unit,
    declarationPersonDni: String,
    onDeclarationPersonDniChange: (String) -> Unit,
    clientDeliverySignature: String?,
    onClientDeliverySignatureCaptured: (String) -> Unit,
    mechanicDeliverySignature: String?,
    onMechanicDeliverySignatureCaptured: (String) -> Unit,
    mechanicDeliveryName: String,
    onMechanicDeliveryNameChange: (String) -> Unit,
    mechanicDeliveryDni: String,
    onMechanicDeliveryDniChange: (String) -> Unit,
    deliveryDate: String,
    onDeliveryDateChange: (String) -> Unit
) {
    // Declaración Jurada de Satisfacción
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFEFF6FF)), // Light blue highlight
        border = BorderStroke(1.dp, Color(0xFF93C5FD))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Declaración de Conformidad de Entrega",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1E3A8A)
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = declarationPersonName,
                    onValueChange = onDeclarationPersonNameChange,
                    label = { Text("Persona en YO (Conforme) *") },
                    modifier = Modifier
                        .weight(1.2f)
                        .testTag("declaration_name_input"),
                    singleLine = true
                )
                OutlinedTextField(
                    value = declarationPersonDni,
                    onValueChange = onDeclarationPersonDniChange,
                    label = { Text("DNI *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(0.8f)
                        .testTag("declaration_dni_input"),
                    singleLine = true
                )
            }

            // Legal text rendered
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White)
                    .border(1.dp, Color(0xFFBFDBFE), RoundedCornerShape(8.dp))
                    .padding(12.dp)
            ) {
                val displayName = declarationPersonName.ifBlank { "[Nombre del Cliente]" }
                val displayDni = declarationPersonDni.ifBlank { "[DNI]" }
                Text(
                    text = "Yo, $displayName, identificado(a) con D.N.I. Nº $displayDni, manifiesto mediante el presente documento, mi satisfacción por el trabajo realizado. Luego de probar el vehículo, doy conformidad que las fallas y observaciones antes del servicio han sido superadas, sin lugar a otro reclamo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF1E293B),
                    lineHeight = 18.sp
                )
            }

            DateOutlinedTextField(
                value = deliveryDate,
                onValueChange = onDeliveryDateChange,
                label = "Fecha de Entrega",
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("delivery_date_input")
            )
        }
    }

    // Firmas de Entrega con Nombres y DNI Editables
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(
                text = "Firmas Digitales de Entrega Definitiva",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            // 1. Firma del Cliente (Nombres y DNI Editables)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Datos de Firma del Cliente (Conformidad de Entrega)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = declarationPersonName,
                            onValueChange = onDeclarationPersonNameChange,
                            label = { Text("Nombre Cliente / Conforme *") },
                            modifier = Modifier
                                .weight(1.2f)
                                .testTag("delivery_client_name_input"),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = declarationPersonDni,
                            onValueChange = onDeclarationPersonDniChange,
                            label = { Text("DNI *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .weight(0.8f)
                                .testTag("delivery_client_dni_input"),
                            singleLine = true
                        )
                    }
                    SignatureField(
                        title = "Firma del Cliente *",
                        signerName = declarationPersonName.ifBlank { clientName },
                        signerDni = declarationPersonDni.ifBlank { clientDni },
                        signatureBase64 = clientDeliverySignature,
                        onSignatureCaptured = onClientDeliverySignatureCaptured,
                        testTagPrefix = "delivery_client_sig"
                    )
                }
            }

            // 2. Firma del Taller Autorizado (Nombres y DNI Editables)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Datos de Firma del Taller Autorizado / Mecánico Responsable",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = mechanicDeliveryName,
                            onValueChange = onMechanicDeliveryNameChange,
                            label = { Text("Nombre Mecánico / STA *") },
                            modifier = Modifier
                                .weight(1.2f)
                                .testTag("delivery_mechanic_name_input"),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = mechanicDeliveryDni,
                            onValueChange = onMechanicDeliveryDniChange,
                            label = { Text("DNI *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .weight(0.8f)
                                .testTag("delivery_mechanic_dni_input"),
                            singleLine = true
                        )
                    }
                    SignatureField(
                        title = "Firma del Taller Autorizado *",
                        signerName = mechanicDeliveryName,
                        signerDni = mechanicDeliveryDni,
                        signatureBase64 = mechanicDeliverySignature,
                        onSignatureCaptured = onMechanicDeliverySignatureCaptured,
                        testTagPrefix = "delivery_mechanic_sig"
                    )
                }
            }
        }
    }
}

// Helpers for opening and sharing PDF
private fun openPdfFile(context: Context, file: File) {
    try {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
    } catch (e: Exception) {
        // Fallback share intent
        sharePdfFile(context, file, "Orden")
    }
}

private fun sharePdfFile(context: Context, file: File, orderNumber: String) {
    try {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Orden de Trabajo Nº $orderNumber - STA")
            flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
        }
        context.startActivity(Intent.createChooser(intent, "Compartir Orden de Trabajo Nº $orderNumber"))
    } catch (_: Exception) {}
}

private fun createSampleSignatureBase64(name: String): String {
    val bitmap = android.graphics.Bitmap.createBitmap(300, 120, android.graphics.Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)
    val paint = android.graphics.Paint().apply {
        isAntiAlias = true
        color = android.graphics.Color.rgb(20, 50, 130)
        strokeWidth = 3f
        style = android.graphics.Paint.Style.STROKE
    }

    // Draw stylized signature curves
    val path = android.graphics.Path()
    path.moveTo(30f, 60f)
    path.cubicTo(60f, 20f, 90f, 90f, 130f, 40f)
    path.cubicTo(160f, 80f, 200f, 30f, 240f, 70f)
    path.lineTo(270f, 65f)
    canvas.drawPath(path, paint)

    paint.style = android.graphics.Paint.Style.FILL
    paint.textSize = 14f
    paint.typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.ITALIC)
    canvas.drawText(name, 40f, 100f, paint)

    return com.example.util.SignatureUtils.bitmapToBase64(bitmap)
}
