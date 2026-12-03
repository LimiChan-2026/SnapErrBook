package com.cuotiben.data

import androidx.room.Room
import com.cuotiben.data.entity.OcrJobEntity
import com.cuotiben.data.entity.QuestionEntity
import com.cuotiben.data.entity.QuestionTagCrossRef
import com.cuotiben.data.entity.ReviewLogEntity
import com.cuotiben.data.entity.SubjectEntity
import com.cuotiben.data.entity.TagEntity
import com.cuotiben.domain.model.OcrJobStatuses
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DaoTest {

    private lateinit var db: CuotiBenDatabase
    private val day = 86_400_000L

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), CuotiBenDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun question(
        subjectId: Long = 1,
        dueAt: Long = 1000L,
        createdAt: Long = 1000L,
        stem: String = "题干",
        deletedAt: Long? = null,
    ) = QuestionEntity(
        subjectId = subjectId,
        stemText = stem,
        createdAt = createdAt,
        updatedAt = createdAt,
        dueAt = dueAt,
        deletedAt = deletedAt,
    )

    @Test
    fun schemaStartsAtVersionOne() = runBlocking {
        assertEquals(1, db.openHelper.readableDatabase.version)
        assertEquals(0, db.subjectDao().count())
    }

    @Test
    fun subjectAndQuestionCrud() = runBlocking {
        val subjectId = db.subjectDao().insert(SubjectEntity(name = "数学", colorArgb = 0xFF4F6BED.toInt(), sortOrder = 1))
        assertEquals(1, db.subjectDao().count())
        assertEquals("数学", db.subjectDao().byId(subjectId)?.name)

        val qid = db.questionDao().insert(question(subjectId = subjectId, stem = "1+1=?"))
        val loaded = db.questionDao().byId(qid)
        assertNotNull(loaded)
        assertEquals("1+1=?", loaded!!.stemText)
        assertEquals(2.5f, loaded.easeFactor, 0.001f)
        assertEquals(1, db.questionDao().activeCount())
    }

    @Test
    fun todayQueueFiltersDeletedAndNotDue() = runBlocking {
        val now = 10 * day
        db.questionDao().insert(question(dueAt = now - 1, stem = "到期A"))
        db.questionDao().insert(question(dueAt = now - day, stem = "到期B"))
        db.questionDao().insert(question(dueAt = now + 1, stem = "未到期"))
        db.questionDao().insert(question(dueAt = now - 1, stem = "已删除", deletedAt = now))

        val queue = db.questionDao().dueQueue(now, limit = 30)
        assertEquals(listOf("到期B", "到期A"), queue.map { it.stemText })
    }

    @Test
    fun dueQueueRespectsLimit() = runBlocking {
        repeat(5) { i -> db.questionDao().insert(question(dueAt = i.toLong(), stem = "Q$i")) }
        assertEquals(3, db.questionDao().dueQueue(now = 100L, limit = 3).size)
    }

    @Test
    fun softDeleteRestoreAndPurge() = runBlocking {
        val id = db.questionDao().insert(question())
        db.questionDao().softDelete(id, at = 2000L)
        assertEquals(0, db.questionDao().activeCount())
        assertEquals(1, db.questionDao().trash().size)
        assertNull(db.questionDao().page().firstOrNull())

        db.questionDao().restore(id, at = 3000L)
        assertEquals(1, db.questionDao().activeCount())
        assertEquals(0, db.questionDao().trash().size)

        db.questionDao().softDelete(id, at = 4000L)
        db.questionDao().purge(id)
        assertNull(db.questionDao().byId(id))
    }

    @Test
    fun searchMatchesChineseKeyword() = runBlocking {
        db.questionDao().insert(question(stem = "已知函数 f(x)=x²+1", createdAt = 1))
        db.questionDao().insert(question(stem = "阅读下面的文字", createdAt = 2))
        val hits = db.questionDao().search("函数")
        assertEquals(1, hits.size)
        assertEquals("已知函数 f(x)=x²+1", hits[0].stemText)
    }

    @Test
    fun reviewLogsArePersisted() = runBlocking {
        val id = db.questionDao().insert(question())
        db.reviewLogDao().insert(
            ReviewLogEntity(
                questionId = id,
                reviewedAt = 5000L,
                rating = 5,
                prevIntervalDays = 0,
                newIntervalDays = 1,
                elapsedMs = 3200L,
            ),
        )
        val logs = db.reviewLogDao().forQuestion(id)
        assertEquals(1, logs.size)
        assertEquals(5, logs[0].rating)
        assertEquals(1, db.reviewLogDao().countSince(5000L))
    }

    @Test
    fun tagsLinkAndList() = runBlocking {
        val qid = db.questionDao().insert(question())
        val tagId = db.tagDao().insert(TagEntity(name = "易错", colorArgb = 0xFFFF0000.toInt()))
        db.tagDao().link(QuestionTagCrossRef(qid, tagId))
        db.tagDao().link(QuestionTagCrossRef(qid, tagId)) // IGNORE 不报错

        val tags = db.tagDao().tagsForQuestion(qid)
        assertEquals(listOf("易错"), tags.map { it.name })
        assertEquals(1, db.tagDao().questionsWithTag(tagId).size)

        db.tagDao().unlink(QuestionTagCrossRef(qid, tagId))
        assertTrue(db.tagDao().tagsForQuestion(qid).isEmpty())
    }

    @Test
    fun ocrJobLifecycle() = runBlocking {
        val id = db.ocrJobDao().insert(
            OcrJobEntity(
                imageUri = "file:///a.jpg",
                status = OcrJobStatuses.QUEUED,
                engineId = "mlkit-chinese",
                createdAt = 1L,
                updatedAt = 1L,
            ),
        )
        val job = db.ocrJobDao().byId(id)!!
        db.ocrJobDao().update(
            job.copy(status = OcrJobStatuses.DONE, rawJson = "[]", updatedAt = 2L),
        )
        assertEquals(OcrJobStatuses.DONE, db.ocrJobDao().byId(id)?.status)
        assertEquals(1, db.ocrJobDao().byStatus(OcrJobStatuses.DONE).size)
        assertEquals(id, db.ocrJobDao().latest()?.id)
    }

    @Test
    fun searchTreatsSymbolsInProblemTextAsLiterals() = runBlocking {
        val dao = db.questionDao()
        val percent = dao.insert(question(stem = "增长 5%"))
        val subscript = dao.insert(question(stem = "递推式").copy(answerText = "a_n"))
        val factorial = dao.insert(question(stem = "混合运算").copy(analysisText = "N!_%"))
        dao.insert(question(stem = "增长 50，an"))

        val expectedMatches = mapOf(
            "%" to setOf(percent, factorial),
            "_" to setOf(subscript, factorial),
            "n!_%" to setOf(factorial),
            "A_N" to setOf(subscript),
        )
        for ((keyword, ids) in expectedMatches) {
            assertEquals(ids, dao.search(keyword).map { it.id }.toSet())
            assertEquals(ids, dao.filterFlow(keyword, null, 20).first().map { it.id }.toSet())
        }
    }

    @Test
    fun filterByKeywordAndSubject() = runBlocking {
        val math = db.subjectDao().insert(SubjectEntity(name = "数学", colorArgb = 1, sortOrder = 1))
        val chinese = db.subjectDao().insert(SubjectEntity(name = "语文", colorArgb = 2, sortOrder = 2))
        db.questionDao().insert(question(subjectId = math, stem = "已知函数 f(x)=x+1", createdAt = 1))
        db.questionDao().insert(question(subjectId = chinese, stem = "阅读理解短文", createdAt = 2))

        assertEquals(1, db.questionDao().filterFlow("函数", null, 10).first().size)
        assertEquals(1, db.questionDao().filterFlow("", math, 10).first().size)
        assertEquals(2, db.questionDao().filterFlow("", null, 10).first().size)
        assertEquals(0, db.questionDao().filterFlow("不存在的词", null, 10).first().size)
    }

    @Test
    fun trashFlowAndPurgeAll() = runBlocking {
        val a = db.questionDao().insert(question(stem = "A"))
        val b = db.questionDao().insert(question(stem = "B"))
        db.questionDao().softDelete(a, 1)
        db.questionDao().softDelete(b, 2)
        assertEquals(2, db.questionDao().trashFlow().first().size)
        assertEquals(0, db.questionDao().activeCount())
        db.questionDao().purgeAllTrash()
        assertEquals(0, db.questionDao().trashFlow().first().size)
    }

    @Test
    fun pagingIsStableByCreatedAtDesc() = runBlocking {
        repeat(25) { i -> db.questionDao().insert(question(createdAt = i.toLong(), stem = "Q$i")) }
        val first = db.questionDao().page(limit = 20, offset = 0)
        val second = db.questionDao().page(limit = 20, offset = 20)
        assertEquals(20, first.size)
        assertEquals(5, second.size)
        assertEquals("Q24", first[0].stemText)
        assertEquals("Q0", second.last().stemText)
    }
}
