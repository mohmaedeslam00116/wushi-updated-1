package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.wuxialife.wushi.core.designsystem.R
import com.example.data.db.DatabaseModule
import com.example.data.repository.ContentRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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

        // Base packs + pack2 merged; a silent non-fatal pack failure
        // would shrink these counts and set contentError.
        assertNull(repo.contentError)
        assertEquals(185, repo.getEvents().size)
        assertEquals(9, repo.getSects().size)
        assertEquals(147, repo.getTechniques().size)
        assertTrue("Expected >= 20 activities", repo.getActivities().size >= 20)
        assertEquals(8, repo.getRegions().size)
        assertTrue("Expected >= 4 encounters", repo.getEncounters().size >= 4)
    }
}
