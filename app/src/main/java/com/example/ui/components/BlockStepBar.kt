package com.example.ui.components

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun BlockStepBar(
    currentStep: Int, // 1, 2, 3, 4
    onStepClicked: (Int) -> Unit,
    modifier: Modifier = Modifier,
    maxEnabledStep: Int = currentStep
) {
    val highestUnlocked = maxOf(currentStep, maxEnabledStep).coerceIn(1, 4)
    val steps = listOf(
        StepInfo(1, "Cabecera", "Cliente y Unidad", Icons.Default.TwoWheeler),
        StepInfo(2, "Inventario", "Checklist y Firmas", Icons.Default.FactCheck),
        StepInfo(3, "Servicio", "Diagnóstico & Repuestos", Icons.Default.Build),
        StepInfo(4, "Conformidad", "Entrega y PDF", Icons.Default.Description)
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag("block_step_bar")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            steps.forEach { step ->
                val isCurrent = step.number == currentStep
                val isUnlocked = step.number <= highestUnlocked
                val isCompleted = step.number < highestUnlocked && !isCurrent

                val bgColor by animateColorAsState(
                    targetValue = when {
                        isCurrent -> MaterialTheme.colorScheme.primary
                        isCompleted -> Color(0xFF16A34A) // Green completed
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    },
                    label = "step_bg"
                )

                val contentColor = when {
                    isCurrent || isCompleted -> Color.White
                    isUnlocked -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clickable(enabled = isUnlocked) {
                            onStepClicked(step.number)
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(bgColor)
                            .border(
                                width = when {
                                    isCurrent -> 2.dp
                                    isUnlocked && !isCompleted -> 1.5.dp
                                    else -> 0.dp
                                },
                                color = when {
                                    isCurrent -> MaterialTheme.colorScheme.secondary
                                    isUnlocked && !isCompleted -> MaterialTheme.colorScheme.primary
                                    else -> Color.Transparent
                                },
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isCompleted) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Completado",
                                tint = contentColor,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Text(
                                text = "${step.number}",
                                color = contentColor,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = "Bloque ${step.number}",
                        fontSize = 10.sp,
                        fontWeight = if (isCurrent || isUnlocked) FontWeight.Bold else FontWeight.Normal,
                        color = if (isCurrent || isUnlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (step.number < 4) {
                    val lineColor = if (step.number < highestUnlocked) Color(0xFF16A34A) else Color(0xFFE2E8F0)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(2.dp)
                            .padding(horizontal = 4.dp)
                            .background(lineColor, RoundedCornerShape(1.dp))
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        LinearProgressIndicator(
            progress = { currentStep / 4f },
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp)),
            color = MaterialTheme.colorScheme.primary,
            trackColor = Color(0xFFE2E8F0)
        )
    }
}

private data class StepInfo(
    val number: Int,
    val title: String,
    val subtitle: String,
    val icon: ImageVector
)
