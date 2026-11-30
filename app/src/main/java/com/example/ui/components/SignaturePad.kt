package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.util.InactivityMonitor
import com.example.util.SignatureUtils

@Composable
fun SignatureField(
    title: String,
    signerName: String,
    signerDni: String,
    signatureBase64: String?,
    onSignatureCaptured: (String) -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "signature"
) {
    var showDialog by remember { mutableStateOf(false) }
    val existingBitmap = remember(signatureBase64) {
        SignatureUtils.base64ToBitmap(signatureBase64)
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("${testTagPrefix}_card"),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (signerName.isNotBlank() || signerDni.isNotBlank()) {
                        Text(
                            text = "${signerName.ifBlank { "Firmante" }} • DNI: ${signerDni.ifBlank { "---" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (existingBitmap != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Firma capturada",
                            tint = Color(0xFF16A34A),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Firmado",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFF16A34A)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Signature preview or placeholder
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(90.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White)
                    .border(
                        width = 1.dp,
                        color = if (existingBitmap != null) MaterialTheme.colorScheme.primary else Color.LightGray,
                        shape = RoundedCornerShape(8.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (existingBitmap != null) {
                    Image(
                        bitmap = existingBitmap.asImageBitmap(),
                        contentDescription = "Firma de $signerName",
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp),
                        contentScale = ContentScale.Fit
                    )
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Draw,
                            contentDescription = "Firma pendiente",
                            tint = Color.Gray,
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = "Toque el botón FIRMAR",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.Gray,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = { showDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("${testTagPrefix}_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (existingBitmap != null) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                )
            ) {
                Icon(
                    imageVector = Icons.Default.Draw,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (existingBitmap != null) "Cambiar / Volver a firmar" else "FIRMAR")
            }
        }
    }

    if (showDialog) {
        SignatureCaptureDialog(
            title = title,
            signerName = signerName,
            onDismiss = { showDialog = false },
            onConfirm = { capturedBitmap ->
                val base64 = SignatureUtils.bitmapToBase64(capturedBitmap)
                onSignatureCaptured(base64)
                showDialog = false
            }
        )
    }
}

@Composable
fun SignatureCaptureDialog(
    title: String,
    signerName: String,
    onDismiss: () -> Unit,
    onConfirm: (Bitmap) -> Unit
) {
    val paths = remember { mutableStateListOf<List<Offset>>() }
    var currentPath by remember { mutableStateOf<List<Offset>>(emptyList()) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                if (signerName.isNotBlank()) {
                    Text(
                        text = "Firmante: $signerName",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Dibuje su firma con el dedo en el recuadro blanco:",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray,
                    fontSize = 11.sp
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Canvas Box
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White)
                        .border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(8.dp))
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                detectDragGestures(
                                    onDragStart = { offset ->
                                        InactivityMonitor.recordInteraction()
                                        currentPath = listOf(offset)
                                    },
                                    onDrag = { change, _ ->
                                        currentPath = currentPath + change.position
                                    },
                                    onDragEnd = {
                                        InactivityMonitor.recordInteraction()
                                        if (currentPath.isNotEmpty()) {
                                            paths.add(currentPath)
                                            currentPath = emptyList()
                                        }
                                    }
                                )
                            }
                    ) {
                        // Draw all finished strokes
                        for (stroke in paths) {
                            if (stroke.size > 1) {
                                val p = Path().apply {
                                    moveTo(stroke.first().x, stroke.first().y)
                                    for (i in 1 until stroke.size) {
                                        lineTo(stroke[i].x, stroke[i].y)
                                    }
                                }
                                drawPath(
                                    path = p,
                                    color = Color(0xFF1E3A8A), // Navy blue ink
                                    style = Stroke(
                                        width = 4f,
                                        cap = StrokeCap.Round,
                                        join = StrokeJoin.Round
                                    )
                                )
                            }
                        }

                        // Draw active stroke
                        if (currentPath.size > 1) {
                            val p = Path().apply {
                                moveTo(currentPath.first().x, currentPath.first().y)
                                for (i in 1 until currentPath.size) {
                                    lineTo(currentPath[i].x, currentPath[i].y)
                                }
                            }
                            drawPath(
                                path = p,
                                color = Color(0xFF1E3A8A),
                                style = Stroke(
                                    width = 4f,
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Action buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    OutlinedButton(
                        onClick = {
                            paths.clear()
                            currentPath = emptyList()
                        },
                        modifier = Modifier.testTag("clear_signature_button")
                    ) {
                        Icon(Icons.Default.Clear, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Limpiar")
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onDismiss) {
                            Text("Cancelar")
                        }

                        Button(
                            onClick = {
                                val allStrokes = if (currentPath.isNotEmpty()) paths + listOf(currentPath) else paths.toList()
                                val bitmap = createBitmapFromStrokes(allStrokes, 600, 240)
                                onConfirm(bitmap)
                            },
                            enabled = paths.isNotEmpty() || currentPath.isNotEmpty(),
                            modifier = Modifier.testTag("confirm_signature_button")
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Guardar")
                        }
                    }
                }
            }
        }
    }
}

private fun createBitmapFromStrokes(
    strokes: List<List<Offset>>,
    maxOutWidth: Int,
    maxOutHeight: Int
): Bitmap {
    val allPoints = strokes.flatten()
    if (allPoints.isEmpty()) {
        return Bitmap.createBitmap(48, 32, Bitmap.Config.ARGB_8888)
    }

    var minX = Float.POSITIVE_INFINITY
    var minY = Float.POSITIVE_INFINITY
    var maxX = Float.NEGATIVE_INFINITY
    var maxY = Float.NEGATIVE_INFINITY
    for (pt in allPoints) {
        if (pt.x < minX) minX = pt.x
        if (pt.x > maxX) maxX = pt.x
        if (pt.y < minY) minY = pt.y
        if (pt.y > maxY) maxY = pt.y
    }

    val rawW = (maxX - minX).coerceAtLeast(1f)
    val rawH = (maxY - minY).coerceAtLeast(1f)
    val padding = 14f
    val availW = (maxOutWidth - padding * 2f).coerceAtLeast(1f)
    val availH = (maxOutHeight - padding * 2f).coerceAtLeast(1f)

    // Uniformly scale all strokes so 100% of the signature fits inside the bitmap regardless of device DPI/canvas size
    val scale = minOf(availW / rawW, availH / rawH, 1.0f)
    val scaledW = rawW * scale
    val scaledH = rawH * scale

    val outW = (scaledW + padding * 2f).toInt().coerceIn(48, maxOutWidth)
    val outH = (scaledH + padding * 2f).toInt().coerceIn(32, maxOutHeight)
    val offsetX = (outW - scaledW) / 2f - minX * scale
    val offsetY = (outH - scaledH) / 2f - minY * scale

    val bitmap = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)
    canvas.drawColor(android.graphics.Color.TRANSPARENT)

    val strokeW = (4.5f * scale).coerceIn(2.8f, 5.5f)
    val paint = android.graphics.Paint().apply {
        isAntiAlias = true
        color = android.graphics.Color.rgb(20, 50, 130)
        strokeWidth = strokeW
        style = android.graphics.Paint.Style.STROKE
        strokeCap = android.graphics.Paint.Cap.ROUND
        strokeJoin = android.graphics.Paint.Join.ROUND
    }
    val dotPaint = android.graphics.Paint().apply {
        isAntiAlias = true
        color = android.graphics.Color.rgb(20, 50, 130)
        style = android.graphics.Paint.Style.FILL
    }

    for (stroke in strokes) {
        if (stroke.size > 1) {
            val path = android.graphics.Path()
            path.moveTo(stroke.first().x * scale + offsetX, stroke.first().y * scale + offsetY)
            for (i in 1 until stroke.size) {
                path.lineTo(stroke[i].x * scale + offsetX, stroke[i].y * scale + offsetY)
            }
            canvas.drawPath(path, paint)
        } else if (stroke.size == 1) {
            val pt = stroke.first()
            canvas.drawCircle(pt.x * scale + offsetX, pt.y * scale + offsetY, strokeW / 2f, dotPaint)
        }
    }

    return bitmap
}
