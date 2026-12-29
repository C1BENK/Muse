package com.c1benk.muse.theming

import java.security.KeyFactory
import java.security.Signature
import java.security.spec.X509EncodedKeySpec
import java.util.Base64

/**
 * Verifies published theme manifests.
 *
 * ECDSA P-256 (SHA-256, DER) rather than Ed25519: it is available on every
 * Android version the app supports, and Node's `crypto.sign` produces the same
 * DER signature the Android provider verifies.
 */
object ThemeSignature {

    /** SPKI public key paired with the private key in theme-tools/keys/. */
    private const val PUBLIC_KEY_SPKI_BASE64 =
        "MFkwEwYHKoZIzj0CAQYIKoZIzj0DAQcDQgAEMF8D4PGIkwFrfS5XlFvc49u2vs7yZ77PlzYjGAvbHDc/zNDztryN27o/ep2hMLiiHPyu/BVVQrtE2HyZQcFRnQ=="

    fun verify(payload: String, signatureBase64: String): Boolean = runCatching {
        val key = KeyFactory.getInstance("EC").generatePublic(
            X509EncodedKeySpec(Base64.getDecoder().decode(PUBLIC_KEY_SPKI_BASE64)),
        )
        val verifier = Signature.getInstance("SHA256withECDSA")
        verifier.initVerify(key)
        verifier.update(payload.toByteArray(Charsets.UTF_8))
        verifier.verify(Base64.getDecoder().decode(signatureBase64.trim()))
    }.getOrDefault(false)
}
