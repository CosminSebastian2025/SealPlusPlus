package com.maheshtechnicals.sealplus.desktop

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import com.maheshtechnicals.sealplus.DownloadFormat
import com.maheshtechnicals.sealplus.DownloadPlan
import com.maheshtechnicals.sealplus.UrlValidator
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import javax.swing.JFileChooser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

private data class YtDlpCommand(val executable: String, val prefix: List<String>)

private fun resolveYtDlp(): YtDlpCommand? {
    val candidates =
        listOf(
            YtDlpCommand("yt-dlp", emptyList()),
            YtDlpCommand("python3", listOf("-m", "yt_dlp")),
            YtDlpCommand("python", listOf("-m", "yt_dlp")),
        )
    return candidates.firstOrNull { candidate ->
        runCatching {
            val result =
                ProcessBuilder(candidate.executable, *candidate.prefix.toTypedArray(), "--version")
                    .redirectErrorStream(true)
                    .start()
            result.inputStream.bufferedReader().use { it.readText().isNotBlank() } &&
                result.waitFor() == 0
        }.getOrDefault(false)
    }
}

private fun isValidUrl(value: String): Boolean = UrlValidator.isSupportedHttpUrl(value)

@Composable
private fun SealPlusDesktopApp() {
    var url by remember { mutableStateOf("") }
    var outputDirectory by remember {
        mutableStateOf(File(System.getProperty("user.home"), "Downloads").absolutePath)
    }
    var status by remember { mutableStateOf("Ready") }
    var progress by remember { mutableFloatStateOf(0f) }
    var isRunning by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Seal Plus Desktop", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Cross-platform downloader powered by yt-dlp",
                style = MaterialTheme.typography.bodyMedium,
            )

            OutlinedTextField(
                value = url,
                onValueChange = { url = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Video or playlist URL") },
                enabled = !isRunning,
                isError = url.isNotBlank() && !isValidUrl(url),
                singleLine = true,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = outputDirectory,
                    onValueChange = { outputDirectory = it },
                    modifier = Modifier.weight(1f),
                    label = { Text("Download folder") },
                    enabled = !isRunning,
                    singleLine = true,
                )
                Spacer(Modifier.width(12.dp))
                Button(
                    enabled = !isRunning,
                    onClick = {
                        JFileChooser(outputDirectory).apply {
                            fileSelectionMode = JFileChooser.DIRECTORIES_ONLY
                            if (showOpenDialog(null) == JFileChooser.APPROVE_OPTION) {
                                outputDirectory = selectedFile.absolutePath
                            }
                        }
                    },
                ) {
                    Text("Browse")
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Button(
                    enabled = !isRunning && isValidUrl(url),
                    onClick = {
                        val command = resolveYtDlp()
                        if (command == null) {
                            status =
                                "yt-dlp not found. Install it with: python3 -m pip install yt-dlp"
                            return@Button
                        }

                        val folder = File(outputDirectory)
                        if (!folder.exists() && !folder.mkdirs()) {
                            status = "Cannot create the download folder"
                            return@Button
                        }

                        isRunning = true
                        progress = 0f
                        status = "Starting download..."
                        scope.launch(Dispatchers.IO) {
                            val plan =
                                DownloadPlan(
                                    url = url.trim(),
                                    outputDirectory = folder.absolutePath,
                                    format = DownloadFormat.BEST,
                                )
                            val arguments = command.prefix + plan.arguments()
                            runCatching {
                                val process =
                                    ProcessBuilder(command.executable, *arguments.toTypedArray())
                                        .redirectErrorStream(true)
                                        .start()
                                BufferedReader(InputStreamReader(process.inputStream)).useLines { lines ->
                                    lines.forEach { line ->
                                        scope.launch(Dispatchers.Main) {
                                            status = line
                                            val match = Regex("""(\d+(?:\.\d+)?)%""").find(line)
                                            if (match != null) {
                                                progress =
                                                    (match.groupValues[1].toFloatOrNull() ?: 0f) / 100f
                                            }
                                        }
                                    }
                                }
                                val exitCode = process.waitFor()
                                scope.launch(Dispatchers.Main) {
                                    status =
                                        if (exitCode == 0) "Download completed"
                                        else "Download failed (exit code $exitCode)"
                                    progress = if (exitCode == 0) 1f else progress
                                    isRunning = false
                                }
                            }.onFailure { error ->
                                scope.launch(Dispatchers.Main) {
                                    status = "Download error: ${error.message}"
                                    isRunning = false
                                }
                            }
                        }
                    },
                ) {
                    Text(if (isRunning) "Downloading..." else "Download")
                }
                Spacer(Modifier.width(16.dp))
                if (isRunning) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Text(status, style = MaterialTheme.typography.bodySmall)
        }
    }
}

fun main() =
    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "Seal Plus",
        ) {
            SealPlusDesktopApp()
        }
    }
