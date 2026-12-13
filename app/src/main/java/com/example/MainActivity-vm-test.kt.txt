package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.util.Log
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
import com.example.data.VoxStageRepository
import com.example.viewmodel.MainViewModel
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

/**
 * Lean diagnostic MainActivity that avoids importing screen composables at class-load time
 * and tests instantiating VoxStageRepository + MainViewModel directly behind a Throwable guard.
 */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val savedTrace = runCatching {
            getSharedPreferences("vox_boot_diag", Context.MODE_PRIVATE)
                .getString("last_trace", null)
                ?.takeIf { it.isNotBlank() }
        }.getOrNull()

        val crashState = mutableStateOf<String?>(savedTrace)
        val statusState = mutableStateOf("Ready to test MainViewModel on Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT}).")

        val prevHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            val trace = Log.getStackTraceString(throwable)
            runCatching {
                getSharedPreferences("vox_boot_diag", Context.MODE_PRIVATE)
                    .edit()
                    .putString("last_trace", "Thread: ${thread.name}\n$trace")
                    .commit()
            }
            crashState.value = "Thread: ${thread.name}\n$trace"
            prevHandler?.uncaughtException(thread, throwable)
        }

        fun runViewModelProbe() {
            try {
                if (FirebaseApp.getApps(this).isEmpty()) {
                    FirebaseApp.initializeApp(this)
                }
                val user = Firebase.auth.currentUser
                val uid = user?.uid ?: "diagnostic_guest_uid"
                val name = user?.displayName ?: "Diagnostic User"
                val email = user?.email ?: ""
                val verified = user?.isEmailVerified ?: false

                val dbId = runCatching { getString(R.string.firestore_database_id) }.getOrDefault("").trim()
                val db = if (dbId.isNotEmpty()) {
                    runCatching { FirebaseFirestore.getInstance(dbId) }.getOrElse { FirebaseFirestore.getInstance() }
                } else {
                    FirebaseFirestore.getInstance()
                }
                val repo = VoxStageRepository(db)
                val vm = MainViewModel(
                    repository = repo,
                    currentUserId = uid,
                    initialDisplayName = name,
                    initialEmail = email,
                    initialEmailVerified = verified
                )
                val tier = vm.realStaffCapabilities.value.tier.name
                statusState.value = "SUCCESS: MainViewModel instantiated cleanly! (uid=$uid, tier=$tier)"
            } catch (t: Throwable) {
                val trace = Log.getStackTraceString(t)
                runCatching {
                    getSharedPreferences("vox_boot_diag", Context.MODE_PRIVATE)
                        .edit()
                        .putString("last_trace", "MainViewModel Probe Failed:\n$trace")
                        .commit()
                }
                crashState.value = "MainViewModel Probe Failed:\n$trace"
            }
        }

        setContent {
            MaterialTheme {
                val activeCrash = crashState.value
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
                            text = if (activeCrash != null) "VOX ViewModel Crash Caught" else "VOX ViewModel Isolation Test",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (activeCrash != null) Color(0xFFDC2626) else Color(0xFF7C3AED)
                        )
                        Text(
                            text = statusState.value,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF1F2937)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { runViewModelProbe() }) {
                                Text("Test MainViewModel")
                            }
                            if (activeCrash != null) {
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            val cb = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                            cb?.setPrimaryClip(ClipData.newPlainText("VOX Crash", activeCrash))
                                        }
                                    }
                                ) {
                                    Text("Copy Error")
                                }
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            getSharedPreferences("vox_boot_diag", Context.MODE_PRIVATE)
                                                .edit()
                                                .remove("last_trace")
                                                .commit()
                                        }
                                        crashState.value = null
                                    }
                                ) {
                                    Text("Clear")
                                }
                            }
                        }
                        if (activeCrash != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, Color(0xFFE5E7EB)),
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            ) {
                                Text(
                                    text = activeCrash,
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                    color = Color(0xFF111827),
                                    modifier = Modifier
                                        .verticalScroll(rememberScrollState())
                                        .padding(12.dp)
                                )
                            }
                        } else {
                            Text(
                                text = "Screen composables are intentionally not imported here. Tap 'Test MainViewModel' to construct VoxStageRepository and MainViewModel inside a Throwable guard.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF4B5563)
                            )
                        }
                    }
                }
            }
        }
    }
}
