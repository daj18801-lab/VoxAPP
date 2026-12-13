package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val targets = listOf(
            "com.example.auth.AuthScreenKt",
            "com.example.ui.theme.ThemeKt",
            "com.example.ui.screens.ChatsHomeScreenKt",
            "com.example.ui.screens.DiscoverUsersScreenKt",
            "com.example.ui.screens.ReelsScreenKt",
            "com.example.ui.screens.LobbyScreenKt",
            "com.example.ui.screens.ProfileScreenKt",
            "com.example.ui.screens.SafetyScreenKt",
            "com.example.ui.screens.DirectChatScreenKt",
            "com.example.ui.screens.RoomScreenKt",
            "com.example.ui.screens.UserProfileScreenKt",
            "com.example.ui.screens.CompanyTeamConsoleScreenKt",
            "com.example.ui.screens.EmployeeWorkHubScreenKt",
            "com.example.ui.screens.FriendsScreenKt",
            "com.example.ui.screens.TrialVoxStageAppKt",
            "com.example.viewmodel.DirectChatViewModel",
            "com.example.viewmodel.RoomViewModel",
            "com.example.viewmodel.UserProfileViewModel",
            "com.example.media.GlobalFloatingVideoManager",
            "com.example.media.PrivateVoiceCallSessionManager",
            "com.example.media.ActiveRoomSessionManager",
            "com.example.media.LiveKitRoomManager",
            "com.example.billing.PlayBillingManager"
        )

        val resultsState = mutableStateOf("Tap 'Scan Screen Classes' to check all 23 classes for Android 17 VerifyError / NoClassDefFoundError.")
        val errorTraceState = mutableStateOf<String?>(null)

        fun runClassScan() {
            val passed = mutableListOf<String>()
            val failed = mutableListOf<String>()
            val traces = StringBuilder()
            for (fqcn in targets) {
                try {
                    Class.forName(fqcn, true, classLoader)
                    passed.add(fqcn.substringAfterLast('.'))
                } catch (t: Throwable) {
                    val shortName = fqcn.substringAfterLast('.')
                    failed.add("$shortName -> ${t.javaClass.simpleName}: ${t.message}")
                    traces.append("=== FAILED: $fqcn ===\n")
                    traces.append(android.util.Log.getStackTraceString(t))
                    traces.append("\n")
                }
            }
            if (failed.isEmpty()) {
                resultsState.value = "ALL ${passed.size} CLASSES LOADED CLEANLY! The crash is inside a composable body at runtime."
                errorTraceState.value = null
            } else {
                resultsState.value = "FOUND ${failed.size} FAILING CLASS(ES) (${passed.size} passed):\n" + failed.joinToString("\n")
                errorTraceState.value = traces.toString()
            }
        }

        setContent {
            MaterialTheme {
                val activeError = errorTraceState.value
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color(0xFFF6F5FA)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = if (activeError != null) "VOX Failing Class Found!" else "VOX Class Verification Scanner",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (activeError != null) Color(0xFFDC2626) else Color(0xFF7C3AED)
                        )
                        Text(
                            text = resultsState.value,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF1F2937)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { runClassScan() }) {
                                Text("Scan Screen Classes")
                            }
                            if (activeError != null) {
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            val cb = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                            cb?.setPrimaryClip(ClipData.newPlainText("VOX Class Error", activeError))
                                        }
                                    }
                                ) {
                                    Text("Copy Error")
                                }
                            }
                        }
                        if (activeError != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, Color(0xFFE5E7EB)),
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            ) {
                                Text(
                                    text = activeError,
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                    color = Color(0xFF111827),
                                    modifier = Modifier
                                        .verticalScroll(rememberScrollState())
                                        .padding(12.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
