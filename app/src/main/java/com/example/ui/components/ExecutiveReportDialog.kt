package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.data.model.WorkOrder
import com.example.util.ExecutiveReportHelper
import com.example.util.PdfGenerator
import java.io.File
import java.util.Locale

@Composable
fun OrderExecutiveReportDialog(
    order: WorkOrder,
    reportPdfFile: File?,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val report = remember(order) { ExecutiveReportHelper.buildOrderExecutiveReport(order) }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("order_executive_report_dialog"),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF4C1D95)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Assessment,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column {
                    Text(
                        text = "Reporte Ejecutivo OT Nº ${report.orderNumber}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${report.vehicleBrand} ${report.vehicleModel} • ${report.plateNumber}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Status + File Banner
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFFECFDF5))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = Color(0xFF16A34A),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Estado: ${report.status}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF166534)
                        )
                    }
                    if (reportPdfFile != null) {
                        Text(
                            text = reportPdfFile.name,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF166534),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.width(120.dp)
                        )
                    }
                }

                // KPI Grid (2x2)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ExecKpiTile(
                        label = "Repuestos Total",
                        value = "S/ ${String.format(Locale.US, "%.2f", report.totalPartsCostSoles)}",
                        accent = Color(0xFF7C3AED),
                        modifier = Modifier.weight(1f)
                    )
                    ExecKpiTile(
                        label = "Firmas Conformidad",
                        value = "${report.signaturesCount} / 4",
                        accent = Color(0xFF16A34A),
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ExecKpiTile(
                        label = "Servicio",
                        value = report.serviceType,
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    ExecKpiTile(
                        label = "Inventario",
                        value = "${report.inventoryCheckedCount}/16 • ${report.fuelPercent}%",
                        accent = Color(0xFF0284C7),
                        modifier = Modifier.weight(1f)
                    )
                }

                // Client & Technical Summary
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Resumen Operativo",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text("Cliente: ${report.clientName} (${report.clientDniRuc})", fontSize = 12.sp)
                        Text("Técnico: ${report.technicianName}", fontSize = 12.sp)
                        Text("Atención: ${report.attentionDate} • Entrega: ${report.deliveryDate}", fontSize = 12.sp)
                        Text("Diagnóstico: ${report.diagnosisAndWorkDone}", fontSize = 12.sp)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = if (report.hasGps) Color(0xFF0284C7) else Color.Gray,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "GPS: ${report.gpsCoordinatesText}",
                                fontSize = 11.sp,
                                color = Color.DarkGray
                            )
                        }
                    }
                }

                // Spare parts breakdown
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F3FF))
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Desglose de Repuestos (${report.spareParts.size})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF4C1D95)
                        )
                        if (report.spareParts.isEmpty()) {
                            Text(
                                text = "Sin repuestos registrados en esta orden.",
                                fontSize = 11.sp,
                                color = Color.Gray
                            )
                        } else {
                            report.spareParts.forEach { part ->
                                val sub = part.quantity.coerceAtLeast(0) * part.unitPrice.coerceAtLeast(0.0)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${part.quantity}x ${part.description}",
                                        fontSize = 11.sp,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "S/ ${String.format(Locale.US, "%.2f", sub)}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = Color(0xFFDDD6FE))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Repuestos Total:",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF4C1D95)
                            )
                            Text(
                                text = "S/ ${String.format(Locale.US, "%.2f", report.totalPartsCostSoles)}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF7C3AED)
                            )
                        }
                    }
                }

                // Secondary Share actions inside content
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (reportPdfFile != null) {
                        OutlinedButton(
                            onClick = { shareExecutiveReportPdf(context, reportPdfFile, order.orderNumber) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("exec_report_share_pdf_button")
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("PDF", fontSize = 12.sp)
                        }
                    }
                    OutlinedButton(
                        onClick = { shareExecutiveReportText(context, order) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("exec_report_share_text_button")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Resumen", fontSize = 12.sp)
                    }
                }
            }
        },
        confirmButton = {
            if (reportPdfFile != null) {
                Button(
                    onClick = { openExecutiveReportPdf(context, reportPdfFile) },
                    modifier = Modifier.testTag("exec_report_open_pdf_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4C1D95))
                ) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Abrir Reporte PDF")
                }
            } else {
                Button(onClick = onDismiss) {
                    Text("Aceptar")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar")
            }
        }
    )
}

@Composable
private fun ExecKpiTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color.White)
            .padding(8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.Gray,
            fontSize = 10.sp
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

fun generateExecutiveReportPdfSafe(context: Context, order: WorkOrder): File? {
    return try {
        PdfGenerator.generateExecutiveReportPdf(context, order)
    } catch (e: Exception) {
        Toast.makeText(context, "Error generando Reporte Ejecutivo: ${e.message}", Toast.LENGTH_SHORT).show()
        null
    }
}

fun openExecutiveReportPdf(context: Context, file: File) {
    try {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
    } catch (_: Exception) {
        shareExecutiveReportPdf(context, file, "Orden")
    }
}

fun shareExecutiveReportPdf(context: Context, file: File, orderNumber: String) {
    try {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Reporte Ejecutivo OT Nº $orderNumber - STA")
            flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
        }
        context.startActivity(Intent.createChooser(intent, "Compartir Reporte Ejecutivo PDF"))
    } catch (_: Exception) {}
}

fun shareExecutiveReportText(context: Context, order: WorkOrder) {
    val text = ExecutiveReportHelper.formatExecutiveReportText(order)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Reporte Ejecutivo OT Nº ${order.orderNumber} - STA")
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, "Compartir Reporte Ejecutivo"))
}
