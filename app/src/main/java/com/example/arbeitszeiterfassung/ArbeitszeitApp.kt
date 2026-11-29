package com.example.arbeitszeiterfassung

import android.app.Application
import com.example.arbeitszeiterfassung.data.ArbeitszeitRepository
import com.example.arbeitszeiterfassung.data.DatenSpeicher

class ArbeitszeitApp : Application() {
    val repository: ArbeitszeitRepository by lazy { ArbeitszeitRepository(DatenSpeicher(this)) }
}
