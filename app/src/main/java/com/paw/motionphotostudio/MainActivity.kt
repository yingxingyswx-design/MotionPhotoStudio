package com.paw.motionphotostudio

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

private val Blue = Color(0xFF2457D6)
private val BlueDark = Color(0xFFB5C6FF)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MotionPhotoTheme { MotionPhotoScreen() } }
    }
}

@Composable
private fun MotionPhotoTheme(content: @Composable () -> Unit) {
    val light = lightColorScheme(
        primary = Blue,
        onPrimary = Color.White,
        primaryContainer = Color(0xFFDCE3FF),
        onPrimaryContainer = Color(0xFF00164D),
        secondary = Color(0xFF555D75),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFE0E3F7),
        onSecondaryContainer = Color(0xFF171C30),
        background = Color(0xFFF8F9FF),
        onBackground = Color(0xFF191B20),
        surface = Color(0xFFF8F9FF),
        onSurface = Color(0xFF191B20),
        surfaceVariant = Color(0xFFE3E6F2),
        onSurfaceVariant = Color(0xFF444653)
    )
    val dark = darkColorScheme(
        primary = BlueDark,
        onPrimary = Color(0xFF002A78),
        primaryContainer = Color(0xFF173E9C),
        onPrimaryContainer = Color(0xFFDCE3FF),
        secondary = Color(0xFFC1C6DF),
        onSecondary = Color(0xFF2A3045),
        secondaryContainer = Color(0xFF414760),
        onSecondaryContainer = Color(0xFFE0E3F7),
        background = Color(0xFF111318),
        onBackground = Color(0xFFE2E2E9),
        surface = Color(0xFF111318),
        onSurface = Color(0xFFE2E2E9),
        surfaceVariant = Color(0xFF444653),
        onSurfaceVariant = Color(0xFFC4C6D3)
    )
    // Fixed brand blue: dynamicColor is intentionally not used and no color picker exists.
    val scheme = if (isSystemInDarkTheme()) dark else light
    MaterialTheme(colorScheme = scheme, content = content)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MotionPhotoScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var sourceUri by remember { mutableStateOf<Uri?>(null) }
    var coverBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var sourceName by remember { mutableStateOf("") }
    var durationMs by remember { mutableLongStateOf(0L) }
    var coverTimeMs by remember { mutableFloatStateOf(300f) }
    var working by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("导入一个 MP4 视频，开始制作动态照片。") }
    var error by remember { mutableStateOf(false) }

    val openVideo = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                working = true
                error = false
                status = "正在读取视频信息…"
                try {
                    val loaded = withContext(Dispatchers.IO) { loadVideo(context, uri) }
                    sourceUri = uri
                    sourceName = loaded.name
                    durationMs = loaded.durationMs
                    coverTimeMs = minOf(300f, loaded.durationMs.toFloat())
                    coverBitmap = loaded.bitmap
                    status = "视频已载入。选择封面帧，然后导出。"
                } catch (t: Throwable) {
                    error = true
                    status = "无法读取该视频：${t.message ?: "未知错误"}"
                } finally {
                    working = false
                }
            }
        }
    }

    val saveDocument = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/jpeg")
    ) { destination ->
        val input = sourceUri
        if (destination != null && input != null) {
            scope.launch {
                working = true
                error = false
                status = "正在生成 Motion Photo…"
                try {
                    withContext(Dispatchers.IO) {
                        writeMotionPhoto(context, input, destination, coverTimeMs.toLong() * 1000L)
                    }
                    status = "导出完成。文件已保存为 MP.jpg。"
                } catch (t: Throwable) {
                    error = true
                    status = "导出失败：${t.message ?: "未知错误"}"
                } finally {
                    working = false
                }
            }
        }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                title = {
                    Column {
                        Text("Motion Photo", fontWeight = FontWeight.Bold)
                        Text(
                            "STUDIO  /  ANDROID",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            letterSpacing = 1.4.sp
                        )
                    }
                }
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "让照片动起来。",
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "把 MP4 封装为单文件 Android Motion Photo。",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(30.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(250.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val bitmap = coverBitmap
                        if (bitmap != null) {
                            Image(
                                bitmap = bitmap.asImageBitmap(),
                                contentDescription = "动态照片封面预览",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                            Surface(
                                modifier = Modifier.align(Alignment.BottomStart).padding(14.dp),
                                shape = RoundedCornerShape(50),
                                color = Color.Black.copy(alpha = 0.68f),
                                contentColor = Color.White
                            ) {
                                Text(
                                    "封面预览",
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        } else {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("MP4", style = MaterialTheme.typography.displayMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(8.dp))
                                Text("视频封面将在这里显示", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("01  /  视频来源", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                Text(if (sourceName.isBlank()) "尚未选择视频" else sourceName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            }
                            FilledTonalButton(
                                onClick = { openVideo.launch(arrayOf("video/mp4")) },
                                enabled = !working
                            ) { Text(if (sourceUri == null) "选择视频" else "更换") }
                        }
                        if (sourceUri != null) {
                            Text(
                                "时长  ${formatTime(durationMs)}     封面位置  ${formatTime(coverTimeMs.toLong())}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Slider(
                                value = coverTimeMs.coerceIn(0f, durationMs.toFloat().coerceAtLeast(1f)),
                                onValueChange = { newValue -> coverTimeMs = newValue },
                                onValueChangeFinished = {
                                    val selectedUri = sourceUri
                                    if (selectedUri != null) {
                                        scope.launch {
                                            val frame = withContext(Dispatchers.IO) {
                                                frameAt(context, selectedUri, coverTimeMs.toLong() * 1000L)
                                            }
                                            if (frame != null) coverBitmap = frame
                                        }
                                    }
                                },
                                valueRange = 0f..durationMs.toFloat().coerceAtLeast(1f),
                                enabled = !working
                            )
                            Text(
                                "拖动滑块选择静态封面，完整视频仍会保留在动态照片中。",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("02  /  输出格式", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        Text("Google Motion Photo", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(
                            "JPEG 主图 + XMP 容器目录 + 原始 MP4。导出文件使用 .MP.jpg 命名。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (working) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
                Text(
                    status,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                )

                Button(
                    onClick = { saveDocument.launch("MotionPhoto.MP.jpg") },
                    modifier = Modifier.fillMaxWidth().height(58.dp),
                    enabled = sourceUri != null && !working,
                    shape = RoundedCornerShape(22.dp)
                ) {
                    Text("生成动态照片", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }

                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

private data class LoadedVideo(
    val name: String,
    val durationMs: Long,
    val bitmap: Bitmap
)

private fun loadVideo(context: Context, uri: Uri): LoadedVideo {
    val name = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
        ?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else "video.mp4"
        } ?: "video.mp4"

    val retriever = MediaMetadataRetriever()
    return try {
        retriever.setDataSource(context, uri)
        val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
            ?.toLongOrNull() ?: throw IllegalArgumentException("无法读取视频时长")
        val bitmap = retriever.getFrameAtTime(300_000L, MediaMetadataRetriever.OPTION_CLOSEST)
            ?: throw IllegalArgumentException("无法提取视频封面")
        LoadedVideo(name, duration, bitmap)
    } finally {
        retriever.release()
    }
}

private fun frameAt(context: Context, uri: Uri, timeUs: Long): Bitmap? {
    val retriever = MediaMetadataRetriever()
    return try {
        retriever.setDataSource(context, uri)
        retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST)
    } finally {
        retriever.release()
    }
}

private fun writeMotionPhoto(
    context: Context,
    sourceUri: Uri,
    destinationUri: Uri,
    presentationTimestampUs: Long
) {
    val tempVideo = File.createTempFile("motion-photo-", ".mp4", context.cacheDir)
    try {
        context.contentResolver.openInputStream(sourceUri).use { input ->
            requireNotNull(input) { "无法打开源视频" }
            FileOutputStream(tempVideo).use { output -> input.copyTo(output) }
        }
        val videoLength = tempVideo.length()
        require(videoLength > 0L) { "源视频为空" }

        val retriever = MediaMetadataRetriever()
        val cover = try {
            retriever.setDataSource(context, sourceUri)
            retriever.getFrameAtTime(
                presentationTimestampUs,
                MediaMetadataRetriever.OPTION_CLOSEST
            ) ?: throw IllegalArgumentException("无法生成所选时间点的封面")
        } finally {
            retriever.release()
        }

        val jpegBuffer = ByteArrayOutputStream()
        check(cover.compress(Bitmap.CompressFormat.JPEG, 95, jpegBuffer)) { "JPEG 编码失败" }
        cover.recycle()
        val jpeg = jpegBuffer.toByteArray()
        require(jpeg.size > 4 && jpeg[0] == 0xFF.toByte() && jpeg[1] == 0xD8.toByte()) {
            "封面 JPEG 数据无效"
        }

        val xmpXml = """
            <x:xmpmeta xmlns:x="adobe:ns:meta/" x:xmptk="Motion Photo Studio">
              <rdf:RDF xmlns:rdf="http://www.w3.org/1999/02/22-rdf-syntax-ns#">
                <rdf:Description rdf:about=""
                  xmlns:Camera="http://ns.google.com/photos/1.0/camera/"
                  xmlns:Container="http://ns.google.com/photos/1.0/container/"
                  xmlns:Item="http://ns.google.com/photos/1.0/container/item/"
                  Camera:MotionPhoto="1"
                  Camera:MotionPhotoVersion="1"
                  Camera:MotionPhotoPresentationTimestampUs="$presentationTimestampUs">
                  <Container:Directory>
                    <rdf:Seq>
                      <rdf:li rdf:parseType="Resource">
                        <Container:Item Item:Mime="image/jpeg" Item:Semantic="Primary"/>
                      </rdf:li>
                      <rdf:li rdf:parseType="Resource">
                        <Container:Item Item:Mime="video/mp4" Item:Semantic="MotionPhoto" Item:Length="$videoLength"/>
                      </rdf:li>
                    </rdf:Seq>
                  </Container:Directory>
                </rdf:Description>
              </rdf:RDF>
            </x:xmpmeta>
        """.trimIndent()

        val xmp = ("http://ns.adobe.com/xap/1.0/\u0000" + xmpXml).toByteArray(Charsets.UTF_8)
        require(xmp.size + 2 <= 65535) { "XMP 元数据过长" }

        val app1 = ByteArrayOutputStream().also { bytes ->
            DataOutputStream(bytes).use { data ->
                data.writeByte(0xFF)
                data.writeByte(0xE1)
                data.writeShort(xmp.size + 2)
                data.write(xmp)
            }
        }.toByteArray()

        context.contentResolver.openOutputStream(destinationUri, "w").use { output ->
            requireNotNull(output) { "无法创建输出文件" }
            output.write(jpeg, 0, 2)                 // JPEG SOI
            output.write(app1)                       // XMP APP1 segment
            output.write(jpeg, 2, jpeg.size - 2)    // Remaining JPEG stream
            tempVideo.inputStream().use { video -> video.copyTo(output) }
            output.flush()
        }
    } finally {
        tempVideo.delete()
    }
}

private fun formatTime(milliseconds: Long): String {
    val totalSeconds = (milliseconds / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
}
