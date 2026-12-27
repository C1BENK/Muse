package com.c1benk.muse.ui.onboarding

import android.app.Activity
import android.content.Context
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.c1benk.muse.R
import com.c1benk.muse.data.LocalLibrary
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.launch

/**
 * The first screen a fresh install shows: the welcome pages, then the login
 * page, following the Onboarding Muse design.
 *
 * Three ways in, and none of them is a wall. Google is the system's own
 * sign-in — the account-picker sheet Play services draws over the app, the
 * accounts already on the phone, and not a password typed into anything. The
 * phone number is an account for the app itself, verified by a code Firebase
 * texts. Guest is no account at all, straight into the app.
 */
@Composable
fun LoginScreen(
    /** Guest, a finished Google sign-in, a verified code, or email: into the app. */
    onFinish: () -> Unit,
    onGoogleSignedIn: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val intro = remember { context.getSharedPreferences("onboarding", Context.MODE_PRIVATE) }
    // Sambutan hanya sekali; sesudah itu (misalnya habis keluar) langsung ke halaman masuk.
    var step by remember { mutableIntStateOf(if (intro.getBoolean("intro_done", false)) 3 else 0) }
    var picked by remember {
        mutableStateOf(intro.getStringSet("genres", emptySet<String>()).orEmpty().toSet())
    }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var register by remember { mutableStateOf(false) }
    var emailBusy by remember { mutableStateOf(false) }
    var emailMessage by remember { mutableStateOf<String?>(null) }

    // While the Google sheet is up: the button holds still, and a second tap
    // cannot put a second sheet over the first.
    var googleBusy by remember { mutableStateOf(false) }
    var googleError by remember { mutableStateOf<String?>(null) }

    fun toSignIn() {
        intro.edit().putBoolean("intro_done", true).apply()
        step = 3
    }

    val audioPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { toSignIn() }

    // Halaman ini selalu gelap, jadi ikon status bar harus terang.
    val view = LocalView.current
    DisposableEffect(Unit) {
        val window = (context as? Activity)?.window
        val bars = window?.let { WindowCompat.getInsetsController(it, view) }
        val wasLightStatus = bars?.isAppearanceLightStatusBars
        val wasLightNav = bars?.isAppearanceLightNavigationBars
        bars?.isAppearanceLightStatusBars = false
        bars?.isAppearanceLightNavigationBars = false
        onDispose {
            if (wasLightStatus != null) bars?.isAppearanceLightStatusBars = wasLightStatus
            if (wasLightNav != null) bars?.isAppearanceLightNavigationBars = wasLightNav
        }
    }

    fun submitEmail() {
        val address = email.trim()
        if (address.isEmpty() || password.length < 8) {
            emailMessage = "Isi email dan kata sandi minimal 8 karakter."
            return
        }
        emailBusy = true
        emailMessage = null
        try {
            val auth = FirebaseAuth.getInstance()
            val task = if (register) {
                auth.createUserWithEmailAndPassword(address, password)
            } else {
                auth.signInWithEmailAndPassword(address, password)
            }
            task.addOnCompleteListener {
                emailBusy = false
                if (it.isSuccessful) {
                    onFinish()
                } else {
                    emailMessage = if (register) {
                        "Gagal mendaftar. Email mungkin sudah dipakai."
                    } else {
                        "Gagal masuk. Periksa email dan kata sandi."
                    }
                }
            }
        } catch (t: Throwable) {
            emailBusy = false
            emailMessage = "Login email belum tersedia."
        }
    }

    fun resetPassword() {
        val address = email.trim()
        if (address.isEmpty()) {
            emailMessage = "Isi emailmu dulu."
            return
        }
        try {
            FirebaseAuth.getInstance().sendPasswordResetEmail(address).addOnCompleteListener {
                emailMessage = if (it.isSuccessful) {
                    "Cek emailmu untuk mengatur ulang kata sandi."
                } else {
                    "Email reset gagal dikirim."
                }
            }
        } catch (t: Throwable) {
            emailMessage = "Login email belum tersedia."
        }
    }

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
                    manager.getCredential(
                        activity,
                        GetCredentialRequest.Builder()
                            .addCredentialOption(
                                com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
                                    .Builder(activity.getString(R.string.default_web_client_id))
                                    .build(),
                            )
                            .build(),
                    )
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
                googleError = context.getString(R.string.login_google_error) +
                    "\n(${e.javaClass.simpleName}: ${e.message})"
            } catch (e: Exception) {
                googleBusy = false
                googleError = context.getString(R.string.login_google_error) +
                    "\n(${e.javaClass.simpleName}: ${e.message})"
            }
        }
    }

    androidx.activity.compose.BackHandler(enabled = step == 1 || step == 2 || step == 4) {
        step = if (step == 4) 3 else step - 1
    }

    when (step) {
        0 -> WelcomePage(onNext = { step = 1 }, onSkip = { toSignIn() })
        1 -> GenrePage(
            picked = picked,
            onToggle = { genre -> picked = if (genre in picked) picked - genre else picked + genre },
            onNext = {
                intro.edit().putStringSet("genres", picked).apply()
                step = 2
            },
            onSkip = { toSignIn() },
        )
        2 -> AudioPage(
            onAllow = { audioPermission.launch(LocalLibrary.permission) },
            onSkip = { toSignIn() },
        )
        3 -> SignInPage(
            register = register,
            email = email,
            onEmail = { email = it },
            password = password,
            onPassword = { password = it },
            busy = emailBusy || googleBusy,
            googleBusy = googleBusy,
            message = googleError ?: emailMessage,
            onSubmit = { submitEmail() },
            onForgot = { resetPassword() },
            onGoogle = { signInWithGoogle() },
            onPhone = {
                emailMessage = null
                googleError = null
                step = 4
            },
            onGuest = onFinish,
            onSwitch = {
                register = !register
                emailMessage = null
            },
        )
        else -> OtpPage(onBack = { step = 3 }, onFinish = onFinish)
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
private fun OtpPage(onBack: () -> Unit, onFinish: () -> Unit) {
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

    OnboardingPage(bottomPadding = 36.dp) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(44.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OnboardingBackButton(onClick = onBack, contentDescription = stringResource(R.string.back))
        }
        Spacer(Modifier.height(28.dp))
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
        ) {
            OnboardingHeading(
                stringResource(R.string.otp_title),
                stringResource(R.string.otp_subtitle),
                detailBottom = 24.dp,
            )
            if (sentTo == null) {
                OnboardingField(
                    label = stringResource(R.string.otp_phone_label),
                    value = phone,
                    hint = stringResource(R.string.otp_phone_placeholder),
                    type = KeyboardType.Phone,
                    onValue = { phone = it },
                )
                Spacer(Modifier.height(16.dp))
                OnboardingPrimaryButton(
                    stringResource(R.string.otp_send_code),
                    onClick = { sendCode() },
                    enabled = phone.isNotBlank() && !busy,
                    busy = busy,
                )
            } else {
                Text(
                    stringResource(R.string.otp_code_sent, sentTo.orEmpty()),
                    color = OnboardingBody,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(bottom = 16.dp),
                )
                OnboardingField(
                    label = stringResource(R.string.otp_code_label),
                    value = code,
                    hint = "000000",
                    type = KeyboardType.NumberPassword,
                    onValue = { code = it.filter(Char::isDigit).take(6) },
                )
                Spacer(Modifier.height(16.dp))
                OnboardingPrimaryButton(
                    stringResource(R.string.otp_verify),
                    onClick = { verify() },
                    enabled = code.length >= 6 && !busy,
                    busy = busy,
                )
                Row(
                    Modifier.padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    OnboardingQuietButton(stringResource(R.string.otp_resend), { sendCode() })
                    OnboardingQuietButton(stringResource(R.string.otp_change_number), {
                        sentTo = null
                        code = ""
                        error = null
                    })
                }
            }
            error?.let {
                Text(
                    it,
                    color = OnboardingError,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
        }
    }
}
