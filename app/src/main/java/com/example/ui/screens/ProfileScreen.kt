package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.firebase.SavedTree
import com.example.data.firebase.UserProfile
import com.example.data.local.UserSettings
import com.example.ui.auth.onGoogleSignInClicked
import com.example.ui.components.GameBevelButton
import com.example.ui.components.GameHudPanel
import com.example.ui.theme.GameAbyssDeep
import com.example.ui.theme.GameAbyssMid
import com.example.ui.theme.GameAmberDepth
import com.example.ui.theme.GameAmberTop
import com.example.ui.theme.GameGoldRim
import com.example.ui.theme.GameStoneDepth
import com.example.ui.theme.GameStoneTop
import com.example.ui.theme.GameSurfaceVariant
import com.example.ui.theme.OnGameText
import com.example.ui.theme.RubyError
import com.example.ui.theme.TreasureGoldBright
import com.example.ui.viewmodel.DataState
import kotlin.math.roundToInt

@Composable
fun ProfileScreen(
    isAuthenticated: Boolean,
    displayName: String,
    userProfileState: DataState<UserProfile?>,
    savedTreesState: DataState<List<SavedTree>>,
    userSettings: UserSettings,
    onAnimationSpeedChange: (Float) -> Unit,
    onHapticsToggle: (Boolean) -> Unit,
    onLoadSavedTree: (SavedTree) -> Unit,
    onDeleteSavedTree: (String) -> Unit,
    onSignOutClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var isSigningIn by remember { mutableStateOf(false) }
    var signInError by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(GameAbyssMid, GameAbyssDeep)))
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 880.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                if (!isAuthenticated) {
                    GameHudPanel(
                        accentRim = TreasureGoldBright,
                        cornerRadius = 20.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Xazina Ombori va Profil",
                                style = MaterialTheme.typography.headlineMedium,
                                color = TreasureGoldBright
                            )
                            Text(
                                text = "Hozircha mehmon rejimidasiz. Xaritalarni bulutda saqlash va kvest reytingini saqlab qolish uchun Google hisobingiz bilan kiring.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (signInError != null) {
                                Text(
                                    text = signInError.orEmpty(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = RubyError
                                )
                            }
                            GameBevelButton(
                                onClick = {
                                    signInError = null
                                    isSigningIn = true
                                    onGoogleSignInClicked(
                                        context = context,
                                        credentialManager = credentialManager,
                                        onAuthSuccess = { isSigningIn = false },
                                        onAuthError = { msg ->
                                            isSigningIn = false
                                            signInError = msg
                                        },
                                        scope = scope,
                                        onAuthCancelled = { isSigningIn = false }
                                    )
                                },
                                enabled = !isSigningIn,
                                topColor = GameAmberTop,
                                depthColor = GameAmberDepth,
                                contentColor = Color(0xFF1F1202),
                                modifier = Modifier.testTag("google_sign_in_button")
                            ) {
                                if (isSigningIn) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = Color(0xFF1F1202),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(Icons.Rounded.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(stringResource(R.string.sign_in_google), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                } else {
                    GameHudPanel(
                        accentRim = TreasureGoldBright,
                        cornerRadius = 20.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AccountCircle,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = (userProfileState as? DataState.Success)?.data?.displayName
                                                ?: displayName.ifBlank { "Sayohatchi" },
                                            style = MaterialTheme.typography.titleLarge,
                                            color = Color.White
                                        )
                                        Text(
                                            text = "Bulut sinxronizatsiyasi faol",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }

                                GameBevelButton(
                                    onClick = onSignOutClick,
                                    topColor = GameStoneTop,
                                    depthColor = GameStoneDepth,
                                    contentColor = RubyError,
                                    modifier = Modifier.testTag("sign_out_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.btn_sign_out))
                                }
                            }

                            when (userProfileState) {
                                DataState.Loading -> CircularProgressIndicator(modifier = Modifier.size(24.dp), color = TreasureGoldBright)
                                is DataState.Error -> Text(
                                    text = userProfileState.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = RubyError
                                )
                                is DataState.Success -> {
                                    val profile = userProfileState.data
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        VaultStatMedallion(
                                            icon = Icons.Rounded.Star,
                                            label = "Jami XP",
                                            value = "${profile?.xp ?: 0}",
                                            modifier = Modifier.weight(1f)
                                        )
                                        VaultStatMedallion(
                                            icon = Icons.Rounded.LocalFireDepartment,
                                            label = "Seriya",
                                            value = "${profile?.bestStreak ?: 0}",
                                            modifier = Modifier.weight(1f)
                                        )
                                        VaultStatMedallion(
                                            icon = Icons.Rounded.EmojiEvents,
                                            label = "Kvestlar",
                                            value = "${profile?.questsCompleted ?: 0}",
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Game Settings Panel
            item {
                GameHudPanel(
                    cornerRadius = 18.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Speed, contentDescription = null, tint = TreasureGoldBright)
                            Text("O‘yin Sozlamalari", style = MaterialTheme.typography.titleMedium, color = Color.White)
                        }

                        Column {
                            val speedRounded = (userSettings.animationSpeed * 10).roundToInt() / 10f
                            Text(
                                text = "Qadamlar tezligi: ${speedRounded}x",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Slider(
                                value = userSettings.animationSpeed,
                                onValueChange = onAnimationSpeedChange,
                                valueRange = 0.5f..2.0f,
                                steps = 5,
                                colors = SliderDefaults.colors(
                                    thumbColor = TreasureGoldBright,
                                    activeTrackColor = GameGoldRim
                                )
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Teginishda tebranish (Haptic)",
                                style = MaterialTheme.typography.bodyLarge,
                                color = OnGameText
                            )
                            Switch(
                                checked = userSettings.hapticsEnabled,
                                onCheckedChange = onHapticsToggle
                            )
                        }
                    }
                }
            }

            if (isAuthenticated) {
                item {
                    Text(
                        text = "Saqlangan 3D Xaritalar",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TreasureGoldBright
                    )
                }

                when (savedTreesState) {
                    DataState.Loading -> item { CircularProgressIndicator(modifier = Modifier.size(28.dp), color = TreasureGoldBright) }
                    is DataState.Error -> item {
                        Text(
                            text = savedTreesState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = RubyError
                        )
                    }
                    is DataState.Success -> {
                        if (savedTreesState.data.isEmpty()) {
                            item {
                                GameHudPanel(
                                    cornerRadius = 14.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Hali saqlangan xarita yo‘q. O‘yin arenasida «Saqlash» tugmasini bosing.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            }
                        } else {
                            items(savedTreesState.data, key = { it.id }) { tree ->
                                GameHudPanel(
                                    cornerRadius = 14.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onLoadSavedTree(tree) }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Bookmark,
                                                contentDescription = null,
                                                tint = TreasureGoldBright
                                            )
                                            Column {
                                                Text(tree.title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                                                Text(
                                                    text = "${tree.nodeCount} orol · H=${tree.treeHeight} · ${tree.values.take(6).joinToString(", ")}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = { onDeleteSavedTree(tree.id) },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = "O‘chirish",
                                                tint = RubyError
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VaultStatMedallion(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = GameSurfaceVariant,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = TreasureGoldBright, modifier = Modifier.size(22.dp))
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.White)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
