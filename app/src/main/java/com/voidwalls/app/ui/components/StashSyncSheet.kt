package com.voidwalls.app.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.voidwalls.app.data.prefs.StashImportResult
import com.voidwalls.app.ui.theme.LocalVoidColorway
import com.voidwalls.app.ui.theme.VoidPalette

@Composable
fun StashSyncSheet(
    favoritesCount: Int,
    onExportJson: () -> String,
    onExportBase64: () -> String,
    onImport: (String) -> StashImportResult,
    onClear: () -> Unit,
    onClose: () -> Unit,
) {
    val accent = LocalVoidColorway.current.accent
    val context = LocalContext.current

    var importInput by remember { mutableStateOf("") }
    var feedback by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.94f))
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(VoidPalette.VoidSurface)
                .border(0.5.dp, VoidPalette.VoidBorder)
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("PORTABLE STASH SYNC // $favoritesCount SAVED", style = MaterialTheme.typography.labelMedium, color = accent)
            Icon(Icons.Default.Close, "Close", tint = Color.White, modifier = Modifier.size(20.dp).clickable(onClick = onClose))
        }

        Text(
            text = "100% compatible with voidwalls.vercel.app JSON backups & Base64 sync tokens.",
            style = MaterialTheme.typography.bodySmall,
            color = VoidPalette.VoidMuted,
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .background(accent.copy(alpha = 0.14f))
                    .border(1.dp, accent)
                    .clickable {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("VOID//WALLS Stash", onExportBase64()))
                        feedback = "COPIED COMPACT SYNC TOKEN"
                    }
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("COPY SYNC TOKEN", style = MaterialTheme.typography.labelSmall, color = accent)
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .background(VoidPalette.VoidSurface)
                    .border(1.dp, accent.copy(alpha = 0.6f))
                    .clickable {
                        val json = onExportJson()
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, json)
                        }
                        context.startActivity(Intent.createChooser(intent, "Share VOID//WALLS Stash"))
                    }
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("SHARE JSON BACKUP", style = MaterialTheme.typography.labelSmall, color = Color.White)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(VoidPalette.VoidSurface)
                .border(1.dp, VoidPalette.VoidBorder)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("IMPORT / MERGE TOKEN OR JSON", style = MaterialTheme.typography.labelSmall, color = accent)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .background(VoidPalette.VoidBlack)
                    .border(1.dp, VoidPalette.VoidBorder)
                    .padding(10.dp),
            ) {
                if (importInput.isEmpty()) {
                    Text("Paste Base64 token or JSON stash payload...", style = MaterialTheme.typography.bodySmall, color = VoidPalette.VoidMuted.copy(alpha = 0.6f))
                }
                BasicTextField(
                    value = importInput,
                    onValueChange = { importInput = it },
                    textStyle = MaterialTheme.typography.bodySmall.copy(color = Color.White),
                    cursorBrush = SolidColor(accent),
                    modifier = Modifier.fillMaxSize(),
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .background(accent)
                        .clickable {
                            val res = onImport(importInput)
                            feedback = if (res.success) {
                                importInput = ""
                                "MERGED +${res.importedCount} NEW (${res.mergedIds.size} TOTAL)"
                            } else {
                                "ERR: ${res.error}"
                            }
                        }
                        .padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("IMPORT & MERGE", style = MaterialTheme.typography.labelMedium, color = Color.Black)
                }

                Box(
                    modifier = Modifier
                        .background(VoidPalette.VoidRose.copy(alpha = 0.16f))
                        .border(1.dp, VoidPalette.VoidRose)
                        .clickable {
                            onClear()
                            feedback = "STASH CLEARED"
                        }
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("CLEAR", style = MaterialTheme.typography.labelMedium, color = VoidPalette.VoidRose)
                }
            }
        }

        feedback?.let {
            Text(it, style = MaterialTheme.typography.labelSmall, color = accent)
        }
    }
}
