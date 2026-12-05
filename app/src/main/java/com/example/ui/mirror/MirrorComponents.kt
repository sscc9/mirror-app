package com.example.ui.mirror

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight

private val GlassSurfaceTint = Color.Black.copy(alpha = 0.05f)
private val GlassFallbackBg = Color(0xD9121214)
private val GlassFallbackBorder = Color.White.copy(alpha = 0.2f)
private val GridLineColor = Color.White.copy(alpha = 0.20f)
private val IconSelectedBg = Color.White.copy(alpha = 0.25f)
private val IconSelectedBorder = Color.White.copy(alpha = 0.4f)
private val IconUnselectedTint = Color.White.copy(alpha = 0.75f)
private val SliderTrackColor = Color.White.copy(alpha = 0.2f)

@Composable
fun LiquidGlassBox(
    backdrop: Backdrop?,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 32.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    if (backdrop != null) {
        Box(
            modifier = modifier
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { shape },
                    effects = {
                        vibrancy()
                        blur(6.dp.toPx())
                        lens(24.dp.toPx(), 48.dp.toPx(), depthEffect = true, chromaticAberration = true)
                    },
                    highlight = { Highlight.Default },
                    onDrawSurface = {
                        drawRect(GlassSurfaceTint)
                    }
                )
        ) {
            content()
        }
    } else {
        Box(
            modifier = modifier
                .shadow(16.dp, shape)
                .background(GlassFallbackBg, shape)
                .border(1.dp, GlassFallbackBorder, shape)
        ) {
            content()
        }
    }
}

@Composable
fun PermissionRequestScreen(
    onRequestPermission: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .testTag("permission_screen"),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(96.dp)
                .background(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(24.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Face,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(52.dp)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = stringResource(R.string.permission_required_title),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = stringResource(R.string.permission_required_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = Color.LightGray,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
        )

        Spacer(modifier = Modifier.height(36.dp))

        Button(
            onClick = onRequestPermission,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            shape = RoundedCornerShape(16.dp),
            contentPadding = PaddingValues(horizontal = 32.dp, vertical = 16.dp),
            modifier = Modifier
                .fillMaxWidth(0.8f)
                .height(56.dp)
                .testTag("grant_permission_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.VpnKey,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.grant_permission),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/**
 * Unified Vertical Slider HUD for Brightness and Zoom
 */
@Composable
fun VerticalSliderHUD(
    backdrop: Backdrop,
    icon: ImageVector,
    progress: Float,
    text: String
) {
    LiquidGlassBox(
        backdrop = backdrop,
        cornerRadius = 20.dp,
        modifier = Modifier
            .width(52.dp)
            .height(170.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )

            // Vertical progress bar capsule
            Box(
                modifier = Modifier
                    .width(8.dp)
                    .weight(1f)
                    .clip(CircleShape)
                    .background(SliderTrackColor)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(progress.coerceIn(0f, 1f))
                        .align(Alignment.BottomCenter)
                        .background(Color.White, CircleShape)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = text,
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun MirrorIconButton(
    icon: ImageVector,
    contentDescription: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    label: String,
    enabled: Boolean = true
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .graphicsLayer { alpha = if (enabled) 1.0f else 0.35f }
            .testTag("action_${label.lowercase()}")
    ) {
        IconButton(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier
                .size(44.dp)
                .background(
                    color = if (isSelected) IconSelectedBg else Color.Transparent,
                    shape = CircleShape
                )
                .border(
                    width = if (isSelected) 1.dp else 0.dp,
                    color = if (isSelected) IconSelectedBorder else Color.Transparent,
                    shape = CircleShape
                )
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (isSelected) Color.White else IconUnselectedTint,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            color = if (isSelected) Color.White else IconUnselectedTint,
            fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal
        )
    }
}

@Composable
fun CameraGridOverlay() {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val h1 = size.height / 3f
        val h2 = size.height * 2f / 3f
        val w1 = size.width / 3f
        val w2 = size.width * 2f / 3f
        val strokePx = 1.dp.toPx()

        drawLine(
            color = GridLineColor,
            start = Offset(0f, h1),
            end = Offset(size.width, h1),
            strokeWidth = strokePx
        )
        drawLine(
            color = GridLineColor,
            start = Offset(0f, h2),
            end = Offset(size.width, h2),
            strokeWidth = strokePx
        )
        drawLine(
            color = GridLineColor,
            start = Offset(w1, 0f),
            end = Offset(w1, size.height),
            strokeWidth = strokePx
        )
        drawLine(
            color = GridLineColor,
            start = Offset(w2, 0f),
            end = Offset(w2, size.height),
            strokeWidth = strokePx
        )
    }
}
