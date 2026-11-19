package com.cuotiben.app.image

import android.graphics.Bitmap
import android.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class ImageStoreTest {

    private val context get() = RuntimeEnvironment.getApplication()

    private fun solidBitmap(w: Int, h: Int): Bitmap =
        Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.GRAY) }

    @Test
    fun mainImageIsLimitedTo1600() {
        val store = ImageStore(context)
        val saved = store.saveQuestionImage(solidBitmap(3200, 2400))
        val loaded = store.load(saved.mainRelativePath)
        assertNotNull(loaded)
        assertEquals(1600, maxOf(loaded!!.width, loaded.height))
        assertEquals(1200, minOf(loaded.width, loaded.height))
    }

    @Test
    fun thumbnailIsLimitedTo256() {
        val store = ImageStore(context)
        val saved = store.saveQuestionImage(solidBitmap(3200, 2400))
        val thumb = store.load(saved.thumbRelativePath)
        assertNotNull(thumb)
        assertEquals(256, maxOf(thumb!!.width, thumb.height))
    }

    @Test
    fun smallImageIsNotUpscaled() {
        val store = ImageStore(context)
        val saved = store.saveQuestionImage(solidBitmap(400, 300))
        val loaded = store.load(saved.mainRelativePath)!!
        assertEquals(400, loaded.width)
        assertEquals(300, loaded.height)
    }

    @Test
    fun filesLiveUnderFilesDir() {
        val store = ImageStore(context)
        val saved = store.saveQuestionImage(solidBitmap(100, 100))
        assertTrue(File(context.filesDir, saved.mainRelativePath).exists())
        assertTrue(File(context.filesDir, saved.thumbRelativePath).exists())
        assertTrue(saved.mainRelativePath.startsWith("images/"))
        assertTrue(saved.thumbRelativePath.startsWith("thumbs/"))
    }

    @Test
    fun thumbPathDerivation() {
        assertEquals("thumbs/q_1.webp", ImageStore.thumbPathFor("images/q_1.webp"))
        assertNull(ImageStore.thumbPathFor(null))
        assertNull(ImageStore.thumbPathFor("elsewhere/q.webp"))
    }

    @Test
    fun traversalIsRejected() {
        val store = ImageStore(context)
        assertNull(store.load("../secret.txt"))
        assertEquals(null, store.load("images/../../secret"))
    }

    @Test
    fun deleteRemovesFile() {
        val store = ImageStore(context)
        val saved = store.saveQuestionImage(solidBitmap(100, 100))
        store.delete(saved.mainRelativePath)
        assertNull(store.load(saved.mainRelativePath))
    }
}
