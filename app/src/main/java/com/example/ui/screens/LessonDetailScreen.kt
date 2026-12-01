package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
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
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.LessonProgress
import com.example.model.McqQuestion
import com.example.model.TextbookLesson
import com.example.ui.components.ExamTagChip
import com.example.ui.components.QuestionAnswerReviewCard
import com.example.ui.theme.ExamRightGreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LessonDetailScreen(
    lesson: TextbookLesson,
    initialTab: Int,
    progress: LessonProgress?,
    bookmarkedIds: Set<String>,
    onBack: () -> Unit,
    onToggleTextbookCompleted: (Boolean) -> Unit,
    onMarkBitsReviewed: (Boolean) -> Unit,
    onToggleBookmark: (McqQuestion, Boolean) -> Unit,
    onStartPracticeExam: (questionLimit: Int?) -> Unit
) {
    BackHandler(onBack = onBack)

    var selectedTab by remember(lesson.id, initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 1)) }
    var tagFilter by remember { mutableStateOf("ALL") }
    var showAllAnswers by remember { mutableStateOf(true) }

    val filteredBits = remember(lesson.bits, tagFilter) {
        when (tagFilter) {
            "TET" -> lesson.bits.filter { it.examTag.contains("TET", ignoreCase = true) }
            "DSC" -> lesson.bits.filter { it.examTag.contains("DSC", ignoreCase = true) }
            else -> lesson.bits
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = lesson.titleTe,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${lesson.classNameTe} • ${lesson.subjectTe}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("lesson_detail_back_btn")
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
                        onClick = { onStartPracticeExam(20) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("practice_20_bits_btn")
                    ) {
                        Text("20 బిట్స్ ప్రాక్టీస్", style = MaterialTheme.typography.labelMedium)
                    }
                    Button(
                        onClick = { onStartPracticeExam(null) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .weight(1.2f)
                            .height(48.dp)
                            .testTag("practice_all_bits_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "పూర్తి ప్రాక్టీస్ (${lesson.bits.size})",
                            style = MaterialTheme.typography.labelLarge
                        )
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
            ) {
                TabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = {
                            Icon(
                                Icons.AutoMirrored.Filled.MenuBook,
                                contentDescription = "Textbook"
                            )
                        },
                        text = { Text("పాఠ్యపుస్తకం") },
                        modifier = Modifier.testTag("tab_textbook")
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        icon = {
                            Icon(Icons.Filled.Quiz, contentDescription = "40 Bits")
                        },
                        text = { Text("${lesson.bits.size} బిట్స్") },
                        modifier = Modifier.testTag("tab_bits")
                    )
                }

                if (selectedTab == 0) {
                    TextbookReaderTab(
                        lesson = lesson,
                        isCompleted = progress?.textbookCompleted == true,
                        onToggleCompleted = onToggleTextbookCompleted,
                        onJumpToBits = { selectedTab = 1 }
                    )
                } else {
                    BitsStudyTab(
                        lesson = lesson,
                        filteredBits = filteredBits,
                        tagFilter = tagFilter,
                        onChangeFilter = { tagFilter = it },
                        showAllAnswers = showAllAnswers,
                        onToggleShowAllAnswers = { showAllAnswers = !showAllAnswers },
                        isBitsReviewed = progress?.bitsReviewed == true,
                        onToggleBitsReviewed = onMarkBitsReviewed,
                        bookmarkedIds = bookmarkedIds,
                        onToggleBookmark = onToggleBookmark
                    )
                }
            }
        }
    }
}

@Composable
private fun TextbookReaderTab(
    lesson: TextbookLesson,
    isCompleted: Boolean,
    onToggleCompleted: (Boolean) -> Unit,
    onJumpToBits: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                ),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = lesson.titleEn,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = lesson.summaryTe,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        itemsIndexed(lesson.sections) { idx, section ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.65f),
                        RoundedCornerShape(18.dp)
                    )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${idx + 1}. ${section.headingTe}",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = section.contentTe,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        if (lesson.keyPointsTe.isNotEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                    ),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Lightbulb,
                                contentDescription = "Key points",
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "ముఖ్య అంశాలు (Key Points)",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        lesson.keyPointsTe.forEach { point ->
                            Text(
                                text = "• $point",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        if (lesson.keyFactsTe.isNotEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f)
                    ),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.FactCheck,
                                contentDescription = "Key facts",
                                tint = MaterialTheme.colorScheme.tertiary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "ముఖ్య తేదీలు & వాస్తవాలు (Exam Facts)",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        lesson.keyFactsTe.forEach { fact ->
                            Text(
                                text = "▸ $fact",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { onToggleCompleted(!isCompleted) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("mark_textbook_completed_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = if (isCompleted) ExamRightGreen else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isCompleted) "పాఠం చదివారు ✓" else "పూర్తయినట్లు గుర్తించు",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
                Button(
                    onClick = onJumpToBits,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("jump_to_40_bits_btn")
                ) {
                    Text(
                        text = "${lesson.bits.size} బిట్స్ చూడండి",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}

@Composable
private fun BitsStudyTab(
    lesson: TextbookLesson,
    filteredBits: List<McqQuestion>,
    tagFilter: String,
    onChangeFilter: (String) -> Unit,
    showAllAnswers: Boolean,
    onToggleShowAllAnswers: () -> Unit,
    isBitsReviewed: Boolean,
    onToggleBitsReviewed: (Boolean) -> Unit,
    bookmarkedIds: Set<String>,
    onToggleBookmark: (McqQuestion, Boolean) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = tagFilter == "ALL",
                        onClick = { onChangeFilter("ALL") },
                        label = { Text("అన్నీ (${lesson.bits.size})") }
                    )
                    FilterChip(
                        selected = tagFilter == "TET",
                        onClick = { onChangeFilter("TET") },
                        label = { Text("AP TET") }
                    )
                    FilterChip(
                        selected = tagFilter == "DSC",
                        onClick = { onChangeFilter("DSC") },
                        label = { Text("AP DSC") }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onToggleShowAllAnswers,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("toggle_show_answers_btn")
                    ) {
                        Icon(
                            imageVector = if (showAllAnswers) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (showAllAnswers) "జవాబులు దాచు" else "జవాబులు చూపు",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                    OutlinedButton(
                        onClick = { onToggleBitsReviewed(!isBitsReviewed) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("mark_bits_reviewed_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = if (isBitsReviewed) ExamRightGreen else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isBitsReviewed) "రివ్యూ పూర్తి ✓" else "రివ్యూ గుర్తించు",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }

        itemsIndexed(filteredBits, key = { _, q -> q.id }) { idx, question ->
            val isBookmarked = question.id in bookmarkedIds
            if (showAllAnswers) {
                QuestionAnswerReviewCard(
                    questionNumber = idx + 1,
                    question = question,
                    tickedIndex = null,
                    isBookmarked = isBookmarked,
                    onToggleBookmark = { onToggleBookmark(question, isBookmarked) },
                    showTickedComparison = false
                )
            } else {
                HiddenAnswerBitCard(
                    questionNumber = idx + 1,
                    question = question,
                    isBookmarked = isBookmarked,
                    onToggleBookmark = { onToggleBookmark(question, isBookmarked) }
                )
            }
        }
    }
}

@Composable
private fun HiddenAnswerBitCard(
    questionNumber: Int,
    question: McqQuestion,
    isBookmarked: Boolean,
    onToggleBookmark: () -> Unit
) {
    var revealed by remember(question.id) { mutableStateOf(false) }

    if (revealed) {
        QuestionAnswerReviewCard(
            questionNumber = questionNumber,
            question = question,
            tickedIndex = null,
            isBookmarked = isBookmarked,
            onToggleBookmark = onToggleBookmark,
            showTickedComparison = false
        )
    } else {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    1.dp,
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
                    RoundedCornerShape(18.dp)
                ),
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
                    }
                    IconButton(onClick = onToggleBookmark) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                            contentDescription = "Bookmark question"
                        )
                    }
                }
                Text(
                    text = question.questionTe,
                    style = MaterialTheme.typography.titleSmall
                )
                question.options.forEachIndexed { idx, opt ->
                    Text(
                        text = "${('A' + idx)}. $opt",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = { revealed = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("జవాబు చూపించు (Reveal Answer)")
                }
            }
        }
    }
}
