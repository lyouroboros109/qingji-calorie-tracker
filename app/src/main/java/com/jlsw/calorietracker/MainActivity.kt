package com.jlsw.calorietracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jlsw.calorietracker.data.local.AppThemeMode
import com.jlsw.calorietracker.ui.navigation.AppNavHost
import com.jlsw.calorietracker.ui.theme.CalorieTrackerTheme
import kotlinx.coroutines.flow.map

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as CalorieTrackerApp).container
        val themeFlow = container.healthRepository.profileFlow.map { it.themeMode }
        setContent {
            val themeMode by themeFlow.collectAsStateWithLifecycle(initialValue = AppThemeMode.SYSTEM)
            CalorieTrackerTheme(themeMode = themeMode) {
                AppNavHost(container = container)
            }
        }
    }
}
