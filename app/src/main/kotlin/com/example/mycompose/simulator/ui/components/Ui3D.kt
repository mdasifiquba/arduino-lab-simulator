package com.example.mycompose.simulator.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mycompose.simulator.ui.theme.ArduinoTeal
import com.example.mycompose.simulator.ui.theme.CardBorder
import com.example.mycompose.simulator.ui.theme.LabBgBottom
import com.example.mycompose.simulator.ui.theme.LabBgMid
import com.example.mycompose.simulator.ui.theme.LabBgTop
import com.example.mycompose.simulator.ui.theme.LabCardBottom
import com.example.mycompose.simulator.ui.theme.LabCardSocket
import com.example.mycompose.simulator.ui.theme.LabCardTop
import com.example.mycompose.simulator.ui.theme.LabHeaderBottom
import com.example.mycompose.simulator.ui.theme.LabHeaderTop
import com.example.mycompose.simulator.ui.theme.LabLipShadow
import com.example.mycompose.simulator.ui.theme.NeonCyan
import com.example.mycompose.simulator.ui.theme.TextPrimary

/**
 * Full-screen deep cosmic hardware gradient backdrop with subtle top ambient light.
 */
@Composable
fun Lab3DBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(LabBgTop, LabBgMid, LabBgBottom)
                )
            )
    ) {
        // Subtle radial ambient light glow behind upper header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            NeonCyan.copy(alpha = 0.14f),
                            ArduinoTeal.copy(alpha = 0.05f),
                            Color.Transparent
                        )
                    )
                )
        )
        content()
    }
}

/**
 * Raised 3D beveled card with bottom physical lip, top-lit metallic gradient, and specular edge.
 */
@Composable
fun Card3D(
    modifier: Modifier = Modifier,
    accentColor: Color = NeonCyan,
    cornerRadius: Dp = 16.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val baseModifier = modifier
        .shadow(elevation = 8.dp, shape = shape, ambientColor = LabLipShadow, spotColor = accentColor.copy(alpha = 0.35f))
        .clip(shape)
        .background(LabLipShadow)
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)

    Box(modifier = baseModifier) {
        // Physical 3D bottom extrusion lip (3.dp visible thickness at bottom)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 3.dp)
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(LabCardTop, LabCardBottom)
                    )
                )
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            accentColor.copy(alpha = 0.09f),
                            Color.Transparent,
                            Color.Transparent
                        )
                    )
                )
        ) {
            Surface(
                color = Color.Transparent,
                shape = shape,
                border = BorderStroke(
                    width = 1.1.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            accentColor.copy(alpha = 0.55f),
                            CardBorder.copy(alpha = 0.85f),
                            LabLipShadow
                        )
                    )
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                content()
            }
        }
    }
}

/**
 * Recessed 3D hardware socket / display pedestal for component thumbnails.
 */
@Composable
fun Pedestal3D(
    size: Dp = 62.dp,
    accentColor: Color = NeonCyan,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(12.dp)
    Surface(
        shape = shape,
        color = LabCardSocket,
        border = BorderStroke(
            1.dp,
            Brush.verticalGradient(
                colors = listOf(Color(0xFF060A14), accentColor.copy(alpha = 0.42f))
            )
        ),
        modifier = Modifier.size(size)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(accentColor.copy(alpha = 0.16f), Color.Transparent)
                    )
                )
        ) {
            content()
        }
    }
}

/**
 * Glowing 3D Gradient Top Bar with neon accent separator.
 */
@Composable
fun TopHeader3D(
    title: String,
    subtitle: String? = null,
    accentColor: Color = NeonCyan,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(LabHeaderTop, LabHeaderBottom)
                )
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leading != null) {
                leading()
                Spacer(modifier = Modifier.width(6.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = TextPrimary,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        color = accentColor.copy(alpha = 0.88f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            if (trailing != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    content = trailing
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            accentColor.copy(alpha = 0.75f),
                            ArduinoTeal.copy(alpha = 0.75f),
                            Color.Transparent
                        )
                    )
                )
        )
    }
}

/**
 * Tactile 3D extruded push-button with top highlight and dark base bevel.
 */
@Composable
fun PillButton3D(
    text: String,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconType: AppIconType? = null
) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .shadow(elevation = 6.dp, shape = shape, spotColor = accentColor)
            .clip(shape)
            .background(
                Color(
                    red = (accentColor.red * 0.55f).coerceIn(0f, 1f),
                    green = (accentColor.green * 0.55f).coerceIn(0f, 1f),
                    blue = (accentColor.blue * 0.55f).coerceIn(0f, 1f)
                )
            )
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 3.dp)
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(
                                red = (accentColor.red * 1.12f).coerceIn(0f, 1f),
                                green = (accentColor.green * 1.12f).coerceIn(0f, 1f),
                                blue = (accentColor.blue * 1.12f).coerceIn(0f, 1f)
                            ),
                            accentColor
                        )
                    )
                )
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (iconType != null) {
                AppIcon(iconType, tint = Color.White, size = 16.dp)
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = text,
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
