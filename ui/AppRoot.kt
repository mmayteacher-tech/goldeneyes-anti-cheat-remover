package ai.venice.goldeneyes.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.venice.goldeneyes.core.*
import ai.venice.goldeneyes.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun AppRoot() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var apps by remember { mutableStateOf<List<InstalledApp>>(emptyList()) }
    var selected by remember { mutableStateOf<InstalledApp?>(null) }
    var report by remember { mutableStateOf<ScanReport?>(null) }
    var forceAuth by remember { mutableStateOf(true) }
    var injectSo by remember { mutableStateOf(true) }
    var progress by remember { mutableStateOf<PatchProgress?>(null) }
    var resultPath by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) { PackageLister.installedUserApps(ctx) }
    }

    Column(Modifier.fillMaxSize().background(GreyBg).padding(16.dp)) {
        Text("GOLDENEYES", color = Gold, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Text("Anti-cheat remover", color = TextDim, fontSize = 13.sp)
        Spacer(Modifier.height(16.dp))

        if (selected == null) {
            Text("Pick an app to mod", color = TextMain, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            LazyColumn(Modifier.weight(1f)) {
                items(apps) { app ->
                    Row(
                        Modifier.fillMaxWidth()
                            .background(GreyCard, RoundedCornerShape(10.dp))
                            .clickable {
                                selected = app
                                scope.launch {
                                    report = withContext(Dispatchers.IO) {
                                        val base = java.io.File(app.apkPaths.first())
                                        Scanner.scan(base)
                                    }
                                }
                            }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(app.label, color = TextMain, fontWeight = FontWeight.Medium)
                            Text(app.packageName, color = TextDim, fontSize = 11.sp)
                        }
                        if (app.isSplit) Text("SPLIT", color = GoldBright, fontSize = 10.sp)
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
        } else {
            val app = selected!!
            Text(app.label, color = Gold, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))

            val rep = report
            if (rep == null) {
                Text("Scanning…", color = TextDim)
            } else {
                Panel("Detected") {
                    Info("Unity", rep.unity.toString())
                    Info("Backend", rep.backend)
                    Info("Play Integrity", rep.hasPlayIntegrity.toString())
                    Info("Native AC", if (rep.nativeAcLibs.isEmpty()) "none" else rep.nativeAcLibs.joinToString())
                    Info("Strategy", rep.strategy)
                }
                Spacer(Modifier.height(12.dp))
                Toggle("Force auth (ban bypass)", forceAuth) { forceAuth = it }
                Toggle("Inject .so loader", injectSo) { injectSo = it }
                Spacer(Modifier.height(16.dp))

                val p = progress
                if (p != null) {
                    Text("${p.stage} ${p.detail}", color = if (p.stage == PatchStage.ERROR) Color.Red else GoldBright, fontSize = 12.sp)
                    Spacer(Modifier.height(8.dp))
                }

                Button(
                    onClick = {
                        scope.launch {
                            resultPath = null
                            val base = java.io.File(app.apkPaths.first())
                            val out = withContext(Dispatchers.IO) {
                                Patcher.patch(ctx, base, rep, emptyList(), forceAuth) { progress = it }
                            }
                            if (out != null) resultPath = out.path
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Color.Black),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("PATCH", fontWeight = FontWeight.Bold) }

                resultPath?.let { path ->
                    Spacer(Modifier.height(12.dp))
                    Text("Saved: $path", color = GoldBright, fontSize = 11.sp)
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = { Installer.install(ctx, java.io.File(path)) },
                        colors = ButtonDefaults.buttonColors(containerColor = GoldBright, contentColor = Color.Black),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("INSTALL PATCHED APK", fontWeight = FontWeight.Bold) }
                }

                Spacer(Modifier.height(12.dp))
                TextButton(onClick = { selected = null; report = null; progress = null; resultPath = null }) {
                    Text("← back", color = TextDim)
                }
            }
        }
    }
}

@Composable
private fun Panel(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(GreyPanel, RoundedCornerShape(10.dp)).padding(12.dp)
    ) {
        Text(title, color = Gold, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
        Spacer(Modifier.height(6.dp))
        content()
    }
}

@Composable
private fun Info(k: String, v: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Text("$k: ", color = TextDim, fontSize = 12.sp)
        Text(v, color = TextMain, fontSize = 12.sp)
    }
}

@Composable
private fun Toggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = TextMain, modifier = Modifier.weight(1f), fontSize = 13.sp)
        Switch(checked = checked, onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Gold, checkedTrackColor = GreyCard))
    }
}
