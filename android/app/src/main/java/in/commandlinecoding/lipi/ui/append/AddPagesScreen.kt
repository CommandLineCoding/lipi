package `in`.commandlinecoding.lipi.ui.append

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import `in`.commandlinecoding.lipi.R

/** Shown while the new pages are added to a saved document; [onAdded] leads back to it. */
@Composable
fun AddPagesScreen(viewModel: AddPagesViewModel, onAdded: (Long) -> Unit, onBack: () -> Unit) {
    val phase by viewModel.phase.collectAsState()
    LaunchedEffect(phase) { (phase as? AddPhase.Added)?.let { onAdded(it.documentId) } }
    // Leaving while the pages are written would leave the document half done.
    BackHandler(enabled = phase is AddPhase.Working) { }

    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        when (val p = phase) {
            is AddPhase.Working, is AddPhase.Added -> {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                val (done, total) = if (p is AddPhase.Working) p.done to p.total else 1 to 1
                Text(
                    stringResource(R.string.add_pages_working, (done + 1).coerceAtMost(total), total),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
            AddPhase.Failed -> {
                Text(
                    stringResource(R.string.add_pages_failed),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = onBack) { Text(stringResource(R.string.back)) }
                    TextButton(onClick = viewModel::add) { Text(stringResource(R.string.try_again)) }
                }
            }
        }
    }
}
