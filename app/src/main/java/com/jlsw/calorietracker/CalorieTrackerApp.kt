package com.jlsw.calorietracker

import android.app.Application

class CalorieTrackerApp : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}
