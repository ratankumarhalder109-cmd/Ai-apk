package com.yesmin.ai.ui

import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import com.yesmin.ai.YesminApplication
import com.yesmin.ai.livecall.AssistantUiState
import com.yesmin.ai.livecall.LiveCallCoordinator
import com.yesmin.ai.ui.components.YesminLogoVector
import com.yesmin.ai.ui.theme.*
import com.yesmin.ai.voice.SpeechRecognizerManager

class MainActivity : ComponentActivity() {

    private lateinit var sttManager: SpeechRecognizerManager
    private lateinit var coordinator: LiveCallCoordinator

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        val app = application as YesminApplication

        sttManager = SpeechRecognizerManager(this)
        coordinator = LiveCallCoordinator(
            scope = lifecycleScope,
            sttManager = sttManager,
            geminiRepository = app.geminiRepository,
            ttsManager = app.elevenLabsTtsManager,
            memoryRepository = app.memoryRepository,
            commandRouter = app.commandRouter
        )

        setContent {
            YesminTheme {
                YesminAppShell(
                    app = app,
                    coordinator = coordinator
                )
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        sttManager.destroy()
        (application as YesminApplication).elevenLabsTtsManager.stop()
    }
}

@Composable
fun YesminAppShell(
    app: YesminApplication,
    coordinator: LiveCallCoordinator
) {
    var selectedTab by remember { mutableStateOf("Home") }
    var languageCode by remember { mutableStateOf("en") }

    Scaffold(
        containerColor = DeepNavyBg,
        bottomBar = {
            NavigationBar(containerColor = DeepNavySurface) {
                val tabs = listOf(
                    "Home" to Icons.Default.Home,
                    "Chat" to Icons.Default.ChatBubble,
                    "Tools" to Icons.Default.Build,
                    "Premium" to Icons.Default.Star,
                    "Profile" to Icons.Default.Person
                )
                tabs.forEach { (label, icon) ->
                    NavigationBarItem(
                        selected = selectedTab == label,
                        onClick = { selectedTab = label },
                        icon = { Icon(icon, contentDescription = label) },
                        label = { Text(label, fontSize = 11.sp) }
                    )
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            when (selectedTab) {
                "Home" -> HomeComposeScreen(
                    languageCode = languageCode,
                    onStartChatting = { selectedTab = "Chat" },
                    onExploreTools = { selectedTab = "Tools" }
                )
                "Chat" -> VoiceAndChatComposeScreen(coordinator = coordinator)
                "Tools" -> ToolsComposeScreen(onOpenChat = { selectedTab = "Chat" })
                "Premium" -> PremiumComposeScreen()
                "Profile" -> ProfileComposeScreen(
                    languageCode = languageCode,
                    onChangeLanguage = { languageCode = it }
                )
            }
        }
    }
}

@Composable
fun HomeComposeScreen(
    languageCode: String,
    onStartChatting: () -> Unit,
    onExploreTools: () -> Unit
) {
    val isBn = languageCode == "bn"
    val tools = listOf(
        "AI Chat" to "Bengali & English streaming",
        "Image Generator" to "Style & aspect ratio studio",
        "Voice Assistant" to "Hands-free STT + TTS",
        "Photo Editor" to "Filters & export",
        "PDF Tools" to "Summarize & ask PDFs",
        "More Tools" to "Camera Vision & Memory"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            YesminLogoVector(size = 48.dp)
            Column {
                Text("AI Yesmin AI", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text(
                    text = if (isBn) "আপনার স্মার্ট এআই অ্যাসিস্ট্যান্ট" else "Chat • Create • Edit • Explore",
                    color = GoldAccent,
                    fontSize = 12.sp
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = onStartChatting,
                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Text(if (isBn) "চ্যাট শুরু করুন" else "Start Chatting", color = DeepNavyBg, fontWeight = FontWeight.SemiBold)
            }
            OutlinedButton(
                onClick = onExploreTools,
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Text(if (isBn) "এআই টুলস দেখুন" else "Explore AI Tools", color = Color.White)
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(tools) { (title, subtitle) ->
                Column(
                    modifier = Modifier
                        .background(DeepNavySurface, RoundedCornerShape(16.dp))
                        .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(16.dp))
                        .clickable { onExploreTools() }
                        .padding(14.dp)
                ) {
                    Text(title, color = ElectricBlue, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(subtitle, color = Color(0xFF94A3B8), fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
fun VoiceAndChatComposeScreen(coordinator: LiveCallCoordinator) {
    val state by coordinator.state.collectAsState()
    val messages by coordinator.messages.collectAsState()
    var inputText by remember { mutableStateOf("") }

    val micPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) coordinator.startListeningLoop(liveCall = false)
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text(
            text = "Status: ${state.name}",
            color = NeonPurple,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(Modifier.height(8.dp))
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(messages) { msg ->
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = if (msg.isUser) Alignment.CenterEnd else Alignment.CenterStart
                ) {
                    Surface(
                        color = if (msg.isUser) Color(0xFF172554) else DeepNavySurface,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            text = msg.text,
                            color = Color.White,
                            modifier = Modifier.padding(12.dp),
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = { Text("Type or speak...") },
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = {
                    if (inputText.isNotBlank()) {
                        coordinator.handleUserUtterance(inputText)
                        inputText = ""
                    } else if (state == AssistantUiState.IDLE) {
                        micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    } else {
                        coordinator.stopAll()
                    }
                },
                modifier = Modifier.background(
                    Brush.linearGradient(listOf(ElectricBlue, NeonPurple)),
                    RoundedCornerShape(12.dp)
                )
            ) {
                Icon(
                    imageVector = if (inputText.isNotBlank()) Icons.Default.Send else Icons.Default.Mic,
                    contentDescription = "Send or Mic",
                    tint = DeepNavyBg
                )
            }
        }
    }
}

@Composable
fun ToolsComposeScreen(onOpenChat: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("AI Tools", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        listOf("Voice Assistant", "Photo Editor", "PDF Summarizer & Q&A", "Camera Vision").forEach { tool ->
            Surface(
                color = DeepNavySurface,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().clickable { onOpenChat() }
            ) {
                Text(tool, color = ElectricBlue, modifier = Modifier.padding(16.dp), fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
fun PremiumComposeScreen() {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Yesmin Pro", color = GoldAccent, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text("Connect PlayBillingManager to enable verified Google Play subscriptions.", color = Color(0xFFCBD5E1))
    }
}

@Composable
fun ProfileComposeScreen(languageCode: String, onChangeLanguage: (String) -> Unit) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Profile & Settings", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = { onChangeLanguage("en") }) { Text("English") }
            Button(onClick = { onChangeLanguage("bn") }) { Text("বাংলা") }
        }
        Text("Active language: $languageCode", color = ElectricBlue)
    }
}
