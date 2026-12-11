package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.DatabaseModule
import com.example.data.repository.ContentRepository
import kotlinx.coroutines.runBlocking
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
        assertEquals("WuxiaLife", appName)
    }

    @Test
    fun `content repository loads all json packs`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = DatabaseModule.provideDatabase(context)
        val repo = ContentRepository(context, db.eventDao())
        repo.ensureLoaded()

        assertTrue("Expected >= 50 events", repo.getEvents().size >= 50)
        assertEquals(5, repo.getSects().size)
        assertTrue("Expected >= 20 techniques", repo.getTechniques().size >= 20)
        assertTrue("Expected >= 20 activities", repo.getActivities().size >= 20)
        assertEquals(6, repo.getRegions().size)
        assertEquals(4, repo.getEncounters().size)
    }
}
