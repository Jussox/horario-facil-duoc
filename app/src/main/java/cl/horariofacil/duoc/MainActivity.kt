package cl.horariofacil.duoc

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { HorarioFacilApp() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HorarioFacilApp() {
    var selectedName by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf("Importa el Excel de oferta académica para comenzar.") }
    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedName = uri.lastPathSegment?.substringAfterLast('/') ?: "Archivo Excel seleccionado"
            message = "Archivo seleccionado. La lectura y validación del formato se incorporarán en la siguiente etapa."
        }
    }

    MaterialTheme(colorScheme = lightColorScheme(
        primary = androidx.compose.ui.graphics.Color(0xFF174A78),
        secondary = androidx.compose.ui.graphics.Color(0xFF55A9D8)
    )) {
        Scaffold(
            topBar = {
                TopAppBar(title = { Text("Horario Fácil") })
            }
        ) { padding ->
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Text("Duoc UC", style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary)
                    Text("Organiza tus ramos y encuentra una combinación de horarios que te acomode.",
                        style = MaterialTheme.typography.bodyLarge)
                }
                item {
                    Card {
                        Column(Modifier.fillMaxWidth().padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("1. Carga tu Excel", style = MaterialTheme.typography.titleLarge)
                            Text("Selecciona el archivo .xlsx que descargaste de Duoc UC. Se trabajará de forma local en el teléfono.")
                            Button(onClick = { picker.launch(arrayOf(
                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                "application/vnd.ms-excel",
                                "*/*"
                            )) }, modifier = Modifier.fillMaxWidth()) {
                                Text("Seleccionar Excel")
                            }
                            selectedName?.let {
                                Text("Archivo: $it", style = MaterialTheme.typography.bodyMedium)
                                OutlinedButton(onClick = {
                                    selectedName = null
                                    message = "Archivo quitado. Puedes seleccionar otro Excel."
                                }, modifier = Modifier.fillMaxWidth()) {
                                    Text("Quitar archivo")
                                }
                            }
                        }
                    }
                }
                item {
                    Card {
                        Column(Modifier.fillMaxWidth().padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("2. Genera tus alternativas", style = MaterialTheme.typography.titleLarge)
                            Text("La siguiente etapa incorporará la lectura de asignaturas, secciones y bloques horarios, junto con la detección de cruces.")
                            Button(onClick = { message = if (selectedName == null)
                                "Primero selecciona un archivo Excel."
                                else "El archivo está seleccionado; todavía falta implementar el lector de Excel y el generador de combinaciones." },
                                enabled = selectedName != null,
                                modifier = Modifier.fillMaxWidth()) {
                                Text("Generar horarios")
                            }
                        }
                    }
                }
                item {
                    Text(message, style = MaterialTheme.typography.bodyMedium)
                }
                item {
                    Text("Los archivos no se guardan como historial. Puedes quitarlos para seleccionar otro.",
                        style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
