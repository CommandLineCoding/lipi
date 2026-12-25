package `in`.commandlinecoding.lipi.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import `in`.commandlinecoding.lipi.R

/**
 * The document title field of the rename dialogs. Its border uses the secondary text colour: the theme's outline is a
 * divider colour, too faint to show where the field is on a light dialog.
 */
@Composable
fun TitleField(value: String, onValueChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(stringResource(R.string.export_title_label)) },
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant),
    )
}
