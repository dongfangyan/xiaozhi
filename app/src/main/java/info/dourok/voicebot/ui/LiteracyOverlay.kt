package info.dourok.voicebot.ui

import android.speech.tts.TextToSpeech
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.MutableStateFlow
import info.dourok.voicebot.device.LocalMemoryManager
import java.util.Locale

data class LiteracyCard(
    val char: String,
    val pinyin: String,
    val emoji: String,
    val category: String,
    val words: String,
    val chant: String
)

object LiteracyState {
    /** 支持语音 MCP 直接打开/关闭识字卡片 */
    val openFlow = MutableStateFlow(false)
    val selectedCategoryFlow = MutableStateFlow("全部")
}

private val LITERACY_CARDS = listOf(
    // 家人称呼
    LiteracyCard("爸", "bà", "👨", "家人", "爸爸 · 好爸爸", "爸爸有力气，举高高真开心！"),
    LiteracyCard("妈", "mā", "👩", "家人", "妈妈 · 抱妈妈", "妈妈温柔像太阳，亲亲抱抱最温暖。"),
    LiteracyCard("爷", "yé", "👴", "家人", "爷爷 · 笑眯眯", "爷爷笑眯眯，陪宝宝玩游戏。"),
    LiteracyCard("奶", "nǎi", "👵", "家人", "奶奶 · 甜甜粥", "奶奶煮甜甜的粥，香喷喷！"),
    LiteracyCard("我", "wǒ", "🙋", "家人", "我爱你 · 我的手", "小小手，指自己，这就是“我”！"),
    LiteracyCard("宝", "bǎo", "👶", "家人", "宝宝 · 宝贝", "你是爸爸妈妈的超级小宝贝！"),
    LiteracyCard("爱", "ài", "❤️", "家人", "爱你 · 关爱", "双手抱抱自己，我爱爸爸妈妈！"),
    // 身体部位
    LiteracyCard("头", "tóu", "🙂", "身体", "大头 · 摸摸头", "圆圆小脑袋，戴帽子的小头头。"),
    LiteracyCard("眼", "yǎn", "👀", "身体", "眼睛 · 大眼睛", "亮晶晶，一眨一眨看世界。"),
    LiteracyCard("耳", "ěr", "👂", "身体", "耳朵 · 小耳朵", "左边一个右边一个，竖起来听声音。"),
    LiteracyCard("口", "kǒu", "👄", "身体", "小口 · 张口", "像张开的方方小嘴巴，吃饭说话都要它。"),
    LiteracyCard("鼻", "bí", "👃", "身体", "鼻子 · 小鼻子", "长在脸中间，闻闻花香香。"),
    LiteracyCard("牙", "yá", "🦷", "身体", "牙齿 · 刷牙", "白白小小排队站，早晚都要刷刷刷。"),
    LiteracyCard("手", "shǒu", "✋", "身体", "小手 · 拍手", "五根手指头，拍拍手呀招招手。"),
    LiteracyCard("脚", "jiǎo", "🦶", "身体", "小脚 · 跺脚", "走路蹦蹦跳，穿袜袜的小脚丫。"),
    // 自然天地
    LiteracyCard("日", "rì", "☀️", "自然", "红日 · 太阳", "圆圆一个框，中间一小横，就是红太阳。"),
    LiteracyCard("月", "yuè", "🌙", "自然", "月亮 · 弯月", "弯弯像小船，挂在夜空亮闪闪。"),
    LiteracyCard("星", "xīng", "⭐", "自然", "星星 · 星空", "一闪一闪亮晶晶，满天都是小眼睛。"),
    LiteracyCard("水", "shuǐ", "💧", "自然", "喝水 · 清水", "哗啦啦，滑溜溜，渴了要喝白开水。"),
    LiteracyCard("火", "huǒ", "🔥", "自然", "大火 · 火苗", "红彤彤，热乎乎，危险不能摸哦。"),
    LiteracyCard("山", "shān", "⛰️", "自然", "大山 · 爬山", "中间高高两边低，像三座尖尖小山峰。"),
    LiteracyCard("云", "yún", "☁️", "自然", "白云 · 朵朵云", "软绵绵，像棉花糖，飘在蓝天上。"),
    LiteracyCard("雨", "yǔ", "🌧️", "自然", "下雨 · 小雨点", "滴答滴答，小雨点落下来啦。"),
    LiteracyCard("雪", "xuě", "❄️", "自然", "下雪 · 雪花", "白白凉凉的雪花，飘呀飘。"),
    // 小动物
    LiteracyCard("猫", "māo", "🐱", "动物", "小猫 · 猫咪", "喵喵叫，爱吃小鱼，软乎乎的小猫。"),
    LiteracyCard("狗", "gǒu", "🐶", "动物", "小狗 · 汪汪", "汪汪叫，摇摇尾巴，是宝宝的好朋友。"),
    LiteracyCard("兔", "tù", "🐰", "动物", "白兔 · 长耳朵", "长耳朵，红眼睛，蹦蹦跳跳爱吃萝卜。"),
    LiteracyCard("鱼", "yú", "🐟", "动物", "小鱼 · 金鱼", "吐泡泡，在水里自由自在地游呀游。"),
    LiteracyCard("鸟", "niǎo", "🐦", "动物", "小鸟 · 飞鸟", "叽叽喳喳，张开翅膀飞上大树梢。"),
    LiteracyCard("鸭", "yā", "🦆", "动物", "小鸭 · 嘎嘎", "嘎嘎嘎，摇摇摆摆下水玩。"),
    LiteracyCard("牛", "niú", "🐮", "动物", "奶牛 · 小牛", "哞哞叫，产甜甜的白牛奶。"),
    // 水果食物
    LiteracyCard("果", "guǒ", "🍎", "水果", "苹果 · 水果", "红红圆圆咔嚓脆，宝宝每天吃水果。"),
    LiteracyCard("瓜", "guā", "🍉", "水果", "西瓜 · 木瓜", "绿皮红瓤黑籽籽，夏天的甜西瓜。"),
    LiteracyCard("蕉", "jiāo", "🍌", "水果", "香蕉 · 黄香蕉", "弯弯像月亮，剥开皮香又甜。"),
    LiteracyCard("米", "mǐ", "🍚", "水果", "大米 · 米饭", "白白胖胖小香米，吃饱长高高。"),
    LiteracyCard("奶", "nǎi", "🥛", "水果", "牛奶 · 喝奶", "咕咚咕咚喝牛奶，身体壮壮的。"),
    // 数字大小
    LiteracyCard("一", "yī", "1️⃣", "数字", "一个 · 第一", "横着画一条，像一根小木棒。"),
    LiteracyCard("二", "èr", "2️⃣", "数字", "两个 · 第二", "上面短下面长，两条小横排排队。"),
    LiteracyCard("三", "sān", "3️⃣", "数字", "三个 · 第三", "三条横线排整齐，数到三就跳！"),
    LiteracyCard("大", "dà", "🐘", "数字", "大大 · 大象", "张开双臂站直直，这就是“大”！"),
    LiteracyCard("小", "xiǎo", "🐜", "数字", "小小 · 小手", "小小一粒米，宝宝的小手真可爱。")
)

@Composable
fun LiteracyOverlay(onClose: () -> Unit) {
    val context = LocalContext.current
    val categories = listOf("全部", "家人", "身体", "自然", "动物", "水果", "数字")
    var selectedCategory by remember { mutableStateOf(LiteracyState.selectedCategoryFlow.value) }
    val cards = remember(selectedCategory) {
        if (selectedCategory == "全部") LITERACY_CARDS
        else LITERACY_CARDS.filter { it.category == selectedCategory }
    }
    var index by remember(selectedCategory) { mutableIntStateOf(0) }
    val card = cards[index % cards.size]

    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    DisposableEffect(context) {
        var instance: TextToSpeech? = null
        instance = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                instance?.language = Locale.SIMPLIFIED_CHINESE
                instance?.setSpeechRate(0.78f) // 温柔慢速适合 1-3 岁宝宝
            }
        }
        tts = instance
        onDispose {
            instance?.stop()
            instance?.shutdown()
        }
    }

    fun speakCard(c: LiteracyCard) {
        LocalMemoryManager.recordLiteracyChar(context, c.char)
        tts?.speak("${c.char}。${c.words.replace(" · ", "，")}。${c.chant}", TextToSpeech.QUEUE_FLUSH, null, "lit_${c.char}")
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFFFFF8EC), Color(0xFFFFEED9))
                )
            )
            .padding(20.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 顶部栏
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "宝宝识字大卡片（${index + 1}/${cards.size}）",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF5A3B28)
                )
                IconButton(onClick = onClose) {
                    Icon(Icons.Default.Close, contentDescription = "关闭", tint = Color(0xFF5A3B28), modifier = Modifier.size(30.dp))
                }
            }

            // 分类筛选
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = {
                            selectedCategory = cat
                            LiteracyState.selectedCategoryFlow.value = cat
                        },
                        label = { Text(cat, fontSize = 16.sp) }
                    )
                }
            }

            // 中央大卡片
            Card(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                shape = RoundedCornerShape(32.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(32.dp)
                    ) {
                        Text(text = card.emoji, fontSize = 96.sp)
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = card.pinyin,
                                fontSize = 38.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFFE06D3E)
                            )
                            Text(
                                text = card.char,
                                fontSize = 152.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF2D221E),
                                lineHeight = 160.sp
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFFFFF0DD)
                    ) {
                        Text(
                            text = card.words,
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                            fontSize = 24.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF7B4A24)
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = card.chant,
                        fontSize = 22.sp,
                        color = Color(0xFF6B5344),
                        textAlign = TextAlign.Center
                    )
                }
            }

            // 底部大按钮控制
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { index = (index - 1 + cards.size) % cards.size; speakCard(cards[index]) },
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = Color(0xFF5A3B28))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("上一个", fontSize = 18.sp, color = Color(0xFF5A3B28))
                }
                Button(
                    onClick = { speakCard(card) },
                    shape = RoundedCornerShape(28.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF8C5A))
                ) {
                    Icon(Icons.Default.VolumeUp, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("读给宝宝听", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { index = cards.indices.random(); speakCard(cards[index]) },
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Icon(Icons.Default.Shuffle, contentDescription = null, tint = Color(0xFF5A3B28))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("随机", fontSize = 18.sp, color = Color(0xFF5A3B28))
                }
                Button(
                    onClick = { index = (index + 1) % cards.size; speakCard(cards[index]) },
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF5A8DEE))
                ) {
                    Text("下一个", fontSize = 18.sp)
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                }
            }
        }
    }
}
