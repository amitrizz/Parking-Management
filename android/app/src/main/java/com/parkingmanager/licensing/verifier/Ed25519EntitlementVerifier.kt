package com.parkingmanager.licensing.verifier

import android.os.Build
import com.parkingmanager.licensing.entitlement.EntitlementPayload
import kotlinx.serialization.json.Json
import java.security.KeyFactory
import java.security.Signature
import java.security.spec.X509EncodedKeySpec
import java.util.Base64
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class Ed25519EntitlementVerifier @Inject constructor() {
    private val json = Json { ignoreUnknownKeys = true }

    fun verifyAndDecode(
        payloadBase64: String,
        signatureBase64: String,
        publicKeySpkiBase64: String
    ): EntitlementPayload? {
        return runCatching {
            val payloadBytes = Base64.getDecoder().decode(payloadBase64)
            val signatureBytes = Base64.getDecoder().decode(signatureBase64)
            val keyBytes = Base64.getDecoder().decode(publicKeySpkiBase64)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val keySpec = X509EncodedKeySpec(keyBytes)
                val publicKey = KeyFactory.getInstance("Ed25519").generatePublic(keySpec)
                val sig = Signature.getInstance("Ed25519")
                sig.initVerify(publicKey)
                sig.update(payloadBytes)
                if (!sig.verify(signatureBytes)) return null
            }

            json.decodeFromString<EntitlementPayload>(payloadBytes.toString(Charsets.UTF_8))
        }.getOrNull()
    }
}

