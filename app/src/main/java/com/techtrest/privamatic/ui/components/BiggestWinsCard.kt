package com.techtrest.privamatic.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.TipsAndUpdates
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.techtrest.privamatic.R
import com.techtrest.privamatic.accentOnSurface
import com.techtrest.privamatic.accentTextButtonColors
import com.techtrest.privamatic.data.RankedFix

/**
 * Dashboard "Biggest wins" (spec 4.10): the first fixes of the ranked fix list, each
 * tappable, and "All actions" for the rest. Same card style as WhatsNewCard. The caller
 * shows it only when there is something to win.
 */
@Composable
fun BiggestWinsCard(
    wins: List<RankedFix>,
    onFixSelected: (RankedFix) -> Unit,
    onAllActions: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(start = 16.dp, top = 12.dp, end = 4.dp, bottom = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.TipsAndUpdates,
                    contentDescription = null,
                    tint = MaterialTheme.accentOnSurface,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = stringResource(R.string.label_biggest_wins_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(4.dp))

            wins.forEach { fix ->
                val title = when (fix) {
                    is RankedFix.Action -> fix.quickWin.displayTitle(context)
                    is RankedFix.Review -> stringResource(fix.state.type.displayName)
                }
                val icon = when (fix) {
                    is RankedFix.Action -> fix.quickWin.type.icon
                    is RankedFix.Review -> fix.state.type.icon
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable(role = Role.Button) { onFixSelected(fix) }
                        .padding(end = 12.dp, top = 4.dp, bottom = 4.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    // 20 + 16 = the heading's 24 + 12: row titles line up with the heading
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = pluralStringResource(R.plurals.plural_quick_win_points, fix.points, fix.points),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.accentOnSurface
                    )
                }
            }

            TextButton(
                onClick = onAllActions,
                modifier = Modifier.align(Alignment.End),
                colors = accentTextButtonColors()
            ) {
                Text(stringResource(R.string.label_biggest_wins_all_actions))
            }
        }
    }
}
