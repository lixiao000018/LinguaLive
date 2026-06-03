package com.lingualive.feature.langpack

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lingualive.core.ui.components.GlassCard
import com.lingualive.core.ui.theme.AccentSuccess
import com.lingualive.core.ui.theme.GlassSurface
import com.lingualive.core.ui.theme.GradientStart
import com.lingualive.core.ui.theme.TextPrimary
import com.lingualive.core.ui.theme.TextSecondary
import com.lingualive.core.ui.theme.TextTertiary

@Composable
fun LangPackScreen(
    viewModel: LangPackViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsState()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            StorageSummary(
                totalMb = state.totalStorageMb,
                packCount = state.installedPacks.size
            )
        }

        if (state.installedPacks.isNotEmpty()) {
            item {
                Text(
                    "Installed",
                    color = TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            items(state.installedPacks) { pack ->
                PackItem(
                    pack = pack,
                    onAction = { viewModel.deletePack(pack) },
                    isInstalled = true
                )
            }
        }

        if (state.availablePacks.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "Available",
                    color = TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            items(state.availablePacks) { pack ->
                PackItem(
                    pack = pack,
                    onAction = { viewModel.downloadPack(pack) },
                    isInstalled = false
                )
            }
        }
    }
}

@Composable
private fun StorageSummary(totalMb: Long, packCount: Int) {
    GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp, contentPadding = 16.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Language Packs", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                Text("$packCount installed", color = TextTertiary, fontSize = 13.sp)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("${totalMb} MB", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                Text("total storage", color = TextTertiary, fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun PackItem(
    pack: LanguagePack,
    onAction: () -> Unit,
    isInstalled: Boolean
) {
    GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 16.dp, contentPadding = 14.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(GlassSurface, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = pack.nativeName.take(2),
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(pack.nativeName, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    Text("${pack.sizeMb} MB", color = TextTertiary, fontSize = 12.sp)
                }
            }

            when (pack.status) {
                PackStatus.INSTALLED -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = AccentSuccess,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        IconButton(onClick = onAction, modifier = Modifier.size(32.dp)) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = "Delete",
                                tint = TextTertiary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                PackStatus.DOWNLOADING -> {
                    Column(horizontalAlignment = Alignment.End) {
                        CircularProgressIndicator(
                            progress = { pack.downloadProgress },
                            modifier = Modifier.size(24.dp),
                            color = GradientStart,
                            strokeWidth = 2.dp
                        )
                        Text(
                            "${(pack.downloadProgress * 100).toInt()}%",
                            color = TextTertiary,
                            fontSize = 11.sp
                        )
                    }
                }
                else -> {
                    IconButton(onClick = onAction, modifier = Modifier.size(36.dp)) {
                        Icon(
                            Icons.Default.Download,
                            contentDescription = "Download",
                            tint = GradientStart,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}
