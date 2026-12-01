package com.xhsa.forever

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.runtime.collectAsState
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.xhsa.forever.ui.HomeScreen
import com.xhsa.forever.ui.PlayerScreen
import com.xhsa.forever.ui.theme.XhsaTheme

class MainActivity : ComponentActivity() {
    private val perms: Array<String> =
        if (Build.VERSION.SDK_INT >= 33)
            arrayOf(Manifest.permission.READ_MEDIA_AUDIO, Manifest.permission.POST_NOTIFICATIONS)
        else
            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)

    private val requestPerms = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { /* Hasil diabaikan — HomeScreen menampilkan pesan kosong bila belum diizinkan. */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        maybeAsk()
        setContent {
            XhsaTheme {
                val vm: PlayerViewModel = viewModel()
                val state by vm.state.collectAsState()
                val tracks by vm.tracks.collectAsState()
                var showPlayer by remember { mutableStateOf(false) }

                if (showPlayer && state.currentTrack != null) {
                    PlayerScreen(
                        state = state,
                        onBack = { showPlayer = false },
                        onPlayPause = vm::togglePlayPause,
                        onNext = vm::next,
                        onPrev = vm::prev,
                        onSeek = vm::seekTo,
                    )
                } else {
                    HomeScreen(
                        tracks = tracks,
                        current = state.currentTrack,
                        isPlaying = state.isPlaying,
                        onTrackClick = { tr ->
                            vm.playTrack(tr, tracks)
                            showPlayer = true
                        },
                        onOpenPlayer = { showPlayer = true },
                        onPlayPause = vm::togglePlayPause,
                        onNext = vm::next,
                    )
                }
            }
        }
    }

    private fun maybeAsk() {
        val missing = perms.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty()) requestPerms.launch(missing.toTypedArray())
    }
}