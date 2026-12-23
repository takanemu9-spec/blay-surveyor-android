package com.blay.surveyor.feature.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.blay.surveyor.data.ProjectEntity
import com.blay.surveyor.data.SurveyRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DashboardViewModel(private val repository: SurveyRepository) : ViewModel() {
    val projects = repository.projects.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList()
    )
    val projectCount = repository.projectCount.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), 0
    )

    fun addProject(name: String, location: String) {
        if (name.isBlank()) return
        viewModelScope.launch { repository.createProject(name, location) }
    }

    companion object {
        fun factory(repository: SurveyRepository) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return DashboardViewModel(repository) as T
            }
        }
    }
}
