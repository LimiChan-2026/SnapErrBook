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

    fun edit(index: Int): String = "edit/$index"
}
