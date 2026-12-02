package com.example.simplefiles

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.decode.VideoFrameDecoder
import java.io.File

val AppBlue = Color(0xFF0B7CF5)

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val scheme = if (dark) {
        darkColorScheme(primary = Color(0xFF6AB0FF))
    } else {
        lightColorScheme(primary = AppBlue)
    }
    MaterialTheme(colorScheme = scheme, content = content)
}

@Composable
fun rememberLoader(): ImageLoader {
    val ctx = LocalContext.current
    return remember {
        ImageLoader.Builder(ctx)
            .components { add(VideoFrameDecoder.Factory()) }
            .crossfade(true)
            .build()
    }
}

fun categoryStyle(c: Category): Pair<ImageVector, Color> = when (c) {
    Category.IMAGES -> Pair(Icons.Filled.Image, Color(0xFFFF9330))
    Category.VIDEOS -> Pair(Icons.Filled.Videocam, Color(0xFF00BFB3))
    Category.AUDIO -> Pair(Icons.Filled.MusicNote, Color(0xFF7B4FD6))
    Category.APPS -> Pair(Icons.Filled.Android, Color(0xFF0FAF6B))
    Category.DOCS -> Pair(Icons.Filled.Description, Color(0xFFFFB400))
    Category.ARCHIVES -> Pair(Icons.Filled.FolderZip, Color(0xFF3D8BFD))
}

fun iconFor(f: File): Pair<ImageVector, Color> {
    if (f.isDirectory) return Pair(Icons.Filled.Folder, AppBlue)
    val cat = Category.entries.firstOrNull { f.ext in it.exts }
    return if (cat != null) categoryStyle(cat) else Pair(Icons.Filled.InsertDriveFile, Color(0xFF8A8F98))
}

@Composable
fun FileIcon(f: File, modifier: Modifier, loader: ImageLoader) {
    val isMedia = f.isFile && (f.ext in Category.IMAGES.exts || f.ext in Category.VIDEOS.exts)
    if (isMedia) {
        AsyncImage(
            model = f,
            imageLoader = loader,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier.clip(RoundedCornerShape(8.dp))
        )
    } else {
        val (icon, color) = iconFor(f)
        Icon(icon, contentDescription = null, tint = color, modifier = modifier)
    }
}

@Composable
fun CategoryTile(c: Category, modifier: Modifier, onClick: () -> Unit) {
    val (icon, color) = categoryStyle(c)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier.size(56.dp).clip(CircleShape).background(color),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = Color.White)
        }
        Spacer(Modifier.height(6.dp))
        Text(c.label, fontSize = 13.sp)
    }
}

@Composable
fun BarAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    Column(
        Modifier.clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = label)
        Text(label, fontSize = 11.sp)
    }
}

@Composable
fun TextInputDialog(
    title: String,
    initial: String,
    onDismiss: () -> Unit,
    onOk: (String) -> Unit
) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(value = text, onValueChange = { text = it }, singleLine = true)
        },
        confirmButton = {
            TextButton(onClick = { if (text.isNotBlank()) onOk(text.trim()) }) { Text("ตกลง") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("ยกเลิก") } }
    )
}
