package com.dealblink.business.ui.components

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.canhub.cropper.CropImageView
import com.dealblink.shared.ui.components.AppButtonProgressIndicator
import com.dealblink.shared.ui.components.isCompactWidth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

@Composable
fun ImageCropDialog(
    sourceUri: Uri,
    title: String,
    aspectRatioX: Int,
    aspectRatioY: Int,
    targetWidth: Int,
    targetHeight: Int,
    onDismiss: () -> Unit,
    onImageReady: (Uri) -> Unit
) {
    val context = LocalContext.current
    val compact = isCompactWidth()
    val coroutineScope = rememberCoroutineScope()
    var cropImageView by remember { mutableStateOf<CropImageView?>(null) }
    var isPreparing by remember { mutableStateOf(false) }
    var localMessage by remember { mutableStateOf<String?>(null) }

    fun applySelectedCrop() {
        val view = cropImageView
        if (view == null) {
            localMessage = "Please wait while the photo is prepared."
            return
        }
        if (isPreparing) return

        isPreparing = true
        localMessage = null
        coroutineScope.launch {
            runCatching {
                val croppedBitmap = view.getCroppedImage(targetWidth, targetHeight)
                    ?: error("Photo is still loading")
                withContext(Dispatchers.IO) {
                    val outputFile = File(
                        context.cacheDir,
                        "adjusted_image_${System.currentTimeMillis()}.png"
                    )
                    try {
                        FileOutputStream(outputFile).use { output ->
                            check(
                                croppedBitmap.compress(
                                    Bitmap.CompressFormat.PNG,
                                    100,
                                    output
                                )
                            )
                        }
                    } finally {
                        croppedBitmap.recycle()
                    }
                    Uri.fromFile(outputFile)
                }
            }.onSuccess { adjustedUri ->
                onImageReady(adjustedUri)
            }.onFailure {
                localMessage = "This photo could not be prepared. Please try another photo."
                isPreparing = false
            }
        }
    }

    Dialog(
        onDismissRequest = { if (!isPreparing) onDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss, enabled = !isPreparing) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Move crop frame and pinch to zoom",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (!compact) {
                        IconButton(
                            onClick = { cropImageView?.resetCropRect() },
                            enabled = !isPreparing
                        ) {
                            Icon(Icons.Default.RestartAlt, contentDescription = "Reset photo")
                        }
                        IconButton(
                            onClick = { cropImageView?.rotateImage(90) },
                            enabled = !isPreparing
                        ) {
                            Icon(Icons.AutoMirrored.Filled.RotateRight, contentDescription = "Rotate photo")
                        }
                    }
                    Button(
                        onClick = ::applySelectedCrop,
                        enabled = !isPreparing,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        if (isPreparing) {
                            AppButtonProgressIndicator(size = 16.dp)
                        } else {
                            Text(
                                text = "Apply",
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (compact) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        IconButton(
                            onClick = { cropImageView?.resetCropRect() },
                            enabled = !isPreparing
                        ) {
                            Icon(Icons.Default.RestartAlt, contentDescription = "Reset photo")
                        }
                        IconButton(
                            onClick = { cropImageView?.rotateImage(90) },
                            enabled = !isPreparing
                        ) {
                            Icon(Icons.AutoMirrored.Filled.RotateRight, contentDescription = "Rotate photo")
                        }
                    }
                }

                localMessage?.let { message ->
                    Text(
                        text = message,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .background(Color.Black)
                ) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { viewContext ->
                            CropImageView(viewContext).apply {
                                scaleType = CropImageView.ScaleType.CENTER_CROP
                                cropShape = CropImageView.CropShape.RECTANGLE
                                setAspectRatio(aspectRatioX, aspectRatioY)
                                setFixedAspectRatio(true)
                                setMultiTouchEnabled(true)
                                setCenterMoveEnabled(true)
                                isAutoZoomEnabled = true
                                maxZoom = 8
                                guidelines = CropImageView.Guidelines.ON
                                setImageUriAsync(sourceUri)
                            }.also { cropImageView = it }
                        }
                    )
                }
            }
        }
    }
}
