package info.dourok.voicebot

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.android.components.ActivityComponent
import info.dourok.voicebot.data.FormRepository
import info.dourok.voicebot.device.DailyTaskManager
import info.dourok.voicebot.ui.ActivationScreen
import info.dourok.voicebot.ui.ChatScreen
import android.content.Intent
import info.dourok.voicebot.ui.IrRemoteScreen
import info.dourok.voicebot.ui.LiteracyState
import info.dourok.voicebot.ui.MusicScreen
import info.dourok.voicebot.ui.ServerFormScreen
import info.dourok.voicebot.widget.XiaozhiWidgetProvider
import info.dourok.voicebot.ui.theme.AppThemeState
import info.dourok.voicebot.ui.theme.VoicebotclientandroidTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch


@AndroidEntryPoint
class MainActivity : ComponentActivity() {


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.d("MainActivity", "onCreate")
        val initialTarget = intent?.getStringExtra(XiaozhiWidgetProvider.EXTRA_SHORTCUT_TARGET)
        val audioReadPerm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        val neededPerms = if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.Q) {
            listOf(Manifest.permission.RECORD_AUDIO, audioReadPerm, Manifest.permission.WRITE_EXTERNAL_STORAGE)
        } else {
            listOf(Manifest.permission.RECORD_AUDIO, audioReadPerm)
        }
        val missing = neededPerms.filter {
            ActivityCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, missing.toTypedArray(), 0)
        } else {
            Log.d("MainActivity", "Permissions granted")
        }
        AppThemeState.isDarkFlow.value =
            getSharedPreferences("app_prefs", MODE_PRIVATE).getString("desk_theme", "SAKURA_FRESH") == "BLACK_GOLD"
        enableEdgeToEdge()
        setContent {
            val isDark by AppThemeState.isDarkFlow.collectAsState()
            VoicebotclientandroidTheme(darkTheme = isDark) {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    Column {
                        Spacer(modifier = Modifier.height(innerPadding.calculateTopPadding()))
                        AppNavigation(initialTarget = initialTarget)
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val target = intent.getStringExtra(XiaozhiWidgetProvider.EXTRA_SHORTCUT_TARGET) ?: return
        if (target == "literacy") {
            LiteracyState.openFlow.value = true
        }
        if (target == "tasks") {
            DailyTaskManager.panelOpenFlow.value = true
        }
    }
}

@Composable
fun AppNavigation(initialTarget: String? = null) {
    val navController = rememberNavController()
    val activity = LocalContext.current as Activity
    val entryPoint = EntryPointAccessors.fromActivity(activity, NavigationEntryPoint::class.java)
    val navigationEvents = entryPoint.getNavigationEvents()

    LaunchedEffect(initialTarget) {
        when (initialTarget) {
            "voice" -> navController.navigate("chat") { launchSingleTop = true }
            "literacy" -> {
                LiteracyState.openFlow.value = true
                navController.navigate("chat") { launchSingleTop = true }
            }
            "tasks" -> {
                DailyTaskManager.panelOpenFlow.value = true
                navController.navigate("chat") { launchSingleTop = true }
            }
            "ir" -> navController.navigate("ir") { launchSingleTop = true }
            "music" -> navController.navigate("music") { launchSingleTop = true }
        }
    }


    Log.d("AppNavigation", "navigationEvents: $navigationEvents")

    LaunchedEffect(navController) {
        navigationEvents.collect { route ->
            navController.navigate(route)
        }
    }

    val autoOpenChat = androidx.compose.runtime.remember {
        activity.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
            .getBoolean("has_connected_once", false)
    }

    NavHost(navController = navController, startDestination = if (autoOpenChat) "chat" else "form") {
        composable("form") {
            val canReturn = navController.previousBackStackEntry != null ||
                activity.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
                    .getBoolean("has_connected_once", false)
            ServerFormScreen(
                onBack = if (canReturn) {
                    {
                        if (!navController.popBackStack()) {
                            navController.navigate("chat") { launchSingleTop = true }
                        }
                    }
                } else null
            )
        }
        composable("activation") {
            ActivationScreen(onBack = { navController.popBackStack("form", inclusive = false) })
        }
        composable("chat") {
            ChatScreen(
                onOpenSettings = {
                    if (!navController.popBackStack("form", inclusive = false)) {
                        navController.navigate("form") { launchSingleTop = true }
                    }
                },
                onOpenIrRemote = { navController.navigate("ir") },
                onOpenMusic = { navController.navigate("music") }
            )
        }
        composable("ir") {
            IrRemoteScreen(onBack = { navController.popBackStack() })
        }
        composable("music") {
            MusicScreen(onBack = { navController.popBackStack() })
        }
    }
}

