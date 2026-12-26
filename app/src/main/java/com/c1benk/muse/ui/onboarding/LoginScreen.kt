package com.c1benk.muse.ui.onboarding

import android.app.Activity
import androidx.activity.ComponentActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Fill
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.fill.GoogleLogo
import com.adamglin.phosphoricons.regular.ArrowLeft
import com.adamglin.phosphoricons.regular.Phone
import com.adamglin.phosphoricons.regular.UserCircle
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.c1benk.muse.R
import com.c1benk.muse.data.AppLanguages
import com.c1benk.muse.ui.components.AppGlyph
import com.c1benk.muse.ui.components.FilterChip
import com.c1benk.muse.ui.components.MuseWordmark
import com.c1benk.muse.ui.glass.pressable
import com.c1benk.muse.ui.theme.Ink
import com.c1benk.muse.ui.theme.InkDim
import com.c1benk.muse.ui.theme.pageGround
import com.c1benk.muse.ui.theme.softShadow
import com.c1benk.muse.BuildConfig
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.launch

/**
 * The first screen a fresh install shows: the login page.
 *
 * Three ways in, and none of them is a wall. Google is the system's own
 * sign-in — the account-picker sheet Play services draws over the app, the
 * accounts already on the phone, and not a password typed into anything: the
 * phone authenticated the account when it was added, and Google confirms it
 * again through its own sheet. The phone number is an account for the app
 * itself, verified by a code Firebase texts. Guest is no account at all,
 * straight into the app.
 *
 * Drawn in the setup's ink on the page's ground, like the guide that used to
 * live here; see SetupPieces for why.
 */
@Composable
fun LoginScreen(
    /** Guest, a finished Google sign-in, or a verified code: into the app. */
    onFinish: () -> Unit,
    onGoogleSignedIn: (String) -> Unit,
    /** The chosen language tag, empty for the phone's own. */
    language: String,
    onLanguage: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var step by remember { mutableIntStateOf(0) }

    // While the Google sheet is up: the button holds still, and a second tap
    // cannot put a second sheet over the first.
    var googleBusy by remember { mutableStateOf(false) }
    var googleError by remember { mutableStateOf<String?>(null) }

    /**
     * Google's own account picker, and nothing else between it and the app:
     * choose an account, Google confirms it through the sheet, back here,
     * in. Closing the sheet without choosing is staying on this page — a
     * cancelled sign-in that finished the login was the bug this flow was
     * rewritten around.
     */
    fun signInWithGoogle() {
        val activity = context as? ComponentActivity
        if (googleBusy) return
        if (activity == null) {
            googleError = context.getString(R.string.login_google_error)
            return
        }
        googleBusy = true
        googleError = null
        scope.launch {
            try {
                val option = GetGoogleIdOption.Builder()
                    // Every account on the phone, not only ones that have
                    // signed into this app before — this is what makes the
                    // sheet a picker of accounts rather than a question
                    // about making one.
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId(activity.getString(R.string.default_web_client_id))
                    .setAutoSelectEnabled(false)
                    .build()
                val request = GetCredentialRequest.Builder()
                    .addCredentialOption(option)
                    .build()
                val manager = CredentialManager.create(activity)
                // A transient refusal from Play services once used to land
                // the listener on the web sign-in page even though trying
                // again worked. Ask the sheet once more before giving up,
                // and never leave the login page for the web view on our own.
                val response = try {
                    manager.getCredential(activity, request)
                } catch (e: GetCredentialCancellationException) {
                    throw e
                } catch (e: GetCredentialException) {
                    android.util.Log.w(
                        "MuseLogin",
                        "google sign-in sheet refused once; trying again",
                        e,
                    )
                    kotlinx.coroutines.delay(350)
                    manager.getCredential(activity, request)
                }
                val googleCredential =
                    GoogleIdTokenCredential.createFrom(response.credential.data)
                val idToken = googleCredential.idToken
                    
                // Google's own signed word that this is the account is the
                // sign-in itself. The Firebase record of it is written when
                // the console allows one — a project without the Google
                // provider on must not keep a listener who has signed in on
                // the login page.
                try {
                    FirebaseAuth.getInstance()
                        .signInWithCredential(
                            GoogleAuthProvider.getCredential(idToken, null),
                        )
                        .addOnCompleteListener { task ->
                            if (!task.isSuccessful) {
                                android.util.Log.w(
                                    "MuseLogin",
                                    "firebase record of the google sign-in failed",
                                    task.exception,
                                )
                            }
                        }
                } catch (t: Throwable) {
                    android.util.Log.w(
                        "MuseLogin",
                        "firebase unavailable for the google sign-in",
                        t,
                    )
                }
                googleBusy = false
                onFinish()
                onGoogleSignedIn(googleCredential.id) //id contains email address
            } catch (e: GetCredentialCancellationException) {
                // The sheet closed without a choice: back to the page,
                // quietly. A cancelled sign-in that finished the login was
                // the bug this flow was rewritten around.
                googleBusy = false
            } catch (e: GetCredentialException) {
                android.util.Log.w(
                    "MuseLogin",
                    "google sign-in sheet unavailable",
                    e,
                )
                googleBusy = false
                googleError = context.getString(R.string.login_google_error)
            } catch (e: Exception) {
                googleBusy = false
                googleError = context.getString(R.string.login_google_error)
            }
        }
    }

    SetupScaffold(
        top = {
            if (step > 0) {
                RoundButton(PhosphorIcons.Regular.ArrowLeft, stringResource(R.string.back)) { step-- }
            }
        },
    ) {
        AnimatedContent(
            targetState = step,
            transitionSpec = {
                val forward = targetState > initialState
                val width = { w: Int -> if (forward) w / 5 else -w / 5 }
                (slideInHorizontally(tween(260), width) + fadeIn(tween(200)))
                    .togetherWith(
                        slideOutHorizontally(tween(200)) { w -> -width(w) } +
                            fadeOut(tween(140)),
                    )
            },
            label = "login",
            modifier = Modifier.fillMaxSize(),
        ) { current ->
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = PAGE_MARGIN),
            ) {
                when (current) {
                    0 -> Choose(
                        onGoogleLogin = { signInWithGoogle() },
                        googleBusy = googleBusy,
                        googleError = googleError,
                        onGuest = onFinish,
                        onOtp = { step = 1 },
                        language = language,
                        onLanguage = onLanguage,
                    )
                    else -> OtpStep(onFinish)
                }
                Spacer(Modifier.height(28.dp))
            }
        }
    }
}

/** The three ways in. */
@Composable
private fun Choose(
    onGoogleLogin: () -> Unit,
    googleBusy: Boolean,
    googleError: String?,
    onGuest: () -> Unit,
    onOtp: () -> Unit,
    language: String,
    onLanguage: (String) -> Unit,
) {
    // The page's own front, centred: what the app is, said before it asks
    // anything of whoever opened it. The mark was a bare glyph floating on
    // the ground; on a card of its own, with a shadow under it, the page has
    // a centre to arrive at instead of starting mid-question.
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(30.dp))
        Box(
            Modifier
                .size(94.dp)
                .softShadow(RoundedCornerShape(30.dp), elevation = 12.dp)
                .setupCard(RoundedCornerShape(30.dp)),
            contentAlignment = Alignment.Center,
        ) {
            AppGlyph(48.dp)
        }
        Spacer(Modifier.height(22.dp))
        MuseWordmark(height = 30.dp)
        Spacer(Modifier.height(12.dp))
        Text(
            TAGLINE,
            style = MaterialTheme.typography.bodyMedium,
            fontStyle = FontStyle.Italic,
            color = InkDim,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            stringResource(R.string.login_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = Prose,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 6.dp),
        )
    }

    // Before anything is asked: someone who cannot read this page is exactly
    // the person who needs the picker first.
    LanguageChips(language, onLanguage)

    Spacer(Modifier.height(28.dp))

    LoginButton(
        text = stringResource(R.string.login_google),
        icon = PhosphorIcons.Fill.GoogleLogo,
        filled = true,
        onClick = onGoogleLogin,
    )

    // The moment between the sheet and the app: the account is being
    // confirmed, and the page says so rather than looking like it ignored
    // the tap that opened the sheet.
    if (googleBusy) {
        Box(
            Modifier
                .fillMaxWidth()
                .padding(top = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(
                strokeWidth = 2.dp,
                color = Ink,
                modifier = Modifier.size(18.dp),
            )
        }
    }
    googleError?.let {
        Text(
            it,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp),
        )
    }

    OrRow()

    WayCard(
        title = stringResource(R.string.login_guest),
        detail = GUEST_DETAIL,
        icon = PhosphorIcons.Regular.UserCircle,
        onClick = onGuest,
    )
    Spacer(Modifier.height(10.dp))
    WayCard(
        title = stringResource(R.string.login_phone),
        detail = PHONE_DETAIL,
        icon = PhosphorIcons.Regular.Phone,
        onClick = onOtp,
    )

    Spacer(Modifier.height(26.dp))
    Text(
        "Muse ${BuildConfig.VERSION_NAME} · oleh c1benk",
        style = MaterialTheme.typography.labelMedium,
        color = Ink.copy(alpha = 0.4f),
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
}

/**
 * "atau": the one filled way above, the quieter ones below. A hairline either
 * side, as the page's cards draw their own edges.
 */
@Composable
private fun OrRow() {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 16.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .weight(1f)
                .height(1.dp)
                .background(Ink.copy(alpha = 0.08f)),
        )
        Text(
            "atau",
            style = MaterialTheme.typography.labelMedium,
            color = InkDim,
            modifier = Modifier.padding(horizontal = 14.dp),
        )
        Box(
            Modifier
                .weight(1f)
                .height(1.dp)
                .background(Ink.copy(alpha = 0.08f)),
        )
    }
}

/**
 * One of the quieter ways in, as a card that says what choosing it means:
 * the filled button above is the way most people come, and these two should
 * explain themselves rather than only be named.
 */
@Composable
private fun WayCard(
    title: String,
    detail: String,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .pressable(onClick, pressedScale = 0.98f)
            .fillMaxWidth()
            .setupCard(CircleShape)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = Ink, modifier = Modifier.size(22.dp))
        Column(
            Modifier
                .weight(1f)
                .padding(start = 14.dp),
        ) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = Ink,
            )
            Text(
                detail,
                style = MaterialTheme.typography.bodySmall,
                color = InkDim,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}

/**
 * The phone-number step: one number in, one code back, one account made.
 *
 * The whole of it is Firebase Phone Auth, and every way it can refuse — no
 * configuration, a bad number, a mistyped code — is said on the page rather
 * than left as a button that did nothing.
 */
@Composable
private fun OtpStep(onFinish: () -> Unit) {
    val context = LocalContext.current

    var phone by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var verificationId by remember { mutableStateOf<String?>(null) }
    var resendToken by remember { mutableStateOf<PhoneAuthProvider.ForceResendingToken?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var sentTo by remember { mutableStateOf<String?>(null) }

    fun signIn(credential: PhoneAuthCredential) {
        busy = true
        error = null
        try {
            FirebaseAuth.getInstance()
                .signInWithCredential(credential)
                .addOnCompleteListener { task ->
                    busy = false
                    if (task.isSuccessful) {
                        onFinish()
                    } else {
                        error = context.getString(R.string.otp_error_invalid_code)
                    }
                }
        } catch (t: Throwable) {
            busy = false
            error = context.getString(R.string.otp_error_config)
        }
    }

    fun sendCode() {
        val number = phone.trim()
        if (number.isBlank() || busy) return
        val activity = context as? Activity
        val auth = try {
            FirebaseAuth.getInstance()
        } catch (t: Throwable) {
            error = context.getString(R.string.otp_error_config)
            return
        }
        if (activity == null) {
            error = context.getString(R.string.otp_error_config)
            return
        }
        busy = true
        error = null
        val builder = PhoneAuthOptions.newBuilder(auth)
            .setPhoneNumber(number)
            .setTimeout(60, TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
                override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                    // The code arrived by SMS auto-retrieval; no typing needed.
                    signIn(credential)
                }

                override fun onVerificationFailed(e: FirebaseException) {
                    busy = false
                    error = context.getString(R.string.otp_error_generic)
                }

                override fun onCodeSent(
                    id: String,
                    token: PhoneAuthProvider.ForceResendingToken,
                ) {
                    busy = false
                    verificationId = id
                    resendToken = token
                    sentTo = number
                    code = ""
                }
            })
        resendToken?.let { builder.setForceResendingToken(it) }
        PhoneAuthProvider.verifyPhoneNumber(builder.build())
    }

    fun verify() {
        val id = verificationId ?: return
        if (code.isBlank() || busy) return
        signIn(PhoneAuthProvider.getCredential(id, code.trim()))
    }

    StepHeader(stringResource(R.string.otp_title))
    ProseText(stringResource(R.string.otp_subtitle))

    if (sentTo == null) {
        OutlinedTextField(
            value = phone,
            onValueChange = { phone = it },
            label = { Text(stringResource(R.string.otp_phone_label)) },
            placeholder = { Text(stringResource(R.string.otp_phone_placeholder)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Ink,
                unfocusedTextColor = Ink,
                focusedBorderColor = Ink,
                unfocusedBorderColor = Ink.copy(alpha = 0.22f),
                focusedLabelColor = Ink,
                unfocusedLabelColor = InkDim,
                cursorColor = Ink,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 18.dp),
        )
        PrimaryButton(
            stringResource(R.string.otp_send_code),
            onClick = { sendCode() },
            enabled = phone.isNotBlank(),
            modifier = Modifier.padding(top = 16.dp),
        )
    } else {
        Text(
            stringResource(R.string.otp_code_sent, sentTo.orEmpty()),
            style = MaterialTheme.typography.bodyMedium,
            color = InkDim,
            modifier = Modifier.padding(top = 18.dp),
        )
        OutlinedTextField(
            value = code,
            onValueChange = { code = it.filter(Char::isDigit).take(6) },
            label = { Text(stringResource(R.string.otp_code_label)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Ink,
                unfocusedTextColor = Ink,
                focusedBorderColor = Ink,
                unfocusedBorderColor = Ink.copy(alpha = 0.22f),
                focusedLabelColor = Ink,
                unfocusedLabelColor = InkDim,
                cursorColor = Ink,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp),
        )
        PrimaryButton(
            stringResource(R.string.otp_verify),
            onClick = { verify() },
            enabled = code.length >= 6,
            modifier = Modifier.padding(top = 16.dp),
        )
        Row(
            Modifier.padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            QuietButton(stringResource(R.string.otp_resend), { sendCode() })
            QuietButton(stringResource(R.string.otp_change_number), {
                sentTo = null
                code = ""
                error = null
            })
        }
    }

    if (busy) {
        CircularProgressIndicator(
            strokeWidth = 2.dp,
            color = Ink,
            modifier = Modifier
                .padding(top = 14.dp)
                .size(20.dp),
        )
    }
    error?.let {
        Text(
            it,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.padding(top = 10.dp),
        )
    }
}

/**
 * One of the three ways in, as a row the guide's own cards are: the mark of
 * the account it makes, the name of the way, and nothing else. The Google one
 * is filled with the ink — it is the way most people come in, and the page
 * should say so at a glance.
 */
@Composable
private fun LoginButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    filled: Boolean = false,
) {
    Row(
        modifier
            .pressable(onClick, pressedScale = 0.97f)
            .fillMaxWidth()
            .height(52.dp)
            .then(if (filled) Modifier.background(Ink, CircleShape) else Modifier.setupCard(CircleShape))
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (filled) pageGround() else Ink,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text,
            style = MaterialTheme.typography.titleMedium,
            color = if (filled) pageGround() else Ink,
            modifier = Modifier.padding(start = 14.dp),
        )
    }
}

/**
 * The languages, as a row of the app's own chips. Moved here from the guide
 * this page replaced: the first screen is still where a language somebody can
 * read has to be choosable.
 */
@Composable
private fun LanguageChips(language: String, onLanguage: (String) -> Unit) {
    Row(
        Modifier
            .padding(top = 24.dp)
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AppLanguages.forEach { (tag, name) ->
            FilterChip(
                label = name.ifEmpty { stringResource(R.string.system_language) },
                selected = tag == language,
                onClick = { onLanguage(tag) },
            )
        }
    }
}

/** The page's own line under its name: what the app is for, said quietly. */
private const val TAGLINE = "Tempat pulang untuk setiap rasa yang tak sempat diucapkan."

/** What each of the quieter ways in means, as the card under its name says. */
private const val GUEST_DETAIL = "Langsung dengarkan musik, tanpa perlu akun"
private const val PHONE_DETAIL = "Verifikasi lewat kode SMS"
