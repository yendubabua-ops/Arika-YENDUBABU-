package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.OutlinedFlag
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.McqQuestion
import com.example.ui.components.ExamTagChip
import com.example.ui.components.formatDurationSeconds
import com.example.ui.components.optionLetter
import com.example.ui.theme.ExamRightContainer
import com.example.ui.theme.ExamRightDarkContainer
import com.example.ui.theme.ExamRightGreen
import com.example.ui.theme.ExamSkippedAmber
import com.example.ui.theme.ExamSkippedContainer
import com.example.ui.theme.ExamSkippedDarkContainer
import com.example.ui.theme.ExamWrongRed
import com.example.viewmodel.ActiveExamState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExamScreen(
    examState: ActiveExamState,
    bookmarkedIds: Set<String>,
    onSelectOption: (questionIndex: Int, optionIndex: Int) -> Unit,
    onClearOption: (questionIndex: Int) -> Unit,
    onToggleMarkForReview: (questionIndex: Int) -> Unit,
    onGoToQuestion: (Int) -> Unit,
    onToggleBookmark: (McqQuestion, Boolean) -> Unit,
    onSubmitExam: () -> Unit,
    onExitExam: () -> Unit
) {
    var showSubmitDialog by remember { mutableStateOf(false) }
    var showExitDialog by remember { mutableStateOf(false) }
    var showPaletteSheet by remember { mutableStateOf(false) }

    BackHandler { showExitDialog = true }

    val questions = examState.config.questions
    val idx = examState.currentIndex.coerceIn(0, (questions.size - 1).coerceAtLeast(0))
    val currentQuestion = questions[idx]
    val selectedOption = examState.selectedOptions[idx]
    val isMarkedReview = idx in examState.markedForReview
    val isBookmarked = currentQuestion.id in bookmarkedIds

    val answeredCount = examState.selectedOptions.size
    val skippedCount = (questions.size - answeredCount).coerceAtLeast(0)

    val isLowTime = examState.config.isTimedOnlineExam && examState.remainingSeconds <= 120
    val clockLabel = if (examState.config.isTimedOnlineExam) {
        formatDurationSeconds(examState.remainingSeconds)
    } else {
        formatDurationSeconds(examState.elapsedSeconds)
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = examState.config.titleTe,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "ప్రశ్న ${idx + 1} / ${questions.size} • టిక్ చేసినవి: $answeredCount",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = { showExitDialog = true },
                            modifier = Modifier.testTag("exam_exit_btn")
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Exit exam")
                        }
                    },
                    actions = {
                        Surface(
                            color = if (isLowTime) ExamWrongRed.copy(alpha = 0.14f) else MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Timer,
                                    contentDescription = "Exam timer",
                                    tint = if (isLowTime) ExamWrongRed else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = clockLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isLowTime) ExamWrongRed else MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        IconButton(
                            onClick = { showPaletteSheet = true },
                            modifier = Modifier.testTag("exam_palette_btn")
                        ) {
                            Icon(Icons.Filled.GridView, contentDescription = "Question palette")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
                LinearProgressIndicator(
                    progress = { (idx + 1).toFloat() / questions.size.coerceAtLeast(1) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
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
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { onGoToQuestion(idx - 1) },
                        enabled = idx > 0,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("exam_prev_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("వెనుకకు", style = MaterialTheme.typography.labelMedium)
                    }

                    if (idx < questions.lastIndex) {
                        Button(
                            onClick = { onGoToQuestion(idx + 1) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("exam_next_btn")
                        ) {
                            Text("తరువాత", style = MaterialTheme.typography.labelMedium)
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Button(
                        onClick = { showSubmitDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("exam_submit_btn")
                    ) {
                        Text("సమర్పించు", style = MaterialTheme.typography.labelLarge)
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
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
                                text = "ప్రశ్న ${idx + 1}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        ExamTagChip(tag = currentQuestion.examTag)
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { onToggleMarkForReview(idx) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = if (isMarkedReview) Icons.Filled.Flag else Icons.Filled.OutlinedFlag,
                                contentDescription = "Mark for review",
                                tint = if (isMarkedReview) ExamSkippedAmber else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { onToggleBookmark(currentQuestion, isBookmarked) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                contentDescription = "Bookmark question",
                                tint = if (isBookmarked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
                            RoundedCornerShape(20.dp)
                        )
                ) {
                    Text(
                        text = currentQuestion.questionTe,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(18.dp)
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    currentQuestion.options.forEachIndexed { optIdx, optText ->
                        val isSelected = selectedOption == optIdx
                        val bg = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surface
                        }
                        val borderColor = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(bg)
                                .border(if (isSelected) 2.dp else 1.dp, borderColor, RoundedCornerShape(16.dp))
                                .clickable { onSelectOption(idx, optIdx) }
                                .minimumInteractiveComponentSize()
                                .padding(horizontal = 14.dp, vertical = 14.dp)
                                .testTag("exam_option_$optIdx"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = optionLetter(optIdx),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                            Text(
                                text = optText,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                if (selectedOption != null) {
                    TextButton(
                        onClick = { onClearOption(idx) },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("టిక్ తొలగించు (Clear Choice)")
                    }
                }
            }
        }
    }

    if (showPaletteSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val dark = isSystemInDarkTheme()
        ModalBottomSheet(
            onDismissRequest = { showPaletteSheet = false },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "ప్రశ్నల పట్టిక (Question Palette)",
                    style = MaterialTheme.typography.titleMedium
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "టిక్ చేసినవి: $answeredCount",
                        style = MaterialTheme.typography.labelMedium,
                        color = ExamRightGreen
                    )
                    Text(
                        text = "రివ్యూ: ${examState.markedForReview.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = ExamSkippedAmber
                    )
                    Text(
                        text = "మిగిలినవి: $skippedCount",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 52.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.height(280.dp)
                ) {
                    itemsIndexed(questions) { qIdx, _ ->
                        val answered = qIdx in examState.selectedOptions
                        val review = qIdx in examState.markedForReview
                        val current = qIdx == idx
                        val cellBg = when {
                            review -> if (dark) ExamSkippedDarkContainer else ExamSkippedContainer
                            answered -> if (dark) ExamRightDarkContainer else ExamRightContainer
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        }
                        val cellText = when {
                            review -> ExamSkippedAmber
                            answered -> ExamRightGreen
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(cellBg)
                                .border(
                                    width = if (current) 2.dp else 1.dp,
                                    color = if (current) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable {
                                    onGoToQuestion(qIdx)
                                    showPaletteSheet = false
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${qIdx + 1}",
                                style = MaterialTheme.typography.labelLarge,
                                color = cellText
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSubmitDialog) {
        AlertDialog(
            onDismissRequest = { showSubmitDialog = false },
            title = { Text("పరీక్ష సమర్పించాలా?") },
            text = {
                Text(
                    "మొత్తం ప్రశ్నలు: ${questions.size}\nటిక్ చేసినవి: $answeredCount\nవదిలేసినవి: $skippedCount\n\nసమర్పించిన వెంటనే మీరు టిక్ చేసిన సమాధానం మరియు సరైన సమాధానం చూపబడతాయి."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSubmitDialog = false
                        onSubmitExam()
                    },
                    modifier = Modifier.testTag("confirm_submit_exam_btn")
                ) {
                    Text("సమర్పించు (Submit)")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSubmitDialog = false }) {
                    Text("కొనసాగించు")
                }
            }
        )
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = { Text("పరీక్ష నుండి బయటకు వెళ్ళాలా?") },
            text = { Text("మీరు ఇప్పుడు బయటకు వెళితే ప్రస్తుత పరీక్ష సేవ్ చేయబడదు.") },
            confirmButton = {
                Button(
                    onClick = {
                        showExitDialog = false
                        onExitExam()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ExamWrongRed)
                ) {
                    Text("బయటకు వెళ్ళు")
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitDialog = false }) {
                    Text("రద్దు")
                }
            }
        )
    }
}
