package com.blay.surveyor.feature.dashboard

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.blay.surveyor.data.ProjectEntity
import com.blay.surveyor.feature.cad.CadWorkspaceScreen
import com.blay.surveyor.feature.map.MapWorkspaceScreen

private data class Tool(val name: String, val detail: String, val icon: ImageVector)

private val tools = listOf(
    Tool("Coordinate Calculator", "Koordinat & azimuth", Icons.Default.Calculate),
    Tool("Total Station Data", "Input dan olah data TS", Icons.Default.Tune),
    Tool("Traverse & Leveling", "Poligon dan waterpass", Icons.Default.Timeline),
    Tool("Road Engineering", "Geometri jalan", Icons.Default.AddRoad),
    Tool("GPS & Mapping", "Peta dan orthophoto", Icons.Default.Map),
    Tool("BLAY CAD", "Drafting dan DXF", Icons.Default.Edit),
    Tool("Reports", "Laporan pengukuran", Icons.Default.Description)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(viewModel: DashboardViewModel) {
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val count by viewModel.projectCount.collectAsStateWithLifecycle()
    var add by remember { mutableStateOf(false) }
    var cad by remember { mutableStateOf(false) }
    var map by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<Tool?>(null) }

    if (cad) {
        CadWorkspaceScreen { cad = false }
        return
    }
    if (map) {
        MapWorkspaceScreen { map = false }
        return
    }
    if (selected != null) {
        val tool = selected!!
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(tool.name) },
                    navigationIcon = {
                        TextButton(onClick = { selected = null }) { Text("Kembali") }
                    }
                )
            }
        ) { padding ->
            Column(
                Modifier.fillMaxSize().padding(padding).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Icon(tool.icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(48.dp))
                Text(tool.name, style = MaterialTheme.typography.headlineSmall)
                Text(tool.detail)
                ElevatedCard {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Modul dalam pengembangan", style = MaterialTheme.typography.titleMedium)
                        Text("Menu sudah terhubung. Mesin input, perhitungan, validasi, riwayat, dan ekspor khusus modul ini belum tersedia. Belum ada hasil ukur yang diklaim tersimpan.")
                    }
                }
            }
        }
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(title = {
                Column {
                    Text("BLAY SURVEYOR")
                    Text("FIELD ENGINEERING TOOLBOX", style = MaterialTheme.typography.labelSmall)
                }
            })
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { add = true }) {
                Icon(Icons.Default.Add, "Buat proyek")
            }
        }
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                ElevatedCard(Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.fillMaxWidth().padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("WORKSPACE", color = MaterialTheme.colorScheme.primary)
                            Text("$count proyek", style = MaterialTheme.typography.headlineMedium)
                            Text("Pusat kerja survei lapangan")
                        }
                        Icon(Icons.Default.Straighten, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(42.dp))
                    }
                }
            }
            item { Text("TOOLS SURVEY", style = MaterialTheme.typography.titleMedium) }
            item {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.fillMaxWidth().heightIn(max = 650.dp),
                    userScrollEnabled = false,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(tools.size) { index ->
                        val tool = tools[index]
                        ElevatedCard(
                            onClick = {
                                when (tool.name) {
                                    "BLAY CAD" -> cad = true
                                    "GPS & Mapping" -> map = true
                                    else -> selected = tool
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(142.dp),
                            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Column(
                                Modifier.fillMaxSize().padding(14.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Icon(tool.icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                                Column {
                                    Text(tool.name, style = MaterialTheme.typography.titleSmall)
                                    Text(tool.detail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
            item { Text("PROYEK TERSIMPAN", style = MaterialTheme.typography.titleMedium) }
            if (projects.isEmpty()) {
                item { Text("Belum ada proyek. Tekan + untuk membuat proyek pertama.") }
            } else {
                items(projects, key = { it.id }) { project -> ProjectRow(project) }
            }
        }
    }

    if (add) {
        NewProjectDialog(
            onDismiss = { add = false },
            onCreate = { name, location ->
                viewModel.addProject(name, location)
                add = false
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
            TextButton(onClick = { onCreate(name, location) }, enabled = name.isNotBlank()) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}
