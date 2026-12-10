package com.jlsw.calorietracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.jlsw.calorietracker.ui.navigation.AppNavHost
import com.jlsw.calorietracker.ui.theme.CalorieTrackerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as CalorieTrackerApp).container
        setContent {
            CalorieTrackerTheme {
                AppNavHost(container = container)
            }
        }
    }
}
