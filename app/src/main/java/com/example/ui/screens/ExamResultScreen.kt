package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.McqQuestion
import com.example.ui.components.QuestionAnswerReviewCard
import com.example.ui.components.formatDurationSeconds
import com.example.ui.theme.ExamRightGreen
import com.example.ui.theme.ExamSkippedAmber
import com.example.ui.theme.ExamWrongRed
import com.example.viewmodel.ExamResultState
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExamResultScreen(
    result: ExamResultState,
    bookmarkedIds: Set<String>,
    onBack: () -> Unit,
    onRetake: () -> Unit,
    onToggleBookmark: (McqQuestion, Boolean) -> Unit
) {
    BackHandler(onBack = onBack)

    var filter by remember { mutableStateOf("ALL") }

    val indexedQuestions = remember(result, filter) {
        result.questions.mapIndexed { idx, q -> idx to q }.filter { (idx, q) ->
            val picked = result.selectedIndices.getOrNull(idx) ?: -1
            when (filter) {
                "WRONG" -> picked >= 0 && picked != q.correctIndex
                "RIGHT" -> picked == q.correctIndex
                "SKIPPED" -> picked < 0
                else -> true
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "పరీక్ష ఫలితం & జవాబుల సమీక్ష",
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = result.titleTe,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("result_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            Surface(
                tonalElevation = 4.dp,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onBack,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("result_done_btn")
                    ) {
                        Text("ముగించు (Done)", style = MaterialTheme.typography.labelLarge)
                    }
                    if (!result.isSavedHistoryReview) {
                        Button(
                            onClick = onRetake,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier
                                .weight(1.1f)
                                .height(48.dp)
                                .testTag("result_retake_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Replay,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("మళ్ళీ రాయండి", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
                                RoundedCornerShape(22.dp)
                            )
                    ) {
                        Column {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(132.dp)
                                    .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_exam_trophy),
                                    contentDescription = "Exam completed score banner",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.horizontalGradient(
                                                colors = listOf(Color(0xE8143A52), Color(0x88143A52))
                                            )
                                        )
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(18.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "మీ స్కోర్ కార్డ్",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color(0xFFFFD699)
                                        )
                                        Text(
                                            text = "${result.correctCount} / ${result.questions.size} మార్కులు",
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "సమయం: ${formatDurationSeconds(result.durationSeconds)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFFE5EFF7)
                                        )
                                    }

                                    Surface(
                                        color = MaterialTheme.colorScheme.secondary,
                                        shape = RoundedCornerShape(16.dp)
                                    ) {
                                        Text(
                                            text = "${result.scorePercent.roundToInt()}%",
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = Color.White,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                ResultCountBadge(
                                    label = "సరైనవి (Right)",
                                    count = result.correctCount,
                                    color = ExamRightGreen
                                )
                                ResultCountBadge(
                                    label = "తప్పులు (Wrong)",
                                    count = result.wrongCount,
                                    color = ExamWrongRed
                                )
                                ResultCountBadge(
                                    label = "వదిలేసినవి",
                                    count = result.skippedCount,
                                    color = ExamSkippedAmber
                                )
                            }
                        }
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "మీరు టిక్ చేసిన సమాధానం vs సరైన సమాధానం",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(
                                    selected = filter == "ALL",
                                    onClick = { filter = "ALL" },
                                    label = { Text("అన్నీ (${result.questions.size})") }
                                )
                            }
                            item {
                                FilterChip(
                                    selected = filter == "WRONG",
                                    onClick = { filter = "WRONG" },
                                    label = { Text("తప్పులు (${result.wrongCount})") }
                                )
                            }
                            item {
                                FilterChip(
                                    selected = filter == "RIGHT",
                                    onClick = { filter = "RIGHT" },
                                    label = { Text("సరైనవి (${result.correctCount})") }
                                )
                            }
                            item {
                                FilterChip(
                                    selected = filter == "SKIPPED",
                                    onClick = { filter = "SKIPPED" },
                                    label = { Text("వదిలేసినవి (${result.skippedCount})") }
                                )
                            }
                        }
                    }
                }

                itemsIndexed(indexedQuestions, key = { _, pair -> "${pair.first}_${pair.second.id}" }) { _, (origIdx, question) ->
                    val picked = result.selectedIndices.getOrNull(origIdx) ?: -1
                    val isBookmarked = question.id in bookmarkedIds
                    QuestionAnswerReviewCard(
                        questionNumber = origIdx + 1,
                        question = question,
                        tickedIndex = picked,
                        isBookmarked = isBookmarked,
                        onToggleBookmark = { onToggleBookmark(question, isBookmarked) },
                        showTickedComparison = true
                    )
                }
            }
        }
    }
}

@Composable
private fun ResultCountBadge(
    label: String,
    count: Int,
    color: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = "$count",
            style = MaterialTheme.typography.titleLarge,
            color = color,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
