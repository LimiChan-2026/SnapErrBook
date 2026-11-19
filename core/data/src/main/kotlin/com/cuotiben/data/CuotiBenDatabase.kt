package com.cuotiben.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.cuotiben.data.dao.OcrJobDao
import com.cuotiben.data.dao.QuestionDao
import com.cuotiben.data.dao.ReviewLogDao
import com.cuotiben.data.dao.SubjectDao
import com.cuotiben.data.dao.TagDao
import com.cuotiben.data.entity.OcrJobEntity
import com.cuotiben.data.entity.QuestionEntity
import com.cuotiben.data.entity.QuestionTagCrossRef
import com.cuotiben.data.entity.ReviewLogEntity
import com.cuotiben.data.entity.SubjectEntity
import com.cuotiben.data.entity.TagEntity

@Database(
    entities = [
        SubjectEntity::class,
        QuestionEntity::class,
        ReviewLogEntity::class,
        TagEntity::class,
        QuestionTagCrossRef::class,
        OcrJobEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class CuotiBenDatabase : RoomDatabase() {
    abstract fun subjectDao(): SubjectDao
    abstract fun questionDao(): QuestionDao
    abstract fun reviewLogDao(): ReviewLogDao
    abstract fun tagDao(): TagDao
    abstract fun ocrJobDao(): OcrJobDao

    companion object {
        const val NAME = "cuotiben.db"

        fun build(context: Context): CuotiBenDatabase =
            Room.databaseBuilder(context.applicationContext, CuotiBenDatabase::class.java, NAME)
                .build()
    }
}
