package it.rullino.galleria.feature.photos

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import it.rullino.galleria.R
import it.rullino.galleria.ui.theme.RullinoDimens
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DayFormat = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.ITALY)
private val DayYearFormat = DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.ITALY)

/** Intestazione del giorno: «Oggi», «Ieri», «Lunedì 14 dicembre» (con l'anno se non è quello corrente). */
@Composable
fun DayHeader(day: LocalDate, modifier: Modifier = Modifier) {
    val today = stringResource(R.string.photos_today)
    val yesterday = stringResource(R.string.photos_yesterday)
    val label = remember(day, today, yesterday) {
        val now = LocalDate.now()
        when (day) {
            now -> today
            now.minusDays(1) -> yesterday
            else -> (if (day.year == now.year) DayFormat else DayYearFormat).format(day)
                .replaceFirstChar { it.titlecase(Locale.ITALY) }
        }
    }
    Text(
        text = label,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = modifier.padding(start = 12.dp, top = 16.dp, bottom = 8.dp),
    )
}

/** Avviso dell'accesso parziale con «Cambia» (riapre la scelta di sistema). */
@Composable
fun PartialAccessBanner(onChange: () -> Unit, modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    Row(
        modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(c.surfaceContainer)
            .padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            stringResource(R.string.access_partial_banner),
            style = MaterialTheme.typography.bodyMedium,
            color = c.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onChange) { Text(stringResource(R.string.access_partial_change)) }
    }
}
