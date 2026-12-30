package com.example.mycompose.simulator.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mycompose.simulator.ui.components.ArduinoLabLogo
import com.example.mycompose.simulator.ui.components.Lab3DBackground
import com.example.mycompose.simulator.ui.theme.LocalLabPalette
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val p = LocalLabPalette.current
    LaunchedEffect(Unit) {
        delay(1000L)
        onFinished()
    }

    Lab3DBackground(
        modifier = Modifier.clickable { onFinished() }
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(230.dp)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    p.accentCyan.copy(alpha = 0.25f),
                                    p.accentTeal.copy(alpha = 0.14f),
                                    Color.Transparent
                                )
                            ),
                            shape = CircleShape
                        )
                )
                Surface(
                    shape = CircleShape,
                    color = p.cardTop,
                    border = BorderStroke(1.5.dp, p.accentCyan.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .size(200.dp)
                        .shadow(16.dp, CircleShape, spotColor = p.accentCyan)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        ArduinoLabLogo(size = 170.dp)
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "Arduino Lab 3D",
                color = p.textPrimary,
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = p.cardTop,
                border = BorderStroke(1.dp, p.accentTeal.copy(alpha = 0.55f))
            ) {
                Text(
                    text = "Circuits  •  IDE  •  ESP32  •  3D Arena",
                    color = p.accentTeal,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Offline Native Hardware Studio",
                color = p.textSecondary,
                fontSize = 12.sp
            )
        }
    }
}
