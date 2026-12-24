package io.github.perruzz.stacco.data

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** Saving over a file that is already there, as when a backup is exported on top of an older one. */
@RunWith(AndroidJUnit4::class)
class ReplaceFileTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun nothingIsLeftOfALongerFile() {
        val file = File(context.cacheDir, "backup.json").apply { writeText("vecchio ".repeat(500)) }
        try {
            assertTrue(context.contentResolver.replaceFile(Uri.fromFile(file), "nuovo"))
            assertEquals("nuovo", file.readText())
        } finally {
            file.delete()
        }
    }

    @Test
    fun aPlaceThatCannotBeWrittenIsNotReportedAsSaved() {
        assertFalse(context.contentResolver.replaceFile(Uri.fromFile(File("/proc/nowhere/backup.json")), "nuovo"))
        assertFalse(context.contentResolver.replaceFile(Uri.parse("content://io.github.perruzz.nobody/1"), "nuovo"))
    }
}
