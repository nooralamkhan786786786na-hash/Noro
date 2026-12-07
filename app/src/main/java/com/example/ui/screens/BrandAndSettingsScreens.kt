package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.BrandKit
import com.example.data.model.InstagramConnectionState
import com.example.data.model.MetaPermissionRequirement
import com.example.data.model.StudioLanguage
import com.example.data.model.UserProfile
import com.example.data.model.VoiceGender
import com.example.data.model.WatermarkPosition
import com.example.ui.UiState
import com.example.ui.components.GlowingCard
import com.example.ui.components.LanguageAndVoiceSelector
import com.example.ui.components.SectionHeader
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CrimsonLoss
import com.example.ui.theme.DeepRoyalViolet
import com.example.ui.theme.ElectricAmethyst
import com.example.ui.theme.EmeraldProfit
import com.example.ui.theme.MutedLavender
import com.example.ui.theme.NeonLavender
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SoftLilac
import com.example.ui.theme.StudioIcons
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun BrandKitScreen(
    brandKitState: UiState<BrandKit?>,
    onSaveBrandKit: (
        brandName: String,
        username: String,
        tagline: String,
        primaryHex: String,
        accentHex: String,
        bgHex: String,
        watermarkPosition: WatermarkPosition,
        opacity: Double,
        disclaimer: String
    ) -> Unit
) {
    val kit = (brandKitState as? UiState.Success)?.data ?: BrandKit()
    var brandName by remember(kit.brandName) { mutableStateOf(kit.brandName) }
    var username by remember(kit.username) { mutableStateOf(kit.username) }
    var tagline by remember(kit.tagline) { mutableStateOf(kit.tagline) }
    var primaryHex by remember(kit.primaryColorHex) { mutableStateOf(kit.primaryColorHex) }
    var accentHex by remember(kit.accentColorHex) { mutableStateOf(kit.accentColorHex) }
    var bgHex by remember(kit.backgroundColorHex) { mutableStateOf(kit.backgroundColorHex) }
    var watermarkPos by remember(kit.watermarkPosition) { mutableStateOf(WatermarkPosition.fromRaw(kit.watermarkPosition)) }
    var opacity by remember(kit.watermarkOpacity) { mutableFloatStateOf(kit.watermarkOpacity.toFloat()) }
    var disclaimer by remember(kit.defaultDisclaimer) { mutableStateOf(kit.defaultDisclaimer) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = "Brand Kit",
                subtitle = "Consistent @tradewithnoor111 logo, watermark, templates & disclaimers",
                badgeText = "LOCKED IDENTITY"
            )
        }

        // Live Branded Template Preview Card
        item {
            val previewBrush = remember {
                Brush.linearGradient(
                    listOf(Color(0xFF1A0A35), ObsidianVoid, Color(0xFF28114F))
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(previewBrush)
                    .border(1.dp, NeonLavender.copy(alpha = 0.5f), RoundedCornerShape(22.dp))
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_brand_n_logo),
                                contentDescription = "N Brand Logo",
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp)),
                                contentScale = ContentScale.Crop
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(brandName, style = MaterialTheme.typography.titleMedium, color = Color.White)
                                Text(username, style = MaterialTheme.typography.labelMedium, color = NeonLavender)
                            }
                        }
                        Icon(StudioIcons.Verified, contentDescription = null, tint = ChampagneGold)
                    }

                    Text(
                        text = "“Patience before the liquidity sweep separates disciplined traders from emotional entries.”",
                        style = MaterialTheme.typography.displaySmall.copy(fontSize = MaterialTheme.typography.headlineSmall.fontSize),
                        color = Color.White
                    )
                    Text(tagline, style = MaterialTheme.typography.labelMedium, color = ChampagneGold)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(disclaimer, style = MaterialTheme.typography.labelSmall, color = MutedLavender, modifier = Modifier.weight(1f))
                        Text(
                            username,
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonLavender.copy(alpha = opacity)
                        )
                    }
                }
            }
        }

        item {
            GlowingCard {
                Text("BRAND IDENTITY SETTINGS", style = MaterialTheme.typography.labelMedium, color = MutedLavender)
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(value = brandName, onValueChange = { brandName = it }, label = { Text("Agency Name") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text("Instagram Username") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = tagline, onValueChange = { tagline = it }, label = { Text("Brand Tagline") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = primaryHex, onValueChange = { primaryHex = it }, label = { Text("Primary Hex") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = accentHex, onValueChange = { accentHex = it }, label = { Text("Accent Hex") }, modifier = Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = bgHex, onValueChange = { bgHex = it }, label = { Text("Canvas Background Hex") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(10.dp))
                Text("Watermark Position", style = MaterialTheme.typography.labelSmall, color = SoftLilac)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WatermarkPosition.entries.forEach { pos ->
                        FilterChip(
                            selected = pos == watermarkPos,
                            onClick = { watermarkPos = pos },
                            label = { Text(pos.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text("Watermark Opacity: ${(opacity * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = SoftLilac)
                Slider(value = opacity, onValueChange = { opacity = it }, valueRange = 0.2f..1.0f)
                OutlinedTextField(
                    value = disclaimer,
                    onValueChange = { disclaimer = it },
                    label = { Text("Default Trading Risk Disclaimer") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        onSaveBrandKit(brandName, username, tagline, primaryHex, accentHex, bgHex, watermarkPos, opacity.toDouble(), disclaimer)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("save_brand_kit_button")
                ) {
                    Icon(StudioIcons.Brush, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save Brand Kit")
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    userProfileState: UiState<UserProfile?>,
    igConnection: InstagramConnectionState,
    permissions: List<MetaPermissionRequirement>,
    onSaveWorkspacePrefs: (String, String, Long, Boolean, Boolean, StudioLanguage, VoiceGender) -> Unit,
    onSavePublicMediaBaseUrl: (String) -> Unit,
    onRunAutopilotNow: () -> Unit,
    onLaunchOAuth: (metaAppId: String) -> Unit,
    onConnectToken: (token: String) -> Unit,
    onRefreshToken: () -> Unit,
    onDisconnectInstagram: () -> Unit
) {
    val profile = (userProfileState as? UiState.Success)?.data
    var displayName by remember(profile?.displayName) { mutableStateOf(profile?.displayName ?: "Noor") }
    var igHandle by remember(profile?.instagramHandle) { mutableStateOf(profile?.instagramHandle ?: "@tradewithnoor111") }
    var dailyTarget by remember(profile?.dailyPostTarget) { mutableFloatStateOf((profile?.dailyPostTarget ?: 2L).toFloat()) }
    var autopilotEnabled by remember(profile?.autopilotEnabled) { mutableStateOf(profile?.autopilotEnabled ?: true) }
    var autoRenderReels by remember(profile?.autoRenderReels) { mutableStateOf(profile?.autoRenderReels ?: true) }
    var prefLang by remember(profile?.preferredLanguage) { mutableStateOf(StudioLanguage.fromRaw(profile?.preferredLanguage)) }
    var prefVoice by remember(profile?.preferredVoiceGender) { mutableStateOf(VoiceGender.fromRaw(profile?.preferredVoiceGender)) }

    var metaAppId by remember(igConnection.metaAppId) { mutableStateOf(igConnection.metaAppId) }
    var oauthTokenInput by remember { mutableStateOf("") }
    var mediaBaseUrl by remember(igConnection.publicMediaBaseUrl) { mutableStateOf(igConnection.publicMediaBaseUrl) }

    val expiryLabel = remember(igConnection.tokenExpiresAtMs) {
        if (igConnection.tokenExpiresAtMs <= 0L) "No active token"
        else SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(Date(igConnection.tokenExpiresAtMs))
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = "Settings & Meta OAuth",
                subtitle = "Official Meta Instagram API authorization, token expiry & AI defaults",
                badgeText = if (igConnection.connected) "CONNECTED" else "SETUP"
            )
        }

        // Official Meta OAuth Integration Card
        item {
            GlowingCard(highlightBorder = true) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(StudioIcons.Security, contentDescription = null, tint = ChampagneGold)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Official Meta Instagram API OAuth", style = MaterialTheme.typography.titleMedium, color = Color.White)
                }
                Spacer(modifier = Modifier.height(8.dp))
                if (igConnection.connected) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF1A0C33))
                            .padding(10.dp)
                    ) {
                        AsyncImage(
                            model = igConnection.profilePictureUrl,
                            contentDescription = "Connected Instagram Profile",
                            placeholder = painterResource(id = R.drawable.img_creator_avatar),
                            error = painterResource(id = R.drawable.img_creator_avatar),
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .border(1.5.dp, EmeraldProfit, CircleShape),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                "${igConnection.username} • ${igConnection.accountType}",
                                style = MaterialTheme.typography.titleSmall,
                                color = EmeraldProfit
                            )
                            Text(
                                "${igConnection.followersCount} Followers • ${igConnection.mediaCount} Posts",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                            Text(
                                "ID: ${igConnection.igUserId} • Exp: $expiryLabel",
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedLavender
                            )
                        }
                    }
                } else {
                    Text(
                        text = "Not connected. Uses official Meta OAuth 2.0 & Graph API v21.0 only (no password automation or scraping).",
                        style = MaterialTheme.typography.bodySmall,
                        color = SoftLilac
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = metaAppId,
                    onValueChange = { metaAppId = it },
                    label = { Text("Meta App ID (Client ID)") },
                    placeholder = { Text("Enter your Meta Developer App ID") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("meta_app_id_input")
                )
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = { onLaunchOAuth(metaAppId) },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricAmethyst),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("launch_meta_oauth_button")
                ) {
                    Text("Authorize via Meta Instagram OAuth")
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = oauthTokenInput,
                    onValueChange = { oauthTokenInput = it },
                    label = { Text("Or Paste Meta Graph OAuth User Token") },
                    placeholder = { Text("IGAA... / EAA...") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("meta_token_input")
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { onConnectToken(oauthTokenInput) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Verify Token")
                    }
                    if (igConnection.connected) {
                        OutlinedButton(onClick = onRefreshToken, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Refresh")
                        }
                    }
                }
                if (igConnection.connected) {
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = onDisconnectInstagram,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonLoss),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Disconnect Instagram Account")
                    }
                }
            }
        }

        // Required Meta Permissions & App Review Checklist
        item {
            GlowingCard {
                Text("REQUIRED META PERMISSIONS", style = MaterialTheme.typography.labelMedium, color = ChampagneGold)
                Spacer(modifier = Modifier.height(6.dp))
                permissions.forEach { perm ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(perm.permission, style = MaterialTheme.typography.labelSmall, color = Color.White)
                        Text(
                            if (perm.granted) "Granted" else "Awaiting Review / Token",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (perm.granted) EmeraldProfit else AmberWarning
                        )
                    }
                }
            }
        }

        // Creator & AI Autopilot Workspace Defaults (Single-Owner, No Login)
        item {
            GlowingCard {
                Text("AUTOPILOT & AI WORKSPACE DEFAULTS", style = MaterialTheme.typography.labelMedium, color = MutedLavender)
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("24/7 Background Autopilot", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                        Text("Auto-creates daily posts & publishes when IG connected", style = MaterialTheme.typography.labelSmall, color = MutedLavender)
                    }
                    Switch(checked = autopilotEnabled, onCheckedChange = { autopilotEnabled = it })
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Auto-Render 9:16 MP4 Reels", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                        Text("Automatically encodes local H.264 Reels for direct upload", style = MaterialTheme.typography.labelSmall, color = MutedLavender)
                    }
                    Switch(checked = autoRenderReels, onCheckedChange = { autoRenderReels = it })
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(value = displayName, onValueChange = { displayName = it }, label = { Text("Owner Name") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = igHandle, onValueChange = { igHandle = it }, label = { Text("Instagram Handle") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(10.dp))
                Text("Daily Publishing Target: ${dailyTarget.toInt()} posts/day", style = MaterialTheme.typography.labelMedium, color = SoftLilac)
                Slider(value = dailyTarget, onValueChange = { dailyTarget = it }, valueRange = 1f..5f, steps = 3)
                LanguageAndVoiceSelector(
                    selectedLanguage = prefLang,
                    onLanguageSelected = { prefLang = it },
                    selectedVoice = prefVoice,
                    onVoiceSelected = { prefVoice = it }
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        onSaveWorkspacePrefs(
                            displayName,
                            igHandle,
                            dailyTarget.toLong(),
                            autopilotEnabled,
                            autoRenderReels,
                            prefLang,
                            prefVoice
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("save_workspace_settings_button")
                ) {
                    Text("Save Autopilot & Workspace Settings")
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onRunAutopilotNow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(StudioIcons.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Run Autopilot Cycle Now")
                }
            }
        }

        // Optional Public HTTPS Media Base URL for Static Feed Posts
        item {
            GlowingCard {
                Text("OPTIONAL MEDIA CDN BASE URL", style = MaterialTheme.typography.labelMedium, color = ChampagneGold)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Reels upload directly from your phone via Meta Resumable Upload. For auto-publishing static PNG Posts/Carousels via API, optionally configure your public HTTPS CDN prefix.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SoftLilac
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = mediaBaseUrl,
                    onValueChange = { mediaBaseUrl = it },
                    label = { Text("HTTPS Media Base URL (optional)") },
                    placeholder = { Text("https://media.yourdomain.com/noor") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { onSavePublicMediaBaseUrl(mediaBaseUrl) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Save Media Base URL")
                }
            }
        }
    }
}
