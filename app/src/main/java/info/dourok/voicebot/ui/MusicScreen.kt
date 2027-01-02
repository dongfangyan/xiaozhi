package info.dourok.voicebot.ui

import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.layout.ContentScale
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import info.dourok.voicebot.music.LocalMusicPlayer
import info.dourok.voicebot.music.QuarkDriveClient
import info.dourok.voicebot.music.QuarkEntry
import info.dourok.voicebot.ui.components.DeskTheme
import info.dourok.voicebot.ui.theme.AppThemeState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun MusicScreen(
    onBack: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isDark by AppThemeState.isDarkFlow.collectAsState()
    val theme = if (isDark) DeskTheme.BLACK_GOLD else DeskTheme.SAKURA_FRESH
    // accent 上的字色：粉底用白字，黑金底用深字
    val onAccent = if (isDark) Color(0xFF1A1A20) else Color.White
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
        // UI稿背景：渐变+云朵/星云光晕+星点（代码绘制，贴近稿子氛围）
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width; val h = size.height
            val glow = if (isDark) Color(0xFF3E6FB5) else Color(0xFFF6B8D0)
            val glow2 = if (isDark) Color(0xFF7A5FBF) else Color(0xFFA8C8F0)
            drawCircle(glow.copy(alpha = 0.35f), w * 0.45f, Offset(w * 0.15f, h * 0.1f))
            drawCircle(glow2.copy(alpha = 0.30f), w * 0.5f, Offset(w * 0.9f, h * 0.25f))
            drawCircle(glow.copy(alpha = 0.25f), w * 0.55f, Offset(w * 0.5f, h * 1.05f))
            // 底部云朵
            val cloud = if (isDark) Color(0xFF1B3358).copy(alpha = 0.8f) else Color.White.copy(alpha = 0.75f)
            listOf(0.05f to 0.96f, 0.3f to 1.0f, 0.55f to 0.95f, 0.8f to 1.0f, 1.0f to 0.96f).forEach { (x, y) ->
                drawOval(cloud, Offset(w * x - w * 0.18f, h * y - h * 0.07f), Size(w * 0.36f, h * 0.14f))
            }
            // 星点
            val rnd = kotlin.random.Random(42)
            repeat(90) {
                drawCircle(Color.White.copy(alpha = rnd.nextFloat() * 0.7f + 0.2f),
                    rnd.nextFloat() * 3f + 1f, Offset(rnd.nextFloat() * w, rnd.nextFloat() * h * 0.8f))
            }
            if (isDark) { // 月亮
                drawCircle(Color(0xFFF5E6B8), w * 0.035f, Offset(w * 0.88f, h * 0.12f))
                drawCircle(theme.bgTop, w * 0.03f, Offset(w * 0.895f, h * 0.105f))
            }
        }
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
                        text = "音乐",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = theme.textPrimary
                    )
                }
                Surface(shape = RoundedCornerShape(50), color = theme.surface.copy(alpha = 0.75f),
                    modifier = Modifier.clickable {
                        scope.launch {
                            val list = withContext(Dispatchers.IO) { LocalMusicPlayer.scanTracks(context) }
                            Toast.makeText(context, "已扫描到 ${list.size} 首歌曲", Toast.LENGTH_SHORT).show()
                        }
                    }) {
                    Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp), tint = theme.eyeColor)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("刷新曲库", color = theme.eyeColor)
                    }
                }
            }

            // 正在播放：毛玻璃大卡 + 唱片占位（无封面/进度数据，不假造）
            val discTransition = rememberInfiniteTransition(label = "disc")
            val discAngle by discTransition.animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 12000, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "disc_angle"
            )
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                shape = RoundedCornerShape(36.dp),
                color = theme.surface.copy(alpha = 0.72f)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // 黑胶探出封套：黑盘+纹路+主题色标签，右上探出卡片
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(176.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(
                            modifier = Modifier
                                .offset(x = 42.dp, y = (-26).dp)
                                .size(196.dp)
                                .shadow(18.dp, CircleShape)
                                .rotate(if (state.isPlaying) discAngle else 0f)
                        ) {
                            val r = size.minDimension / 2f
                            val c = center
                            drawCircle(Color(0xFF26222A), r, c)
                            // 同心纹路
                            var gr = r * 0.92f
                            while (gr > r * 0.48f) {
                                drawCircle(
                                    color = if (theme == DeskTheme.BLACK_GOLD) Color(0xFFD8C9B2).copy(alpha = 0.22f) else Color.White.copy(alpha = 0.14f),
                                    radius = gr, center = c, style = Stroke(width = 1.5f)
                                )
                                gr -= r * 0.09f
                            }
                            // 外圈描边：黑金金边，其余淡白边
                            drawCircle(
                                color = if (theme == DeskTheme.BLACK_GOLD) Color(0xFFD8C9B2).copy(alpha = 0.65f) else Color.White.copy(alpha = 0.35f),
                                radius = r - 1f, center = c, style = Stroke(width = 2f)
                            )
                            // 中心标签：少女清新粉标、黑金金标（均为 theme.accent）
                            drawCircle(theme.accent, r * 0.44f, c)
                            drawCircle(Color.White.copy(alpha = 0.35f), r * 0.44f, c, style = Stroke(width = 1.5f))
                            // 中心孔
                            drawCircle(if (theme == DeskTheme.BLACK_GOLD) Color(0xFF141418) else Color.White, r * 0.11f, c)
                            // 左上高光弧
                            drawArc(
                                color = Color.White.copy(alpha = 0.55f),
                                startAngle = 150f, sweepAngle = 80f, useCenter = false,
                                topLeft = Offset(c.x - r * 0.88f, c.y - r * 0.88f),
                                size = Size(r * 1.76f, r * 1.76f),
                                style = Stroke(width = r * 0.045f)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = state.currentTrack?.title ?: "未选择歌曲",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = theme.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = state.currentTrack?.let { "${it.sourceLabel} · ${state.statusText}" } ?: state.statusText,
                        style = MaterialTheme.typography.bodySmall,
                        color = theme.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterHorizontally)
                    ) {
                        IconButton(onClick = { LocalMusicPlayer.previous(context) }, modifier = Modifier.size(52.dp)) {
                            Icon(Icons.Default.SkipPrevious, contentDescription = "上一首", tint = theme.textPrimary, modifier = Modifier.size(32.dp))
                        }
                        Surface(
                            modifier = Modifier
                                .size(72.dp)
                                .clickable {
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
                            shape = CircleShape,
                            color = theme.accent
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    if (state.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = if (state.isPlaying) "暂停" else "播放",
                                    tint = onAccent,
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                        }
                        IconButton(onClick = { LocalMusicPlayer.next(context) }, modifier = Modifier.size(52.dp)) {
                            Icon(Icons.Default.SkipNext, contentDescription = "下一首", tint = theme.textPrimary, modifier = Modifier.size(32.dp))
                        }
                        IconButton(onClick = { LocalMusicPlayer.stop() }, modifier = Modifier.size(44.dp)) {
                            Icon(Icons.Default.Stop, contentDescription = "停止", tint = theme.textSecondary, modifier = Modifier.size(24.dp))
                        }
                    }
                }
            }

            // 无框文字入口
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.clickable { showQuarkCard = !showQuarkCard },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Cloud, contentDescription = null, modifier = Modifier.size(18.dp), tint = theme.accent)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (showQuarkCard) "收起夸克云盘" else "夸克云盘", color = theme.textPrimary, fontWeight = FontWeight.Medium)
                }
                Row(
                    modifier = Modifier.clickable { showUrlCard = !showUrlCard },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(18.dp), tint = theme.textSecondary)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (showUrlCard) "收起直链" else "添加直链", color = theme.textSecondary)
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // 夸克云盘直连卡片
                if (showQuarkCard) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(28.dp),
                            colors = CardDefaults.cardColors(containerColor = theme.surface.copy(alpha = 0.82f))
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
                            shape = RoundedCornerShape(28.dp),
                            colors = CardDefaults.cardColors(containerColor = theme.surface.copy(alpha = 0.82f))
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
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = theme.textSecondary) },
                        shape = RoundedCornerShape(50),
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
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { LocalMusicPlayer.playTrack(context, track) }
                                    .padding(horizontal = 10.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (isCurrent) {
                                    Text("♪", color = theme.accent, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(24.dp))
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.MusicNote,
                                        contentDescription = null,
                                        tint = theme.textSecondary.copy(alpha = 0.65f),
                                        modifier = Modifier.width(24.dp).size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = track.title,
                                        color = if (isCurrent) theme.accent else theme.textPrimary,
                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (track.artist.isNotBlank()) {
                                        Text(
                                            text = track.artist,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = theme.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Text(
                                    text = track.sourceLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = theme.textSecondary,
                                    maxLines = 1
                                )
                                if (track.isRemote && !track.isQuarkFid) {
                                    IconButton(onClick = { LocalMusicPlayer.removeCustomUrlTrack(context, track.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "删除", tint = theme.textSecondary)
                                    }
                                }
                            }
                            HorizontalDivider(color = theme.textSecondary.copy(alpha = 0.16f), modifier = Modifier.padding(start = 44.dp))
                        }
                    }
                }
            }
        }
    }
}
