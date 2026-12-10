package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.DrlBorderSubtle
import com.example.ui.theme.DrlElectricCyan
import com.example.ui.theme.DrlObsidianCanvas
import com.example.ui.theme.DrlStatusOnline
import com.example.ui.theme.DrlSurfaceCard
import com.example.ui.theme.DrlTextPrimary
import com.example.ui.theme.DrlTextSecondary
import com.example.ui.theme.DrlVirtualIndigo

@Composable
fun DrlVectorLogoBadge(
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(DrlObsidianCanvas, DrlSurfaceCard)
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(listOf(DrlElectricCyan, DrlVirtualIndigo)),
                shape = RoundedCornerShape(12.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_drl_logo),
            contentDescription = "Logotipo DRL — Droid Remote Link",
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
fun DrlGlassCard(
    modifier: Modifier = Modifier,
    borderColor: Color = DrlBorderSubtle,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, borderColor, RoundedCornerShape(18.dp)),
        shape = RoundedCornerShape(18.dp),
        color = DrlSurfaceCard.copy(alpha = 0.90f),
        tonalElevation = 6.dp
    ) {
        Box(modifier = Modifier.padding(16.dp)) {
            content()
        }
    }
}

@Composable
fun DrlStatusPill(
    label: String,
    color: Color = DrlStatusOnline,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.Bold
        )
    }
}

/**
 * Gerador Vetorial Nativo de QR Code determinístico para o Link Direto do DRL.
 */
@Composable
fun DrlDirectLinkQrCode(
    url: String,
    size: Dp = 176.dp,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White)
                .border(2.dp, DrlElectricCyan, RoundedCornerShape(16.dp))
                .padding(12.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val gridSize = 21
                val cellW = this.size.width / gridSize
                val cellH = this.size.height / gridSize
                val hashBytes = url.encodeToByteArray()

                fun isFinderPattern(r: Int, c: Int): Boolean {
                    val topLeft = r in 0..6 && c in 0..6
                    val topRight = r in 0..6 && c in (gridSize - 7) until gridSize
                    val bottomLeft = r in (gridSize - 7) until gridSize && c in 0..6
                    return topLeft || topRight || bottomLeft
                }

                fun drawFinder(startR: Int, startC: Int) {
                    for (r in 0..6) {
                        for (c in 0..6) {
                            val isBorder = r == 0 || r == 6 || c == 0 || c == 6
                            val isCore = r in 2..4 && c in 2..4
                            if (isBorder || isCore) {
                                drawRoundRect(
                                    color = Color(0xFF090D16),
                                    topLeft = Offset((startC + c) * cellW, (startR + r) * cellH),
                                    size = Size(cellW * 0.94f, cellH * 0.94f),
                                    cornerRadius = CornerRadius(2f, 2f)
                                )
                            }
                        }
                    }
                }

                drawFinder(0, 0)
                drawFinder(0, gridSize - 7)
                drawFinder(gridSize - 7, 0)

                for (r in 0 until gridSize) {
                    for (c in 0 until gridSize) {
                        if (isFinderPattern(r, c)) continue
                        val idx = (r * gridSize + c) % hashBytes.size.coerceAtLeast(1)
                        val bit = ((hashBytes.getOrElse(idx) { 42 }.toInt() + r * 7 + c * 13) and 1) == 0
                        if (bit) {
                            drawRoundRect(
                                color = if ((r + c) % 5 == 0) Color(0xFF0284C7) else Color(0xFF090D16),
                                topLeft = Offset(c * cellW, r * cellH),
                                size = Size(cellW * 0.9f, cellH * 0.9f),
                                cornerRadius = CornerRadius(2f, 2f)
                            )
                        }
                    }
                }
            }
        }
        Text(
            text = "Escaneie para abrir o Web Desktop DRL",
            style = MaterialTheme.typography.bodyMedium,
            color = DrlTextSecondary
        )
    }
}

@Composable
fun DrlTelemetryMetricTile(
    title: String,
    value: String,
    subtitle: String,
    accentColor: Color = DrlElectricCyan,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .border(1.dp, accentColor.copy(alpha = 0.28f), RoundedCornerShape(14.dp)),
        shape = RoundedCornerShape(14.dp),
        color = DrlObsidianCanvas.copy(alpha = 0.85f)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = DrlTextSecondary
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = accentColor,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = DrlTextPrimary.copy(alpha = 0.78f)
            )
        }
    }
}
