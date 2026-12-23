package com.blay.surveyor.data

class SurveyRepository(private val dao: ProjectDao) {
    val projects = dao.observeAll()
    val projectCount = dao.observeCount()

    suspend fun createProject(name: String, location: String) {
        dao.insert(ProjectEntity(name = name.trim(), location = location.trim()))
    }
}
