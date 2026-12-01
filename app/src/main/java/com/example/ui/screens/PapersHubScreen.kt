package com.example.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.ExamAttempt
import com.example.model.ExamPaper
import com.example.ui.theme.ExamRightGreen
import kotlin.math.roundToInt

@Composable
fun PapersHubScreen(
    papers: List<ExamPaper>,
    examAttempts: List<ExamAttempt>,
    selectedCategory: String,
    onSelectCategory: (String) -> Unit,
    onStartOnlineExam: (ExamPaper) -> Unit,
    onStudyAnswers: (ExamPaper) -> Unit,
    modifier: Modifier = Modifier
) {
    var examTypeFilter by remember { mutableStateOf("ALL") }

    val filteredPapers = remember(papers, selectedCategory, examTypeFilter) {
        papers.filter { paper ->
            val catMatch = paper.category.equals(selectedCategory, ignoreCase = true)
            val typeMatch = when (examTypeFilter) {
                "TET" -> paper.examType.contains("TET", ignoreCase = true)
                "DSC" -> paper.examType.contains("DSC", ignoreCase = true)
                else -> true
            }
            catMatch && typeMatch
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (selectedCategory == "MODEL") {
                        "AP TET & DSC మోడల్ పేపర్లు"
                    } else {
                        "గత సంవత్సర ప్రశ్నపత్రాలు (All Years)"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = selectedCategory == "MODEL",
                        onClick = { onSelectCategory("MODEL") },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        modifier = Modifier.testTag("papers_tab_model")
                    ) {
                        Text("మోడల్ పేపర్లు")
                    }
                    SegmentedButton(
                        selected = selectedCategory == "PREVIOUS",
                        onClick = { onSelectCategory("PREVIOUS") },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        modifier = Modifier.testTag("papers_tab_previous")
                    ) {
                        Text("గత పేపర్లు (All Years)")
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = examTypeFilter == "ALL",
                        onClick = { examTypeFilter = "ALL" },
                        label = { Text("అన్నీ") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                    FilterChip(
                        selected = examTypeFilter == "TET",
                        onClick = { examTypeFilter = "TET" },
                        label = { Text("AP TET") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                    FilterChip(
                        selected = examTypeFilter == "DSC",
                        onClick = { examTypeFilter = "DSC" },
                        label = { Text("AP DSC") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filteredPapers, key = { it.id }) { paper ->
                    val bestAttempt = examAttempts
                        .filter { it.sourceId == paper.id }
                        .maxByOrNull { it.scorePercent }
                    ExamPaperCard(
                        paper = paper,
                        bestAttempt = bestAttempt,
                        onStartOnlineExam = { onStartOnlineExam(paper) },
                        onStudyAnswers = { onStudyAnswers(paper) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ExamPaperCard(
    paper: ExamPaper,
    bestAttempt: ExamAttempt?,
    onStartOnlineExam: () -> Unit,
    onStudyAnswers: () -> Unit
) {
    val isDsc = paper.examType.contains("DSC", ignoreCase = true)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
                RoundedCornerShape(18.dp)
            )
            .testTag("paper_card_${paper.id}"),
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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        color = if (isDsc) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = paper.examType,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isDsc) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = paper.yearLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Timer,
                        contentDescription = "Duration",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${paper.questions.size} ప్రశ్నలు • ${paper.durationMinutes} నిమి.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = paper.titleTe,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = paper.subtitleTe,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = paper.sectionsSummaryTe,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }

            if (bestAttempt != null) {
                Text(
                    text = "మీ ఉత్తమ స్కోర్: ${bestAttempt.correctCount}/${bestAttempt.totalQuestions} (${bestAttempt.scorePercent.roundToInt()}%)",
                    style = MaterialTheme.typography.labelMedium,
                    color = ExamRightGreen
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onStudyAnswers,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("study_paper_${paper.id}")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.MenuBook,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("పేపర్ & జవాబులు", style = MaterialTheme.typography.labelMedium)
                }
                Button(
                    onClick = onStartOnlineExam,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier
                        .weight(1.05f)
                        .height(48.dp)
                        .testTag("online_exam_${paper.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("ఆన్‌లైన్ పరీక్ష", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}
