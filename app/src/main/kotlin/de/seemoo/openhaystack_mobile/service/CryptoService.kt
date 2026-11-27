package de.seemoo.openhaystack_mobile.service

import android.util.Base64
import de.seemoo.openhaystack_mobile.model.LocationReport
import org.bouncycastle.crypto.engines.AESEngine
import org.bouncycastle.crypto.modes.GCMBlockCipher
import org.bouncycastle.crypto.params.AEADParameters
import org.bouncycastle.crypto.params.KeyParameter
import org.bouncycastle.jce.ECNamedCurveTable
import org.bouncycastle.jce.provider.BouncyCastleProvider
import org.bouncycastle.jce.spec.ECNamedCurveGenParameterSpec
import java.math.BigInteger
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.Security
import java.security.interfaces.ECPrivateKey
import java.security.interfaces.ECPublicKey

data class KeyPairResult(
    val privateKey: ByteArray,     // 28 bytes
    val publicKey: ByteArray,      // 57 bytes (0x04 || X || Y)
    val advertisedKey: ByteArray,  // 28 bytes
    val hashedKeyBase64: String    // base64(sha256(advertisedKey))
) {
    val privateKeyHex: String get() = bytesToHex(privateKey)
    val publicKeyHex: String get() = bytesToHex(publicKey)
    val advertisedKeyHex: String get() = bytesToHex(advertisedKey)

    companion object {
        fun bytesToHex(bytes: ByteArray): String =
            bytes.joinToString("") { "%02x".format(it) }
    }
}

object CryptoService {
    init {
        Security.removeProvider("BC")
        Security.addProvider(BouncyCastleProvider())
    }

    private val ecSpec = ECNamedCurveTable.getParameterSpec("secp224r1")

    /**
     * Generates a new NIST P-224 (secp224r1) key pair for an OpenHaystack beacon
     */
    fun generateKeyPair(): KeyPairResult {
        val keyGen = KeyPairGenerator.getInstance("EC", "BC")
        keyGen.initialize(ECNamedCurveGenParameterSpec("secp224r1"), SecureRandom())
        val pair = keyGen.generateKeyPair()

        val priv = pair.private as ECPrivateKey
        val pub = pair.public as ECPublicKey

        val dBytes = bigIntToBytes(priv.s, 28)

        val xBytes = bigIntToBytes(pub.w.affineX, 28)
        val yBytes = bigIntToBytes(pub.w.affineY, 28)

        val uncompressedPublic = ByteArray(57)
        uncompressedPublic[0] = 0x04
        System.arraycopy(xBytes, 0, uncompressedPublic, 1, 28)
        System.arraycopy(yBytes, 0, uncompressedPublic, 29, 28)

        val advertisedKey = xBytes.copyOf()
        advertisedKey[0] = (advertisedKey[0].toInt() or 0xC0).toByte()

        val shaDigest = MessageDigest.getInstance("SHA-256").digest(advertisedKey)
        val hashedKeyBase64 = Base64.encodeToString(shaDigest, Base64.NO_WRAP)

        return KeyPairResult(
            privateKey = dBytes,
            publicKey = uncompressedPublic,
            advertisedKey = advertisedKey,
            hashedKeyBase64 = hashedKeyBase64
        )
    }

    /**
     * Decrypts an encrypted Apple Find My location payload using ECDH + AES-GCM
     */
    fun decryptReportPayload(
        privateKeyBytes: ByteArray,
        encryptedBlob: ByteArray,
        publishedAt: Long,
        statusCode: Int = 0
    ): LocationReport? {
        return try {
            if (encryptedBlob.size < 57 + 16 + 10) return null

            val ephPointBytes = encryptedBlob.copyOfRange(0, 57)
            val ciphertextWithTag = encryptedBlob.copyOfRange(57, encryptedBlob.size)

            val curve = ecSpec.curve
            val ephPoint = curve.decodePoint(ephPointBytes) ?: return null

            val d = BigInteger(1, privateKeyBytes)
            val sharedSecretPoint = ephPoint.multiply(d).normalize() ?: return null
            val zBytes = bigIntToBytes(sharedSecretPoint.xCoord.toBigInteger(), 28)

            // ANSI X9.63 Key Derivation Function: SHA-256(Z || counter(0x00000001) || ephPublic[1..28])
            val kdfInput = ByteArray(28 + 4 + 28)
            System.arraycopy(zBytes, 0, kdfInput, 0, 28)
            kdfInput[28] = 0x00
            kdfInput[29] = 0x00
            kdfInput[30] = 0x00
            kdfInput[31] = 0x01
            System.arraycopy(ephPointBytes, 1, kdfInput, 32, 28)

            val derivedKeyMaterial = MessageDigest.getInstance("SHA-256").digest(kdfInput)
            val aesKey = derivedKeyMaterial.copyOfRange(0, 16)
            val aesIv = derivedKeyMaterial.copyOfRange(16, 28)

            // AES-GCM Decryption
            val cipher = GCMBlockCipher(AESEngine())
            val params = AEADParameters(KeyParameter(aesKey), 128, aesIv, ByteArray(0))
            cipher.init(false, params)

            val decrypted = ByteArray(cipher.getOutputSize(ciphertextWithTag.size))
            val len1 = cipher.processBytes(ciphertextWithTag, 0, ciphertextWithTag.size, decrypted, 0)
            val len2 = cipher.doFinal(decrypted, len1)
            val plainText = decrypted.copyOf(len1 + len2)

            if (plainText.size < 10) return null

            val buffer = ByteBuffer.wrap(plainText).order(ByteOrder.BIG_ENDIAN)
            val latInt = buffer.getInt(0)
            val lonInt = buffer.getInt(4)
            val accuracy = (plainText[8].toInt() and 0xFF).toDouble()
            val confidence = if (plainText.size > 9) (plainText[9].toInt() and 0xFF) else 100

            val latitude = latInt / 10000000.0
            val longitude = lonInt / 10000000.0

            LocationReport(
                latitude = latitude,
                longitude = longitude,
                accuracy = accuracy,
                confidence = confidence,
                timestamp = publishedAt,
                publishedAt = publishedAt,
                statusCode = statusCode,
                rawPayloadBase64 = Base64.encodeToString(encryptedBlob, Base64.NO_WRAP)
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun bigIntToBytes(number: BigInteger, length: Int): ByteArray {
        var bytes = number.toByteArray()
        if (bytes.size > 1 && bytes[0] == 0.toByte()) {
            bytes = bytes.copyOfRange(1, bytes.size)
        }
        val result = ByteArray(length)
        if (bytes.size < length) {
            System.arraycopy(bytes, 0, result, length - bytes.size, bytes.size)
        } else {
            System.arraycopy(bytes, bytes.size - length, result, 0, length)
        }
        return result
    }

    fun hexToBytes(hex: String): ByteArray {
        val result = ByteArray(hex.length / 2)
        for (i in 0 until hex.length step 2) {
            result[i / 2] = hex.substring(i, i + 2).toInt(16).toByte()
        }
        return result
    }
}
