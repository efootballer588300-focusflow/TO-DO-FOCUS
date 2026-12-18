package com.example.focusflow

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*

data class ClockTheme(
    val name: String,
    val background: Color,
    val digits: Color,
    val accent: Color
)

val focusThemes = listOf(
    ClockTheme("OLED White", Color(0xFF000000), Color(0xFFFFFFFF), Color(0xFF4FC3F7)),
    ClockTheme("Amber Desk", Color(0xFF0D0A00), Color(0xFFFFB300), Color(0xFFFFD54F)),
    ClockTheme("Emerald Focus", Color(0xFF00140A), Color(0xFF00E676), Color(0xFF69F0AE)),
    ClockTheme("Neon Rose", Color(0xFF14000A), Color(0xFFFF4081), Color(0xFFFF80AB)),
    ClockTheme("Midnight Cyan", Color(0xFF040D1A), Color(0xFF40C4FF), Color(0xFF80D8FF)),
    ClockTheme("Clean Light", Color(0xFFF5F5F5), Color(0xFF121212), Color(0xFF3F51B5))
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Keep screen awake like a desk clock
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        // Hide status & navigation bars for full-screen Giant Clock look
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }

        setContent {
            FocusFlowApp()
        }
    }
}

@Composable
fun FocusFlowApp() {
    var themeIndex by remember { mutableIntStateOf(0) }
    var autoCycleColor by remember { mutableStateOf(false) }
    var showControls by remember { mutableStateOf(true) }
    var isTimerMode by remember { mutableStateOf(false) }
    var showSeconds by remember { mutableStateOf(true) }

    // Live clock state
    var currentTime by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) {
        while (true) {
            currentTime = Date()
            delay(1000L)
        }
    }

    // Optional automatic color cycling every 30 seconds
    LaunchedEffect(autoCycleColor) {
        while (autoCycleColor) {
            delay(30_000L)
            themeIndex = (themeIndex + 1) % focusThemes.size
        }
    }

    // Focus timer state (25 minutes default)
    var totalSecondsLeft by remember { mutableIntStateOf(25 * 60) }
    var isTimerRunning by remember { mutableStateOf(false) }
    LaunchedEffect(isTimerRunning, totalSecondsLeft) {
        if (isTimerRunning && totalSecondsLeft > 0) {
            delay(1000L)
            totalSecondsLeft -= 1
        } else if (totalSecondsLeft == 0) {
            isTimerRunning = false
        }
    }

    val activeTheme = focusThemes[themeIndex]
    val bgColor by animateColorAsState(activeTheme.background, tween(700), label = "bg")
    val digitColor by animateColorAsState(activeTheme.digits, tween(700), label = "digits")
    val accentColor by animateColorAsState(activeTheme.accent, tween(700), label = "accent")

    val timeFormat = remember(showSeconds) {
        SimpleDateFormat(if (showSeconds) "HH:mm:ss" else "HH:mm", Locale.getDefault())
    }
    val dateFormat = remember { SimpleDateFormat("EEE, dd MMM", Locale.getDefault()) }

    val displayText = if (isTimerMode) {
        val mins = totalSecondsLeft / 60
        val secs = totalSecondsLeft % 60
        String.format(Locale.getDefault(), "%02d:%02d", mins, secs)
    } else {
        timeFormat.format(currentTime)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .clickable { showControls = !showControls }
            .padding(horizontal = 16.dp, vertical = 20.dp)
    ) {
        // Dynamically scale font size so digits fill width nicely in portrait & landscape
        val charCount = displayText.length.coerceAtLeast(5)
        val giantFontSize = (maxWidth.value / (charCount * 0.56f)).sp

        // Top info (Date or Focus label)
        if (showControls || !isTimerMode) {
            Text(
                text = if (isTimerMode) "FOCUS SESSION" else dateFormat.format(currentTime).uppercase(),
                color = digitColor.copy(alpha = 0.65f),
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 2.sp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 12.dp)
            )
        }

        // Giant Clock / Timer Display
        Text(
            text = displayText,
            color = digitColor,
            fontSize = giantFontSize,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.align(Alignment.Center)
        )

        // Bottom controls (tap anywhere on screen to hide/show)
        if (showControls) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        color = digitColor.copy(alpha = 0.08f),
                        shape = RoundedCornerShape(20.dp)
                    )
                    .padding(14.dp)
            ) {
                // Color swatch picker row
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    focusThemes.forEachIndexed { index, theme ->
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(theme.digits)
                                .border(
                                    width = if (index == themeIndex) 3.dp else 1.dp,
                                    color = if (index == themeIndex) accentColor else Color.Gray,
                                    shape = CircleShape
                                )
                                .clickable { themeIndex = index }
                        )
                    }
                }

                // Mode & utility buttons
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { isTimerMode = !isTimerMode },
                        colors = ButtonDefaults.buttonColors(containerColor = accentColor)
                    ) {
                        Text(if (isTimerMode) "Clock Mode" else "Focus Timer", color = Color.Black)
                    }

                    if (isTimerMode) {
                        OutlinedButton(onClick = { isTimerRunning = !isTimerRunning }) {
                            Text(if (isTimerRunning) "Pause" else "Start", color = digitColor)
                        }
                        OutlinedButton(onClick = {
                            isTimerRunning = false
                            totalSecondsLeft = 25 * 60
                        }) {
                            Text("Reset", color = digitColor)
                        }
                    } else {
                        OutlinedButton(onClick = { showSeconds = !showSeconds }) {
                            Text(if (showSeconds) "Hide Sec" else "Show Sec", color = digitColor)
                        }
                    }

                    OutlinedButton(onClick = { autoCycleColor = !autoCycleColor }) {
                        Text(
                            text = if (autoCycleColor) "Auto Color: ON" else "Auto Color: OFF",
                            color = if (autoCycleColor) accentColor else digitColor
                        )
                    }
                }
            }
        }
    }
}
