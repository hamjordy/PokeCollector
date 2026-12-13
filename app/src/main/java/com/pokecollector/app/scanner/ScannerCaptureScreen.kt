package com.pokecollector.app.scanner

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.io.File

/**
 * CameraX capture surface. It only captures a card photo; recognition remains
 * behind CardScanner and is deliberately not reported as available yet.
 */
@Composable
fun ScannerCaptureScreen(
    onImageCaptured: (CapturedCardImage) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var captureUseCase by remember { mutableStateOf<ImageCapture?>(null) }
    var cameraProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var capturing by remember { mutableStateOf(false) }
    var showLocalCaptureNotice by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasCameraPermission = granted }

    DisposableEffect(Unit) {
        onDispose { cameraProvider?.unbindAll() }
    }

    if (showLocalCaptureNotice) {
        AlertDialog(
            onDismissRequest = { showLocalCaptureNotice = false },
            title = { Text("Foto vastgelegd — niet verzonden") },
            text = {
                Text(
                    "Je kaartfoto is niet naar een server geüpload en niet aan je collectie toegevoegd. " +
                        "Het tijdelijke fotobestand is verwijderd. Kaartherkenning is in deze versie nog niet actief."
                )
            },
            confirmButton = {
                TextButton(onClick = { showLocalCaptureNotice = false }) {
                    Text("Begrepen")
                }
            }
        )
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("KAART SCANNEN", color = Color(0xFFB9ADFF))
        Text(
            "Leg één Pokémon-kaart volledig in beeld. Zorg voor scherpte en weinig reflectie.",
            color = Color(0xFFD0D5E4)
        )

        if (!hasCameraPermission) {
            OutlinedButton(onClick = {
                permissionLauncher.launch(Manifest.permission.CAMERA)
            }) {
                Text("Cameratoegang toestaan")
            }
        } else {
            AndroidView(
                modifier = Modifier.fillMaxWidth().height(420.dp)
                    .background(Color.Black, RoundedCornerShape(18.dp)),
                factory = { viewContext ->
                    PreviewView(viewContext).also { previewView ->
                        previewView.scaleType = PreviewView.ScaleType.FILL_CENTER
                        val providerFuture = ProcessCameraProvider.getInstance(viewContext)
                        providerFuture.addListener({
                            try {
                                val provider = providerFuture.get()
                                val preview = Preview.Builder().build().also {
                                    it.surfaceProvider = previewView.surfaceProvider
                                }
                                val imageCapture = ImageCapture.Builder()
                                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                                    .build()
                                provider.unbindAll()
                                provider.bindToLifecycle(
                                    lifecycleOwner,
                                    CameraSelector.DEFAULT_BACK_CAMERA,
                                    preview,
                                    imageCapture
                                )
                                cameraProvider = provider
                                captureUseCase = imageCapture
                                cameraError = null
                            } catch (error: Exception) {
                                cameraError = error.message ?: "Camera kon niet worden gestart."
                            }
                        }, ContextCompat.getMainExecutor(viewContext))
                    }
                }
            )

            Button(
                onClick = {
                    val useCase = captureUseCase ?: return@Button
                    capturing = true
                    val photoFile = File(context.cacheDir, "pokecollector-scan-${System.nanoTime()}.jpg")
                    val output = ImageCapture.OutputFileOptions.Builder(photoFile).build()
                    useCase.takePicture(
                        output,
                        ContextCompat.getMainExecutor(context),
                        object : ImageCapture.OnImageSavedCallback {
                            override fun onImageSaved(result: ImageCapture.OutputFileResults) {
                                try {
                                    val bytes = photoFile.readBytes()
                                    if (bytes.isNotEmpty()) {
                                        onImageCaptured(CapturedCardImage(bytes = bytes, mimeType = "image/jpeg"))
                                        showLocalCaptureNotice = true
                                    }
                                    else cameraError = "De gemaakte foto was leeg."
                                } catch (error: Exception) {
                                    cameraError = error.message ?: "Foto kon niet worden gelezen."
                                } finally {
                                    photoFile.delete()
                                    capturing = false
                                }
                            }

                            override fun onError(exception: ImageCaptureException) {
                                cameraError = exception.message ?: "Foto maken is mislukt."
                                photoFile.delete()
                                capturing = false
                            }
                        }
                    )
                },
                enabled = captureUseCase != null && !capturing,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (capturing) "Foto verwerken…" else "Maak kaartfoto")
            }
        }

        cameraError?.let { Text(it, color = Color(0xFFFF8B8B)) }
        Text(
            "Camera klaarzetten is nog geen kaartidentificatie. CardCorpus wordt in een volgende stap aangesloten.",
            color = Color(0xFFAAB3C8)
        )
    }
}
