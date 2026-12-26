package com.coc.th18ai

import android.app.Application
import com.coc.th18ai.data.local.AppDatabase
import com.coc.th18ai.data.repository.Th18Repository
import com.coc.th18ai.vision.TfliteDefenseDetector

class Th18Application : Application() {
    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val repository: Th18Repository by lazy { Th18Repository(database) }
    val tfliteDetector: TfliteDefenseDetector by lazy { TfliteDefenseDetector(this) }

    override fun onTerminate() {
        tfliteDetector.close()
        super.onTerminate()
    }
}
