package com.nitinjugal.sutraveda.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nitinjugal.sutraveda.engine.ItihasaShlokaEngine

/**
 * Serene, temple-gold rotating Shloka banner displaying authentic public-domain
 * Mahabharata, Bhagavad Gita, Vidura Niti, Yaksha Prashna, and Valmiki Ramayana verses
 * matched dynamically to the active feature and user Dasha chapter.
 */
@Composable
fun ItihasaShlokaBanner(
    topic: String,
    mahadashaPlanet: String = "",
    contextNote: String? = null,
    modifier: Modifier = Modifier,
    onReadMore: (() -> Unit)? = null
) {
    if (!com.nitinjugal.sutraveda.engine.LocalShowShlokaVerses.current) return
    val preferHindi = com.nitinjugal.sutraveda.engine.LocalShowHindiShlokaMeaning.current
    var rotation by rememberSaveable(topic) { mutableIntStateOf(0) }
    val strings = com.nitinjugal.sutraveda.engine.LocalAppStrings.current
    val shloka = remember(topic, mahadashaPlanet, rotation) {
        ItihasaShlokaEngine.selectShloka(topic, mahadashaPlanet, rotation)
    }

    Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.24f),
        shape = RoundedCornerShape(18.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                shape = RoundedCornerShape(18.dp)
            )
            .testTag("itihasa_shloka_banner_$topic")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = shloka.sourceTitle,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = { rotation++ },
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("next_shloka_$topic")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = strings.nextShlokaCd,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Text(
                text = shloka.devanagari,
                style = MaterialTheme.typography.titleSmall.copy(lineHeight = 22.sp),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = shloka.transliteration,
                style = MaterialTheme.typography.labelSmall,
                fontStyle = FontStyle.Italic,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = ItihasaShlokaEngine.meaningFor(shloka, preferHindi),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = contextNote ?: "✨ ${shloka.lifeLesson}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
                if (onReadMore != null) {
                    Spacer(Modifier.width(6.dp))
                    TextButton(onClick = onReadMore) {
                        Text(strings.readMoreLabel, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}
