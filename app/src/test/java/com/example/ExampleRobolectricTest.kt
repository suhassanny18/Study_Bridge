package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.StudyBridzCatalog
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
    fun `app name matches Study Bridz`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Study Bridz", appName)
    }

    @Test
    fun `default roadmap contains all 8 Study Bridz stages`() {
        val stages = StudyBridzCatalog.defaultRoadmapStages()
        assertEquals(8, stages.size)
        assertEquals(1L, stages.first().stageNumber)
        assertEquals(8L, stages.last().stageNumber)
        assertTrue(stages.all { it.tasks.isNotEmpty() })
    }
}
