package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.ui.attemptAutoSignIn
import com.example.ui.components.AppleGlassCard
import com.example.ui.components.AppleGlassNiche
import com.example.ui.components.AppleLiquidGlassBackground
import com.example.ui.components.ApplePrimaryButton
import com.example.ui.components.AppleSecondaryButton
import com.example.ui.components.GlassDialog
import com.example.ui.components.GlassDialogType
import com.example.ui.components.LocalModalHost
import com.example.ui.components.LocalThemeAccentColor
import com.example.ui.components.ModalHostState
import com.example.ui.components.ModalOverlayHost
import com.example.ui.components.FrostedBackdropLayer
import com.example.ui.components.backdropBlurSource
import com.example.ui.components.realBackdropBlur
import com.example.ui.components.rememberBackdropBlurState
import com.example.ui.components.verticalScrollEdgeFade
import com.example.ui.onGoogleSignInClicked
import com.example.ui.theme.*

@Composable
fun AuthScreen(
    allowAutoSignIn: Boolean = true,
    onAuthSuccess: () -> Unit,
    onGuestModeConfirmed: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val fxGovernor = remember { FxGovernor(context) }
    val modalHostState = remember { ModalHostState() }

    DisposableEffect(Unit) {
        fxGovernor.startMonitoring()
        onDispose {
            fxGovernor.stopMonitoring()
        }
    }

    var isCheckingAuto by remember { mutableStateOf(allowAutoSignIn) }
    var isSigningIn by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showGuestWarningDialog by remember { mutableStateOf(false) }

    LaunchedEffect(allowAutoSignIn) {
        if (allowAutoSignIn) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                    isCheckingAuto = false
                    onAuthSuccess()
                },
                onUnauthenticated = {
                    isCheckingAuto = false
                },
                scope = scope
            )
        } else {
            isCheckingAuto = false
        }
    }

    MyApplicationTheme {
        val backdropBlurRadius by animateDpAsState(
            targetValue = if (showGuestWarningDialog || modalHostState.entries.isNotEmpty()) 34.dp else 0.dp,
            animationSpec = tween(durationMillis = 240),
            label = "auth_backdrop_blur"
        )
        val authBgBlurState = rememberBackdropBlurState(fxGovernor.currentTier)

        CompositionLocalProvider(
            LocalThemeAccentColor provides AppleAccentBlue,
            LocalFxTier provides fxGovernor.currentTier,
            LocalFxGovernor provides fxGovernor,
            LocalModalHost provides modalHostState
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .realBackdropBlur(backdropBlurRadius, fxGovernor.currentTier, allowOnLite = true)
                ) {
                    AppleLiquidGlassBackground(
                        accentColor = AppleAccentBlue,
                        modifier = Modifier
                            .fillMaxSize()
                            .backdropBlurSource(authBgBlurState, blurRadius = GlassTokens.thickBlur)
                    ) {}

                    var entered by remember { mutableStateOf(false) }
                    LaunchedEffect(Unit) { entered = true }
                    val cardAlpha by animateFloatAsState(
                        targetValue = if (entered) 1f else 0f,
                        animationSpec = tween(380, easing = FastOutSlowInEasing),
                        label = "auth_card_alpha"
                    )
                    val cardScale by animateFloatAsState(
                        targetValue = if (entered) 1f else 0.94f,
                        animationSpec = spring(dampingRatio = 0.82f, stiffness = 280f),
                        label = "auth_card_scale"
                    )
                    val cardOffsetY by animateFloatAsState(
                        targetValue = if (entered) 0f else 26f,
                        animationSpec = spring(dampingRatio = 0.82f, stiffness = 280f),
                        label = "auth_card_offset"
                    )
                    val haloPulse = if (fxGovernor.currentTier != FxTier.LITE) {
                        val inf = rememberInfiniteTransition(label = "auth_emblem_halo")
                        inf.animateFloat(
                            initialValue = 0.96f,
                            targetValue = 1.07f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(2400, easing = FastOutSlowInEasing),
                                repeatMode = RepeatMode.Reverse
                            ),
                            label = "auth_emblem_pulse"
                        ).value
                    } else {
                        1f
                    }

                    val authScrollState = rememberScrollState()
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .systemBarsPadding()
                            .verticalScrollEdgeFade(authScrollState, topFade = 20.dp, bottomFade = 28.dp)
                            .verticalScroll(authScrollState)
                            .padding(horizontal = 20.dp, vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 460.dp)
                                .graphicsLayer {
                                    alpha = cardAlpha
                                    scaleX = cardScale
                                    scaleY = cardScale
                                    translationY = cardOffsetY
                                }
                                .clip(RoundedCornerShape(30.dp))
                        ) {
                            FrostedBackdropLayer(
                                blurState = authBgBlurState,
                                blurRadius = GlassTokens.thickBlur,
                                shape = RoundedCornerShape(30.dp),
                                tintColor = Color(0x6C0E1426),
                                fallbackColor = Color(0xCC10162A),
                                modifier = Modifier.matchParentSize()
                            )
                            AppleGlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(30.dp),
                                border = BorderStroke(1.dp, AppleLiquidGlassBorder),
                                contentPadding = PaddingValues(24.dp),
                                animateSpecular = true
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                Box(
                                    modifier = Modifier
                                        .size(72.dp)
                                        .graphicsLayer {
                                            scaleX = haloPulse
                                            scaleY = haloPulse
                                        }
                                        .clip(CircleShape)
                                        .background(
                                            Brush.linearGradient(
                                                listOf(
                                                    AppleAccentBlue.copy(alpha = 0.32f),
                                                    Color(0xFF00F5D4).copy(alpha = 0.22f)
                                                )
                                            )
                                        )
                                        .border(
                                            1.5.dp,
                                            Brush.linearGradient(
                                                listOf(Color.White.copy(alpha = 0.75f), AppleAccentBlueLight)
                                            ),
                                            CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CloudDone,
                                        contentDescription = "Облачное сохранение FortuneTycoon",
                                        tint = Color.White,
                                        modifier = Modifier.size(34.dp)
                                    )
                                }

                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "FortuneTycoon v2.2",
                                        color = GoldAccent,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.sp
                                    )
                                    Text(
                                        text = "Облачный профиль Google",
                                        color = Text100,
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "Войдите через Google, чтобы весь ваш прогресс, автопарк, бизнесы, оформление профиля и фото сохранялись даже после удаления игры.",
                                        color = Text60,
                                        fontSize = 13.sp,
                                        lineHeight = 18.sp,
                                        textAlign = TextAlign.Center
                                    )
                                }

                                AppleGlassNiche(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(18.dp),
                                    contentPadding = PaddingValues(14.dp)
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        AuthFeatureRow(
                                            icon = Icons.Filled.PhotoCamera,
                                            tint = AppleAccentBlueLight,
                                            text = "Фото профиля и стиль сохраняются в облаке"
                                        )
                                        AuthFeatureRow(
                                            icon = Icons.Filled.AccountCircle,
                                            tint = MoneyGreen,
                                            text = "Машины, номера, бизнесы, NFT и баланс всегда с вами"
                                        )
                                        AuthFeatureRow(
                                            icon = Icons.Filled.Security,
                                            tint = GoldAccent,
                                            text = "Защита данных и быстрый вход на любом устройстве"
                                        )
                                    }
                                }

                                AnimatedVisibility(
                                    visible = !errorMessage.isNullOrBlank(),
                                    enter = fadeIn(tween(220)) + expandVertically(tween(220)),
                                    exit = fadeOut(tween(180)) + shrinkVertically(tween(180))
                                ) {
                                    Surface(
                                        color = AlertRed.copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, AlertRed.copy(alpha = 0.45f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = errorMessage.orEmpty(),
                                            color = Color(0xFFFF8A80),
                                            fontSize = 12.sp,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(12.dp)
                                        )
                                    }
                                }

                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    ApplePrimaryButton(
                                        text = when {
                                            isCheckingAuto -> "Проверка аккаунта..."
                                            isSigningIn -> "Вход через Google..."
                                            else -> "Войти через Google"
                                        },
                                        enabled = !isSigningIn && !isCheckingAuto,
                                        onClick = {
                                            errorMessage = null
                                            isSigningIn = true
                                            onGoogleSignInClicked(
                                                context = context,
                                                credentialManager = credentialManager,
                                                onAuthSuccess = {
                                                    isSigningIn = false
                                                    onAuthSuccess()
                                                },
                                                onAuthError = { msg ->
                                                    isSigningIn = false
                                                    errorMessage = msg
                                                },
                                                scope = scope,
                                                onAuthCancelled = {
                                                    isSigningIn = false
                                                }
                                            )
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("google_sign_in_button")
                                    )

                                    AppleSecondaryButton(
                                        text = "Войти как гость",
                                        enabled = !isSigningIn,
                                        onClick = { showGuestWarningDialog = true },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("guest_sign_in_button")
                                    )
                                }
                            }
                            }
                        }
                    }
                }

                ModalOverlayHost(hostState = modalHostState)

                if (showGuestWarningDialog) {
                    GlassDialog(
                        onDismissRequest = { showGuestWarningDialog = false },
                        type = GlassDialogType.CONFIRM,
                        icon = {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(AttentionOrange.copy(alpha = 0.16f))
                                    .border(1.dp, AttentionOrange.copy(alpha = 0.50f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.WarningAmber,
                                    contentDescription = "Предупреждение о гостевом режиме",
                                    tint = AttentionOrange,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        },
                        title = "Вход в гостевом режиме",
                        confirmButton = {
                            ApplePrimaryButton(
                                text = "Продолжить как гость",
                                onClick = {
                                    showGuestWarningDialog = false
                                    onGuestModeConfirmed()
                                },
                                modifier = Modifier.testTag("confirm_guest_mode_button")
                            )
                        },
                        dismissButton = {
                            AppleSecondaryButton(
                                text = "Отмена",
                                onClick = { showGuestWarningDialog = false }
                            )
                        }
                    ) {
                        val warnScrollState = rememberScrollState()
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScrollEdgeFade(warnScrollState, topFade = 18.dp, bottomFade = 28.dp)
                                .verticalScroll(warnScrollState),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AppleGlassNiche(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                contentPadding = PaddingValues(14.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "⚠️ Данные не сохраняются в облаке",
                                        color = AttentionOrange,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.5.sp
                                    )
                                    Text(
                                        text = "В гостевом режиме весь прогресс, имущество, бизнесы, оформление и фото профиля хранятся только локально на этом устройстве.",
                                        color = TextLight,
                                        fontSize = 12.sp,
                                        lineHeight = 16.sp
                                    )
                                    Text(
                                        text = "После удаления игры или сброса данных всё накопленное исчезнет без возможности восстановления.",
                                        color = Color(0xFFFFB4A2),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        lineHeight = 16.sp
                                    )
                                }
                            }
                            Text(
                                text = "Вы всегда сможете подключить аккаунт Google позже в разделе «Профиль», чтобы перенести прогресс в облако.",
                                color = TextMuted,
                                fontSize = 11.5.sp,
                                textAlign = TextAlign.Center,
                                lineHeight = 15.sp,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthFeatureRow(
    icon: ImageVector,
    tint: Color,
    text: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = text,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = text,
            color = TextLight,
            fontSize = 12.sp,
            lineHeight = 16.sp
        )
    }
}
