package com.cuotiben.data.backup

import androidx.room.Room
import com.cuotiben.data.CuotiBenDatabase
import com.cuotiben.data.entity.QuestionEntity
import com.cuotiben.data.entity.QuestionTagCrossRef
import com.cuotiben.data.entity.ReviewLogEntity
import com.cuotiben.data.entity.SubjectEntity
import com.cuotiben.data.entity.TagEntity
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BackupManagerTest {

    private lateinit var db: CuotiBenDatabase
    private lateinit var backup: BackupManager

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), CuotiBenDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        backup = BackupManager(db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    private suspend fun seed() {
        val subjectId = db.subjectDao().insert(SubjectEntity(name = "数学", colorArgb = 1, sortOrder = 0))
        val questionId = db.questionDao().insert(
            QuestionEntity(
                subjectId = subjectId,
                stemText = "已知 f(x)=x+1",
                answerText = "2",
                analysisText = "代入",
                imagePath = "images/q.webp",
                difficulty = 4,
                mastery = 50,
                starred = true,
                createdAt = 1000,
                updatedAt = 2000,
                dueAt = 3000,
                intervalDays = 6,
                easeFactor = 2.6f,
                repetitions = 2,
                lapses = 1,
                lastReviewedAt = 2500,
            ),
        )
        val tagId = db.tagDao().insert(TagEntity(name = "易错", colorArgb = 2))
        db.tagDao().link(QuestionTagCrossRef(questionId, tagId))
        db.reviewLogDao().insert(
            ReviewLogEntity(
                questionId = questionId,
                reviewedAt = 2600,
                rating = 5,
                prevIntervalDays = 1,
                newIntervalDays = 6,
                elapsedMs = 1234,
            ),
        )
    }

    @Test
    fun exportThenWipeThenImportRestoresEverything() = runBlocking {
        seed()
        val json = backup.exportJson()

        db.tagDao().deleteAllLinks()
        db.tagDao().deleteAll()
        db.reviewLogDao().deleteAll()
        db.questionDao().deleteAll()
        db.subjectDao().deleteAll()
        assertEquals(0, db.questionDao().activeCount())

        backup.importJson(json)

        assertEquals(1, db.subjectDao().count())
        val question = db.questionDao().allRaw().single()
        assertEquals("已知 f(x)=x+1", question.stemText)
        assertEquals("2", question.answerText)
        assertEquals("代入", question.analysisText)
        assertEquals("images/q.webp", question.imagePath)
        assertEquals(4, question.difficulty)
        assertEquals(50, question.mastery)
        assertEquals(true, question.starred)
        assertEquals(6, question.intervalDays)
        assertEquals(2.6f, question.easeFactor, 0.001f)
        assertEquals(2, question.repetitions)
        assertEquals(1, question.lapses)
        assertEquals(1000L, question.createdAt)
        assertEquals(3000L, question.dueAt)

        assertEquals(1, db.tagDao().allRaw().size)
        assertEquals(1, db.tagDao().tagsForQuestion(question.id).size)
        assertEquals(1, db.reviewLogDao().allRaw().size)
        assertNotNull(db.questionDao().byId(question.id))
    }

    @Test
    fun importReplacesExistingData() = runBlocking {
        seed()
        val json = backup.exportJson()

        db.questionDao().insert(
            QuestionEntity(
                subjectId = 1,
                stemText = "临时题",
                createdAt = 9,
                updatedAt = 9,
                dueAt = 9,
            ),
        )
        assertEquals(2, db.questionDao().allRaw().size)

        backup.importJson(json)
        assertEquals(1, db.questionDao().allRaw().size)
        assertEquals("已知 f(x)=x+1", db.questionDao().allRaw().single().stemText)
    }

    @Test
    fun nullFieldsSurviveRoundTrip() = runBlocking {
        val subjectId = db.subjectDao().insert(SubjectEntity(name = "语文", colorArgb = 3, sortOrder = 1))
        db.questionDao().insert(
            QuestionEntity(
                subjectId = subjectId,
                stemText = "无答案题",
                createdAt = 1,
                updatedAt = 1,
                dueAt = 1,
            ),
        )
        val json = backup.exportJson()
        db.questionDao().deleteAll()
        backup.importJson(json)

        val q = db.questionDao().allRaw().single()
        assertNull(q.answerText)
        assertNull(q.analysisText)
        assertNull(q.imagePath)
        assertNull(q.lastReviewedAt)
        assertNull(q.deletedAt)
    }

    @Test
    fun emptyDatabaseExportsAndImportsCleanly() = runBlocking {
        val json = backup.exportJson()
        backup.importJson(json)
        assertEquals(0, db.questionDao().allRaw().size)
    }
}
