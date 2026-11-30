package com.example.ui.screens.supervisor

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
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
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.data.model.SupervisorReport
import com.example.data.model.User
import com.example.data.model.WorkOrder
import com.example.data.repository.WorkOrderRepository
import com.example.ui.components.OrderExecutiveReportDialog
import com.example.ui.components.generateExecutiveReportPdfSafe
import com.example.util.ExecutiveReportHelper
import com.example.util.OrderWorkflowHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileWriter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SupervisorDashboardScreen(
    currentUser: User,
    workOrderRepository: WorkOrderRepository,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val report by workOrderRepository.getSupervisorReport().collectAsState(initial = SupervisorReport())
    var selectedExecutiveOrder by remember { mutableStateOf<WorkOrder?>(null) }
    var selectedExecutivePdf by remember { mutableStateOf<File?>(null) }

    BackHandler {
        onNavigateBack()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Panel de Supervisión STA",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "Análisis de Datos SQL y Geolocalización GPS",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header summary banner
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "BASE DE DATOS SQL (STA PERÚ)",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.8f),
                            fontWeight = FontWeight.Bold
                        )
                        Icon(
                            Icons.Default.Storage,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.8f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${report.totalOrders} Órdenes Almacenadas en SQL",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Conformidad: ${report.completionRatePercent}% • Con GPS: ${report.ordersWithGpsCount}/${report.totalOrders}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.9f)
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { if (report.totalOrders > 0) report.completionRatePercent / 100f else 0f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = Color(0xFF22C55E),
                        trackColor = Color.White.copy(alpha = 0.25f)
                    )
                }
            }

            // Quick Stats Grid (4 Metrics)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricCard(
                    title = "Completadas",
                    value = "${report.completedOrders}",
                    subtitle = "Conformes y con PDF",
                    icon = Icons.Default.CheckCircle,
                    color = Color(0xFF16A34A),
                    modifier = Modifier.weight(1f)
                )

                MetricCard(
                    title = "Pendientes",
                    value = "${report.pendingOrders}",
                    subtitle = "En taller / proceso",
                    icon = Icons.Default.Schedule,
                    color = Color(0xFFF59E0B),
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricCard(
                    title = "Con GPS",
                    value = "${report.ordersWithGpsCount}",
                    subtitle = "Geolocalizadas",
                    icon = Icons.Default.LocationOn,
                    color = Color(0xFF0284C7),
                    modifier = Modifier.weight(1f)
                )

                MetricCard(
                    title = "Repuestos Total",
                    value = "S/ ${String.format(Locale.US, "%.2f", report.totalPartsCost)}",
                    subtitle = "Monto total en soles",
                    icon = Icons.Default.Assessment,
                    color = Color(0xFF7C3AED),
                    modifier = Modifier.weight(1f)
                )
            }

            // Geolocation Analytics Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = Color(0xFF0284C7))
                        Column {
                            Text(
                                text = "Análisis de Geolocalización (GPS)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Cobertura: ${if (report.totalOrders > 0) (report.ordersWithGpsCount * 100) / report.totalOrders else 0}% con coordenadas exactas",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.Gray
                            )
                        }
                    }

                    Divider()

                    Text("Distribución por Distrito / Departamento:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    if (report.cityDistribution.isEmpty()) {
                        Text("No hay datos de distritos registrados aún.", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                    } else {
                        report.cityDistribution.entries.sortedByDescending { it.value }.forEach { (city, count) ->
                            val percent = if (report.totalOrders > 0) (count * 100) / report.totalOrders else 0
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(city, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    Text("$count orden${if (count != 1) "es" else ""} ($percent%)", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                                }
                                LinearProgressIndicator(
                                    progress = { percent / 100f },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp)),
                                    color = Color(0xFF0284C7),
                                    trackColor = Color(0xFFE2E8F0)
                                )
                            }
                        }
                    }

                    // Recent GPS points list
                    val geoOrders = report.allOrdersForExport.filter { it.latitude != null && it.longitude != null }.take(5)
                    if (geoOrders.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Últimos Servicios Geolocalizados:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        geoOrders.forEach { o ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Nº ${o.orderNumber} • ${o.brand} ${o.model}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text(
                                        "${String.format(Locale.US, "%.4f", o.latitude)}, ${String.format(Locale.US, "%.4f", o.longitude)} (${o.city})",
                                        fontSize = 11.sp,
                                        color = Color.DarkGray
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        openLocationInMaps(context, o.latitude!!, o.longitude!!, o.orderNumber)
                                    },
                                    modifier = Modifier.padding(start = 6.dp)
                                ) {
                                    Icon(Icons.Default.Map, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Mapa", fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }

            // Brand Distribution Card (SQL Analytics)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.TwoWheeler, contentDescription = null, tint = Color(0xFFEA580C))
                        Text(
                            text = "Distribución por Marca de Motocicleta",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (report.brandDistribution.isEmpty()) {
                        Text("Aún no hay marcas de motos registradas.", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                    } else {
                        report.brandDistribution.entries.sortedByDescending { it.value }.forEach { (brand, count) ->
                            val percent = if (report.totalOrders > 0) (count * 100) / report.totalOrders else 0
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(brand, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    Text("$count ($percent%)", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                                }
                                LinearProgressIndicator(
                                    progress = { percent / 100f },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp)),
                                    color = Color(0xFFEA580C),
                                    trackColor = Color(0xFFE2E8F0)
                                )
                            }
                        }
                    }
                }
            }

            // Vehicle Type Distribution
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.TwoWheeler, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "Distribución por Tipo de Vehículo",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (report.vehicleTypeDistribution.isEmpty()) {
                        Text("Aún no hay datos de vehículos registrados.", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                    } else {
                        report.vehicleTypeDistribution.forEach { (type, count) ->
                            val percent = if (report.totalOrders > 0) (count * 100) / report.totalOrders else 0
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(type, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    Text("$count ($percent%)", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                                }
                                LinearProgressIndicator(
                                    progress = { percent / 100f },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp)),
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = Color(0xFFE2E8F0)
                                )
                            }
                        }
                    }
                }
            }

            // Service Types Distribution
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Build, contentDescription = null, tint = Color(0xFFDC2626))
                        Text(
                            text = "Servicios Técnicos Más Solicitados",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (report.serviceTypeDistribution.isEmpty()) {
                        Text("Aún no hay servicios registrados.", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                    } else {
                        report.serviceTypeDistribution.entries.sortedByDescending { it.value }.forEach { entry ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(entry.key, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFFDC2626))
                                        .padding(horizontal = 10.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "${entry.value}",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Technician Performance Breakdown
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Person, contentDescription = null, tint = Color(0xFF0F766E))
                        Text(
                            text = "Rendimiento por Mecánico / Técnico",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (report.technicianPerformanceList.isEmpty()) {
                        Text("Sin actividad técnica registrada aún.", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                    } else {
                        report.technicianPerformanceList.forEach { tech ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(tech.technicianName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                        Text(tech.technicianEmail, style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("${tech.totalOrders} órdenes", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                        Text("${tech.completedOrders} completadas", style = MaterialTheme.typography.labelSmall, color = Color(0xFF16A34A))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Reporte Ejecutivo Summary Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("executive_report_summary_card"),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F3FF)),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFC4B5FD))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Assessment, contentDescription = null, tint = Color(0xFF7C3AED))
                            Text(
                                text = "Reporte Ejecutivo STA",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF4C1D95)
                            )
                        }
                    }

                    Divider(color = Color(0xFFDDD6FE))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Total de Órdenes:", style = MaterialTheme.typography.bodyMedium, color = Color(0xFF334155))
                        Text("${report.totalOrders} (${report.completedOrders} comp. / ${report.pendingOrders} pend.)", fontWeight = FontWeight.SemiBold)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Conformidad / GPS:", style = MaterialTheme.typography.bodyMedium, color = Color(0xFF334155))
                        Text("${report.completionRatePercent}% • ${report.ordersWithGpsCount} con GPS", fontWeight = FontWeight.SemiBold)
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.White)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Repuestos Total:",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF4C1D95)
                        )
                        Text(
                            text = "S/ ${String.format(Locale.US, "%.2f", report.totalPartsCost)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF7C3AED),
                            modifier = Modifier.testTag("executive_report_parts_total")
                        )
                    }
                }
            }

            // Per-Completed-Order Executive Reports
            val completedOrders = remember(report.allOrdersForExport) {
                ExecutiveReportHelper.filterCompletedOrders(report.allOrdersForExport)
            }
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("completed_orders_executive_reports_card"),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Assessment, contentDescription = null, tint = Color(0xFF4C1D95))
                        Column {
                            Text(
                                text = "Reportes Ejecutivos por Orden Completada",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${completedOrders.size} orden${if (completedOrders.size != 1) "es" else ""} completada${if (completedOrders.size != 1) "s" else ""}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.Gray
                            )
                        }
                    }

                    if (completedOrders.isEmpty()) {
                        Text(
                            text = "Aún no hay órdenes de trabajo completadas para generar reportes ejecutivos individuales.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.Gray
                        )
                    } else {
                        completedOrders.forEach { completedOrder ->
                            val partsTotal = OrderWorkflowHelper.calculateOrderPartsCost(completedOrder.sparePartsJson)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFFF5F3FF))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "OT Nº ${completedOrder.orderNumber} • ${completedOrder.clientName.ifBlank { "Sin cliente" }}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF1E293B)
                                    )
                                    Text(
                                        text = "${completedOrder.brand} ${completedOrder.model} • ${completedOrder.serviceTypes}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF475569)
                                    )
                                    Text(
                                        text = "Repuestos: S/ ${String.format(Locale.US, "%.2f", partsTotal)} • Entrega: ${completedOrder.deliveryDate.ifBlank { completedOrder.attentionDate }}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF7C3AED),
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Button(
                                    onClick = {
                                        coroutineScope.launch {
                                            val pdf = withContext(Dispatchers.IO) {
                                                generateExecutiveReportPdfSafe(context, completedOrder)
                                            }
                                            selectedExecutiveOrder = completedOrder
                                            selectedExecutivePdf = pdf
                                        }
                                    },
                                    modifier = Modifier
                                        .padding(start = 8.dp)
                                        .testTag("supervisor_order_exec_report_${completedOrder.orderNumber}"),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4C1D95)),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text("Reporte", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // Export Actions (CSV for SQL analysis & Summary text)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        exportOrdersToCsv(context, report.allOrdersForExport)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("export_sql_csv_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F766E)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Exportar Base SQL para Análisis (CSV)", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = {
                        shareSupervisorReportText(context, report)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("export_supervisor_report_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Compartir Reporte Ejecutivo", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (selectedExecutiveOrder != null) {
        OrderExecutiveReportDialog(
            order = selectedExecutiveOrder!!,
            reportPdfFile = selectedExecutivePdf,
            onDismiss = {
                selectedExecutiveOrder = null
                selectedExecutivePdf = null
            }
        )
    }
}

@Composable
private fun MetricCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, style = MaterialTheme.typography.labelMedium, color = Color.Gray)
                Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = color,
                maxLines = 1
            )
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = Color.Gray, fontSize = 10.sp)
        }
    }
}

private fun openLocationInMaps(context: Context, lat: Double, lng: Double, orderNumber: String) {
    try {
        val uri = Uri.parse("geo:$lat,$lng?q=$lat,$lng(Orden+$orderNumber)")
        val intent = Intent(Intent.ACTION_VIEW, uri)
        context.startActivity(intent)
    } catch (_: Exception) {
        try {
            val webUri = Uri.parse("https://www.google.com/maps/search/?api=1&query=$lat,$lng")
            context.startActivity(Intent(Intent.ACTION_VIEW, webUri))
        } catch (_: Exception) {}
    }
}

private fun exportOrdersToCsv(context: Context, orders: List<WorkOrder>) {
    if (orders.isEmpty()) {
        Toast.makeText(context, "No hay órdenes en la base de datos SQL para exportar.", Toast.LENGTH_SHORT).show()
        return
    }

    try {
        val csvFile = File(context.cacheDir, "ordenes_sta_export_sql.csv")
        FileWriter(csvFile).use { writer ->
            // CSV Header
            writer.append("ID,NUMERO_ORDEN,FECHA_ATENCION,HORA_REGISTRO,FECHA_ENTREGA,ESTADO,CLIENTE,DNI_RUC,TELEFONO,EMAIL,DIRECCION,VEHICULO_TIPO,MARCA,MODELO,CHASIS,MOTOR,COLOR,PLACA,KILOMETRAJE,CILINDRADA,FECHA_COMPRA,STA_NOMBRE,DISTRITO,PROVINCIA,DEPARTAMENTO,LATITUD_GPS,LONGITUD_GPS,DIR_GPS,SERVICIOS,REPUESTOS_TOTAL_SOLES,MECANICO_NOMBRE,MECANICO_EMAIL,DECLARANTE_NOMBRE,DECLARANTE_DNI\n")

            for (o in orders) {
                val orderPartsCost = com.example.util.OrderWorkflowHelper.calculateOrderPartsCost(o.sparePartsJson)
                val line = listOf(
                    o.id.toString(),
                    escapeCsv(o.orderNumber),
                    escapeCsv(o.attentionDate),
                    escapeCsv(o.registrationTime),
                    escapeCsv(o.deliveryDate),
                    escapeCsv(o.status),
                    escapeCsv(o.clientName),
                    escapeCsv(o.clientDniRuc),
                    escapeCsv(o.clientPhone),
                    escapeCsv(o.clientEmail),
                    escapeCsv(o.clientAddress),
                    escapeCsv(o.vehicleType),
                    escapeCsv(o.brand),
                    escapeCsv(o.model),
                    escapeCsv(o.chassisNumber),
                    escapeCsv(o.engineNumber),
                    escapeCsv(o.color),
                    escapeCsv(o.plateNumber),
                    escapeCsv(o.mileage),
                    escapeCsv(o.displacement),
                    escapeCsv(o.purchaseDate),
                    escapeCsv(o.staName),
                    escapeCsv(o.city),
                    escapeCsv(o.province),
                    escapeCsv(o.department),
                    o.latitude?.toString() ?: "",
                    o.longitude?.toString() ?: "",
                    escapeCsv(o.geoAddress),
                    escapeCsv(o.serviceTypes),
                    String.format(Locale.US, "%.2f", orderPartsCost),
                    escapeCsv(o.mechanicReceptionName),
                    escapeCsv(o.technicianEmail),
                    escapeCsv(o.declarationPersonName),
                    escapeCsv(o.declarationPersonDni)
                ).joinToString(",")
                writer.append(line).append("\n")
            }
        }

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", csvFile)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Base de Datos SQL - Órdenes de Trabajo STA (CSV)")
            flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
        }
        context.startActivity(Intent.createChooser(intent, "Exportar Datos SQL"))
    } catch (e: Exception) {
        Toast.makeText(context, "Error exportando CSV: ${e.message}", Toast.LENGTH_SHORT).show()
    }
}

private fun escapeCsv(value: String): String {
    val clean = value.replace("\"", "\"\"")
    return if (clean.contains(",") || clean.contains("\n") || clean.contains("\"")) {
        "\"$clean\""
    } else {
        clean
    }
}

private fun shareSupervisorReportText(context: Context, report: SupervisorReport) {
    val text = buildString {
        appendLine("📊 REPORTE EJECUTIVO STA - ANÁLISIS SQL")
        appendLine("===========================================")
        appendLine("• Total de Órdenes en SQL: ${report.totalOrders}")
        appendLine("• Órdenes Completadas: ${report.completedOrders}")
        appendLine("• Órdenes Pendientes: ${report.pendingOrders}")
        appendLine("• Órdenes con Geolocalización GPS: ${report.ordersWithGpsCount}")
        appendLine("• Tasa de Conformidad de Clientes: ${report.completionRatePercent}%")
        appendLine("• Repuestos Total: S/ ${String.format(Locale.US, "%.2f", report.totalPartsCost)}")
        appendLine()
        appendLine("📍 Geolocalización por Distritos:")
        report.cityDistribution.forEach { (city, count) ->
            appendLine("  - $city: $count")
        }
        appendLine()
        appendLine("🏍️ Distribución por Marca:")
        report.brandDistribution.forEach { (brand, count) ->
            appendLine("  - $brand: $count")
        }
        appendLine()
        appendLine("🏍️ Distribución por Tipo de Vehículo:")
        report.vehicleTypeDistribution.forEach { (type, count) ->
            appendLine("  - $type: $count")
        }
        appendLine()
        appendLine("🔧 Servicios Técnicos:")
        report.serviceTypeDistribution.forEach { (type, count) ->
            appendLine("  - $type: $count")
        }
        appendLine()
        appendLine("👷 Desempeño de Técnicos:")
        report.technicianPerformanceList.forEach { tech ->
            appendLine("  - ${tech.technicianName}: ${tech.totalOrders} órdenes (${tech.completedOrders} completadas)")
        }
        val completedOrders = ExecutiveReportHelper.filterCompletedOrders(report.allOrdersForExport)
        if (completedOrders.isNotEmpty()) {
            appendLine()
            appendLine("📋 Reportes Ejecutivos por Orden Completada:")
            completedOrders.forEach { o ->
                val oReport = ExecutiveReportHelper.buildOrderExecutiveReport(o)
                appendLine(
                    "  • OT Nº ${oReport.orderNumber} | ${oReport.clientName} | ${oReport.vehicleBrand} ${oReport.vehicleModel} | " +
                        "${oReport.serviceType} | Repuestos: S/ ${String.format(Locale.US, "%.2f", oReport.totalPartsCostSoles)} | " +
                        "Firmas: ${oReport.signaturesCount}/4"
                )
            }
        }
    }

    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Reporte de Supervisión STA")
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, "Compartir Reporte de Supervisión"))
}
