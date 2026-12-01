package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.CurriculumRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("AP SA Social", appName)
  }

  @Test
  fun `curriculum and papers load cleanly`() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = CurriculumRepository(context)
    val classes = repo.getClassLevels()
    assertEquals(7, classes.size)
    classes.forEach { cls ->
      assertTrue("Class ${cls.id} should have lessons", cls.lessons.isNotEmpty())
      cls.lessons.forEach { lesson ->
        assertEquals("Lesson ${lesson.id} should have 40 bits", 40, lesson.bits.size)
      }
    }
    val papers = repo.getExamPapers()
    assertTrue("Should have model papers", papers.any { it.category == "MODEL" })
    assertTrue("Should have previous papers", papers.any { it.category == "PREVIOUS" })
  }
}
