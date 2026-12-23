package com.blay.surveyor.feature.dashboard

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.blay.surveyor.data.ProjectEntity
import com.blay.surveyor.feature.cad.CadWorkspaceScreen
import com.blay.surveyor.feature.map.MapWorkspaceScreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(viewModel: DashboardViewModel) {
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val count by viewModel.projectCount.collectAsStateWithLifecycle()
    var showDialog by remember { mutableStateOf(false) }
    var showCad by remember { mutableStateOf(false) }
    var showMap by remember { mutableStateOf(false) }

    if (showCad) {
        CadWorkspaceScreen(onBack = { showCad = false })
        return
    }
    if (showMap) {
        MapWorkspaceScreen(onBack = { showMap = false })
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("BLAY SURVEYOR")
                        Text("FIELD ENGINEERING TOOLBOX", style = MaterialTheme.typography.labelSmall)
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showDialog = true }) { Text("+") }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                ElevatedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(18.dp)) {
                        Text("WORKSPACE", style = MaterialTheme.typography.labelMedium)
                        Text("$count proyek tersimpan", style = MaterialTheme.typography.headlineSmall)
                        Text("Data disimpan secara lokal di perangkat.")
                    }
                }
            }
            item { Text("TOOLS", style = MaterialTheme.typography.titleMedium) }
            items(listOf("Coordinate Calculator", "Total Station Data", "Traverse & Leveling", "Road Engineering", "GPS & Mapping", "BLAY CAD", "Reports")) { tool ->
                OutlinedCard(
                    onClick = { if (tool == "BLAY CAD") showCad = true else if (tool == "GPS & Mapping") showMap = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(tool)
                        Text(if (tool == "BLAY CAD" || tool == "GPS & Mapping") "OPEN" else "V1")
                    }
                }
            }
            item { Text("PROJECTS", style = MaterialTheme.typography.titleMedium) }
            if (projects.isEmpty()) {
                item { Text("Belum ada proyek. Tekan + untuk membuat proyek pertama.") }
            } else {
                items(projects, key = { it.id }) { project ->
                    ProjectRow(project)
                }
            }
        }
    }

    if (showDialog) {
        NewProjectDialog(
            onDismiss = { showDialog = false },
            onCreate = { name, location ->
                viewModel.addProject(name, location)
                showDialog = false
            }
        )
    }
}

@Composable
private fun ProjectRow(project: ProjectEntity) {
    ElevatedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp)) {
            Text(project.name, style = MaterialTheme.typography.titleMedium)
            if (project.location.isNotBlank()) Text(project.location, style = MaterialTheme.typography.bodySmall)
            Text(project.projectType, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun NewProjectDialog(onDismiss: () -> Unit, onCreate: (String, String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Proyek baru") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Nama proyek") }, singleLine = true)
                OutlinedTextField(location, { location = it }, label = { Text("Lokasi") }, singleLine = true)
            }
        },
        confirmButton = {
            TextButton(onClick = { onCreate(name, location) }, enabled = name.isNotBlank()) {
                Text("Simpan")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}
