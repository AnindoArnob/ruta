package com.omersusin.ruta.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omersusin.ruta.R
import com.omersusin.ruta.ui.theme.InstrumentSans

/** The three destinations. Settings, Live, Finish and Detail are pushed. */
enum class RutaDestination {
    Home,
    History,
    Stats,
}

private fun RutaDestination.labelRes(): Int = when (this) {
    RutaDestination.Home -> R.string.nav_home
    RutaDestination.History -> R.string.nav_history
    RutaDestination.Stats -> R.string.nav_stats
}

private fun RutaDestination.iconKey(): RutaIconKey = when (this) {
    RutaDestination.Home -> RutaIconKey.Map
    RutaDestination.History -> RutaIconKey.Clock
    RutaDestination.Stats -> RutaIconKey.Chart
}

/**
 * Flat paper bar, 1dp ink top rule, three equal cells. Selection is ink
 * with a 2dp rule over the cell and a 2.4 stroke icon; coral never marks
 * navigation. Labels stay on one line and stop growing at 13sp so three
 * Turkish labels fit even at font scale 2.
 */
@Composable
fun RutaNavBar(
    selected: RutaDestination,
    onSelect: (RutaDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val haptics = rememberRutaHaptics()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.background)
            .navigationBarsPadding(),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(colors.onBackground),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .padding(start = 8.dp, end = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RutaDestination.entries.forEach { destination ->
                val active = destination == selected
                val label = stringResource(destination.labelRes())
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 56.dp)
                        .semantics { this.selected = active }
                        .clickable(role = Role.Tab) {
                            if (!active) {
                                haptics(RutaHaptic.Light)
                                onSelect(destination)
                            }
                        },
                ) {
                    Box(
                        modifier = Modifier
                            .width(26.dp)
                            .height(2.dp)
                            .background(
                                if (active) colors.onBackground else androidx.compose.ui.graphics.Color.Transparent,
                            ),
                    )
                    Spacer(Modifier.height(12.dp))
                    RutaIcon(
                        key = destination.iconKey(),
                        contentDescription = null,
                        active = active,
                        tint = if (active) colors.onBackground else colors.onSurfaceVariant,
                        size = 24.dp,
                    )
                    Spacer(Modifier.height(4.dp))
                    val fontScale = LocalDensity.current.fontScale
                    val capped = if (fontScale > 13f / 11.5f) 13f / fontScale else 11.5f
                    Text(
                        text = label,
                        fontFamily = InstrumentSans,
                        fontSize = capped.sp,
                        lineHeight = (capped + 2.5f).sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (active) colors.onBackground else colors.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
