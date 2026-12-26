package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.AppCornerRadius
import com.example.ui.theme.AppCornerShape
import com.example.ui.theme.BlueprintLine
import com.example.ui.theme.BlueprintRoseNode
import com.example.ui.theme.BucketGreen
import com.example.ui.theme.BucketRed
import com.example.ui.theme.OliveBronze
import com.example.ui.theme.OliveBronzeDeep
import com.example.ui.theme.OliveUmberDark
import com.example.ui.theme.PeachChampagne
import com.example.ui.theme.PureBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfaceFillMedium
import com.example.ui.theme.TextOnOliveSecondary
import com.example.ui.theme.TextSectionTitle

@Composable
fun OliveAmbientBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_hero_notebook) else null
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(OliveUmberDark)
    ) {
        AsyncImage(
            model = R.drawable.img_hero_notebook,
            contentDescription = null,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .blur(radius = 28.dp, edgeTreatment = BlurredEdgeTreatment.Rectangle)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to OliveBronze.copy(alpha = 0.78f),
                            0.45f to OliveBronzeDeep.copy(alpha = 0.86f),
                            1.0f to OliveUmberDark.copy(alpha = 0.96f)
                        )
                    )
                )
        )
        content()
    }
}

@Composable
fun GlassSurfaceCard(
    modifier: Modifier = Modifier,
    cornerRadius: Int = 24,
    fillColor: Color = SurfaceElevated.copy(alpha = 0.90f),
    borderColor: Color = Color.Transparent,
    elevation: Dp = 10.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(AppCornerRadius)
    Surface(
        modifier = modifier.shadow(
            elevation = elevation,
            shape = shape,
            ambientColor = PureBlack.copy(alpha = 0.45f),
            spotColor = PureBlack.copy(alpha = 0.55f)
        ),
        shape = shape,
        color = fillColor,
        content = { Box(content = content) }
    )
}

@Composable
fun GlassPillToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    lightTrack: Boolean = false
) {
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 480f),
        label = "thumb"
    )
    val trackColor by animateColorAsState(
        targetValue = when {
            checked -> PeachChampagne.copy(alpha = 0.30f)
            lightTrack -> PureWhite.copy(alpha = 0.16f)
            else -> SurfaceFillMedium
        },
        label = "track"
    )
    val thumbColor by animateColorAsState(
        targetValue = if (checked) PeachChampagne else PureWhite.copy(alpha = 0.55f),
        label = "thumbColor"
    )

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clickable { onCheckedChange(!checked) },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(52.dp)
                .height(30.dp)
                .clip(RoundedCornerShape(AppCornerRadius))
                .background(trackColor)
                .padding(3.dp)
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(24.dp)
                    .shadow(4.dp, CircleShape, ambientColor = PureBlack.copy(alpha = 0.35f))
                    .clip(CircleShape)
                    .background(thumbColor)
            )
        }
    }
}

@Composable
fun RulerSliderBar(
    progress: Float,
    onProgressChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var widthPx by remember { mutableFloatStateOf(1f) }
    val clamped = progress.coerceIn(0.05f, 1f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(36.dp)
            .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(Unit) {
                detectTapGestures { offset -> onProgressChange((offset.x / widthPx).coerceIn(0.05f, 1f)) }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    onProgressChange((change.position.x / widthPx).coerceIn(0.05f, 1f))
                }
            }
            .testTag("ruler_slider_bar"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(20.dp)
        ) {
            val w = size.width
            val cy = size.height / 2f
            val trackH = 6.dp.toPx()
            val padX = 8.dp.toPx()
            val usableW = (w - padX * 2f).coerceAtLeast(1f)

            drawRoundRect(
                color = PureWhite.copy(alpha = 0.12f),
                topLeft = Offset(padX, cy - trackH / 2f),
                size = Size(usableW, trackH),
                cornerRadius = CornerRadius(trackH / 2f, trackH / 2f)
            )

            val fillW = (usableW * clamped).coerceAtLeast(trackH)
            drawRoundRect(
                color = PeachChampagne.copy(alpha = 0.85f),
                topLeft = Offset(padX, cy - trackH / 2f),
                size = Size(fillW, trackH),
                cornerRadius = CornerRadius(trackH / 2f, trackH / 2f)
            )

            val dotPositions = listOf(0.25f, 0.55f, 0.85f)
            val dotColors = listOf(BucketRed, PeachChampagne, BucketGreen)
            dotPositions.forEachIndexed { idx, frac ->
                val dx = padX + usableW * frac
                drawCircle(
                    color = dotColors[idx].copy(alpha = if (clamped >= frac) 1f else 0.42f),
                    radius = 3.dp.toPx(),
                    center = Offset(dx, cy)
                )
            }

            val thumbX = (padX + usableW * clamped).coerceIn(padX, w - padX)
            drawCircle(PureBlack.copy(alpha = 0.4f), 9.dp.toPx(), Offset(thumbX, cy + 1.dp.toPx()))
            drawCircle(PureWhite, 7.dp.toPx(), Offset(thumbX, cy))
        }
    }
}

@Composable
fun ConceptBlueprintMap(
    redCount: Int,
    yellowCount: Int,
    greenCount: Int,
    needsReviewCount: Int,
    onTapZone: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassSurfaceCard(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onTapZone() }
            .testTag("blueprint_map_card"),
        fillColor = SurfaceElevated.copy(alpha = 0.90f),
        elevation = 10.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Sơ đồ 3 Rổ & 3 Cầu", style = MaterialTheme.typography.titleMedium, color = TextSectionTitle)
                Text("Mở phiên ›", style = MaterialTheme.typography.labelMedium, color = PeachChampagne)
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val thin = Stroke(1.4.dp.toPx())
                    val thick = Stroke(2.2.dp.toPx())

                    drawRect(BlueprintLine.copy(alpha = 0.4f), Offset(w * 0.08f, h * 0.08f), Size(w * 0.84f, h * 0.82f), style = thin)
                    drawRect(BlueprintLine, Offset(w * 0.08f, h * 0.20f), Size(w * 0.30f, h * 0.60f), style = thick)
                    drawRect(BlueprintLine, Offset(w * 0.62f, h * 0.06f), Size(w * 0.26f, h * 0.56f), style = thick)
                    drawRect(BlueprintLine, Offset(w * 0.40f, h * 0.56f), Size(w * 0.26f, h * 0.36f), style = thick)
                    drawLine(BlueprintLine.copy(alpha = 0.65f), Offset(w * 0.38f, h * 0.42f), Offset(w * 0.62f, h * 0.42f), 1.4.dp.toPx())
                    drawLine(BlueprintLine.copy(alpha = 0.65f), Offset(w * 0.53f, h * 0.42f), Offset(w * 0.53f, h * 0.56f), 1.4.dp.toPx())

                    fun drawGlowNode(center: Offset, glow: Color) {
                        drawCircle(
                            Brush.radialGradient(listOf(glow.copy(alpha = 0.48f), Color.Transparent), center, 24.dp.toPx()),
                            24.dp.toPx(),
                            center
                        )
                        drawCircle(PureWhite.copy(alpha = 0.28f), 9.dp.toPx(), center)
                        drawCircle(glow, 5.dp.toPx(), center)
                    }

                    drawGlowNode(Offset(w * 0.23f, h * 0.50f), BucketRed)
                    drawGlowNode(Offset(w * 0.75f, h * 0.30f), BucketGreen)
                    drawGlowNode(Offset(w * 0.53f, h * 0.74f), BlueprintRoseNode)
                }

                Text(
                    "Đỏ: $redCount",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextOnOliveSecondary,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.align(Alignment.BottomStart).padding(start = 18.dp, bottom = 6.dp)
                )
                Text(
                    "Xanh: $greenCount",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextOnOliveSecondary,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.align(Alignment.TopEnd).padding(end = 26.dp, top = 8.dp)
                )
                Text(
                    if (needsReviewCount > 0) "Vàng: $yellowCount • Xem: $needsReviewCount" else "Vàng: $yellowCount",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextOnOliveSecondary,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 2.dp)
                )
            }
        }
    }
}
