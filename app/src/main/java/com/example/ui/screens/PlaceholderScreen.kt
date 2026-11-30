package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalKasamaTheme

@Composable
fun PlaceholderScreen(
    subtitle: String,
    cardTestTag: String,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val theme = LocalKasamaTheme.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "placeholder_card") {
            GlassCard(
                modifier = Modifier
                    .animateItem()
                    .testTag(cardTestTag)
            ) {
                Text(
                    text = stringResource(R.string.coming_next_stage),
                    style = MaterialTheme.typography.titleLarge,
                    color = theme.textPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyLarge,
                    color = theme.textSecondary
                )
            }
        }
    }
}
