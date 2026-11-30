package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun FuelGaugeSelector(
    fuelLevel: Float, // 0.0f (E) to 1.0f (F)
    onFuelLevelChanged: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("fuel_gauge_card"),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Nivel de Combustible (Recepción)",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.align(Alignment.Start)
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Gauge Drawing
            Box(
                modifier = Modifier
                    .size(width = 180.dp, height = 95.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(width = 160.dp, height = 80.dp)) {
                    val w = size.width
                    val h = size.height
                    val cx = w / 2f
                    val cy = h * 0.9f
                    val radius = w * 0.42f

                    // Background Arc
                    drawArc(
                        color = Color(0xFFCBD5E1),
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = false,
                        topLeft = Offset(cx - radius, cy - radius),
                        size = Size(radius * 2, radius * 2),
                        style = Stroke(width = 12f, cap = StrokeCap.Round)
                    )

                    // Active Colored Arc (Gradient green to red)
                    val activeSweep = fuelLevel * 180f
                    val activeColor = when {
                        fuelLevel < 0.25f -> Color(0xFFEF4444) // Empty / Low Red
                        fuelLevel < 0.6f -> Color(0xFFF59E0B) // Amber
                        else -> Color(0xFF10B981) // Good Green
                    }

                    drawArc(
                        color = activeColor,
                        startAngle = 180f,
                        sweepAngle = activeSweep,
                        useCenter = false,
                        topLeft = Offset(cx - radius, cy - radius),
                        size = Size(radius * 2, radius * 2),
                        style = Stroke(width = 12f, cap = StrokeCap.Round)
                    )

                    // Needle pointer
                    val needleAngleRad = Math.toRadians((180f + activeSweep).toDouble())
                    val nx = cx + (radius * 0.75f * cos(needleAngleRad)).toFloat()
                    val ny = cy + (radius * 0.75f * sin(needleAngleRad)).toFloat()

                    drawLine(
                        color = Color(0xFFDC2626),
                        start = Offset(cx, cy),
                        end = Offset(nx, ny),
                        strokeWidth = 5f,
                        cap = StrokeCap.Round
                    )

                    drawCircle(
                        color = Color(0xFF1E293B),
                        radius = 8f,
                        center = Offset(cx, cy)
                    )
                }
            }

            // Quick select levels: E, 1/4, 1/2, 3/4, F
            val levels = listOf(
                Pair("E (Vacío)", 0.0f),
                Pair("1/4", 0.25f),
                Pair("1/2", 0.50f),
                Pair("3/4", 0.75f),
                Pair("F (Lleno)", 1.0f)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                levels.forEach { (label, value) ->
                    val isSelected = kotlin.math.abs(fuelLevel - value) < 0.08f
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent
                            )
                            .border(
                                width = 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else Color.LightGray,
                                shape = RoundedCornerShape(6.dp)
                            )
                            .clickable { onFuelLevelChanged(value) }
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                            fontSize = 10.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Slider(
                value = fuelLevel,
                onValueChange = onFuelLevelChanged,
                valueRange = 0f..1f,
                steps = 7,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("fuel_slider"),
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary
                )
            )
        }
    }
}
