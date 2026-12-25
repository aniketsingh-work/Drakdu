package io.github.aniketsinghwork.drakdu.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class PackManifestV2ValidatorTest {

    private val validSha = "a".repeat(64)
    private val validSig = "b".repeat(128)

    private fun sampleManifest(
        schemaVersion: Int = 2,
        id: String = "ocr-eng",
        kind: String = "ocr",
        title: String = "English OCR Pack",
        version: String = "1.0.0",
        license: String = "Apache-2.0",
        sha256: String = validSha,
        sizeBytes: Long = 50L * 1024L * 1024L,
        minRamMb: Long = 2048L,
        sig: String = validSig,
    ) = PackManifestV2(
        schemaVersion = schemaVersion,
        id = id,
        kind = kind,
        title = title,
        version = version,
        license = license,
        sha256 = sha256,
        sizeBytes = sizeBytes,
        minRamMb = minRamMb,
        ed25519SignatureHex = sig,
    )

    @Test
    fun canonicalPayloadIsDomainSeparatedUtf8ByteLengthPrefixedAndCollisionFree() {
        val m1 = sampleManifest(title = "A|B", version = "1.0")
        val m2 = sampleManifest(title = "A", version = "B|1.0")
        val mUpper = sampleManifest(title = " A|B ", version = " 1.0 ", sha256 = validSha.uppercase(), kind = " OCR ")
        val mUtf8 = sampleManifest(title = "Café")

        val p1 = PackManifestV2Validator.canonicalSigningPayload(m1).decodeToString()
        val p2 = PackManifestV2Validator.canonicalSigningPayload(m2).decodeToString()
        val pUpper = PackManifestV2Validator.canonicalSigningPayload(mUpper).decodeToString()
        val pUtf8 = PackManifestV2Validator.canonicalSigningPayload(mUtf8).decodeToString()

        assertTrue(p1.startsWith(PackManifestV2Validator.SIGNING_DOMAIN_TAG))
        assertNotEquals(p1, p2)
        assertEquals(p1, pUpper)
        // "Café" is 4 UTF-16 chars but 5 UTF-8 bytes — must encode byte length 5.
        assertTrue(pUtf8.contains("5:title=5:Café\n"), "Expected UTF-8 byte length 5 in payload: $pUtf8")
    }

    @Test
    fun rejectsBadSchemaUnsafeIdsBidiCharsBadVersionAndOversizePacks() {
        assertIs<ManifestV2ValidationResult.UnsupportedSchema>(
            PackManifestV2Validator.validateStructure(sampleManifest(schemaVersion = 1)),
        )
        listOf("../evil", "foo..bar", "trailing.", "CON", "nul.pack", "com1", "lpt9.json", " id ").forEach { badId ->
            assertIs<ManifestV2ValidationResult.UnsafeId>(
                PackManifestV2Validator.validateStructure(sampleManifest(id = badId)),
                "Expected UnsafeId for '$badId'",
            )
        }
        assertIs<ManifestV2ValidationResult.UnsupportedKind>(
            PackManifestV2Validator.validateStructure(sampleManifest(kind = "executable")),
        )
        assertIs<ManifestV2ValidationResult.InvalidSha256>(
            PackManifestV2Validator.validateStructure(sampleManifest(sha256 = "not-a-hash")),
        )
        listOf("Bad\nTitle", "Spoof\u202Etxt", "Zero\u200BWidth", "C1\u0085Ctrl", "Bom\uFEFF").forEach { badTitle ->
            assertIs<ManifestV2ValidationResult.InvalidField>(
                PackManifestV2Validator.validateStructure(sampleManifest(title = badTitle)),
                "Expected InvalidField for title",
            )
        }
        assertIs<ManifestV2ValidationResult.InvalidField>(
            PackManifestV2Validator.validateStructure(sampleManifest(license = "Apache\u2066-2.0")),
        )
        listOf("../1.0", "1.0..2", "1.0.", "1.0 beta").forEach { badVer ->
            assertIs<ManifestV2ValidationResult.InvalidField>(
                PackManifestV2Validator.validateStructure(sampleManifest(version = badVer)),
                "Expected InvalidField for version '$badVer'",
            )
        }
        assertIs<ManifestV2ValidationResult.InvalidField>(
            PackManifestV2Validator.validateStructure(sampleManifest(sizeBytes = 0L)),
        )
        assertIs<ManifestV2ValidationResult.InvalidField>(
            PackManifestV2Validator.validateStructure(
                sampleManifest(sizeBytes = 200L),
                PackValidationPolicy(maxPackSizeBytes = 100L),
            ),
        )
    }

    @Test
    fun validResultNormalizesFieldsUsesValueEqualityAndDefensivelyCopiesPayload() {
        val raw = sampleManifest(
            kind = " OCR ",
            title = "  English OCR  ",
            version = " 1.2.3 ",
            license = " Apache-2.0 ",
            sha256 = validSha.uppercase(),
            sig = validSig.uppercase(),
        )
        val r1 = assertIs<ManifestV2ValidationResult.Valid>(PackManifestV2Validator.validateStructure(raw))
        val r2 = assertIs<ManifestV2ValidationResult.Valid>(PackManifestV2Validator.validateStructure(raw))

        assertEquals("ocr", r1.manifest.kind)
        assertEquals("English OCR", r1.manifest.title)
        assertEquals("1.2.3", r1.manifest.version)
        assertEquals("Apache-2.0", r1.manifest.license)
        assertEquals(validSha, r1.manifest.sha256)
        assertEquals(validSig, r1.manifest.ed25519SignatureHex)
        assertEquals(r1, r2)
        assertEquals(r1.hashCode(), r2.hashCode())

        val copy = r1.canonicalPayloadBytes
        copy[0] = (copy[0].toInt() xor 0xFF).toByte()
        assertEquals(r2, r1)
    }

    @Test
    fun verifySignedManifestFailsClosedAndBlocksSwapAttacks() {
        val noSig = sampleManifest(sig = "")
        assertIs<ManifestV2ValidationResult.MissingOrInvalidSignature>(
            PackManifestV2Validator.verifySignedManifest(noSig, object : PackSignatureVerifier {
                override fun verifyEd25519(manifestBytes: ByteArray, signatureHex: String): Boolean = true
            }),
        )

        val good = sampleManifest()
        assertIs<ManifestV2ValidationResult.PackIdMismatch>(
            PackManifestV2Validator.verifySignedManifest(
                good,
                object : PackSignatureVerifier {
                    override fun verifyEd25519(manifestBytes: ByteArray, signatureHex: String): Boolean = true
                },
                PackValidationPolicy(expectedPackId = "ocr-hin"),
            ),
        )
        assertIs<ManifestV2ValidationResult.VerifierUnavailable>(
            PackManifestV2Validator.verifySignedManifest(good, verifier = null),
        )
        assertIs<ManifestV2ValidationResult.SignatureRejected>(
            PackManifestV2Validator.verifySignedManifest(good, object : PackSignatureVerifier {
                override fun verifyEd25519(manifestBytes: ByteArray, signatureHex: String): Boolean = false
            }),
        )
        assertIs<ManifestV2ValidationResult.SignatureRejected>(
            PackManifestV2Validator.verifySignedManifest(good, object : PackSignatureVerifier {
                override fun verifyEd25519(manifestBytes: ByteArray, signatureHex: String): Boolean {
                    throw IllegalStateException("crypto failure")
                }
            }),
        )

        var sawLowercaseSig = false
        val accept = PackManifestV2Validator.verifySignedManifest(
            sampleManifest(sig = validSig.uppercase()),
            object : PackSignatureVerifier {
                override fun verifyEd25519(manifestBytes: ByteArray, signatureHex: String): Boolean {
                    sawLowercaseSig = signatureHex == validSig
                    return sawLowercaseSig
                }
            },
            PackValidationPolicy(expectedPackId = "ocr-eng"),
        )
        assertIs<ManifestV2ValidationResult.Valid>(accept)
        assertTrue(sawLowercaseSig)
    }

    @Test
    fun deviceCompatibilityGatesRamLowRamFlagStorageAndPolicy() {
        val llm = sampleManifest(
            id = "llm-4b",
            kind = "llm",
            sizeBytes = 2L * 1024L * 1024L * 1024L,
            minRamMb = 6144L,
        )
        val litePhone = DeviceProfile(
            totalRamMb = 8192L,
            isLowRamDevice = true,
            cpuCores = 4,
            is64Bit = true,
            freeStorageBytes = 10L * 1024L * 1024L * 1024L,
            platformLabel = "Android",
        )
        assertIs<PackDeviceCompatibility.LowRamDeviceBlocked>(
            PackManifestV2Validator.checkDeviceCompatibility(llm, litePhone),
        )
        assertIs<PackDeviceCompatibility.InsufficientRam>(
            PackManifestV2Validator.checkDeviceCompatibility(
                llm,
                litePhone.copy(totalRamMb = 3072L, isLowRamDevice = false),
            ),
        )
        assertIs<PackDeviceCompatibility.InsufficientRam>(
            PackManifestV2Validator.checkDeviceCompatibility(
                llm,
                litePhone.copy(totalRamMb = 6500L, isLowRamDevice = false),
                policy = PackCompatibilityPolicy(extraRamHeadroomMb = 1024L),
            ),
        )
        assertIs<PackDeviceCompatibility.InsufficientStorage>(
            PackManifestV2Validator.checkDeviceCompatibility(
                llm,
                litePhone.copy(isLowRamDevice = false, freeStorageBytes = 500L * 1024L * 1024L),
            ),
        )
        assertIs<PackDeviceCompatibility.UnknownHardware>(
            PackManifestV2Validator.checkDeviceCompatibility(
                llm,
                litePhone.copy(isLowRamDevice = false, freeStorageBytes = 0L),
            ),
        )
        assertIs<PackDeviceCompatibility.InsufficientStorage>(
            PackManifestV2Validator.checkDeviceCompatibility(
                llm,
                litePhone.copy(isLowRamDevice = false, freeStorageBytes = 0L),
                policy = PackCompatibilityPolicy(treatZeroStorageAsUnknown = false),
            ),
        )
        assertIs<PackDeviceCompatibility.InvalidRequirement>(
            PackManifestV2Validator.checkDeviceCompatibility(
                llm.copy(sizeBytes = 0L),
                litePhone.copy(isLowRamDevice = false),
            ),
        )

        val proPhone = litePhone.copy(
            totalRamMb = 8192L,
            isLowRamDevice = false,
            cpuCores = 8,
            freeStorageBytes = 12L * 1024L * 1024L * 1024L,
        )
        val result = PackManifestV2Validator.checkDeviceCompatibility(llm, proPhone)
        assertEquals(PackDeviceCompatibility.Compatible, result)
        assertFalse(result is PackDeviceCompatibility.InsufficientRam)
    }
}
