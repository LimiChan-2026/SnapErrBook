package com.cuotiben.app

import android.content.Context
import com.cuotiben.data.CuotiBenDatabase
import com.cuotiben.data.repository.OcrJobRepositoryImpl
import com.cuotiben.data.repository.QuestionRepositoryImpl
import com.cuotiben.data.repository.ReviewRepositoryImpl
import com.cuotiben.data.repository.SubjectRepositoryImpl
import com.cuotiben.data.repository.TagRepositoryImpl
import com.cuotiben.domain.repository.OcrJobRepository
import com.cuotiben.domain.repository.QuestionRepository
import com.cuotiben.domain.repository.ReviewRepository
import com.cuotiben.domain.repository.SubjectRepository
import com.cuotiben.domain.repository.TagRepository
import com.cuotiben.ocr.MlKitOcrEngine
import com.cuotiben.ocr.OcrEngine
import com.cuotiben.segmentation.QuestionSegmenter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * 手工依赖容器（不引入 Hilt）。持有 DB / 仓库 / OCR 引擎单例。
 */
class AppContainer(context: Context) {

    val appContext = context.applicationContext

    private val database = CuotiBenDatabase.build(appContext)

    val questionRepository: QuestionRepository = QuestionRepositoryImpl(database.questionDao())
    val subjectRepository: SubjectRepository = SubjectRepositoryImpl(database.subjectDao())
    val ocrJobRepository: OcrJobRepository = OcrJobRepositoryImpl(database.ocrJobDao())
    val tagRepository: TagRepository = TagRepositoryImpl(database.tagDao())
    val reviewRepository: ReviewRepository = ReviewRepositoryImpl(database.reviewLogDao())

    /** 便于 L3 测试替换为假引擎；生产代码不替换。 */
    var ocrEngine: OcrEngine = MlKitOcrEngine()
    val segmenter: QuestionSegmenter = QuestionSegmenter()

    /** L3 测试可替换为内存实现。 */
    var pendingImageStore: com.cuotiben.app.image.PendingImageStore =
        com.cuotiben.app.image.PendingImageStore(appContext)
    val imageStore = com.cuotiben.app.image.ImageStore(appContext)
    val draftSession = com.cuotiben.app.draft.DraftSessionStore(appContext)
    val reminderSettings = com.cuotiben.app.reminder.ReminderSettings(appContext)
    val backupManager = com.cuotiben.data.backup.BackupManager(database)
    val aiSettings = com.cuotiben.app.ai.AiSettings(appContext)
    val backupService by lazy { com.cuotiben.app.backup.BackupService(appContext, this) }
    val scanPipeline by lazy { com.cuotiben.app.scan.ScanPipeline(this) }

    val assets get() = appContext.assets
    val contentResolver get() = appContext.contentResolver

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    init {
        applicationScope.launch { subjectRepository.ensureDefaults() }
    }

    fun aiAnalyzer(): com.cuotiben.domain.ai.AiAnalyzer =
        if (aiSettings.isConfigured) {
            com.cuotiben.app.ai.OpenAiCompatibleAnalyzer(
                baseUrl = aiSettings.baseUrl,
                model = aiSettings.model,
                apiKey = aiSettings.apiKey,
            )
        } else {
            com.cuotiben.domain.ai.NoopAiAnalyzer()
        }

    fun scheduleReminder() = com.cuotiben.app.reminder.ReminderScheduler.schedule(appContext)

    fun cancelReminder() = com.cuotiben.app.reminder.ReminderScheduler.cancel(appContext)
}
