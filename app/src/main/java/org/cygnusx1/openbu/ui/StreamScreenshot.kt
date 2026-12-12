package org.cygnusx1.openbu.ui

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.view.SurfaceView
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.core.content.FileProvider
import androidx.media3.ui.PlayerView
import org.cygnusx1.openbu.R
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ScreenshotButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    IconButton(
        onClick = onClick,
        modifier = modifier.background(Color.Black.copy(alpha = 0.5f), CircleShape),
    ) {
        Icon(
            imageVector = Icons.Default.PhotoCamera,
            contentDescription = stringResource(R.string.cd_share_screenshot),
            tint = Color.White,
        )
    }
}

fun shareScreenshot(context: Context, bitmap: Bitmap) {
    val dir = File(context.cacheDir, "screenshots")
    dir.mkdirs()
    dir.listFiles()?.forEach { it.delete() }
    val file = File(dir, "openbu-${SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())}.jpg")
    file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 95, it) }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "image/jpeg"
        putExtra(Intent.EXTRA_STREAM, uri)
        // The share sheet reads the preview image from clipData.
        clipData = ClipData.newRawUri(null, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(send, null))
}

// Copies the decoder's own output buffer, so the picture has the stream's resolution
// whatever size the view has on screen.
fun sharePlayerScreenshot(context: Context, playerView: PlayerView) {
    val surfaceView = playerView.videoSurfaceView as? SurfaceView ?: return
    val videoSize = playerView.player?.videoSize ?: return
    if (videoSize.width == 0 || videoSize.height == 0) return
    val bitmap = Bitmap.createBitmap(videoSize.width, videoSize.height, Bitmap.Config.ARGB_8888)
    PixelCopy.request(surfaceView, bitmap, { result ->
        if (result == PixelCopy.SUCCESS) shareScreenshot(context, bitmap)
    }, Handler(Looper.getMainLooper()))
}
