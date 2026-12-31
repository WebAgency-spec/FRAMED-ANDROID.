package com.webagency.framed

import android.content.ContentValues
import android.content.Context
import android.provider.MediaStore
import android.view.ViewGroup
import android.widget.Toast
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FlipCameraAndroid
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Ink = Color(0xFF10110F)
private val Paper = Color(0xFFF3F0E8)
private val Muted = Color(0xFFA8A79E)
private val Accent = Color(0xFFD6C7A5)

@Composable
fun CameraScreen() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var previewView by remember { mutableStateOf<PreviewView?>(null) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var showGrid by remember { mutableStateOf(true) }
    var frontCamera by remember { mutableStateOf(false) }

    LaunchedEffect(previewView, frontCamera) {
        val view = previewView ?: return@LaunchedEffect
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            val provider = future.get()
            val preview = Preview.Builder().build().also {
                it.surfaceProvider = view.surfaceProvider
            }
            val capture = ImageCapture.Builder()
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                .build()
            try {
                provider.unbindAll()
                provider.bindToLifecycle(
                    lifecycleOwner,
                    if (frontCamera) CameraSelector.DEFAULT_FRONT_CAMERA
                    else CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    capture
                )
                imageCapture = capture
            } catch (_: Exception) {
                Toast.makeText(context, "Camera could not start", Toast.LENGTH_SHORT).show()
            }
        }, ContextCompat.getMainExecutor(context))
    }

    Box(Modifier.fillMaxSize().background(Ink)) {
        AndroidView(
            factory = { ctx ->
                PreviewView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                    implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                    previewView = this
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        if (showGrid) CompositionGrid(Modifier.fillMaxSize())

        Column(Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("FRAMED", color = Paper, fontWeight = FontWeight.Bold)
                    Text("FIND THE SHOT.", color = Muted,
                        style = androidx.compose.material3.MaterialTheme.typography.labelSmall)
                }
                Text("PHOTO  ·  AUTO", color = Paper,
                    style = androidx.compose.material3.MaterialTheme.typography.labelMedium)
            }

            Spacer(Modifier.weight(1f))

            Box(
                Modifier.align(Alignment.CenterHorizontally)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xCC10110F))
                    .border(1.dp, Color(0x66F3F0E8), RoundedCornerShape(18.dp))
                    .padding(horizontal = 16.dp, vertical = 11.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("COMPOSITION GUIDE", color = Accent,
                        style = androidx.compose.material3.MaterialTheme.typography.labelSmall)
                    Text("Place your subject near an intersection",
                        color = Paper, style = androidx.compose.material3.MaterialTheme.typography.bodySmall)
                }
            }

            Spacer(Modifier.weight(1f))

            Row(
                Modifier.fillMaxWidth().padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { showGrid = !showGrid }) {
                    Icon(Icons.Default.GridOn, "Toggle grid", tint = if (showGrid) Accent else Paper)
                }
                Box(
                    Modifier.size(76.dp).clip(CircleShape)
                        .background(Paper).border(5.dp, Color(0x66FFFFFF), CircleShape)
                        .clickable { capturePhoto(context, imageCapture) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.PhotoCamera, "Take photo", tint = Ink,
                        modifier = Modifier.size(30.dp))
                }
                IconButton(onClick = { frontCamera = !frontCamera }) {
                    Icon(Icons.Default.FlipCameraAndroid, "Switch camera", tint = Paper)
                }
            }
            Text("FRAMING ASSIST  ·  EARLY ACCESS", color = Muted,
                modifier = Modifier.align(Alignment.CenterHorizontally),
                style = androidx.compose.material3.MaterialTheme.typography.labelSmall)
        }
    }
}

private fun capturePhoto(context: Context, capture: ImageCapture?) {
    if (capture == null) {
        Toast.makeText(context, "Camera is still starting", Toast.LENGTH_SHORT).show()
        return
    }
    val name = "FRAMED_" + SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
    val values = ContentValues().apply {
        put(MediaStore.MediaColumns.DISPLAY_NAME, "$name.jpg")
        put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
        put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Framed")
    }
    val output = ImageCapture.OutputFileOptions.Builder(
        context.contentResolver,
        MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
        values
    ).build()
    capture.takePicture(output, ContextCompat.getMainExecutor(context),
        object : ImageCapture.OnImageSavedCallback {
            override fun onImageSaved(result: ImageCapture.OutputFileResults) {
                Toast.makeText(context, "Saved to Pictures/Framed", Toast.LENGTH_SHORT).show()
            }
            override fun onError(exception: ImageCaptureException) {
                Toast.makeText(context, "Could not save photo", Toast.LENGTH_SHORT).show()
            }
        })
}

@Composable
private fun CompositionGrid(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val line = Color(0x99FFFFFF)
        val stroke = 1.dp.toPx()
        val thirdX = size.width / 3f
        val thirdY = size.height / 3f
        for (i in 1..2) {
            drawLine(line, Offset(thirdX * i, 0f), Offset(thirdX * i, size.height), stroke)
            drawLine(line, Offset(0f, thirdY * i), Offset(size.width, thirdY * i), stroke)
        }
        val length = 26.dp.toPx()
        val inset = 28.dp.toPx()
        val corners = listOf(
            Triple(inset, inset, 0), Triple(size.width - inset, inset, 1),
            Triple(inset, size.height - inset, 2), Triple(size.width - inset, size.height - inset, 3)
        )
        corners.forEach { (x, y, index) ->
            val sx = if (index == 0 || index == 2) 1f else -1f
            val sy = if (index == 0 || index == 1) 1f else -1f
            drawLine(Paper, Offset(x, y), Offset(x + sx * length, y), 2.dp.toPx(), cap = StrokeCap.Round)
            drawLine(Paper, Offset(x, y), Offset(x, y + sy * length), 2.dp.toPx(), cap = StrokeCap.Round)
        }
    }
}
