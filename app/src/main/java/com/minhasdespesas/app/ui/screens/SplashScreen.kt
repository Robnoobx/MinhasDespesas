package com.minhasdespesas.app.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.minhasdespesas.app.R

@Composable
fun SplashScreen(
    onFinished: () -> Unit
) {
    val progress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 2200, easing = FastOutSlowInEasing)
        )
        onFinished()
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = R.drawable.splash_screen_bg),
            contentDescription = "Minhas Despesas — Controle Financeiro Pessoal",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        val trackWidth = maxWidth * 0.63f
        val trackHeight = maxHeight * 0.015f
        val topOffset = maxHeight * 0.848f
        val shadowElevation = maxHeight * 0.01f

        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = topOffset)
                .width(trackWidth)
                .height(trackHeight)
                .clip(RoundedCornerShape(50))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(progress.value)
                    .shadow(
                        elevation = shadowElevation,
                        shape = RoundedCornerShape(50),
                        ambientColor = Color(0xFF00E676),
                        spotColor = Color(0xFF00E676)
                    )
                    .background(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color(0xFF00C853), Color(0xFF00E676))
                        ),
                        shape = RoundedCornerShape(50)
                    )
            )
        }
    }
}
