package com.example.ui.screens.order

import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.data.model.WorkOrder
import com.example.data.repository.WorkOrderRepository
import com.example.ui.components.OrderExecutiveReportDialog
import com.example.ui.components.generateExecutiveReportPdfSafe
import com.example.util.OrderWorkflowHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderDetailScreen(
    order: WorkOrder,
    workOrderRepository: WorkOrderRepository,
    onNavigateBack: () -> Unit,
    onContinueOrder: (WorkOrder, Int) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showExecutiveReportDialog by remember { mutableStateOf(false) }
    var executiveReportPdf by remember { mutableStateOf<File?>(null) }

    BackHandler {
        onNavigateBack()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Orden Nº ${order.orderNumber}",
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver",
                            tint = Color.White
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Eliminar",
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Action Buttons Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (order.status == "PENDIENTE" || order.status != "COMPLETADO") {
                        val resumeStep = OrderWorkflowHelper.computeResumeStep(order)
                        Text(
                            text = OrderWorkflowHelper.getPendingStageDescription(order),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFF92400E),
                            fontWeight = FontWeight.SemiBold
                        )
                        Button(
                            onClick = { onContinueOrder(order, resumeStep) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("continue_order_block4_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEAB308))
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Continuar en Bloque $resumeStep",
                                color = Color.Black,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        OutlinedButton(
                            onClick = { onContinueOrder(order, 1) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("edit_order_from_block1_button")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Editar Orden (Desde Bloque 1)", fontWeight = FontWeight.SemiBold)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                if (order.pdfPath != null) {
                                    openPdfFile(context, File(order.pdfPath))
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("detail_view_pdf_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Ver PDF")
                        }

                        OutlinedButton(
                            onClick = {
                                if (order.pdfPath != null) {
                                    sharePdfFile(context, File(order.pdfPath), order.orderNumber)
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("detail_share_pdf_button")
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Compartir")
                        }
                    }

                    if (order.status == "COMPLETADO") {
                        Button(
                            onClick = {
                                coroutineScope.launch {
                                    val pdf = withContext(Dispatchers.IO) {
                                        generateExecutiveReportPdfSafe(context, order)
                                    }
                                    executiveReportPdf = pdf
                                    showExecutiveReportDialog = true
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("detail_executive_report_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4C1D95))
                        ) {
                            Icon(Icons.Default.Assessment, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Generar Reporte Ejecutivo", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Summary Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFFDC2626))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "Nº ${order.orderNumber}",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }

                        val isPending = order.status == "PENDIENTE" || order.status != "COMPLETADO"
                        Text(
                            text = "Estado: ${order.status}",
                            fontWeight = FontWeight.Bold,
                            color = if (isPending) Color(0xFFD97706) else Color(0xFF16A34A)
                        )
                    }

                    Divider()

                    Text("Cliente: ${order.clientName}", fontWeight = FontWeight.Bold)
                    Text("DNI / RUC: ${order.clientDniRuc} • Teléfono: ${order.clientPhone}")
                    Text("Dirección: ${order.clientAddress}")
                    Text("Email: ${order.clientEmail}")

                    Divider()

                    Text("Unidad: ${order.brand} ${order.model} (${order.vehicleType})", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Text("Chasis: ${order.chassisNumber} • Motor: ${order.engineNumber}")
                    Text("Color: ${order.color} • Placa: ${order.plateNumber.ifBlank { "S/P" }} • Km: ${order.mileage}")
                    Text("Cilindrada: ${order.displacement} • Compra: ${order.purchaseDate}")

                    Divider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Ubicación y Geolocalización (GPS):", fontWeight = FontWeight.Bold)
                            Text("STA: ${order.staName}")
                            val locationText = listOf(order.city, order.province, order.department)
                                .filter { it.isNotBlank() }
                                .joinToString(", ")
                            Text("Distrito / Prov. / Dpto: $locationText")
                            if (order.registrationTime.isNotBlank()) {
                                Text("Hora de Registro: ${order.registrationTime}", fontWeight = FontWeight.SemiBold, color = Color(0xFF1D4ED8))
                            }
                            if (order.latitude != null && order.longitude != null) {
                                Text(
                                    "GPS: ${String.format(java.util.Locale.US, "%.5f", order.latitude)}, ${String.format(java.util.Locale.US, "%.5f", order.longitude)}",
                                    color = Color(0xFF16A34A),
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (order.geoAddress.isNotBlank()) {
                                    Text("Ref: ${order.geoAddress}", style = MaterialTheme.typography.bodySmall, color = Color.DarkGray)
                                }
                            } else {
                                Text("GPS: Sin coordenadas registradas", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                            }
                        }
                        if (order.latitude != null && order.longitude != null) {
                            OutlinedButton(
                                onClick = {
                                    openLocationInMaps(context, order.latitude!!, order.longitude!!, order.orderNumber)
                                },
                                modifier = Modifier.padding(start = 8.dp)
                            ) {
                                Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Mapa", fontSize = 12.sp)
                            }
                        }
                    }

                    Divider()

                    Text("Servicios: ${order.serviceTypes}", fontWeight = FontWeight.Bold)
                    Text("Diagnóstico y Trabajo: ${order.diagnosisAndWorkDone}")
                    Text("Obs. Cliente: ${order.clientObservations}")
                    Text("Obs. STA: ${order.staObservations}")

                    // Parse and display spare parts
                    val parts = parseSpareParts(order.sparePartsJson)
                    if (parts.isNotEmpty()) {
                        Divider()
                        Text("Repuestos Utilizados (${parts.size}):", fontWeight = FontWeight.Bold)
                        parts.forEach { part ->
                            Text("• (${part.quantity}x) ${part.description} - S/ ${part.unitPrice}")
                        }
                    }

                    Divider()

                    Text("Declaración de Conformidad:", fontWeight = FontWeight.Bold)
                    val dispPerson = order.declarationPersonName.ifBlank { order.clientName }
                    val dispDni = order.declarationPersonDni.ifBlank { order.clientDniRuc }
                    Text("Yo, $dispPerson, identificado con DNI $dispDni, doy plena satisfacción y conformidad.")
                    Text("Fecha Atención: ${order.attentionDate} • Entrega: ${order.deliveryDate}")

                    Divider()

                    Text("Firmas Digitales Registradas en SQL:", fontWeight = FontWeight.Bold)
                    Text("• Recepcionista STA: ${order.mechanicReceptionName} (DNI: ${order.mechanicReceptionDni})")
                    Text("• Recepción Cliente: ${order.clientReceptionName.ifBlank { order.clientName }} (DNI: ${order.clientReceptionDni.ifBlank { order.clientDniRuc }})")
                    Text("• Taller Autorizado (Entrega): ${order.mechanicDeliveryName} (DNI: ${order.mechanicDeliveryDni})")
                    Text("• Cliente (Entrega): $dispPerson (DNI: $dispDni)")
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Eliminar Orden Nº ${order.orderNumber}") },
            text = { Text("¿Está seguro de eliminar esta orden de trabajo de la base de datos SQL? Esta acción no se puede deshacer.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        coroutineScope.launch {
                            workOrderRepository.deleteOrder(order)
                            onNavigateBack()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                ) {
                    Text("Eliminar")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    if (showExecutiveReportDialog) {
        OrderExecutiveReportDialog(
            order = order,
            reportPdfFile = executiveReportPdf,
            onDismiss = {
                showExecutiveReportDialog = false
            }
        )
    }
}

private fun parseSpareParts(json: String): List<com.example.data.model.SparePart> {
    val list = mutableListOf<com.example.data.model.SparePart>()
    try {
        val arr = JSONArray(json)
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            list.add(
                com.example.data.model.SparePart(
                    id = o.optString("id", "$i"),
                    description = o.optString("description", ""),
                    code = o.optString("code", ""),
                    quantity = o.optInt("quantity", 1),
                    unitPrice = o.optDouble("unitPrice", 0.0)
                )
            )
        }
    } catch (_: Exception) {}
    return list
}

private fun openPdfFile(context: Context, file: File) {
    try {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
    } catch (_: Exception) {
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
        context.startActivity(Intent.createChooser(intent, "Compartir Orden de Trabajo"))
    } catch (_: Exception) {}
}

private fun openLocationInMaps(context: Context, lat: Double, lng: Double, orderNumber: String) {
    try {
        val uri = android.net.Uri.parse("geo:$lat,$lng?q=$lat,$lng(Orden+$orderNumber)")
        val intent = Intent(Intent.ACTION_VIEW, uri)
        context.startActivity(intent)
    } catch (_: Exception) {
        try {
            val webUri = android.net.Uri.parse("https://www.google.com/maps/search/?api=1&query=$lat,$lng")
            context.startActivity(Intent(Intent.ACTION_VIEW, webUri))
        } catch (_: Exception) {}
    }
}
