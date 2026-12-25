/*
 * The stand-in for the Rust engine this app used to carry.
 *
 * The engine was librespot — Spotify's own protocol — and the app plays from
 * YouTube Music only now, so there is no engine to build and nothing that
 * could answer anyway. But the JNI surface it left behind is called from
 * places that run whatever the source: the playback service at startup, the
 * preferences as they change. A missing library would be an
 * UnsatisfiedLinkError in each of those, so this stub answers every call the
 * engine ever took, with exactly the answers a signed-out, disconnected
 * engine gave: no session, no catalogue, nothing playing, nothing elsewhere.
 *
 * The app was built to carry that state — it is the state a YouTube-only
 * listener was always in — so the defaults are not guesses; they are the ones
 * the Kotlin side already treats as "no Spotify".
 */

#include <jni.h>

/* The answers, as constants, so every call site says the same thing. */
static const char *EMPTY = "";
static const char *NULL_JSON = "null";
static const char *EMPTY_OBJECT = "{}";
static const char *EMPTY_ARRAY = "[]";

static jstring jstr(JNIEnv *env, const char *s) { return (*env)->NewStringUTF(env, s); }

/* --- Events / lifecycle ------------------------------------------------ */

JNIEXPORT void JNICALL
Java_com_c1benk_muse_nativecore_NativeBridge_nativeInitContext(
        JNIEnv *env, jobject thiz, jobject context) { }

JNIEXPORT void JNICALL
Java_com_c1benk_muse_nativecore_NativeBridge_nativeSetAudioOutput(
        JNIEnv *env, jobject thiz, jobject output) { }

JNIEXPORT void JNICALL
Java_com_c1benk_muse_nativecore_NativeBridge_nativeStart(
        JNIEnv *env, jobject thiz, jstring clientId, jstring deviceName,
        jstring deviceId, jstring accessToken, jstring credentialsDir,
        jstring cacheDir, jstring language, jint bitrateKbps,
        jint crossfadeMs, jobject listener) { }

JNIEXPORT void JNICALL
Java_com_c1benk_muse_nativecore_NativeBridge_nativeShutdown(
        JNIEnv *env, jobject thiz) { }

/* --- Transport ---------------------------------------------------------- */

JNIEXPORT void JNICALL
Java_com_c1benk_muse_nativecore_NativeBridge_nativeLoadQueue(
        JNIEnv *env, jobject thiz, jstring urisJson, jint index,
        jboolean startPlaying, jint positionMs, jstring contextUri,
        jboolean playAsContext) { }

JNIEXPORT void JNICALL
Java_com_c1benk_muse_nativecore_NativeBridge_nativeSetQueueOrder(
        JNIEnv *env, jobject thiz, jstring urisJson, jint index) { }

JNIEXPORT void JNICALL
Java_com_c1benk_muse_nativecore_NativeBridge_nativePlay(JNIEnv *env, jobject thiz) { }
JNIEXPORT void JNICALL
Java_com_c1benk_muse_nativecore_NativeBridge_nativePause(JNIEnv *env, jobject thiz) { }
JNIEXPORT void JNICALL
Java_com_c1benk_muse_nativecore_NativeBridge_nativeStop(JNIEnv *env, jobject thiz) { }
JNIEXPORT void JNICALL
Java_com_c1benk_muse_nativecore_NativeBridge_nativeSeek(JNIEnv *env, jobject thiz, jlong positionMs) { }
JNIEXPORT void JNICALL
Java_com_c1benk_muse_nativecore_NativeBridge_nativeNext(JNIEnv *env, jobject thiz) { }
JNIEXPORT void JNICALL
Java_com_c1benk_muse_nativecore_NativeBridge_nativePrevious(JNIEnv *env, jobject thiz) { }
JNIEXPORT void JNICALL
Java_com_c1benk_muse_nativecore_NativeBridge_nativeSetShuffle(JNIEnv *env, jobject thiz, jboolean shuffle) { }
JNIEXPORT void JNICALL
Java_com_c1benk_muse_nativecore_NativeBridge_nativeSetRepeat(
        JNIEnv *env, jobject thiz, jboolean repeatContext, jboolean repeatTrack) { }

JNIEXPORT void JNICALL
Java_com_c1benk_muse_nativecore_NativeBridge_nativeSetVolume(JNIEnv *env, jobject thiz, jint volume) { }
JNIEXPORT jint JNICALL
Java_com_c1benk_muse_nativecore_NativeBridge_nativeVolume(JNIEnv *env, jobject thiz) { return 0; }

JNIEXPORT jboolean JNICALL
Java_com_c1benk_muse_nativecore_NativeBridge_nativeIsConnected(JNIEnv *env, jobject thiz) { return JNI_FALSE; }
JNIEXPORT jboolean JNICALL
Java_com_c1benk_muse_nativecore_NativeBridge_nativeSpircLost(JNIEnv *env, jobject thiz) { return JNI_FALSE; }
JNIEXPORT jboolean JNICALL
Java_com_c1benk_muse_nativecore_NativeBridge_nativeIsOffline(JNIEnv *env, jobject thiz) { return JNI_FALSE; }

JNIEXPORT void JNICALL
Java_com_c1benk_muse_nativecore_NativeBridge_nativeSetQuality(
        JNIEnv *env, jobject thiz, jint bitrateKbps, jint crossfadeMs) { }
JNIEXPORT void JNICALL
Java_com_c1benk_muse_nativecore_NativeBridge_nativeSetBitrate(JNIEnv *env, jobject thiz, jint bitrateKbps) { }
JNIEXPORT void JNICALL
Java_com_c1benk_muse_nativecore_NativeBridge_nativeSetTrimSilence(JNIEnv *env, jobject thiz, jboolean enabled) { }
JNIEXPORT void JNICALL
Java_com_c1benk_muse_nativecore_NativeBridge_nativeSetHoldEnd(JNIEnv *env, jobject thiz, jboolean enabled) { }
JNIEXPORT void JNICALL
Java_com_c1benk_muse_nativecore_NativeBridge_nativeSetSleepTimer(JNIEnv *env, jobject thiz, jlong value) { }
JNIEXPORT void JNICALL
Java_com_c1benk_muse_nativecore_NativeBridge_nativeSetSkipFade(JNIEnv *env, jobject thiz, jint ms) { }
JNIEXPORT void JNICALL
Java_com_c1benk_muse_nativecore_NativeBridge_nativeSetLanguage(
        JNIEnv *env, jobject thiz, jstring language, jint rebuild) { }
JNIEXPORT void JNICALL
Java_com_c1benk_muse_nativecore_NativeBridge_nativeReconnect(JNIEnv *env, jobject thiz) { }
JNIEXPORT void JNICALL
Java_com_c1benk_muse_nativecore_NativeBridge_nativeSetOfflineOnly(JNIEnv *env, jobject thiz, jboolean only) { }

/* --- Connect: the account's other devices ------------------------------- */

JNIEXPORT jboolean JNICALL
Java_com_c1benk_muse_nativecore_NativeBridge_nativePlaybackElsewhere(JNIEnv *env, jobject thiz) { return JNI_FALSE; }

JNIEXPORT jboolean JNICALL
Java_com_c1benk_muse_nativecore_NativeBridge_nativePublishContext(JNIEnv *env, jobject thiz, jint positionMs) { return JNI_FALSE; }

JNIEXPORT void JNICALL
Java_com_c1benk_muse_nativecore_NativeBridge_nativeResumeHere(
        JNIEnv *env, jobject thiz, jstring contextUri, jstring trackUri, jint positionMs) { }

JNIEXPORT void JNICALL
Java_com_c1benk_muse_nativecore_NativeBridge_nativeTakeOver(JNIEnv *env, jobject thiz) { }

JNIEXPORT jstring JNICALL
Java_com_c1benk_muse_nativecore_NativeBridge_nativeDeviceId(JNIEnv *env, jobject thiz) { return jstr(env, EMPTY); }

JNIEXPORT jstring JNICALL
Java_com_c1benk_muse_nativecore_NativeBridge_nativeRemoteState(JNIEnv *env, jobject thiz) { return jstr(env, EMPTY_OBJECT); }

JNIEXPORT jstring JNICALL
Java_com_c1benk_muse_nativecore_NativeBridge_nativePlayingHere(JNIEnv *env, jobject thiz) { return jstr(env, EMPTY_OBJECT); }

JNIEXPORT jstring JNICALL
Java_com_c1benk_muse_nativecore_NativeBridge_nativeRemoteDevices(JNIEnv *env, jobject thiz) { return jstr(env, EMPTY_ARRAY); }

JNIEXPORT void JNICALL
Java_com_c1benk_muse_nativecore_NativeBridge_nativeRemoteCommand(
        JNIEnv *env, jobject thiz, jstring deviceId, jstring body) { }

JNIEXPORT void JNICALL
Java_com_c1benk_muse_nativecore_NativeBridge_nativeRemoteVolume(
        JNIEnv *env, jobject thiz, jstring deviceId, jint volume) { }

/* --- Catalogue ----------------------------------------------------------- */

JNIEXPORT jstring JNICALL
Java_com_c1benk_muse_nativecore_NativeBridge_nativeUsername(JNIEnv *env, jobject thiz) { return jstr(env, EMPTY); }

JNIEXPORT jstring JNICALL
Java_com_c1benk_muse_nativecore_NativeBridge_nativeCollectionUri(JNIEnv *env, jobject thiz) { return jstr(env, EMPTY); }

JNIEXPORT jstring JNICALL
Java_com_c1benk_muse_nativecore_NativeBridge_nativeRootlist(JNIEnv *env, jobject thiz) { return jstr(env, EMPTY_ARRAY); }

JNIEXPORT jstring JNICALL
Java_com_c1benk_muse_nativecore_NativeBridge_nativeContextTracks(
        JNIEnv *env, jobject thiz, jstring contextUri) { return jstr(env, EMPTY_ARRAY); }

JNIEXPORT jstring JNICALL
Java_com_c1benk_muse_nativecore_NativeBridge_nativeTracksMetadata(
        JNIEnv *env, jobject thiz, jstring urisJson) { return jstr(env, EMPTY_ARRAY); }

JNIEXPORT jstring JNICALL
Java_com_c1benk_muse_nativecore_NativeBridge_nativeLyrics(
        JNIEnv *env, jobject thiz, jstring trackUri) { return jstr(env, NULL_JSON); }

JNIEXPORT jstring JNICALL
Java_com_c1benk_muse_nativecore_NativeBridge_nativeTrackRelatives(
        JNIEnv *env, jobject thiz, jstring trackUri) { return NULL; }

JNIEXPORT jstring JNICALL
Java_com_c1benk_muse_nativecore_NativeBridge_nativeCanvas(
        JNIEnv *env, jobject thiz, jstring trackUri) { return jstr(env, NULL_JSON); }

JNIEXPORT jstring JNICALL
Java_com_c1benk_muse_nativecore_NativeBridge_nativeTrackVideo(
        JNIEnv *env, jobject thiz, jstring uri) { return jstr(env, NULL_JSON); }

JNIEXPORT jstring JNICALL
Java_com_c1benk_muse_nativecore_NativeBridge_nativePlaylistCover(
        JNIEnv *env, jobject thiz, jstring uri) { return jstr(env, NULL_JSON); }

JNIEXPORT jstring JNICALL
Java_com_c1benk_muse_nativecore_NativeBridge_nativePlaylistName(
        JNIEnv *env, jobject thiz, jstring uri) { return jstr(env, NULL_JSON); }

JNIEXPORT jstring JNICALL
Java_com_c1benk_muse_nativecore_NativeBridge_nativePlaylistMine(
        JNIEnv *env, jobject thiz, jstring uri) { return jstr(env, NULL_JSON); }

JNIEXPORT jstring JNICALL
Java_com_c1benk_muse_nativecore_NativeBridge_nativeFriendActivity(JNIEnv *env, jobject thiz) { return jstr(env, EMPTY_ARRAY); }

JNIEXPORT jstring JNICALL
Java_com_c1benk_muse_nativecore_NativeBridge_nativeAccessToken(JNIEnv *env, jobject thiz) { return NULL; }

/* --- The gateway's persisted queries ------------------------------------ */

JNIEXPORT jstring JNICALL
Java_com_c1benk_muse_nativecore_NativeBridge_nativeHomeFeed(
        JNIEnv *env, jobject thiz, jstring timeZone, jstring language,
        jstring hash, jstring appVersion) { return jstr(env, EMPTY_OBJECT); }

JNIEXPORT jstring JNICALL
Java_com_c1benk_muse_nativecore_NativeBridge_nativeGatewayQuery(
        JNIEnv *env, jobject thiz, jstring operation, jstring hash,
        jstring variables, jstring language, jstring appVersion) {
    return jstr(env, EMPTY_OBJECT);
}

JNIEXPORT jstring JNICALL
Java_com_c1benk_muse_nativecore_NativeBridge_nativeLikedSongs(
        JNIEnv *env, jobject thiz, jstring variables, jstring language,
        jstring hash, jstring appVersion) { return jstr(env, EMPTY_OBJECT); }

/* --- Playlists held by the account -------------------------------------- */

JNIEXPORT void JNICALL
Java_com_c1benk_muse_nativecore_NativeBridge_nativeAddToPlaylist(
        JNIEnv *env, jobject thiz, jstring playlistUri, jstring itemUri) { }

JNIEXPORT void JNICALL
Java_com_c1benk_muse_nativecore_NativeBridge_nativeRemoveFromPlaylist(
        JNIEnv *env, jobject thiz, jstring playlistUri, jstring itemUri) { }

JNIEXPORT void JNICALL
Java_com_c1benk_muse_nativecore_NativeBridge_nativeSetLocalFiles(
        JNIEnv *env, jobject thiz, jstring json) { }

/* --- Downloads ----------------------------------------------------------- */

JNIEXPORT void JNICALL
Java_com_c1benk_muse_nativecore_NativeBridge_nativeSetDownloadRoot(
        JNIEnv *env, jobject thiz, jstring path) { }

/*
 * There is no engine to download with, and the queue deserves to hear it as
 * the failure it is rather than parse a sidecar that was never written: the
 * exception lands inside the caller's own runCatching, as the engine's errors
 * always did.
 */
JNIEXPORT jstring JNICALL
Java_com_c1benk_muse_nativecore_NativeBridge_nativeDownloadTrack(
        JNIEnv *env, jobject thiz, jstring trackUri, jint bitrateKbps) {
    jclass cls = (*env)->FindClass(env, "java/lang/IllegalStateException");
    if (cls != NULL) {
        (*env)->ThrowNew(env, cls, "the engine is not part of this build");
    }
    return NULL;
}

JNIEXPORT jstring JNICALL
Java_com_c1benk_muse_nativecore_NativeBridge_nativeDownloadState(
        JNIEnv *env, jobject thiz, jstring trackUri) { return jstr(env, NULL_JSON); }

JNIEXPORT void JNICALL
Java_com_c1benk_muse_nativecore_NativeBridge_nativeRemoveDownload(
        JNIEnv *env, jobject thiz, jstring trackUri) { }

JNIEXPORT void JNICALL
Java_com_c1benk_muse_nativecore_NativeBridge_nativeCancelDownload(
        JNIEnv *env, jobject thiz, jstring trackUri) { }

/* --- The DJ -------------------------------------------------------------- */

JNIEXPORT jstring JNICALL
Java_com_c1benk_muse_nativecore_NativeBridge_nativeDjSession(
        JNIEnv *env, jobject thiz, jstring page, jstring language, jstring appVersion) {
    return jstr(env, EMPTY_OBJECT);
}

JNIEXPORT void JNICALL
Java_com_c1benk_muse_nativecore_NativeBridge_nativeDjSetActive(JNIEnv *env, jobject thiz, jboolean on) { }

JNIEXPORT void JNICALL
Java_com_c1benk_muse_nativecore_NativeBridge_nativeDjPrepare(JNIEnv *env, jobject thiz, jstring urisJson) { }

JNIEXPORT void JNICALL
Java_com_c1benk_muse_nativecore_NativeBridge_nativeDjJumped(JNIEnv *env, jobject thiz, jstring uri) { }

JNIEXPORT jboolean JNICALL
Java_com_c1benk_muse_nativecore_NativeBridge_nativeDjAwaitOpening(
        JNIEnv *env, jobject thiz, jstring uri, jlong timeoutMs) { return JNI_FALSE; }
