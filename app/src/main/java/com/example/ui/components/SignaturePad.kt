package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.SignatureCodec

@Composable
fun SignaturePreviewBox(
    label: String,
    encodedSignature: String,
    modifier: Modifier = Modifier,
    editable: Boolean = false,
    testTag: String = "signature_box",
    onRequestSign: (() -> Unit)? = null
) {
    val strokes = remember(encodedSignature) { SignatureCodec.decodeStrokes(encodedSignature) }
    val inkColor = MaterialTheme.colorScheme.onSurface
    val baselineColor = MaterialTheme.colorScheme.outline

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (editable && onRequestSign != null) {
                    Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onRequestSign)
                } else {
                    Modifier
                }
            )
            .testTag(testTag),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (strokes.isNotEmpty()) MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f)
            else MaterialTheme.colorScheme.outline
        )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                if (editable) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Draw,
                            contentDescription = "Sign",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (strokes.isEmpty()) "Tap to Sign" else "Re-sign",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .background(
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        RoundedCornerShape(8.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                    // Dotted signature baseline
                    val baseY = size.height * 0.78f
                    drawLine(
                        color = baselineColor.copy(alpha = 0.55f),
                        start = Offset(0f, baseY),
                        end = Offset(size.width, baseY),
                        strokeWidth = 1.5f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                    )
                    strokes.forEach { stroke ->
                        if (stroke.size == 1) {
                            drawCircle(
                                color = inkColor,
                                radius = 2.5f,
                                center = Offset(stroke[0].x * size.width, stroke[0].y * size.height)
                            )
                        } else if (stroke.size > 1) {
                            val path = Path().apply {
                                moveTo(stroke[0].x * size.width, stroke[0].y * size.height)
                                for (i in 1 until stroke.size) {
                                    lineTo(stroke[i].x * size.width, stroke[i].y * size.height)
                                }
                            }
                            drawPath(
                                path = path,
                                color = inkColor,
                                style = Stroke(
                                    width = 4.5f,
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                        }
                    }
                }
                if (strokes.isEmpty()) {
                    Text(
                        text = if (editable) "Tap here to draw signature" else "No signature recorded",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                }
            }
        }
    }
}

@Composable
fun SignaturePadDialog(
    title: String,
    initialEncoded: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val completedStrokes = remember(initialEncoded) {
        mutableStateListOf<List<Offset>>().apply {
            addAll(SignatureCodec.decodeStrokes(initialEncoded))
        }
    }
    var activeStroke by remember { mutableStateOf<List<Offset>>(emptyList()) }
    val inkColor = Color(0xFF0B1F33)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Sign with your finger inside the box below",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFFFAF9F6))
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                detectDragGestures(
                                    onDragStart = { offset ->
                                        val norm = Offset(
                                            (offset.x / size.width.toFloat()).coerceIn(0f, 1f),
                                            (offset.y / size.height.toFloat()).coerceIn(0f, 1f)
                                        )
                                        activeStroke = listOf(norm)
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        val norm = Offset(
                                            (change.position.x / size.width.toFloat()).coerceIn(0f, 1f),
                                            (change.position.y / size.height.toFloat()).coerceIn(0f, 1f)
                                        )
                                        val last = activeStroke.lastOrNull()
                                        if (last == null || (norm - last).getDistance() > 0.008f) {
                                            activeStroke = activeStroke + norm
                                        }
                                    },
                                    onDragEnd = {
                                        if (activeStroke.isNotEmpty()) {
                                            completedStrokes.add(activeStroke)
                                            activeStroke = emptyList()
                                        }
                                    },
                                    onDragCancel = {
                                        activeStroke = emptyList()
                                    }
                                )
                            }
                    ) {
                        val baselineY = size.height * 0.78f
                        drawLine(
                            color = Color(0xFFBCCCDC),
                            start = Offset(24f, baselineY),
                            end = Offset(size.width - 24f, baselineY),
                            strokeWidth = 2f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                        )
                        val allStrokes = completedStrokes + listOfNotNull(
                            activeStroke.takeIf { it.isNotEmpty() }
                        )
                        allStrokes.forEach { stroke ->
                            if (stroke.size == 1) {
                                drawCircle(
                                    color = inkColor,
                                    radius = 4f,
                                    center = Offset(stroke[0].x * size.width, stroke[0].y * size.height)
                                )
                            } else if (stroke.size > 1) {
                                val path = Path().apply {
                                    moveTo(stroke[0].x * size.width, stroke[0].y * size.height)
                                    for (i in 1 until stroke.size) {
                                        lineTo(stroke[i].x * size.width, stroke[i].y * size.height)
                                    }
                                }
                                drawPath(
                                    path = path,
                                    color = inkColor,
                                    style = Stroke(
                                        width = 6f,
                                        cap = StrokeCap.Round,
                                        join = StrokeJoin.Round
                                    )
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(
                            onClick = {
                                if (completedStrokes.isNotEmpty()) {
                                    completedStrokes.removeAt(completedStrokes.lastIndex)
                                }
                            },
                            enabled = completedStrokes.isNotEmpty(),
                            modifier = Modifier.testTag("signature_undo_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo", modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Undo")
                        }
                        TextButton(
                            onClick = { completedStrokes.clear() },
                            enabled = completedStrokes.isNotEmpty(),
                            modifier = Modifier.testTag("signature_clear_button")
                        ) {
                            Icon(Icons.Filled.Clear, contentDescription = "Clear", modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Clear")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onDismiss) {
                            Text("Cancel")
                        }
                        Button(
                            onClick = { onConfirm(SignatureCodec.encodeStrokes(completedStrokes.toList())) },
                            modifier = Modifier.testTag("signature_confirm_button")
                        ) {
                            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Apply")
                        }
                    }
                }
            }
        }
    }
}
