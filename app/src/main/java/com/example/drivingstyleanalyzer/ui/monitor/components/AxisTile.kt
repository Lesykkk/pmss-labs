package com.example.drivingstyleanalyzer.ui.monitor.components

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.example.drivingstyleanalyzer.R
import com.example.drivingstyleanalyzer.ui.components.AppCard
import com.example.drivingstyleanalyzer.ui.theme.DrivingStyleAnalyzerTheme
import java.util.Locale

/** One axis of the filtered acceleration. */
@Composable
fun AxisTile(axis: String, value: Float, modifier: Modifier = Modifier) {
    AppCard(modifier) {
        Column {
            Text(axis, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            Text(String.format(Locale.getDefault(), "%+.2f", value), style = MaterialTheme.typography.headlineSmall, maxLines = 1)
            Text(
                stringResource(R.string.axis_unit),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Preview
@Composable
private fun AxisTilePreview() {
    DrivingStyleAnalyzerTheme { AxisTile("Y", -3.42f) }
}
