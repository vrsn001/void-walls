package com.voidwalls.app.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.voidwalls.app.data.model.Wallpaper
import com.voidwalls.app.ui.theme.LocalVoidColorway
import com.voidwalls.app.ui.theme.VoidPalette

@Composable
fun CreditsSheet(
    wallpapers: List<Wallpaper>,
    onClose: () -> Unit,
) {
    val accent = LocalVoidColorway.current.accent
    val context = LocalContext.current

    val sources = remember(wallpapers) {
        wallpapers.groupingBy { it.sourceRepo ?: "vrsn001/void-walls" }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.94f))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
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
            Text("CREDITS // OPEN SOURCES", style = MaterialTheme.typography.labelMedium, color = accent)
            Icon(Icons.Default.Close, "Close", tint = Color.White, modifier = Modifier.size(20.dp).clickable(onClick = onClose))
        }

        Text(
            text = "VOID//WALLS curates work from these open collections. All rights stay with original artists & maintainers.",
            style = MaterialTheme.typography.bodySmall,
            color = VoidPalette.VoidMuted,
        )

        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
            items(sources) { (repo, count) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(VoidPalette.VoidSurface)
                        .border(1.dp, VoidPalette.VoidBorder)
                        .clickable {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/$repo")))
                        }
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(repo.substringAfter('/'), style = MaterialTheme.typography.labelMedium, color = Color.White)
                        Text("by ${repo.substringBefore('/')}", style = MaterialTheme.typography.bodySmall, color = VoidPalette.VoidMuted)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("$count assets", style = MaterialTheme.typography.labelSmall, color = accent)
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, null, tint = VoidPalette.VoidMuted, modifier = Modifier.size(14.dp))
                    }
                }
            }
        }
    }
}
