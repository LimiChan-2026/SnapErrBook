package com.cuotiben.app.navigation

object Routes {
    const val SCAN = "scan"
    const val QUESTIONS = "questions"
    const val REVIEW = "review"
    const val SETTINGS = "settings"
    const val CROP = "crop"
    const val CAMERA = "camera"
    const val RESULT = "result"
    const val EDIT = "edit/{index}"

    const val QUESTION_DETAIL = "question/{id}"
    const val SUBJECTS = "manage/subjects"
    const val TAGS = "manage/tags"
    const val TRASH = "manage/trash"
    const val EXPORT = "export"
    const val BACKUP = "backup"
    const val AI_SETTINGS = "ai-settings"
    const val PROBE = "debug-ocr-probe"

    fun edit(index: Int): String = "edit/$index"
    fun question(id: Long): String = "question/$id"
}
