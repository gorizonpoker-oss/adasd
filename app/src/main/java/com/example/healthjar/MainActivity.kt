package com.example.healthjar

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.min

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                HealthJarApp()
            }
        }
    }
}

@Composable
fun HealthJarApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("health_jar", Context.MODE_PRIVATE) }
    val actions = remember {
        mutableStateListOf<String>().apply {
            val saved = prefs.getStringSet("actions", emptySet()).orEmpty()
            addAll(saved.sortedBy { it.substringBefore("|").toLongOrNull() ?: 0L }.map { it.substringAfter("|") })
        }
    }
    var input by remember { mutableStateOf("") }
    var lastAddedIndex by remember { mutableIntStateOf(-1) }
    val progress = min(actions.size, 10)

    fun save() {
        val encoded = actions.mapIndexed { index, value -> "${System.currentTimeMillis() + index}|$value" }.toSet()
        prefs.edit().putStringSet("actions", encoded).apply()
    }

    fun addAction() {
        val text = input.trim()
        if (text.isNotEmpty() && actions.size < 10) {
            actions.add(0, text)
            input = ""
            lastAddedIndex = progress
            save()
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color(0xFFFFF8EF)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Банка здоровья", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2F2A24))
            Text("Добавляй маленькие победы. 10 шариков — банка готова.", color = Color(0xFF6E6258))
            Spacer(Modifier.height(14.dp))

            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.82f)),
                shape = RoundedCornerShape(28.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    JarCanvas(ballCount = progress, lastAddedIndex = lastAddedIndex, isComplete = progress >= 10)
                    Spacer(Modifier.height(12.dp))
                    Text("$progress / 10 шариков", fontWeight = FontWeight.Bold, color = Color(0xFF2F2A24))
                    LinearProgressIndicator(
                        progress = { progress / 10f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .padding(top = 6.dp),
                        color = Color(0xFF68B984),
                        trackColor = Color(0xFFE8E0D8)
                    )
                    if (progress >= 10) {
                        Spacer(Modifier.height(8.dp))
                        Text("Готово! Банка заполнена и отправлена на полку 🏆", color = Color(0xFF2E7D32), fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    modifier = Modifier.weight(1f),
                    enabled = progress < 10,
                    label = { Text("Что сделал?") },
                    placeholder = { Text("Например: сделал зарядку") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { addAction() })
                )
                Spacer(Modifier.width(10.dp))
                Button(
                    onClick = { addAction() },
                    enabled = input.trim().isNotEmpty() && progress < 10,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF68B984))
                ) { Text("+ Шарик") }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Последние действия", fontWeight = FontWeight.Bold, color = Color(0xFF2F2A24))
                TextButton(onClick = {
                    actions.clear()
                    lastAddedIndex = -1
                    prefs.edit().clear().apply()
                }) { Text("Сброс") }
            }

            LazyColumn(modifier = Modifier.fillMaxWidth()) {
                items(actions) { action ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.72f)),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text("✓ $action", modifier = Modifier.padding(14.dp), color = Color(0xFF403A34))
                    }
                }
            }
        }
    }
}

@Composable
fun JarCanvas(ballCount: Int, lastAddedIndex: Int, isComplete: Boolean) {
    val fall = remember { Animatable(0f) }

    LaunchedEffect(ballCount) {
        fall.snapTo(0f)
        fall.animateTo(
            1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessLow
            )
        )
    }

    Box(contentAlignment = Alignment.BottomCenter) {
        Canvas(modifier = Modifier.size(width = 260.dp, height = 360.dp)) {
            val w = size.width
            val h = size.height
            val jarTop = h * 0.16f
            val jarBottom = h * 0.88f
            val jarLeft = w * 0.18f
            val jarRight = w * 0.82f
            val neckLeft = w * 0.34f
            val neckRight = w * 0.66f
            val shelfY = h * 0.92f

            drawRoundRect(
                color = Color(0xFFB58D64),
                topLeft = Offset(w * 0.05f, shelfY),
                size = Size(w * 0.9f, h * 0.035f)
            )

            val jarPath = Path().apply {
                moveTo(neckLeft, jarTop)
                lineTo(neckRight, jarTop)
                cubicTo(jarRight, jarTop + 20f, jarRight, jarBottom - 30f, jarRight - 10f, jarBottom)
                quadraticBezierTo(w * 0.5f, jarBottom + 22f, jarLeft + 10f, jarBottom)
                cubicTo(jarLeft, jarBottom - 30f, jarLeft, jarTop + 20f, neckLeft, jarTop)
                close()
            }

            drawPath(jarPath, color = Color(0xFFBFEFFF).copy(alpha = 0.20f))
            drawPath(jarPath, color = Color(0xFF7EC8E3).copy(alpha = 0.62f), style = Stroke(width = 6f))
            drawLine(Color.White.copy(alpha = 0.75f), Offset(jarLeft + 28f, jarTop + 45f), Offset(jarLeft + 46f, jarBottom - 55f), strokeWidth = 7f)
            drawRoundRect(Color(0xFF9AC7D8).copy(alpha = 0.35f), Offset(neckLeft - 8f, jarTop - 18f), Size(neckRight - neckLeft + 16f, 20f))

            val ballRadius = w * 0.075f
            val positions = listOf(
                Offset(w * 0.36f, jarBottom - ballRadius), Offset(w * 0.50f, jarBottom - ballRadius), Offset(w * 0.64f, jarBottom - ballRadius),
                Offset(w * 0.43f, jarBottom - ballRadius * 2.75f), Offset(w * 0.57f, jarBottom - ballRadius * 2.75f),
                Offset(w * 0.36f, jarBottom - ballRadius * 4.45f), Offset(w * 0.50f, jarBottom - ballRadius * 4.45f), Offset(w * 0.64f, jarBottom - ballRadius * 4.45f),
                Offset(w * 0.43f, jarBottom - ballRadius * 6.1f), Offset(w * 0.57f, jarBottom - ballRadius * 6.1f)
            )
            val colors = listOf(
                Color(0xFFFF7A7A), Color(0xFFFFC857), Color(0xFF6EC6FF), Color(0xFF8FD694), Color(0xFFB388FF),
                Color(0xFFFF9F68), Color(0xFF4DD0E1), Color(0xFFFF80AB), Color(0xFFA5D6A7), Color(0xFFFFE082)
            )

            repeat(ballCount) { index ->
                val target = positions[index]
                val startY = jarTop - ballRadius * 2
                val y = if (index == lastAddedIndex) startY + (target.y - startY) * fall.value else target.y
                val wobble = if (index == lastAddedIndex) (1f - fall.value) * 22f else 0f
                val center = Offset(target.x + wobble, y)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.95f), colors[index], colors[index].copy(alpha = 0.75f)),
                        center = center + Offset(-ballRadius / 3, -ballRadius / 3),
                        radius = ballRadius * 1.35f
                    ),
                    radius = ballRadius,
                    center = center
                )
                drawCircle(Color.White.copy(alpha = 0.65f), radius = ballRadius * 0.25f, center = center + Offset(-ballRadius * 0.35f, -ballRadius * 0.35f))
            }

            if (isComplete) {
                drawArc(
                    brush = Brush.linearGradient(listOf(Color(0xFFFFD54F), Color(0xFFFFA000))),
                    startAngle = 200f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = Offset(w * 0.25f, h * 0.03f),
                    size = Size(w * 0.5f, h * 0.18f),
                    style = Stroke(width = 8f)
                )
                drawCircle(Color(0xFFFFD54F), radius = 12f, center = Offset(w * 0.5f, h * 0.03f))
            }
        }
    }
}
