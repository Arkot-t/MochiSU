package io.github.cat323.bakasu.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.cat323.bakasu.R
import io.github.cat323.bakasu.ui.component.anime.BakaMascot
import io.github.cat323.bakasu.ui.component.anime.MascotMood
import io.github.cat323.bakasu.ui.component.anime.pressClickable
import io.github.cat323.bakasu.ui.util.getSuSFS
import io.github.cat323.bakasu.ui.util.getSuSFSVersion
import io.github.cat323.bakasu.ui.util.getSusfsAutoLoadEnabled
import io.github.cat323.bakasu.ui.util.isSusfsGuardLkmLoaded
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** What the app can tell about SuSFS on this phone. All fields come from `ksud susfs ...` and need root. */
data class SusfsStatus(
    val supported: Boolean,
    val version: String,
    val guardLoaded: Boolean,
    val autoLoad: Boolean,
)

/** Home card of the SuSFS edition (Kitsune): reads the status itself and links to the SuSFS settings. */
@Composable
fun SusfsCard(onOpenSettings: () -> Unit, modifier: Modifier = Modifier) {
    val status by produceState<SusfsStatus?>(initialValue = null) {
        value = withContext(Dispatchers.IO) {
            SusfsStatus(
                supported = runCatching { getSuSFS().trim() == "Supported" }.getOrDefault(false),
                version = runCatching { getSuSFSVersion().trim() }.getOrDefault(""),
                guardLoaded = runCatching { isSusfsGuardLkmLoaded() }.getOrDefault(false),
                autoLoad = runCatching { getSusfsAutoLoadEnabled() }.getOrDefault(false),
            )
        }
    }
    SusfsCardContent(status = status, onOpenSettings = onOpenSettings, modifier = modifier)
}

/** Stateless part, so it can be drawn with any status. */
@Composable
fun SusfsCardContent(status: SusfsStatus?, onOpenSettings: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .pressClickable(onOpenSettings)
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            BakaMascot(
                mood = if (status?.supported == true) MascotMood.HAPPY else MascotMood.SLEEPY,
                edition = "kitsune",
                animate = false,
                modifier = Modifier.size(56.dp),
            )
            Spacer(Modifier.width(14.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.susfs_card_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                when {
                    status == null -> Text(
                        text = stringResource(R.string.susfs_card_checking),
                        style = MaterialTheme.typography.bodySmall,
                    )

                    !status.supported -> StatusLine(
                        Icons.Filled.RemoveCircleOutline,
                        stringResource(R.string.susfs_card_not_supported),
                    )

                    else -> {
                        StatusLine(
                            Icons.Filled.CheckCircle,
                            stringResource(R.string.susfs_card_supported) +
                                if (status.version.isNotEmpty()) " (${status.version})" else "",
                        )
                        StatusLine(
                            if (status.guardLoaded) Icons.Filled.CheckCircle else Icons.Filled.RemoveCircleOutline,
                            stringResource(if (status.guardLoaded) R.string.susfs_card_guard_loaded else R.string.susfs_card_guard_not_loaded),
                        )
                        StatusLine(
                            if (status.autoLoad) Icons.Filled.CheckCircle else Icons.Filled.RemoveCircleOutline,
                            stringResource(if (status.autoLoad) R.string.susfs_card_autoload_on else R.string.susfs_card_autoload_off),
                        )
                    }
                }
            }
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
        }
    }
}

@Composable
private fun StatusLine(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(text = text, style = MaterialTheme.typography.bodySmall)
    }
}
