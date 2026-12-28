package com.dynox.crashreport.ui.screens

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dynox.crashreport.R
import com.dynox.crashreport.domain.CollisionSketchState
import com.dynox.crashreport.domain.RoadPreset
import com.dynox.crashreport.domain.SketchCar
import com.dynox.crashreport.domain.SketchPoint
import com.dynox.crashreport.ui.components.CrashReportTestTags
import kotlin.math.hypot

private enum class SketchTool { MOVE_CARS, DRAW_ARROW }
private enum class DragTarget { NONE, CAR_A, CAR_B }

@Composable
fun SketchScreen(
    sketch: CollisionSketchState,
    isPolish: Boolean,
    onSketchChange: (CollisionSketchState) -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentSketch by rememberUpdatedState(sketch)
    var tool by remember { mutableStateOf(SketchTool.MOVE_CARS) }
    var dragTarget by remember { mutableStateOf(DragTarget.NONE) }
    val activeStroke = remember { mutableStateListOf<SketchPoint>() }

    val carAColor = Color(0xFFDC2626)
    val carBColor = Color(0xFF047857)
    val roadBg = Color(0xFF28343B)
    val canvasBg = Color(0xFF141C20)
    val dashColor = Color(0xFFCBD5E1)
    val labelPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = 30f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .testTag(CrashReportTestTags.SKETCH_LIST),
        contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "header") {
            Column {
                Text(
                    text = stringResource(R.string.sketch_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = stringResource(R.string.sketch_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item(key = "roads") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(RoadPreset.entries, key = { it.name }) { road ->
                    FilterChip(
                        selected = sketch.road == road,
                        onClick = { onSketchChange(sketch.copy(road = road)) },
                        label = { Text(if (isPolish) road.labelPl else road.labelEn) },
                        modifier = Modifier.testTag("road_${road.name}"),
                    )
                }
            }
        }

        item(key = "tools") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = tool == SketchTool.MOVE_CARS,
                    onClick = { tool = SketchTool.MOVE_CARS },
                    leadingIcon = {
                        Icon(Icons.Rounded.OpenWith, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = { Text(stringResource(R.string.sketch_mode_move)) },
                    modifier = Modifier.weight(1f),
                )
                FilterChip(
                    selected = tool == SketchTool.DRAW_ARROW,
                    onClick = { tool = SketchTool.DRAW_ARROW },
                    leadingIcon = {
                        Icon(Icons.Rounded.Draw, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = { Text(stringResource(R.string.sketch_mode_draw)) },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        item(key = "canvas") {
            Surface(
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outlineVariant),
                color = canvasBg,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.32f)
                    .testTag(CrashReportTestTags.SKETCH_CANVAS),
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(tool) {
                            detectDragGestures(
                                onDragStart = { start ->
                                    val nx = (start.x / size.width).coerceIn(0f, 1f)
                                    val ny = (start.y / size.height).coerceIn(0f, 1f)
                                    if (tool == SketchTool.DRAW_ARROW) {
                                        activeStroke.clear()
                                        activeStroke.add(SketchPoint(nx, ny))
                                    } else {
                                        val s = currentSketch
                                        val dA = hypot(nx - s.carA.x, ny - s.carA.y)
                                        val dB = hypot(nx - s.carB.x, ny - s.carB.y)
                                        dragTarget = when {
                                            dA <= 0.16f && dA <= dB -> DragTarget.CAR_A
                                            dB <= 0.16f -> DragTarget.CAR_B
                                            else -> DragTarget.NONE
                                        }
                                    }
                                },
                                onDragEnd = {
                                    if (tool == SketchTool.DRAW_ARROW && activeStroke.size >= 2) {
                                        val copy = activeStroke.toList()
                                        activeStroke.clear()
                                        onSketchChange(
                                            currentSketch.copy(strokes = currentSketch.strokes + listOf(copy)),
                                        )
                                    } else {
                                        activeStroke.clear()
                                    }
                                    dragTarget = DragTarget.NONE
                                },
                                onDragCancel = {
                                    activeStroke.clear()
                                    dragTarget = DragTarget.NONE
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    val nx = (change.position.x / size.width).coerceIn(0.06f, 0.94f)
                                    val ny = (change.position.y / size.height).coerceIn(0.08f, 0.92f)
                                    if (tool == SketchTool.DRAW_ARROW) {
                                        activeStroke.add(SketchPoint(nx, ny))
                                    } else {
                                        val s = currentSketch
                                        when (dragTarget) {
                                            DragTarget.CAR_A -> onSketchChange(s.copy(carA = s.carA.copy(x = nx, y = ny)))
                                            DragTarget.CAR_B -> onSketchChange(s.copy(carB = s.carB.copy(x = nx, y = ny)))
                                            DragTarget.NONE -> Unit
                                        }
                                    }
                                },
                            )
                        },
                ) {
                    val w = size.width
                    val h = size.height
                    val cx = w * 0.5f
                    val cy = h * 0.5f
                    val dash = PathEffect.dashPathEffect(floatArrayOf(24f, 18f), 0f)

                    when (sketch.road) {
                        RoadPreset.STRAIGHT -> {
                            drawRect(roadBg, topLeft = Offset(0f, cy - h * 0.24f), size = Size(w, h * 0.48f))
                            drawLine(dashColor, Offset(0f, cy), Offset(w, cy), strokeWidth = 4f, pathEffect = dash)
                        }
                        RoadPreset.CROSSROADS -> {
                            drawRect(roadBg, topLeft = Offset(0f, cy - h * 0.22f), size = Size(w, h * 0.44f))
                            drawRect(roadBg, topLeft = Offset(cx - w * 0.16f, 0f), size = Size(w * 0.32f, h))
                            drawLine(dashColor, Offset(0f, cy), Offset(w, cy), strokeWidth = 4f, pathEffect = dash)
                            drawLine(dashColor, Offset(cx, 0f), Offset(cx, h), strokeWidth = 4f, pathEffect = dash)
                        }
                        RoadPreset.ROUNDABOUT -> {
                            val outer = minOf(w, h) * 0.42f
                            val inner = minOf(w, h) * 0.18f
                            drawCircle(roadBg, radius = outer, center = Offset(cx, cy))
                            drawRect(roadBg, topLeft = Offset(0f, cy - h * 0.14f), size = Size(w, h * 0.28f))
                            drawCircle(canvasBg, radius = inner, center = Offset(cx, cy))
                            drawCircle(dashColor, radius = inner, center = Offset(cx, cy), style = Stroke(width = 3f))
                        }
                        RoadPreset.PARKING -> {
                            drawRect(roadBg, topLeft = Offset(0f, 16f), size = Size(w, h - 32f))
                            for (i in 1..4) {
                                val x = (w / 5f) * i
                                drawLine(dashColor, Offset(x, 16f), Offset(x, cy - 42f), strokeWidth = 3f)
                                drawLine(dashColor, Offset(x, cy + 42f), Offset(x, h - 16f), strokeWidth = 3f)
                            }
                        }
                    }

                    // Existing & active arrow strokes
                    val allStrokes = if (activeStroke.size >= 2) sketch.strokes + listOf(activeStroke) else sketch.strokes
                    allStrokes.forEach { stroke ->
                        if (stroke.size < 2) return@forEach
                        val p = Path().apply {
                            moveTo(stroke[0].x * w, stroke[0].y * h)
                            for (i in 1 until stroke.size) {
                                lineTo(stroke[i].x * w, stroke[i].y * h)
                            }
                        }
                        drawPath(
                            path = p,
                            color = Color(0xFFF87171),
                            style = Stroke(width = 7f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                        )
                    }

                    drawCanvasCar(sketch.carA, "A", carAColor, labelPaint)
                    drawCanvasCar(sketch.carB, "B", carBColor, labelPaint)
                }
            }
        }

        item(key = "controls") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onSketchChange(sketch.copy(carA = sketch.carA.copy(angleDeg = (sketch.carA.angleDeg + 30f) % 360f))) },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f).testTag(CrashReportTestTags.SKETCH_ROTATE_A),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.RotateRight, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.sketch_rotate_a), maxLines = 1)
                }
                OutlinedButton(
                    onClick = { onSketchChange(sketch.copy(carB = sketch.carB.copy(angleDeg = (sketch.carB.angleDeg + 30f) % 360f))) },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f).testTag(CrashReportTestTags.SKETCH_ROTATE_B),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.RotateRight, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.sketch_rotate_b), maxLines = 1)
                }
            }
        }

        item(key = "undo_reset") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        if (sketch.strokes.isNotEmpty()) {
                            onSketchChange(sketch.copy(strokes = sketch.strokes.dropLast(1)))
                        }
                    },
                    enabled = sketch.strokes.isNotEmpty(),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).testTag(CrashReportTestTags.SKETCH_UNDO_BTN),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.sketch_undo))
                }
                OutlinedButton(
                    onClick = { onSketchChange(CollisionSketchState(road = sketch.road)) },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).testTag(CrashReportTestTags.SKETCH_RESET_BTN),
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.sketch_reset))
                }
            }
        }

        item(key = "legend") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp), horizontalAlignment = Alignment.Start) {
                Text(
                    text = stringResource(R.string.sketch_legend),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = stringResource(R.string.sketch_embedded_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCanvasCar(
    car: SketchCar,
    label: String,
    color: Color,
    labelPaint: Paint,
) {
    val px = car.x * size.width
    val py = car.y * size.height
    val cw = 112f
    val ch = 62f
    rotate(degrees = car.angleDeg, pivot = Offset(px, py)) {
        drawRoundRect(
            color = color,
            topLeft = Offset(px - cw * 0.5f, py - ch * 0.5f),
            size = Size(cw, ch),
            cornerRadius = CornerRadius(14f, 14f),
        )
        drawRoundRect(
            color = Color.White.copy(alpha = 0.25f),
            topLeft = Offset(px + cw * 0.1f, py - ch * 0.36f),
            size = Size(cw * 0.22f, ch * 0.72f),
            cornerRadius = CornerRadius(6f, 6f),
        )
        val ty = py - (labelPaint.descent() + labelPaint.ascent()) * 0.5f
        drawContext.canvas.nativeCanvas.drawText(label, px - 8f, ty, labelPaint)
    }
}
