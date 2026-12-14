package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AirportShuttle
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AgreementStatus
import com.example.data.VehicleCategory
import com.example.ui.theme.MonoFontFamily

fun vehicleCategoryIcon(category: VehicleCategory): ImageVector = when (category) {
    VehicleCategory.CAR -> Icons.Filled.DirectionsCar
    VehicleCategory.MPV -> Icons.Filled.AirportShuttle
    VehicleCategory.VAN -> Icons.Filled.LocalShipping
    VehicleCategory.MOTORBIKE -> Icons.Filled.TwoWheeler
    VehicleCategory.VEHICLE -> Icons.Filled.DirectionsCar
}

@Composable
fun StatusPill(status: AgreementStatus, modifier: Modifier = Modifier) {
    val (bg, fg) = when (status) {
        AgreementStatus.ACTIVE -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        AgreementStatus.RETURNED -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        AgreementStatus.VOID -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = bg
    ) {
        Text(
            text = "${status.labelEn.uppercase()} • ${status.labelMs.uppercase()}",
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun LicensePlateBadge(regNo: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = Color(0xFF0F172A),
        border = BorderStroke(1.dp, Color(0xFF475569))
    ) {
        Text(
            text = regNo.ifBlank { "PLATE" }.uppercase(),
            fontFamily = MonoFontFamily,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.labelMedium,
            color = Color(0xFFF8FAFC),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun RentalHeroEmblem(modifier: Modifier = Modifier) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val surface = MaterialTheme.colorScheme.surface
    val outline = MaterialTheme.colorScheme.outlineVariant

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Layered warm gradient backdrop card
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        primary.copy(alpha = 0.95f),
                        Color(0xFF1E3A5F)
                    )
                ),
                cornerRadius = CornerRadius(32f, 32f)
            )
            // Subtle architectural diagonal lines
            for (i in 0..5) {
                val x = size.width * (0.15f + i * 0.16f)
                drawLine(
                    color = Color.White.copy(alpha = 0.06f),
                    start = Offset(x, 0f),
                    end = Offset(x - 60f, size.height),
                    strokeWidth = 2f
                )
            }
            // Stylized Memorandum Sheet on left-center
            val docW = size.width * 0.36f
            val docH = size.height * 0.68f
            val docLeft = size.width * 0.12f
            val docTop = (size.height - docH) / 2f
            drawRoundRect(
                color = surface,
                topLeft = Offset(docLeft, docTop),
                size = Size(docW, docH),
                cornerRadius = CornerRadius(14f, 14f)
            )
            // Memo header stripe
            drawRoundRect(
                color = secondary,
                topLeft = Offset(docLeft + 14f, docTop + 16f),
                size = Size(docW - 28f, 12f),
                cornerRadius = CornerRadius(6f, 6f)
            )
            // Memo text lines
            for (line in 0..2) {
                val y = docTop + 42f + line * 16f
                drawLine(
                    color = outline,
                    start = Offset(docLeft + 14f, y),
                    end = Offset(docLeft + docW - (if (line == 2) 34f else 14f), y),
                    strokeWidth = 5f,
                    cap = StrokeCap.Round
                )
            }
            // Verification seal circle
            drawCircle(
                color = tertiary,
                radius = 16f,
                center = Offset(docLeft + docW - 22f, docTop + docH - 22f)
            )
            // Stylized car silhouette & key arc on right
            val carLeft = size.width * 0.55f
            val carBaseY = size.height * 0.66f
            val carPath = Path().apply {
                moveTo(carLeft, carBaseY)
                lineTo(carLeft + size.width * 0.33f, carBaseY)
                lineTo(carLeft + size.width * 0.33f, carBaseY - 26f)
                lineTo(carLeft + size.width * 0.25f, carBaseY - 26f)
                lineTo(carLeft + size.width * 0.19f, carBaseY - 52f)
                lineTo(carLeft + size.width * 0.06f, carBaseY - 52f)
                lineTo(carLeft + 4f, carBaseY - 26f)
                lineTo(carLeft, carBaseY - 26f)
                close()
            }
            drawPath(path = carPath, color = Color.White.copy(alpha = 0.92f))
            drawCircle(color = primary, radius = 13f, center = Offset(carLeft + 26f, carBaseY))
            drawCircle(color = secondary, radius = 6f, center = Offset(carLeft + 26f, carBaseY))
            drawCircle(color = primary, radius = 13f, center = Offset(carLeft + size.width * 0.27f, carBaseY))
            drawCircle(color = secondary, radius = 6f, center = Offset(carLeft + size.width * 0.27f, carBaseY))
            // Signature flourish above car
            val sigPath = Path().apply {
                moveTo(carLeft + 10f, size.height * 0.28f)
                cubicTo(
                    carLeft + 40f, size.height * 0.16f,
                    carLeft + 75f, size.height * 0.38f,
                    carLeft + 115f, size.height * 0.24f
                )
            }
            drawPath(
                path = sigPath,
                color = Color(0xFF2DD4BF),
                style = Stroke(width = 4f, cap = StrokeCap.Round)
            )
        }
    }
}

@Composable
fun EmptyLedgerIllustration(modifier: Modifier = Modifier) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val surfaceVariant = MaterialTheme.colorScheme.surfaceVariant

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(160.dp)) {
            drawCircle(
                color = surfaceVariant,
                radius = size.minDimension * 0.46f,
                center = Offset(size.width / 2f, size.height / 2f)
            )
            val cardW = size.width * 0.48f
            val cardH = size.height * 0.58f
            val left = (size.width - cardW) / 2f
            val top = (size.height - cardH) / 2f
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(left, top),
                size = Size(cardW, cardH),
                cornerRadius = CornerRadius(14f, 14f)
            )
            drawRoundRect(
                color = primary,
                topLeft = Offset(left + 14f, top + 16f),
                size = Size(cardW - 28f, 10f),
                cornerRadius = CornerRadius(5f, 5f)
            )
            for (i in 0..3) {
                val y = top + 40f + i * 16f
                drawLine(
                    color = primary.copy(alpha = 0.25f),
                    start = Offset(left + 14f, y),
                    end = Offset(left + cardW - 14f, y),
                    strokeWidth = 4f,
                    cap = StrokeCap.Round
                )
            }
            drawCircle(
                color = secondary,
                radius = 18f,
                center = Offset(left + cardW - 4f, top + cardH - 6f)
            )
            // Plus sign inside badge
            val cx = left + cardW - 4f
            val cy = top + cardH - 6f
            drawLine(Color.White, Offset(cx - 7f, cy), Offset(cx + 7f, cy), strokeWidth = 3.5f, cap = StrokeCap.Round)
            drawLine(Color.White, Offset(cx, cy - 7f), Offset(cx, cy + 7f), strokeWidth = 3.5f, cap = StrokeCap.Round)
            // Small gold accent dot
            drawCircle(color = tertiary, radius = 6f, center = Offset(left - 8f, top + 20f))
        }
    }
}

@Composable
fun VehicleCategoryRowBadge(category: VehicleCategory, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = vehicleCategoryIcon(category),
            contentDescription = category.labelEn,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = category.labelEn,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.secondary
        )
    }
}
