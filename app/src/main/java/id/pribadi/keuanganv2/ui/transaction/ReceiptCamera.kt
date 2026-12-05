package id.pribadi.keuanganv2.ui.transaction

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import id.pribadi.keuanganv2.ui.theme.FinanceColors
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
internal fun ReceiptCamera(onClose: () -> Unit, onCapture: (Uri, File) -> Unit) {
    val context = LocalContext.current
    var permission by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { permission = it }
    var busy by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = { if (!busy) onClose() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(Modifier.fillMaxSize()) {
            if (permission) {
                CameraView(busy, { busy = it }, onClose, onCapture)
            } else {
                Column(
                    Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("Izinkan kamera untuk memindai struk.")
                    Button(onClick = { request.launch(Manifest.permission.CAMERA) }, colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = FinanceColors.AccentFill, contentColor = FinanceColors.OnAccentFill)) { Text("Izinkan kamera") }
                    TextButton(onClick = onClose) { Text("Kembali") }
                }
            }
        }
    }
}

@Composable
private fun CameraView(
    busy: Boolean,
    onBusy: (Boolean) -> Unit,
    onClose: () -> Unit,
    onCapture: (Uri, File) -> Unit,
) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val camera = remember { LifecycleCameraController(context).apply { setEnabledUseCases(CameraController.IMAGE_CAPTURE) } }
    var ready by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var flash by remember { mutableStateOf(false) }

    DisposableEffect(camera, lifecycle) {
        val executor = ContextCompat.getMainExecutor(context)
        val initialization = camera.initializationFuture
        var active = true
        initialization.addListener({
            if (active) {
                ready = runCatching {
                    initialization.get()
                    camera.bindToLifecycle(lifecycle)
                }.isSuccess
                if (!ready) error = "Kamera tidak tersedia."
            }
        }, executor)
        onDispose {
            active = false
            camera.unbind()
        }
    }

    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Pindai struk", style = MaterialTheme.typography.titleLarge)
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            AndroidView(
                factory = { viewContext ->
                    PreviewView(viewContext).apply {
                        implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                        controller = camera
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                Modifier.fillMaxWidth(0.70f).size(height = 280.dp, width = 200.dp)
                    .border(2.dp, MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f), RoundedCornerShape(16.dp)),
            )
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = onClose, enabled = !busy) { Text("Batal") }
            IconButton(
                onClick = {
                    flash = !flash
                    camera.imageCaptureFlashMode = if (flash) ImageCapture.FLASH_MODE_ON else ImageCapture.FLASH_MODE_OFF
                },
                enabled = ready && !busy,
            ) {
                Icon(
                    if (flash) Icons.Filled.FlashOn else Icons.Filled.FlashOff,
                    contentDescription = if (flash) "Nonaktifkan lampu kilat" else "Aktifkan lampu kilat",
                )
            }
            Button(
                enabled = ready && !busy,
                onClick = {
                    onBusy(true)
                    scope.launch {
                        val file = withContext(Dispatchers.IO) {
                            runCatching {
                                val directory = File(context.cacheDir, "scanner").apply { mkdirs() }
                                File.createTempFile("receipt-", ".jpg", directory)
                            }.getOrNull()
                        }
                        if (file == null) {
                            onBusy(false)
                            error = "Penyimpanan foto tidak tersedia."
                            return@launch
                        }
                        camera.takePicture(
                            ImageCapture.OutputFileOptions.Builder(file).build(),
                            ContextCompat.getMainExecutor(context),
                            object : ImageCapture.OnImageSavedCallback {
                                override fun onImageSaved(result: ImageCapture.OutputFileResults) {
                                    onBusy(false)
                                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
                                    onCapture(uri, file)
                                }

                                override fun onError(exception: ImageCaptureException) {
                                    scope.launch(Dispatchers.IO) { file.delete() }
                                    onBusy(false)
                                    error = "Foto belum bisa diambil."
                                }
                            },
                        )
                    }
                },
                modifier = Modifier.weight(1f),
            ) { Text("Ambil foto") }
        }
    }
}
