package info.dourok.voicebot.ui

import android.widget.Toast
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import info.dourok.voicebot.music.LocalMusicPlayer
import info.dourok.voicebot.music.QuarkDriveClient
import info.dourok.voicebot.music.QuarkEntry
import info.dourok.voicebot.ui.components.DeskTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun MusicScreen(
    onBack: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val theme = DeskTheme.CYBER_CYAN
    val state by LocalMusicPlayer.stateFlow.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var showQuarkCard by remember { mutableStateOf(false) }
    var showUrlCard by remember { mutableStateOf(false) }

    // 夸克云盘直连状态
    var quarkCookie by remember { mutableStateOf(QuarkDriveClient.getSavedCookie(context)) }
    val savedDir = remember { QuarkDriveClient.getSavedDir(context) }
    var currentDirFid by remember { mutableStateOf(savedDir.first) }
    var currentDirName by remember { mutableStateOf(savedDir.second) }
    var dirStack by remember { mutableStateOf(listOf("0" to "根目录")) }
    var quarkEntries by remember { mutableStateOf<List<QuarkEntry>>(emptyList()) }
    var quarkBusy by remember { mutableStateOf(false) }
    var quarkStatus by remember {
        mutableStateOf(
            if (quarkCookie.isBlank()) "未配置 Cookie。不配也能自动扫描夸克 App 已下载到本地的 MP3。"
            else "已保存 Cookie · 当前同步目录：$currentDirName"
        )
    }

    // 自定义在线直链
    var urlTitle by remember { mutableStateOf("") }
    var urlValue by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            LocalMusicPlayer.scanTracks(context)
        }
    }

    fun loadQuarkFolder(fid: String, name: String, pushStack: Boolean) {
        if (quarkCookie.isBlank()) {
            quarkStatus = "请先粘贴 pan.quark.cn 的 Cookie 并点保存"
            return
        }
        quarkBusy = true
        quarkStatus = "正在读取「$name」..."
        scope.launch {
            val res = withContext(Dispatchers.IO) {
                QuarkDriveClient.listFolder(quarkCookie, fid)
            }
            quarkBusy = false
            res.fold(
                onSuccess = { list ->
                    quarkEntries = list
                    currentDirFid = fid
                    currentDirName = name
                    if (pushStack) dirStack = dirStack + (fid to name)
                    val dirCount = list.count { it.isDir }
                    val fileCount = list.size - dirCount
                    quarkStatus = "「$name」：$dirCount 个文件夹，$fileCount 个文件"
                },
                onFailure = { e ->
                    quarkStatus = "读取失败：${e.message}"
                }
            )
        }
    }

    val filteredTracks = remember(state.tracks, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) state.tracks
        else state.tracks.filter {
            it.title.lowercase().contains(q) ||
                it.artist.lowercase().contains(q) ||
                it.sourceLabel.lowercase().contains(q)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(theme.bgTop, theme.bgBottom)))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(16.dp)
        ) {
            // 顶部返回栏
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回", tint = theme.textPrimary)
                    }
                    Text(
                        text = "音乐库 · 夸克云盘",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = theme.textPrimary
                    )
                }
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            val list = withContext(Dispatchers.IO) { LocalMusicPlayer.scanTracks(context) }
                            Toast.makeText(context, "已扫描到 ${list.size} 首歌曲", Toast.LENGTH_SHORT).show()
                        }
                    }
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp), tint = theme.eyeColor)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("刷新曲库", color = theme.eyeColor)
                }
            }

            // 正在播放控制卡片
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = theme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.MusicNote, contentDescription = null, tint = theme.eyeColor)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = state.currentTrack?.title ?: "未选择歌曲",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = theme.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = state.statusText,
                                style = MaterialTheme.typography.bodySmall,
                                color = theme.textSecondary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                    ) {
                        OutlinedButton(onClick = { LocalMusicPlayer.previous(context) }) {
                            Icon(Icons.Default.SkipPrevious, contentDescription = "上一首", tint = theme.textPrimary)
                        }
                        Button(
                            onClick = {
                                if (state.isPlaying) {
                                    LocalMusicPlayer.pause()
                                } else if (state.currentTrack != null) {
                                    val r = LocalMusicPlayer.resume()
                                    if (r.contains("没有") || r.contains("失败")) {
                                        LocalMusicPlayer.playTrack(context, state.currentTrack!!)
                                    }
                                } else {
                                    LocalMusicPlayer.playByQuery(context, "随机")
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = theme.accent, contentColor = Color(0xFF0A1420))
                        ) {
                            Icon(
                                if (state.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (state.isPlaying) "暂停" else "播放"
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (state.isPlaying) "暂停" else "播放")
                        }
                        OutlinedButton(onClick = { LocalMusicPlayer.next(context) }) {
                            Icon(Icons.Default.SkipNext, contentDescription = "下一首", tint = theme.textPrimary)
                        }
                        OutlinedButton(onClick = { LocalMusicPlayer.stop() }) {
                            Icon(Icons.Default.Stop, contentDescription = "停止", tint = theme.textPrimary)
                        }
                    }
                }
            }

            // 展开按钮行
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { showQuarkCard = !showQuarkCard },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Cloud, contentDescription = null, modifier = Modifier.size(16.dp), tint = theme.eyeColor)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (showQuarkCard) "收起夸克云盘" else "夸克云盘直连", color = theme.eyeColor)
                }
                OutlinedButton(
                    onClick = { showUrlCard = !showUrlCard },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(16.dp), tint = theme.textPrimary)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (showUrlCard) "收起在线直链" else "添加在线/AList直链", color = theme.textPrimary)
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // 夸克云盘直连卡片
                if (showQuarkCard) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = theme.surface.copy(alpha = 0.92f))
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "免下载读取夸克云盘 MP3：在电脑浏览器登录 pan.quark.cn，按 F12 → Network 任意请求里复制 Cookie 粘贴到下方（仅保存在平板本地）。",
                                    color = theme.textSecondary,
                                    style = MaterialTheme.typography.bodySmall
                                )
                                OutlinedTextField(
                                    value = quarkCookie,
                                    onValueChange = { quarkCookie = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("夸克网盘 Cookie") },
                                    maxLines = 2,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = theme.textPrimary,
                                        unfocusedTextColor = theme.textPrimary,
                                        focusedBorderColor = theme.accent
                                    )
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        enabled = !quarkBusy,
                                        onClick = {
                                            QuarkDriveClient.saveCookie(context, quarkCookie)
                                            dirStack = listOf("0" to "根目录")
                                            loadQuarkFolder("0", "根目录", pushStack = false)
                                        }
                                    ) {
                                        Text("保存并浏览云盘")
                                    }
                                    OutlinedButton(
                                        enabled = !quarkBusy && quarkCookie.isNotBlank(),
                                        onClick = {
                                            QuarkDriveClient.saveCookie(context, quarkCookie)
                                            quarkBusy = true
                                            quarkStatus = "正在从「$currentDirName」同步 MP3..."
                                            scope.launch {
                                                val res = withContext(Dispatchers.IO) {
                                                    QuarkDriveClient.syncAudioFromFolder(context, quarkCookie, currentDirFid, currentDirName)
                                                }
                                                quarkBusy = false
                                                res.fold(
                                                    onSuccess = { synced ->
                                                        withContext(Dispatchers.IO) { LocalMusicPlayer.scanTracks(context) }
                                                        quarkStatus = "同步成功！从「$currentDirName」接入 ${synced.size} 首音频，现在可直接对小智点歌！"
                                                    },
                                                    onFailure = { e ->
                                                        quarkStatus = "同步失败：${e.message}"
                                                    }
                                                )
                                            }
                                        }
                                    ) {
                                        Text("设为曲库并同步 MP3", color = theme.eyeColor)
                                    }
                                }
                                Text(text = quarkStatus, color = theme.eyeColor, style = MaterialTheme.typography.bodySmall)

                                if (dirStack.size > 1) {
                                    OutlinedButton(
                                        enabled = !quarkBusy,
                                        onClick = {
                                            val parent = dirStack[dirStack.size - 2]
                                            dirStack = dirStack.dropLast(1)
                                            loadQuarkFolder(parent.first, parent.second, pushStack = false)
                                        }
                                    ) {
                                        Text("返回上级（当前：${currentDirName}）", color = theme.textPrimary)
                                    }
                                }

                                quarkEntries.filter { it.isDir }.forEach { folder ->
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable(enabled = !quarkBusy) {
                                                loadQuarkFolder(folder.fid, folder.fileName, pushStack = true)
                                            },
                                        shape = RoundedCornerShape(10.dp),
                                        color = theme.bgBottom.copy(alpha = 0.7f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Default.Folder, contentDescription = null, tint = theme.accent, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(folder.fileName, color = theme.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 自定义在线/AList直链卡片
                if (showUrlCard) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = theme.surface.copy(alpha = 0.92f))
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = urlTitle,
                                    onValueChange = { urlTitle = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("歌曲名称") },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = theme.textPrimary,
                                        unfocusedTextColor = theme.textPrimary
                                    )
                                )
                                OutlinedTextField(
                                    value = urlValue,
                                    onValueChange = { urlValue = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("MP3 直链（支持 AList / HTTP）") },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = theme.textPrimary,
                                        unfocusedTextColor = theme.textPrimary
                                    )
                                )
                                Button(
                                    onClick = {
                                        if (urlValue.isBlank()) {
                                            Toast.makeText(context, "请填写直链 URL", Toast.LENGTH_SHORT).show()
                                            return@Button
                                        }
                                        LocalMusicPlayer.addCustomUrlTrack(context, urlTitle, urlValue)
                                        urlTitle = ""
                                        urlValue = ""
                                        Toast.makeText(context, "已添加到曲库", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("添加到曲库")
                                }
                            }
                        }
                    }
                }

                // 搜索栏
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("搜索歌名 / 来源（共 ${state.tracks.size} 首）", color = theme.textSecondary.copy(alpha = 0.7f)) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = theme.textPrimary,
                            unfocusedTextColor = theme.textPrimary,
                            focusedBorderColor = theme.accent,
                            unfocusedBorderColor = theme.textSecondary.copy(alpha = 0.35f)
                        )
                    )
                }

                if (filteredTracks.isEmpty()) {
                    item {
                        Text(
                            text = "还没有找到歌曲。\n1. 可在平板「夸克」App 里把网盘 MP3 点下载，再点右上角「刷新曲库」；\n2. 或展开「夸克云盘直连」填入 Cookie 直接同步播放，免下载省空间。",
                            color = theme.textSecondary,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    }
                } else {
                    items(filteredTracks, key = { it.id }) { track ->
                        val isCurrent = state.currentTrack?.id == track.id
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { LocalMusicPlayer.playTrack(context, track) },
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isCurrent) theme.accent.copy(alpha = 0.2f) else theme.surface.copy(alpha = 0.72f)
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MusicNote,
                                    contentDescription = null,
                                    tint = if (isCurrent) theme.eyeColor else theme.textSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = track.title,
                                        color = if (isCurrent) theme.eyeColor else theme.textPrimary,
                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${track.sourceLabel} · ${track.artist}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = theme.textSecondary,
                                        maxLines = 1
                                    )
                                }
                                if (track.isRemote && !track.isQuarkFid) {
                                    IconButton(onClick = { LocalMusicPlayer.removeCustomUrlTrack(context, track.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "删除", tint = theme.textSecondary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
