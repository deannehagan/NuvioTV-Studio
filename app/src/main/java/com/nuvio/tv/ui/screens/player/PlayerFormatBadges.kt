package com.nuvio.tv.ui.screens.player

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text

private const val TransferPq = 6
private const val TransferHlg = 7

/** Short labels for what is actually playing, such as 4K, HDR, Dolby Vision and Dolby Atmos. */
internal fun mediaFormatBadges(
    videoWidth: Int?,
    videoHeight: Int?,
    isDolbyVision: Boolean,
    colorTransfer: Int?,
    audioCodec: String?,
    audioChannels: String?
): List<String> = buildList {
    val width = videoWidth ?: 0
    val height = videoHeight ?: 0
    // Width counts too: a widescreen 4K film is often only 1600 lines tall.
    when {
        width >= 3200 || height >= 2000 -> add("4K")
        width >= 1800 || height >= 1000 -> add("1080p")
        width >= 1200 || height >= 700 -> add("720p")
    }
    when {
        isDolbyVision -> add("Dolby Vision")
        colorTransfer == TransferPq || colorTransfer == TransferHlg -> add("HDR")
    }
    if (!audioCodec.isNullOrBlank()) {
        if (audioCodec.contains("JOC", ignoreCase = true) || audioCodec.contains("Atmos", ignoreCase = true)) {
            add("Dolby Atmos")
        } else {
            add(listOfNotNull(audioCodec, audioChannels).joinToString(" "))
        }
    }
}

@Composable
internal fun PlayerFormatBadgeRow(labels: List<String>, modifier: Modifier = Modifier) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        labels.forEach { label ->
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White.copy(alpha = 0.85f),
                maxLines = 1,
                modifier = Modifier
                    .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
    }
}
