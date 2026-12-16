package com.cuotiben.app.backup

import android.graphics.Bitmap
import android.graphics.Color
import com.cuotiben.app.SnapErrBookApplication
import com.cuotiben.domain.model.Question
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File
import java.util.zip.ZipFile

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = SnapErrBookApplication::class)
class BackupServiceTest {

    private val app get() = RuntimeEnvironment.getApplication() as SnapErrBookApplication
    private val container get() = app.container

    private val now = 1_700_000_000_000L

    private fun seedQuestion(withImage: Boolean): Long = runBlocking {
        container.subjectRepository.ensureDefaults()
        val subjectId = container.subjectRepository.all().first().id
        val imagePath = if (withImage) {
            val bitmap = Bitmap.createBitmap(400, 200, Bitmap.Config.ARGB_8888).apply {
                eraseColor(Color.GREEN)
            }
            container.imageStore.saveQuestionImage(bitmap).mainRelativePath
        } else {
            null
        }
        container.questionRepository.insert(
            Question(
                subjectId = subjectId,
                stemText = "备份测试题",
                answerText = "42",
                analysisText = "因为",
                imagePath = imagePath,
                createdAt = now,
                updatedAt = now,
                dueAt = now,
            ),
        )
    }

    /** 仓库自带的示例题备份包必须能被当前版本导入：57 题、9 科目、图片落盘。 */
    @Test
    fun repositorySampleBackupImports() = runBlocking {
        val zip = File(System.getProperty("user.dir"), "../docs/case/snaperrbook-samples.zip")
        assertTrue("示例包不存在：${zip.absolutePath}", zip.isFile)
        val count = container.backupService.importZip(zip)
        assertEquals(66, count)
        assertEquals(9, container.subjectRepository.all().size)
        val withImage = container.questionRepository.search("").filter { it.imagePath != null }
        assertEquals(66, withImage.size)
        assertTrue("实拍样式样例应带题干与答案", withImage.any { it.source == "sample:photo-hx-01" && it.stemText.contains("SO₂") && !it.answerText.isNullOrBlank() })
        val sample = container.imageStore.load(withImage.first().imagePath!!)
        assertNotNull(sample)
        assertTrue("示例题干不应把小问拆成折行", withImage.any { it.source == "sample:sx-01" && it.stemText.contains("并求出函数的最大值或最小值") })
    }

    @Test
    fun zipContainsJsonAndImages() = runBlocking {
        seedQuestion(withImage = true)
        val zip = container.backupService.exportZip()

        assertTrue(zip.exists())
        ZipFile(zip).use { archive ->
            assertNotNull("data.json", archive.getEntry("data.json"))
            val imageEntries = archive.entries().asSequence().filter { it.name.startsWith("images/") }.count()
            val thumbEntries = archive.entries().asSequence().filter { it.name.startsWith("thumbs/") }.count()
            assertTrue("images=$imageEntries", imageEntries >= 1)
            assertTrue("thumbs=$thumbEntries", thumbEntries >= 1)
        }
    }

    @Test
    fun exportThenImportRestoresRowsAndImages() = runBlocking {
        seedQuestion(withImage = true)
        val zip = container.backupService.exportZip()
        val before = container.questionRepository.activeCount()

        // 追加一条，导入应整体替换回导出时的状态
        container.questionRepository.insert(
            Question(
                subjectId = 1,
                stemText = "导入后应消失",
                createdAt = now + 1,
                updatedAt = now + 1,
                dueAt = now + 1,
            ),
        )
        assertEquals(before + 1, container.questionRepository.activeCount())

        val count = container.backupService.importZip(zip)
        assertEquals(before, count)

        val restored = container.questionRepository.page(limit = 10, offset = 0)
        assertEquals(before, restored.size)
        assertEquals("备份测试题", restored.first().stemText)
        val imagePath = restored.first().imagePath
        assertNotNull(imagePath)
        val file = container.imageStore.resolveFile(imagePath!!)
        assertNotNull(file)
        assertTrue("image restored", file!!.exists())
    }

    @Test
    fun restoreRejectsZipWithoutDataJson() = runBlocking {
        val bad = File(app.cacheDir, "bad.zip")
        java.util.zip.ZipOutputStream(bad.outputStream()).use { out ->
            out.putNextEntry(java.util.zip.ZipEntry("images/x.webp"))
            out.write(byteArrayOf(1, 2, 3))
            out.closeEntry()
        }
        val failed = runCatching { container.backupService.importZip(bad) }.isFailure
        assertTrue("should fail", failed)
    }
}
