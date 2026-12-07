package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.configureAppCheck
import com.example.ui.StudioViewModel
import com.example.ui.navigation.NoorStudioApp
import com.example.ui.theme.NoorSocialTheme

class MainActivity : ComponentActivity() {

    private val pendingOAuthRedirect = mutableStateOf<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check before calling Gemini via Firebase AI Logic (no login required)
        configureAppCheck(this, intent)

        handleIncomingOAuthIntent(intent)
        enableEdgeToEdge()

        setContent {
            NoorSocialTheme {
                val studioViewModel: StudioViewModel = viewModel(
                    factory = StudioViewModel.provideFactory()
                )
                val oauthUri = pendingOAuthRedirect.value
                LaunchedEffect(oauthUri) {
                    if (oauthUri != null) {
                        studioViewModel.handleOAuthCallback(oauthUri)
                        pendingOAuthRedirect.value = null
                    }
                }
                NoorStudioApp(viewModel = studioViewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingOAuthIntent(intent)
    }

    private fun handleIncomingOAuthIntent(intent: Intent?) {
        val data = intent?.data ?: return
        if (data.scheme == "noorsocial" && data.host == "instagram-oauth") {
            pendingOAuthRedirect.value = data
        }
    }
}
