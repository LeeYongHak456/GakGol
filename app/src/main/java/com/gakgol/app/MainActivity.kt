package com.gakgol.app

import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gakgol.app.data.Track
import com.gakgol.app.ui.GakgolTheme
import com.gakgol.app.ui.levelColor

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            GakgolTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    PlayerScreen()
                }
            }
        }
    }
}

@Composable
fun PlayerScreen(vm: PlayerViewModel = viewModel()) {
    val ctx = LocalContext.current
    val tracks by Library.tracks.collectAsStateWithLifecycle()

    val folderLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            try {
                ctx.contentResolver.takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {}
            Library.addFromFolder(ctx, uri) {}
        }
    }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {}
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33) {
            notifLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(24.dp))
        Text("각골", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text(
            "들을수록 자주 · 외울수록 가끔",
            fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (tracks.isEmpty()) {
            EmptyState { folderLauncher.launch(null) }
            return@Column
        }

        Spacer(Modifier.height(28.dp))
        NowPlaying(vm)
        Spacer(Modifier.height(18.dp))
        TransportRow(vm)
        Spacer(Modifier.height(16.dp))
        RateRow(vm)
        Spacer(Modifier.height(12.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(onClick = { vm.archiveCurrent() }, modifier = Modifier.weight(1f)) {
                Text("보관", fontSize = 13.sp)
            }
            OutlinedButton(onClick = { folderLauncher.launch(null) }, modifier = Modifier.weight(1f)) {
                Text("폴더 추가", fontSize = 13.sp)
            }
        }

        Spacer(Modifier.height(18.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
        Spacer(Modifier.height(8.dp))
        Text(
            "리스트 ${tracks.count { !it.archived }}곡",
            fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(6.dp))
        LazyColumn(Modifier.fillMaxSize()) {
            items(tracks, key = { it.uri }) { t ->
                TrackRow(t, isCurrent = t.uri == vm.currentUri) { vm.playTrack(t) }
            }
        }
    }
}

@Composable
private fun NowPlaying(vm: PlayerViewModel) {
    val accent = levelColor(vm.currentLevel)
    Column {
        Text(
            vm.currentTitle ?: "재생 준비됨",
            fontSize = 24.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                "단계 ${vm.currentLevel}/5",
                color = accent, fontSize = 13.sp, fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun TransportRow(vm: PlayerViewModel) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(76.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
                .clickable { vm.togglePlay() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                if (vm.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = "재생/일시정지",
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(36.dp)
            )
        }
        Spacer(Modifier.width(28.dp))
        Box(
            Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface)
                .clickable { vm.next() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Filled.SkipNext,
                contentDescription = "다음",
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

@Composable
private fun RateRow(vm: PlayerViewModel) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        RateButton("더 자주", levelColor(1), Modifier.weight(1f)) { vm.rate("more") }
        RateButton("적당히", MaterialTheme.colorScheme.onSurfaceVariant, Modifier.weight(1f)) { vm.rate("keep") }
        RateButton("외웠음", levelColor(5), Modifier.weight(1f)) { vm.rate("got") }
    }
}

@Composable
private fun RateButton(label: String, accent: Color, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surface)
            .clickable { onClick() }
            .padding(vertical = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = accent, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    }
}

@Composable
private fun TrackRow(t: Track, isCurrent: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (isCurrent) MaterialTheme.colorScheme.surface else Color.Transparent)
            .clickable { onClick() }
            .padding(vertical = 12.dp, horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(if (t.archived) MaterialTheme.colorScheme.surfaceVariant else levelColor(t.level))
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                t.title + if (t.archived) " · 보관" else "",
                maxLines = 1, overflow = TextOverflow.Ellipsis,
                fontSize = 15.sp,
                color = if (t.archived) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onBackground
            )
            Text(
                "재생 ${t.playCount}회 · 단계 ${t.level}",
                fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun EmptyState(onPick: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(bottom = 60.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            "들을 폴더를 한 번만 지정하세요",
            fontSize = 20.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(10.dp))
        Text(
            "그 폴더의 MP3가 리스트가 되고, 다음 실행부터는 자동으로 불러옵니다. 들으면서 빈도를 조절하면 됩니다.",
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(24.dp))
        Button(onClick = onPick, shape = RoundedCornerShape(14.dp)) {
            Text("폴더 선택", fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
    }
}
