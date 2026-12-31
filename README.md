# 小智AI · P601 适配版（Android 32位桌搭客户端）

基于 [douo/xiaozhi-android](https://github.com/douo/xiaozhi-android) 与 [78/xiaozhi-esp32](https://github.com/78/xiaozhi-esp32) 开放协议定制的 Android 原生语音客户端，针对 **三星 Galaxy Note 10.1 2014（SM-P601，Android 10 / 32 位 `armeabi-v7a`）** 等老款平板做了专项适配与功能扩展。

> 本项目仅用于个人学习与体验，遵循原项目相关开源说明。使用夸克云盘直连功能时，Cookie 仅保存在本机 `SharedPreferences`，不会上传到任何第三方服务器。

---

## 核心新增特性

### 1. 32 位 `armeabi-v7a` 精简适配
- 锁定 `armeabi-v7a` 打包（支持 `-Pabi=<abi>` 按需指定架构），降低包体与内存占用。
- 默认使用 **WebSockets** 连接官方或自建服务，并持久化连接配置。
- 调优 Opus 编码参数（24 kbps / complexity 5），降低老旧 32 位处理器负载。
- 汉化 6 位激活码页面，提供「复制激活码」「打开 xiaozhi.me」「返回重新连接」。
- 修复断开连接后录音线程仍空写 WebSocket 刷日志的问题，以及退出时取消协程的误报日志。

### 2. 桌搭动态表情引擎（纯矢量 Canvas）
- 在高分屏上锐利显示、零额外图片内存负担，比 Live2D 更省资源。
- **3 套深色护眼配色循环切换**（自动记住选择）：**科技蓝** / **暖萌** / **粉紫**。
- **21 种情绪 + 星星眼彩蛋**差异化矢量精绘与动画特效（爆笑 `><`、跳动爱心、飞吻爱心、生气青筋与微抖、哭泣泪滴、害羞汗滴、墨镜扫光、打哈欠飘 `Zzz`、思考泡泡、困惑问号、螺旋搞怪眼等）。
- **待机自主微表情**：静止放桌上时自动随机左右看、Wink、冒星星眼、犯困打哈欠或双连快速眨眼。
- **戳脸互动**：轻点脸蛋触发 Q 弹缩放与随机卖萌回应。
- 顶部快捷栏支持：**桌搭/列表**、**大眼/Emoji**、**换表情**、**配色切换**、**音乐**、**遥控**、**音色（直达控制台）**、**常亮/息屏**。

### 3. 本地 MCP 工具框架
- 握手 `hello` 声明 `features.mcp = true`，完整支持 `initialize` / `tools/list` / `tools/call`。
- 支持语音或文字打开平板已安装应用（`self.app.open` / `self.app.list_installed`），以及查询电量、充电状态、媒体音量、红外状态和时间（`self.device.get_status`）。

### 4. 内置万能红外遥控（`self.ir.*`）
- 调用 Android `ConsumerIrManager` 驱动内置红外发射器，支持 **「红外灯自检」**（配合手机相机观察红外孔是否闪烁）。
- 内置协议编码器：
  - **COOLIX（`0xB2`）**：国内美的及多数小米/米家代工空调主力协议
  - **TCL112AC**：TCL / 乐华 / 部分米家与长虹系空调
  - **Midea（48-bit）**：美的 / 华凌 / 酷风
  - **Gree（67-bit YAA/YAW1F）**：格力 / 晶弘 / TOSOT
  - **NEC（32-bit）**：通用电视 / 风扇 / 机顶盒
  - **Pronto Hex / Raw 原始码导入**：支持粘贴自定义红外码
- 试配成功后给家电起名字（如「房间小米空调」），自动接入小智 MCP，直接语音开关与调温。

### 5. 统一音乐库 + 夸克云盘直连（`self.music.*`）
- **免下载直连夸克云盘**：在「音乐 → 夸克云盘直连」填入 `pan.quark.cn` Cookie，可直接浏览云盘目录并同步 MP3/M4A/FLAC/WAV/OGG/AAC；点歌时仅流式缓存当前播放的一首到临时文件，不占持久存储。
- **本地与夸克下载自动扫描**：免 Cookie 自动扫描 `/sdcard/Quark/Download`、`/sdcard/Quark/CloudDrive`、`/sdcard/Music`、`/sdcard/Download` 及系统媒体库。
- **在线 / AList 直链扩展**：支持手动添加/删除自定义 HTTP 音频直链。
- **MCP 语音点歌控制**：支持查歌单、按歌名/歌手/“随机”播歌、暂停/继续/上一首/下一首/停止；**小智说话时自动将背景音乐音量压低至 18%**，说完自动恢复。

---

## 构建说明

环境要求：
- JDK 17+
- Android SDK `android-35`
- `CMake 3.22.1` + `NDK 26.3.11579264`

构建步骤：
1. 在项目根目录创建 `local.properties`（已被 `.gitignore` 忽略，请勿提交），填入你的 SDK 路径：
   ```properties
   sdk.dir=<你的 Android SDK 路径>
   ```
2. 执行编译：
   ```bash
   # Windows
   .\gradlew.bat assembleDebug

   # Linux / macOS
   ./gradlew assembleDebug
   ```
3. 产物路径：`app/build/outputs/apk/debug/app-debug.apk`

---

## 使用提示

1. 首次打开点击 **「连接」** 后，若提示 6 位激活码，前往 [xiaozhi.me](https://xiaozhi.me) 登录控制台添加设备并输入激活码。
2. 音色可在控制台对应智能体的「配置角色」中修改，或点击 App 顶部 **「音色」** 按钮直达。
3. 使用夸克云盘直连时请妥善保管自己的 Cookie，**切勿将其粘贴到公开仓库或 Issue 中**。

---

## 致谢

- [douo/xiaozhi-android](https://github.com/douo/xiaozhi-android)
- [78/xiaozhi-esp32](https://github.com/78/xiaozhi-esp32)
- [crankyoldgit/IRremoteESP8266](https://github.com/crankyoldgit/IRremoteESP8266)（红外协议参考）
