package com.example.teqruta.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.teqruta.ui.viewmodel.ViajeViewModel
import java.text.NumberFormat
import java.util.Locale

@Composable
fun FormScreen(
    viewModel: ViajeViewModel,
    onNavigateToList: () -> Unit
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsState()

    val kmValidos = state.odometro.toDoubleOrNull() ?: 0.0
    val costoEstimado = (kmValidos * 350).toInt()
    val formatoMoneda = remember { NumberFormat.getNumberInstance(Locale("es", "CL")) }

    val gpsCapturado = state.latitud != 0.0
    val fotoCapturada = state.fotoRuta.isNotBlank()
    val colorConfirmado = Color(0xFF2E7D32)

    LaunchedEffect(state.isGuardadoExitoso) {
        if (state.isGuardadoExitoso) {
            val msg = state.mensajeSync ?: "¡Viaje registrado!"
            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            viewModel.resetGuardado()
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap: Bitmap? ->
        if (bitmap != null) {
            viewModel.onPhotoCaptured("foto_${System.currentTimeMillis()}.jpg")
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) cameraLauncher.launch(null)
        else Toast.makeText(context, "Se requiere permiso de cámara", Toast.LENGTH_SHORT).show()
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) viewModel.onLocationCaptured(-33.4489, -70.6693)
        else Toast.makeText(context, "Se requiere permiso de ubicación", Toast.LENGTH_SHORT).show()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Registrar Traslado",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Ingrese los datos del vehículo para calcular costos y sincronizar",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(4.dp))

        OutlinedTextField(
            value = state.odometro,
            onValueChange = { viewModel.onOdometroChange(it) },
            label = { Text("Odómetro actual (km)") },
            leadingIcon = { Icon(Icons.Default.DirectionsCar, contentDescription = null) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            isError = state.odometroError != null,
            supportingText = {
                state.odometroError?.let {
                    Text(text = it, color = MaterialTheme.colorScheme.error)
                }
            },
            modifier = Modifier.fillMaxWidth()
        )

        // Tarjeta animada de Viático
        AnimatedVisibility(
            visible = kmValidos > 0.0,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Viático Estimado ($350/km)",
                            style = MaterialTheme.typography.labelMedium
                        )
                        Text(
                            text = "$kmValidos km registrados",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Text(
                        text = "$${formatoMoneda.format(costoEstimado)} CLP",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Botón Ubicación GPS
        Button(
            onClick = {
                val hasPermission = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_FINE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED

                if (hasPermission) viewModel.onLocationCaptured(-33.4489, -70.6693)
                else locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
            },
            colors = ButtonDefaults.buttonColors(
                containerColor = if (gpsCapturado) colorConfirmado else MaterialTheme.colorScheme.primary
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = if (gpsCapturado) Icons.Default.CheckCircle else Icons.Default.LocationOn,
                contentDescription = null
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(if (gpsCapturado) "Ubicación GPS Capturada" else "Capturar Ubicación GPS")
        }

        // Tarjeta API Externa Open-Meteo
        AnimatedVisibility(visible = gpsCapturado) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Cloud,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                    Column {
                        Text(
                            text = "Clima en Ruta (API Open-Meteo)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (state.cargandoClima) "Consultando estación meteorológica..."
                            else "${state.climaActual ?: ""} • GPS (${state.latitud}, ${state.longitud})",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }

        state.gpsError?.let {
            Text(text = it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }

        // Botón Cámara
        Button(
            onClick = {
                val hasPermission = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.CAMERA
                ) == PackageManager.PERMISSION_GRANTED

                if (hasPermission) cameraLauncher.launch(null)
                else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            },
            colors = ButtonDefaults.buttonColors(
                containerColor = if (fotoCapturada) colorConfirmado else MaterialTheme.colorScheme.primary
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = if (fotoCapturada) Icons.Default.CheckCircle else Icons.Default.CameraAlt,
                contentDescription = null
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(if (fotoCapturada) "Foto del Odómetro Lista" else "Tomar Foto del Odómetro")
        }
        state.fotoError?.let {
            Text(text = it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }

        Spacer(modifier = Modifier.height(8.dp))

        Button(
            onClick = { viewModel.guardarViaje() },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Guardar y Sincronizar Viaje")
        }

        OutlinedButton(
            onClick = {
                viewModel.cargarViajesRemotos()
                onNavigateToList()
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Ver Historial y Nube (Spring Boot)")
        }
    }
}