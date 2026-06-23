package com.comp1786.mhike.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

@Composable
fun RangeSlider(
    values: ClosedFloatingPointRange<Float>,
    onValueChange: (ClosedFloatingPointRange<Float>) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..100f,
    steps: Int = 0,
    formatValue: (Float) -> String = { it.toString() }
) {
    val density = LocalDensity.current
    val trackHeight = 4.dp
    val thumbRadius = 12.dp
    
    // Read colors at composable level - cannot use MaterialTheme.colorScheme inside Canvas
    val colorScheme = MaterialTheme.colorScheme
    val primaryColor = colorScheme.primary
    val onSurfaceVariantColor = colorScheme.onSurfaceVariant
    val inactiveTrackColor = onSurfaceVariantColor.copy(alpha = 0.3f)
    val disabledThumbColor = onSurfaceVariantColor.copy(alpha = 0.6f)

    Column(modifier = modifier) {
        // Value display
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = formatValue(values.start),
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurface,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = formatValue(values.endInclusive),
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurface,
                fontWeight = FontWeight.Medium
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Slider track and thumbs
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(thumbRadius * 2)
        ) {
            val trackWidth = maxWidth - thumbRadius * 2
            val trackWidthPx = with(density) { trackWidth.toPx() }
            val thumbRadiusPx = with(density) { thumbRadius.toPx() }

            var startThumbPosition by remember(values.start) {
                mutableStateOf(
                    (values.start - valueRange.start) / (valueRange.endInclusive - valueRange.start) * trackWidthPx
                )
            }

            var endThumbPosition by remember(values.endInclusive) {
                mutableStateOf(
                    (values.endInclusive - valueRange.start) / (valueRange.endInclusive - valueRange.start) * trackWidthPx
                )
            }

            // Track
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = thumbRadius)
            ) {
                val trackY = size.height / 2

                // Inactive track
                drawLine(
                    color = inactiveTrackColor,
                    start = Offset(0f, trackY),
                    end = Offset(size.width, trackY),
                    strokeWidth = with(density) { trackHeight.toPx() }
                )

                // Active track
                drawLine(
                    color = primaryColor,
                    start = Offset(startThumbPosition, trackY),
                    end = Offset(endThumbPosition, trackY),
                    strokeWidth = with(density) { trackHeight.toPx() }
                )

                // Start thumb
                drawCircle(
                    color = if (enabled) primaryColor else disabledThumbColor,
                    radius = thumbRadiusPx,
                    center = Offset(startThumbPosition, trackY)
                )

                // End thumb
                drawCircle(
                    color = if (enabled) primaryColor else disabledThumbColor,
                    radius = thumbRadiusPx,
                    center = Offset(endThumbPosition, trackY)
                )
            }

            // Touch handling
            if (enabled) {
                var isDraggingStart by remember { mutableStateOf(false) }
                var isDraggingEnd by remember { mutableStateOf(false) }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    val adjustedX = offset.x - thumbRadiusPx
                                    val distanceToStart = abs(adjustedX - startThumbPosition)
                                    val distanceToEnd = abs(adjustedX - endThumbPosition)

                                    // Determine which thumb is closer
                                    if (distanceToStart <= distanceToEnd) {
                                        isDraggingStart = true
                                        isDraggingEnd = false
                                    } else {
                                        isDraggingStart = false
                                        isDraggingEnd = true
                                    }
                                },
                                onDragEnd = {
                                    isDraggingStart = false
                                    isDraggingEnd = false
                                },
                                onDrag = { _, dragAmount ->
                                    if (isDraggingStart) {
                                        val newPosition = (startThumbPosition + dragAmount.x).coerceIn(0f, endThumbPosition)
                                        startThumbPosition = newPosition

                                        val newValue = valueRange.start + (newPosition / trackWidthPx) * (valueRange.endInclusive - valueRange.start)
                                        // Round to 1 decimal place
                                        val roundedValue = (newValue * 10).toInt() / 10.0f
                                        onValueChange(roundedValue..values.endInclusive)
                                    } else if (isDraggingEnd) {
                                        val newPosition = (endThumbPosition + dragAmount.x).coerceIn(startThumbPosition, trackWidthPx)
                                        endThumbPosition = newPosition

                                        val newValue = valueRange.start + (newPosition / trackWidthPx) * (valueRange.endInclusive - valueRange.start)
                                        // Round to 1 decimal place
                                        val roundedValue = (newValue * 10).toInt() / 10.0f
                                        onValueChange(values.start..roundedValue)
                                    }
                                }
                            )
                        }
                )
            }
        }
    }
}
