package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.ExamEntity
import com.example.ui.screens.formatExamPercentageChip
import com.example.ui.theme.GlassShapes
import com.example.ui.theme.LocalKasamaTheme
import com.example.ui.theme.accentGlassTile

@Composable
fun AddExamResultSheet(
    exam: ExamEntity?,
    onDismissRequest: () -> Unit,
    onSaveResult: (examId: Long, score: Double, total: Double) -> Unit
) {
    val theme = LocalKasamaTheme.current
    val visible = exam != null
    var scoreText by remember(exam?.id, visible) {
        mutableStateOf(exam?.score?.let { formatResultNum(it) }.orEmpty())
    }
    var totalText by remember(exam?.id, visible) {
        mutableStateOf(exam?.total?.let { formatResultNum(it) } ?: "100")
    }

    LaunchedEffect(exam?.id, visible) {
        if (exam != null) {
            scoreText = exam.score?.let { formatResultNum(it) }.orEmpty()
            totalText = exam.total?.let { formatResultNum(it) } ?: "100"
        }
    }

    val score = scoreText.toDoubleOrNull()
    val total = totalText.toDoubleOrNull()
    val canSave = exam != null && score != null && total != null && score >= 0.0 && total > 0.0
    val previewPct = if (canSave) formatExamPercentageChip(score, total) else null

    GlassSheet(
        visible = visible,
        onDismissRequest = onDismissRequest,
        title = "Add result"
    ) {
        if (exam != null) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = exam.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = theme.textPrimary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Score",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = theme.textSecondary
                        )
                        GlassTextField(
                            value = scoreText,
                            onValueChange = { s -> scoreText = s.filter { it.isDigit() || it == '.' } },
                            placeholder = "45",
                            accessibilityLabel = "Score",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.testTag("exam_result_score_input")
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Total",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = theme.textSecondary
                        )
                        GlassTextField(
                            value = totalText,
                            onValueChange = { t -> totalText = t.filter { it.isDigit() || it == '.' } },
                            placeholder = "50",
                            accessibilityLabel = "Total points",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.testTag("exam_result_total_input")
                        )
                    }
                }

                if (previewPct != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Percentage",
                            style = MaterialTheme.typography.bodySmall,
                            color = theme.textSecondary
                        )
                        Box(
                            modifier = Modifier
                                .accentGlassTile(
                                    dark = theme.dark,
                                    accent = theme.accentColor,
                                    pressed = false,
                                    shape = GlassShapes.Pill
                                )
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = previewPct,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (theme.dark) Color.White else theme.accentColor
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    GlassButton(
                        onClick = onDismissRequest,
                        style = GlassButtonStyle.Secondary,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel")
                    }
                    GlassButton(
                        onClick = {
                            if (score != null && total != null && total > 0.0) {
                                onSaveResult(exam.id, score, total)
                            }
                        },
                        enabled = canSave,
                        style = GlassButtonStyle.Primary,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("exam_result_save_button")
                    ) {
                        Text("Save result")
                    }
                }
            }
        }
    }
}

private fun formatResultNum(value: Double): String {
    val asLong = value.toLong()
    return if (value == asLong.toDouble()) asLong.toString() else value.toString()
}
