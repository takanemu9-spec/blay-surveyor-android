package com.blay.surveyor

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.viewmodel.compose.viewModel
import com.blay.surveyor.data.SurveyDatabase
import com.blay.surveyor.data.SurveyRepository
import com.blay.surveyor.feature.dashboard.DashboardScreen
import com.blay.surveyor.feature.dashboard.DashboardViewModel
import com.blay.surveyor.ui.theme.BlaySurveyorTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val database = SurveyDatabase.getInstance(applicationContext)
        val repository = SurveyRepository(database.projectDao())
        setContent {
            BlaySurveyorTheme {
                val vm: DashboardViewModel = viewModel(
                    factory = DashboardViewModel.factory(repository)
                )
                DashboardScreen(viewModel = vm)
            }
        }
    }
}
