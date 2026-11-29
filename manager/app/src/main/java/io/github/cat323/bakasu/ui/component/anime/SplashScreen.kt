package io.github.cat323.bakasu.ui.component.anime

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.cat323.bakasu.R
import io.github.cat323.bakasu.ui.theme.ThemeController
import io.github.cat323.bakasu.ui.theme.blend

/** Startup screen: Baka-neko pops in over a soft sakura gradient. */
@Composable
fun SplashScreen() {
    val scheme = MaterialTheme.colorScheme
    val pop = remember { Animatable(0.4f) }
    LaunchedEffect(Unit) {
        pop.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        scheme.background,
                        scheme.primaryContainer.blend(scheme.background, 0.35f),
                        scheme.background,
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        if (ThemeController.petals) {
            SakuraPetals(
                color = scheme.primary.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxSize(),
                count = 18,
                seed = 23
            )
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.graphicsLayer {
                scaleX = pop.value
                scaleY = pop.value
                alpha = pop.value.coerceIn(0f, 1f)
            }
        ) {
            if (ThemeController.mascot) {
                BakaMascot(mood = MascotMood.HAPPY, modifier = Modifier.size(150.dp))
            } else {
                Icon(
                    painter = painterResource(R.drawable.ic_bakasu),
                    contentDescription = null,
                    tint = scheme.primary,
                    modifier = Modifier.size(120.dp)
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Black,
                color = scheme.primary
            )
            Text(
                text = stringResource(R.string.splash_loading),
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant
            )
        }
    }
}
