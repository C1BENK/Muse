package com.c1benk.muse.ui.onboarding

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.ArrowLeft
import com.adamglin.phosphoricons.regular.Check
import com.c1benk.muse.R
import com.c1benk.muse.ui.glass.pressable

private val Accent = Color(0xFF2CF07A)
private val Ground = Color(0xFF04100A)
private val OnAccent = Color(0xFF04150B)
private val Body = Color(0xFFB9CFC2)
private val Placeholder = Color(0xFF8FA99A)
private val Card = Color(0x12FFFFFF)
private val Edge = Color(0x29FFFFFF)
private val Divider = Color(0x1FFFFFFF)
private val InactivePill = Color(0x33FFFFFF)
private val SelectedFill = Color(0x2E2CF07A)
private val MetaBar = Color(0xFF6F8C7B)
internal val OnboardingBody = Body
internal val OnboardingError = Color(0xFFFFD27A)
internal val OnboardingAccent = Accent

@OptIn(ExperimentalTextApi::class)
private val OnboardingFont = FontFamily(
    listOf(400, 500, 700).map { weight ->
        Font(
            R.font.schibsted_grotesk,
            weight = FontWeight(weight),
            variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
        )
    },
)

val Genres = listOf(
    "Pop", "Indie", "Rock", "Dangdut", "Koplo", "Jazz",
    "Hip-hop", "R&B", "Akustik", "Elektronik", "K-pop", "Religi",
)

/** The green ground every page of the onboarding design sits on. */
@Composable
internal fun OnboardingPage(
    bottomPadding: Dp = 36.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Ground)
            .drawBehind {
                fun glow(color: Color, x: Float, y: Float, radius: Float) = drawRect(
                    Brush.radialGradient(
                        colors = listOf(color, Color.Transparent),
                        center = Offset(size.width * x, size.height * y),
                        radius = size.width * radius,
                    ),
                )
                glow(Color(0x6B2CF07A), 0.92f, 0.08f, 0.95f)
                glow(Color(0x6110B964), 0f, 0.62f, 0.62f)
                glow(Color(0x33BEFF5A), 0.85f, 0.96f, 0.82f)
            }
            // Nothing underneath may be touched through this page.
            .pointerInput(Unit) { detectTapGestures { } },
    ) {
        CompositionLocalProvider(
            LocalTextStyle provides LocalTextStyle.current.copy(fontFamily = OnboardingFont),
        ) {
            Column(
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(start = 28.dp, end = 28.dp, top = 8.dp, bottom = bottomPadding),
                content = content,
            )
        }
    }
}

@Composable
private fun Steps(current: Int, onSkip: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(44.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(3) { index ->
                Box(
                    Modifier
                        .size(width = 28.dp, height = 4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(if (index == current) Accent else InactivePill),
                )
            }
        }
        Spacer(Modifier.weight(1f))
        Box(
            Modifier
                .height(44.dp)
                .clip(CircleShape)
                .pressable(onSkip, shape = CircleShape, pressedScale = 0.96f),
            contentAlignment = Alignment.Center,
        ) {
            Text("Lewati", color = Body, fontSize = 15.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
internal fun OnboardingHeading(
    title: String,
    detail: String,
    detailBottom: Dp = 28.dp,
) {
    Text(
        title,
        color = Color.White,
        fontSize = 32.sp,
        lineHeight = 36.8.sp,
        letterSpacing = (-0.64).sp,
        fontWeight = FontWeight.Bold,
    )
    Text(
        detail,
        color = Body,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        modifier = Modifier.padding(top = 12.dp, bottom = detailBottom),
    )
}

@Composable
internal fun OnboardingPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    busy: Boolean = false,
) {
    Box(
        modifier
            .pressable({ if (enabled && !busy) onClick() }, pressedScale = 0.97f)
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (enabled) Accent else Accent.copy(alpha = 0.30f)),
        contentAlignment = Alignment.Center,
    ) {
        if (busy) {
            CircularProgressIndicator(
                strokeWidth = 2.dp,
                color = OnAccent,
                modifier = Modifier.size(20.dp),
            )
        } else {
            Text(text, color = OnAccent, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}

@Composable
internal fun OnboardingBackButton(onClick: () -> Unit, contentDescription: String) {
    Box(
        Modifier
            .size(42.dp)
            .clip(CircleShape)
            .pressable(onClick, shape = CircleShape, pressedScale = 0.92f),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            PhosphorIcons.Regular.ArrowLeft,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
internal fun OnboardingQuietButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .clip(CircleShape)
            .pressable(onClick, shape = CircleShape, pressedScale = 0.97f)
            .padding(horizontal = 4.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = Accent, fontSize = 15.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
internal fun OnboardingField(
    label: String,
    value: String,
    hint: String,
    type: KeyboardType,
    onValue: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    Column(modifier) {
        Text(
            label,
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 8.dp),
        )
        BasicTextField(
            value = value,
            onValueChange = onValue,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = type),
            visualTransformation = if (type == KeyboardType.Password) {
                PasswordVisualTransformation()
            } else {
                VisualTransformation.None
            },
            textStyle = TextStyle(
                color = Color.White,
                fontSize = 16.sp,
                fontFamily = OnboardingFont,
            ),
            cursorBrush = SolidColor(Accent),
            interactionSource = interaction,
            modifier = Modifier.fillMaxWidth(),
            decorationBox = { innerTextField ->
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Card)
                        .border(1.dp, if (focused) Accent else Edge, RoundedCornerShape(12.dp))
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (value.isEmpty()) {
                        Text(hint, color = Placeholder, fontSize = 16.sp, maxLines = 1)
                    }
                    innerTextField()
                }
            },
        )
    }
}

@Composable
private fun OtherWay(
    text: String,
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
    busy: Boolean = false,
    enabled: Boolean = true,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Card)
            .border(1.dp, Edge, RoundedCornerShape(14.dp))
            .pressable(onClick, shape = RoundedCornerShape(14.dp), pressedScale = 0.98f, enabled = enabled && !busy)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (busy) {
            CircularProgressIndicator(
                strokeWidth = 2.dp,
                color = Color.White,
                modifier = Modifier.size(20.dp),
            )
        } else {
            icon()
            Spacer(Modifier.width(12.dp))
            Text(text, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}

@Composable
fun WelcomePage(onNext: () -> Unit, onSkip: () -> Unit) = OnboardingPage {
    Steps(0, onSkip)
    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
        val heroHeight = (maxHeight * 0.53f).coerceIn(200.dp, 360.dp)
        Column(Modifier.fillMaxSize()) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 24.dp, bottom = 40.dp)
                    .height(heroHeight),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painterResource(R.drawable.onboarding_hero),
                    contentDescription = "Pemuda menikmati musik dengan headphone Muse",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp),
                )
            }
            OnboardingHeading(
                "Musik kamu, siap diputar",
                "Semua lagu di HP kamu rapi dalam satu tempat, lengkap dengan album dan playlist.",
            )
            Spacer(Modifier.weight(1f))
            OnboardingPrimaryButton("Mulai", onClick = onNext)
        }
    }
}

@Composable
fun GenrePage(
    picked: Set<String>,
    onToggle: (String) -> Unit,
    onNext: () -> Unit,
    onSkip: () -> Unit,
) = OnboardingPage {
    Steps(1, onSkip)
    Spacer(Modifier.height(28.dp))
    OnboardingHeading(
        "Kamu suka dengar apa?",
        "Pilih minimal 3 genre. Bisa diubah kapan saja di pengaturan.",
    )
    Column(
        Modifier
            .weight(1f)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
    ) {
        Genres.chunked(2).forEach { pair ->
            Row(
                Modifier.padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                pair.forEach { genre ->
                    val on = genre in picked
                    val shape = RoundedCornerShape(12.dp)
                    Row(
                        Modifier
                            .weight(1f)
                            .height(64.dp)
                            .clip(shape)
                            .background(if (on) SelectedFill else Card)
                            .border(if (on) 2.dp else 1.dp, if (on) Accent else Edge, shape)
                            .pressable({ onToggle(genre) }, shape = shape, pressedScale = 0.98f)
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            genre,
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            modifier = Modifier.weight(1f),
                        )
                        if (on) {
                            Icon(
                                PhosphorIcons.Regular.Check,
                                contentDescription = null,
                                tint = Accent,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
    OnboardingPrimaryButton(
        if (picked.size >= 3) "Lanjut dengan ${picked.size} genre" else "Pilih ${3 - picked.size} lagi",
        enabled = picked.size >= 3,
        onClick = onNext,
    )
}

private data class AudioPreview(
    val thumb: Color,
    val titleWidth: Dp,
    val subWidth: Dp,
)

private val AudioPreviews = listOf(
    AudioPreview(Color(0xFF2CF07A), 160.dp, 96.dp),
    AudioPreview(Color(0xFF0E8F4C), 128.dp, 120.dp),
    AudioPreview(Color(0xFFC6F75A), 184.dp, 80.dp),
    AudioPreview(Color(0xFF1C4A32), 140.dp, 104.dp),
)

@Composable
fun AudioPage(onAllow: () -> Unit, onSkip: () -> Unit) = OnboardingPage {
    Steps(2, onSkip)
    Column(
        Modifier
            .weight(1f)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
    ) {
        Spacer(Modifier.height(24.dp))
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(Card)
                .border(1.dp, Edge, RoundedCornerShape(24.dp))
                .padding(horizontal = 16.dp, vertical = 2.dp),
        ) {
            AudioPreviews.forEach { preview ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(preview.thumb),
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            Modifier
                                .size(width = preview.titleWidth, height = 10.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(Color.White),
                        )
                        Box(
                            Modifier
                                .size(width = preview.subWidth, height = 8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(MetaBar),
                        )
                    }
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(Divider),
                )
            }
        }
        Spacer(Modifier.height(32.dp))
        OnboardingHeading(
            "Temukan lagu di HP kamu",
            "Izinkan akses ke file audio agar lagu yang tersimpan bisa tampil dan diputar.",
        )
    }
    OnboardingPrimaryButton("Izinkan akses audio", onClick = onAllow)
    Spacer(Modifier.height(8.dp))
    Box(
        Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(CircleShape)
            .pressable(onSkip, shape = CircleShape, pressedScale = 0.97f),
        contentAlignment = Alignment.Center,
    ) {
        Text("Nanti saja", color = Accent, fontSize = 16.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun SignInPage(
    register: Boolean,
    email: String,
    onEmail: (String) -> Unit,
    password: String,
    onPassword: (String) -> Unit,
    busy: Boolean,
    googleBusy: Boolean,
    message: String?,
    onSubmit: () -> Unit,
    onForgot: () -> Unit,
    onGoogle: () -> Unit,
    onPhone: () -> Unit,
    onGuest: () -> Unit,
    onSwitch: () -> Unit,
) = OnboardingPage(bottomPadding = 16.dp) {
    Column(
        Modifier
            .weight(1f)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
    ) {
        Image(
            painterResource(R.drawable.ic_app_icon),
            contentDescription = "Muse",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .offset(x = (-4).dp)
                .size(64.dp),
        )
        Spacer(Modifier.height(16.dp))
        OnboardingHeading(
            if (register) "Buat akunmu" else "Masuk ke akunmu",
            "Simpan playlist dan favoritmu di semua perangkat.",
            detailBottom = 24.dp,
        )
        OnboardingField("Email", email, "nama@email.com", KeyboardType.Email, onEmail)
        Spacer(Modifier.height(16.dp))
        OnboardingField("Kata sandi", password, "Minimal 8 karakter", KeyboardType.Password, onPassword)
        if (!register) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                OnboardingQuietButton("Lupa kata sandi?", onClick = onForgot)
            }
            Spacer(Modifier.height(8.dp))
        } else {
            Spacer(Modifier.height(16.dp))
        }
        message?.let {
            Text(
                it,
                color = OnboardingError,
                fontSize = 13.sp,
                modifier = Modifier.padding(bottom = 10.dp),
            )
        }
        OnboardingPrimaryButton(
            if (register) "Daftar" else "Masuk",
            onClick = onSubmit,
            enabled = !busy,
            busy = busy && !googleBusy,
        )
        Spacer(Modifier.height(12.dp))
        OtherWay(
            "Lanjutkan dengan Google",
            { Image(painterResource(R.drawable.ic_google), null, Modifier.size(24.dp)) },
            onClick = onGoogle,
            busy = googleBusy,
            enabled = !busy,
        )
        Spacer(Modifier.height(12.dp))
        OtherWay(
            "Lanjutkan dengan nomor telepon",
            { Image(painterResource(R.drawable.ic_phone), null, Modifier.size(20.dp)) },
            onClick = onPhone,
            enabled = !busy,
        )
        Spacer(Modifier.height(24.dp))
    }
    Box(
        Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(CircleShape)
            .pressable(onGuest, shape = CircleShape, pressedScale = 0.97f, enabled = !busy),
        contentAlignment = Alignment.Center,
    ) {
        Text("Masuk sebagai tamu", color = Accent, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            if (register) "Sudah punya akun?" else "Belum punya akun?",
            color = Body,
            fontSize = 15.sp,
        )
        Box(
            Modifier
                .height(44.dp)
                .clip(CircleShape)
                .pressable(onSwitch, shape = CircleShape, pressedScale = 0.97f, enabled = !busy)
                .padding(horizontal = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                if (register) "Masuk" else "Daftar",
                color = Accent,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
    Text(
        "Powered by c1benk",
        color = Placeholder,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
    )
}
