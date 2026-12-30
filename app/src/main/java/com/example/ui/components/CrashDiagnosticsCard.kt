package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.CrashLogEntry
import com.example.ui.theme.BroadcastRed
import com.example.ui.theme.CaptionAmber
import com.example.ui.theme.StudioGreen
import com.example.ui.theme.VoiceCyan

@Composable
fun CrashDiagnosticsCard(
    crashLogs: List<CrashLogEntry>,
    pendingCount: Int,
    isUploading: Boolean,
    onUploadNow: () -> Unit,
    onCopyLog: (CrashLogEntry) -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showStackTrace by remember { mutableStateOf(false) }
    var showAllEntries by remember { mutableStateOf(false) }
    var viewingEntry by remember { mutableStateOf<CrashLogEntry?>(null) }
    val latest = crashLogs.firstOrNull()

    fun shareCrashText(text: String, subject: String) {
        runCatching {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, text)
            }
            context.startActivity(Intent.createChooser(sendIntent, "Share Crash Diagnostics"))
        }
    }

    fun copyRawText(label: String, text: String) {
        runCatching {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText(label, text))
        }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = MaterialTheme.shapes.large,
        modifier = modifier
            .fillMaxWidth()
            .testTag("crash_diagnostics_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (latest == null) Icons.Filled.CheckCircle else Icons.Filled.BugReport,
                        contentDescription = "Crash diagnostics status",
                        tint = if (latest == null) StudioGreen else BroadcastRed
                    )
                    Column {
                        Text(
                            text = "Crash Logs & Diagnostics",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (latest == null) {
                                "Auto-captures crashes & uploads to your database"
                            } else {
                                "${crashLogs.size} report(s)" + if (pendingCount > 0) " • $pendingCount pending upload" else " • Synced to database"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    color = when {
                        latest == null -> StudioGreen.copy(alpha = 0.16f)
                        pendingCount > 0 -> CaptionAmber.copy(alpha = 0.2f)
                        else -> BroadcastRed.copy(alpha = 0.18f)
                    },
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = when {
                            latest == null -> "0 Crashes"
                            pendingCount > 0 -> "$pendingCount Pending"
                            else -> "${crashLogs.size} Saved"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = when {
                            latest == null -> StudioGreen
                            pendingCount > 0 -> CaptionAmber
                            else -> BroadcastRed
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            if (latest == null) {
                Text(
                    text = "If any unexpected crash occurs, full device specs, screen breadcrumb, and stack trace are saved immediately and uploaded automatically on next launch.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                CrashEntrySummaryBox(
                    entry = latest,
                    expanded = showStackTrace,
                    onToggleExpand = { showStackTrace = !showStackTrace },
                    onReadFull = { viewingEntry = latest }
                )

                if (crashLogs.size > 1) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = { showAllEntries = !showAllEntries },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("crash_toggle_more_button")
                        ) {
                            Icon(
                                imageVector = if (showAllEntries) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                if (showAllEntries) "Hide older reports"
                                else "Show ${crashLogs.size - 1} older report(s)"
                            )
                        }

                        TextButton(
                            onClick = {
                                val combined = crashLogs.take(5).joinToString("\n\n") { it.toShareableReport() }
                                copyRawText("All Crash Reports", combined)
                                onCopyLog(latest)
                            },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("crash_copy_all_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = "Copy all crash reports",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("Copy All (${crashLogs.size})")
                        }
                    }

                    if (showAllEntries) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            crashLogs.drop(1).take(8).forEach { entry ->
                                CrashEntryMiniRow(
                                    entry = entry,
                                    onRead = { viewingEntry = entry },
                                    onCopy = {
                                        copyRawText("Crash Report", entry.toShareableReport())
                                        onCopyLog(entry)
                                    }
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onUploadNow,
                        enabled = !isUploading,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = VoiceCyan,
                            contentColor = Color(0xFF04141A)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("crash_upload_now_button")
                    ) {
                        if (isUploading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = Color(0xFF04141A),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(if (isUploading) "Uploading" else "Upload", maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = {
                            copyRawText("Crash Report", latest.toShareableReport())
                            onCopyLog(latest)
                        },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("crash_copy_log_button")
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = "Copy full crash log", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Copy", maxLines = 1)
                    }

                    IconButton(
                        onClick = {
                            shareCrashText(
                                text = latest.toShareableReport(),
                                subject = "NewsReel Crash: ${latest.exceptionType.substringAfterLast('.')}"
                            )
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("crash_share_log_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = "Share full crash report",
                            tint = VoiceCyan
                        )
                    }
                }

                OutlinedButton(
                    onClick = onClearAll,
                    enabled = !isUploading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("crash_clear_logs_button")
                ) {
                    Icon(
                        Icons.Filled.DeleteOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Clear Crash Logs", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }

    val activeEntry = viewingEntry
    if (activeEntry != null) {
        FullCrashReportDialog(
            entry = activeEntry,
            onCopy = {
                copyRawText("Crash Report", activeEntry.toShareableReport())
                onCopyLog(activeEntry)
            },
            onShare = {
                shareCrashText(
                    text = activeEntry.toShareableReport(),
                    subject = "NewsReel Crash: ${activeEntry.exceptionType.substringAfterLast('.')}"
                )
            },
            onDismiss = { viewingEntry = null }
        )
    }
}

@Composable
private fun CrashEntrySummaryBox(
    entry: CrashLogEntry,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onReadFull: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onReadFull)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = entry.exceptionType.substringAfterLast('.').ifBlank { "Exception" },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (entry.isFatal) BroadcastRed else CaptionAmber,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = if (entry.uploadedToCloud) "Uploaded to DB" else "Pending Upload",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (entry.uploadedToCloud) StudioGreen else CaptionAmber
                )
            }

            SelectionContainer {
                Text(
                    text = entry.message.ifBlank { "No message provided" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = if (expanded) 12 else 4,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = buildString {
                    append("v${entry.appVersionName.ifBlank { "?" }}")
                    append(" • ${entry.deviceModel.ifBlank { "Android" }}")
                    append(" • Android ${entry.androidRelease.ifBlank { "?" }}")
                    append(" • ${entry.lastScreen.ifBlank { "Launch" }}")
                },
                style = MaterialTheme.typography.labelSmall,
                color = VoiceCyan,
                maxLines = 2
            )

            Text(
                text = "${entry.formattedTimestamp()} • Thread: ${entry.threadName.ifBlank { "main" }}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onToggleExpand,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("crash_expand_stack_button")
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(if (expanded) "Hide Trace" else "Quick Trace")
                }

                TextButton(
                    onClick = onReadFull,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("crash_read_full_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.OpenInFull,
                        contentDescription = "Open full readable crash report",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Read Full")
                }
            }

            if (expanded) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 240.dp)
                        .background(Color(0xFF0B0E14), RoundedCornerShape(8.dp))
                        .padding(10.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    SelectionContainer {
                        Text(
                            text = entry.stackTrace.ifBlank { "No stack trace captured." },
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            lineHeight = 16.sp,
                            color = Color(0xFFE5EAF5)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CrashEntryMiniRow(
    entry: CrashLogEntry,
    onRead: () -> Unit,
    onCopy: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onRead)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${entry.exceptionType.substringAfterLast('.')} • v${entry.appVersionName}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${entry.formattedTimestamp()} • ${if (entry.uploadedToCloud) "DB" else "Pending"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            TextButton(
                onClick = onRead,
                modifier = Modifier.height(48.dp)
            ) {
                Text("Read")
            }
            TextButton(
                onClick = onCopy,
                modifier = Modifier.height(48.dp)
            ) {
                Text("Copy")
            }
        }
    }
}

@Composable
private fun FullCrashReportDialog(
    entry: CrashLogEntry,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onDismiss: () -> Unit
) {
    val reportText = remember(entry) { entry.toShareableReport() }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(20.dp),
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = entry.exceptionType.substringAfterLast('.').ifBlank { "Crash Diagnostics" },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (entry.isFatal) BroadcastRed else CaptionAmber,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Tap & hold text below to select, or use Copy / Share",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("close_crash_report_dialog")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close crash report",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 240.dp, max = 440.dp)
                        .background(Color(0xFF0E131D), RoundedCornerShape(12.dp))
                        .padding(12.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    SelectionContainer {
                        Text(
                            text = reportText,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                            color = Color(0xFFF1F5F9)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onCopy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = VoiceCyan,
                            contentColor = Color(0xFF04141A)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("dialog_copy_crash_button")
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Copy All", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onShare,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("dialog_share_crash_button")
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Share", maxLines = 1)
                    }
                }
            }
        }
    }
}
