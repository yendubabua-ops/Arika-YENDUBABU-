package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.McqQuestion
import com.example.ui.theme.ExamRightContainer
import com.example.ui.theme.ExamRightDarkContainer
import com.example.ui.theme.ExamRightGreen
import com.example.ui.theme.ExamSkippedAmber
import com.example.ui.theme.ExamSkippedContainer
import com.example.ui.theme.ExamSkippedDarkContainer
import com.example.ui.theme.ExamWrongContainer
import com.example.ui.theme.ExamWrongDarkContainer
import com.example.ui.theme.ExamWrongRed

fun optionLetter(index: Int): String = when (index) {
    0 -> "A"
    1 -> "B"
    2 -> "C"
    3 -> "D"
    else -> "?"
}

fun formatDurationSeconds(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return "%02d:%02d".format(mins, secs)
}

@Composable
fun ExamTagChip(
    tag: String,
    modifier: Modifier = Modifier
) {
    val isDsc = tag.contains("DSC", ignoreCase = true)
    val containerColor = if (isDsc) {
        MaterialTheme.colorScheme.tertiaryContainer
    } else {
        MaterialTheme.colorScheme.secondaryContainer
    }
    val contentColor = if (isDsc) {
        MaterialTheme.colorScheme.onTertiaryContainer
    } else {
        MaterialTheme.colorScheme.onSecondaryContainer
    }
    Surface(
        color = containerColor,
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
    ) {
        Text(
            text = tag,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun QuestionAnswerReviewCard(
    questionNumber: Int,
    question: McqQuestion,
    tickedIndex: Int?,
    isBookmarked: Boolean,
    onToggleBookmark: () -> Unit,
    showTickedComparison: Boolean,
    modifier: Modifier = Modifier
) {
    val dark = isSystemInDarkTheme()
    val rightBg = if (dark) ExamRightDarkContainer else ExamRightContainer
    val wrongBg = if (dark) ExamWrongDarkContainer else ExamWrongContainer
    val skippedBg = if (dark) ExamSkippedDarkContainer else ExamSkippedContainer

    val isCorrect = tickedIndex != null && tickedIndex == question.correctIndex
    val isSkipped = tickedIndex == null || tickedIndex < 0

    Card(
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f), RoundedCornerShape(18.dp)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "ప్రశ్న $questionNumber",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    ExamTagChip(tag = question.examTag)
                    if (showTickedComparison) {
                        val (statusLabel, statusBg, statusTint, statusIcon) = when {
                            isSkipped -> listOf("వదిలేశారు", skippedBg, ExamSkippedAmber, Icons.Filled.RemoveCircleOutline)
                            isCorrect -> listOf("సరైనది", rightBg, ExamRightGreen, Icons.Filled.CheckCircle)
                            else -> listOf("తప్పు", wrongBg, ExamWrongRed, Icons.Filled.Cancel)
                        }
                        Surface(
                            color = statusBg as Color,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = statusIcon as androidx.compose.ui.graphics.vector.ImageVector,
                                    contentDescription = statusLabel as String,
                                    tint = statusTint as Color,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = statusLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = statusTint,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                IconButton(
                    onClick = onToggleBookmark,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("bookmark_btn_${question.id}")
                ) {
                    Icon(
                        imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                        contentDescription = if (isBookmarked) "Remove bookmark" else "Bookmark question",
                        tint = if (isBookmarked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = question.questionTe,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                question.options.forEachIndexed { idx, optText ->
                    val isRightOpt = idx == question.correctIndex
                    val isTickedOpt = showTickedComparison && tickedIndex == idx
                    val isWrongTick = isTickedOpt && !isRightOpt

                    val rowBg = when {
                        isRightOpt -> rightBg
                        isWrongTick -> wrongBg
                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    }
                    val borderColor = when {
                        isRightOpt -> ExamRightGreen
                        isWrongTick -> ExamWrongRed
                        else -> Color.Transparent
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(rowBg, RoundedCornerShape(12.dp))
                            .then(
                                if (borderColor != Color.Transparent) {
                                    Modifier.border(1.dp, borderColor, RoundedCornerShape(12.dp))
                                } else {
                                    Modifier
                                }
                            )
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = when {
                                isRightOpt -> ExamRightGreen
                                isWrongTick -> ExamWrongRed
                                else -> MaterialTheme.colorScheme.surface
                            },
                            modifier = Modifier.size(26.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = optionLetter(idx),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isRightOpt || isWrongTick) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        Text(
                            text = optText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )

                        if (isRightOpt && isTickedOpt) {
                            Text(
                                text = "రైట్ & మీ టిక్ ✓",
                                style = MaterialTheme.typography.labelSmall,
                                color = ExamRightGreen,
                                fontWeight = FontWeight.Bold
                            )
                        } else if (isRightOpt) {
                            Text(
                                text = "సరైనది ✓",
                                style = MaterialTheme.typography.labelSmall,
                                color = ExamRightGreen,
                                fontWeight = FontWeight.Bold
                            )
                        } else if (isWrongTick) {
                            Text(
                                text = "మీ టిక్ ✗",
                                style = MaterialTheme.typography.labelSmall,
                                color = ExamWrongRed,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            if (showTickedComparison) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val rightText = question.options.getOrNull(question.correctIndex) ?: ""
                        val tickedDisplay = if (isSkipped) {
                            "మీరు ఏ ఆప్షన్ టిక్ చేయలేదు (Skipped)"
                        } else {
                            "${optionLetter(tickedIndex)}. ${question.options.getOrNull(tickedIndex) ?: ""}"
                        }
                        Text(
                            text = "మీరు టిక్ చేసినది: $tickedDisplay",
                            style = MaterialTheme.typography.labelMedium,
                            color = when {
                                isSkipped -> ExamSkippedAmber
                                isCorrect -> ExamRightGreen
                                else -> ExamWrongRed
                            }
                        )
                        Text(
                            text = "సరైన సమాధానం: ${optionLetter(question.correctIndex)}. $rightText",
                            style = MaterialTheme.typography.labelMedium,
                            color = ExamRightGreen
                        )
                    }
                }
            }

            if (question.explanationTe.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "వివరణ (Explanation)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = question.explanationTe,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}
