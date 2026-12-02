package com.example.simplefiles

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.io.File

class MainActivity : ComponentActivity() {
    private var granted by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        granted = Environment.isExternalStorageManager()
        setContent {
            AppTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    if (granted) Root() else PermissionScreen { requestAccess() }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        granted = Environment.isExternalStorageManager()
    }

    private fun requestAccess() {
        try {
            startActivity(
                Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:$packageName"))
            )
        } catch (e: Exception) {
            startActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
        }
    }
}

@Composable
fun PermissionScreen(onGrant: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Simple Files", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(16.dp))
        Text(
            "แอปต้องได้รับสิทธิ์ \"จัดการไฟล์ทั้งหมด\" เพื่อเรียกดูและจัดการไฟล์ในเครื่อง\n" +
                "แอปนี้ไม่มีโฆษณา และไม่ขอสิทธิ์อินเทอร์เน็ต",
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(24.dp))
        Button(onClick = onGrant) { Text("ไปเปิดสิทธิ์") }
    }
}

@Composable
fun Root() {
    var route by rememberSaveable { mutableStateOf("home") }
    var path by rememberSaveable { mutableStateOf(FileOps.root.path) }
    var cat by rememberSaveable { mutableStateOf(Category.IMAGES.name) }
    val clip = remember { mutableStateOf<Clip?>(null) }

    BackHandler(enabled = route != "home") {
        val parent = File(path).parentFile
        if (route == "browse" && path != FileOps.root.path && parent != null) {
            path = parent.path
        } else {
            route = "home"
        }
    }

    when (route) {
        "browse" -> BrowserScreen(
            path = path,
            clip = clip,
            onPath = { path = it },
            onHome = { route = "home" }
        )
        "category" -> CategoryScreen(
            cat = Category.valueOf(cat),
            onBack = { route = "home" },
            onShowFolder = { path = it.path; route = "browse" }
        )
        else -> HomeScreen(
            onBrowse = { path = it; route = "browse" },
            onCategory = { cat = it.name; route = "category" }
        )
    }
}
