package io.github.aniketsinghwork.drakdu.core

/**
 * Adjustable policy controlling structural validation of [PackManifestV2] archives.
 * Defaults are conservative; future bricks can extend allowed kinds, size limits,
 * or pin an expected pack ID without modifying validator internals.
 */
data class PackValidationPolicy(
    val allowedKinds: Set<String> = DEFAULT_ALLOWED_KINDS,
    val maxPackSizeBytes: Long = DEFAULT_MAX_PACK_SIZE_BYTES,
    val expectedPackId: String? = null,
) {
    companion object {
        val DEFAULT_ALLOWED_KINDS: Set<String> = setOf("knowledge", "ocr", "stt", "vision", "llm")
        const val DEFAULT_MAX_PACK_SIZE_BYTES: Long = 25L * 1024L * 1024L * 1024L
        val Default: PackValidationPolicy = PackValidationPolicy()
    }
}

/**
 * Adjustable policy controlling device RAM/storage gating for optional heavy packs.
 */
data class PackCompatibilityPolicy(
    val blockLowRamFlagForKinds: Set<String> = setOf("llm"),
    val extraRamHeadroomMb: Long = 0L,
    val treatZeroStorageAsUnknown: Boolean = true,
) {
    companion object {
        val Default: PackCompatibilityPolicy = PackCompatibilityPolicy()
    }
}

/**
 * Result of validating a [PackManifestV2] before downloading, importing, or loading a pack.
 * All checks fail closed.
 */
sealed interface ManifestV2ValidationResult {
    class Valid(
        val manifest: PackManifestV2,
        val normalizedSha256: String,
        canonicalPayloadBytes: ByteArray,
    ) : ManifestV2ValidationResult {
        private val backingPayload: ByteArray = canonicalPayloadBytes.copyOf()

        /** Returns a defensive copy so callers cannot mutate the verified signing payload. */
        val canonicalPayloadBytes: ByteArray
            get() = backingPayload.copyOf()

        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is Valid) return false
            return manifest == other.manifest &&
                normalizedSha256 == other.normalizedSha256 &&
                backingPayload.contentEquals(other.backingPayload)
        }

        override fun hashCode(): Int {
            var result = manifest.hashCode()
            result = 31 * result + normalizedSha256.hashCode()
            result = 31 * result + backingPayload.contentHashCode()
            return result
        }

        override fun toString(): String =
            "Valid(manifest=$manifest, normalizedSha256=$normalizedSha256, payloadBytes=${backingPayload.size})"
    }

    data class UnsupportedSchema(val schemaVersion: Int) : ManifestV2ValidationResult
    data class UnsafeId(val id: String) : ManifestV2ValidationResult
    data class PackIdMismatch(val expectedId: String, val actualId: String) : ManifestV2ValidationResult
    data class UnsupportedKind(val kind: String) : ManifestV2ValidationResult
    data class InvalidField(val field: String, val reason: String) : ManifestV2ValidationResult
    data class InvalidSha256(val value: String) : ManifestV2ValidationResult
    data class MissingOrInvalidSignature(val reason: String) : ManifestV2ValidationResult
    data object VerifierUnavailable : ManifestV2ValidationResult
    data object SignatureRejected : ManifestV2ValidationResult
}

/**
 * Conservative device compatibility assessment for optional heavy packs (OCR, STT, LLM, vision).
 */
sealed interface PackDeviceCompatibility {
    data object Compatible : PackDeviceCompatibility
    data object UnknownHardware : PackDeviceCompatibility
    data class InvalidRequirement(val reason: String) : PackDeviceCompatibility
    data class InsufficientRam(val requiredMb: Long, val availableMb: Long) : PackDeviceCompatibility
    data class LowRamDeviceBlocked(val kind: String) : PackDeviceCompatibility
    data class InsufficientStorage(val requiredBytes: Long, val availableBytes: Long) : PackDeviceCompatibility
}

/**
 * Pure Kotlin, zero-dependency validator for [PackManifestV2].
 *
 * Additive Phase 2 foundation:
 * - Domain-separated, UTF-8 byte-length-prefixed canonical signing payload (cross-language safe)
 * - Strict path-traversal, Windows reserved-name, SemVer-safe version, BiDi/control-char hygiene
 * - Normalized [PackManifestV2] output with defensive-copied payload bytes and value equality
 * - Fail-closed Ed25519 signature verification hook + swap-attack `expectedPackId` pinning
 * - Adjustable policy objects for future bricks without breaking existing callers
 */
object PackManifestV2Validator {
    const val SUPPORTED_SCHEMA_VERSION = 2
    const val SIGNING_DOMAIN_TAG = "drakdu.pack.manifest.v2\n"

    private const val MAX_TITLE_LEN = 120
    private const val MAX_VERSION_LEN = 32
    private const val MAX_LICENSE_LEN = 64

    val ALLOWED_KINDS: Set<String> = PackValidationPolicy.DEFAULT_ALLOWED_KINDS

    private val SAFE_ID_REGEX = Regex("^[a-zA-Z0-9][a-zA-Z0-9._-]{0,63}$")
    private val SAFE_VERSION_REGEX = Regex("^[a-zA-Z0-9][a-zA-Z0-9._+-]{0,31}$")
    private val SHA256_HEX_REGEX = Regex("^[0-9a-fA-F]{64}$")
    private val ED25519_SIG_HEX_REGEX = Regex("^[0-9a-fA-F]{128}$")

    private val WINDOWS_RESERVED_NAMES: Set<String> = buildSet {
        addAll(listOf("con", "prn", "aux", "nul"))
        for (i in 1..9) {
            add("com$i")
            add("lpt$i")
        }
    }

    /**
     * Produces a deterministic, domain-separated, injection-safe UTF-8 signing payload using
     * **UTF-8 byte lengths** (`keyByteLen:key=valByteLen:val\n`) so signers in Python/Go/Rust/CLI
     * and verifiers on Android, Desktop, and iOS agree byte-for-byte even on non-ASCII titles.
     */
    fun canonicalSigningPayload(manifest: PackManifestV2): ByteArray {
        val normalized = normalizeFields(manifest)
        val fields = listOf(
            "schemaVersion" to normalized.schemaVersion.toString(),
            "id" to normalized.id,
            "kind" to normalized.kind,
            "title" to normalized.title,
            "version" to normalized.version,
            "license" to normalized.license,
            "sha256" to normalized.sha256,
            "sizeBytes" to normalized.sizeBytes.toString(),
            "minRamMb" to normalized.minRamMb.toString(),
        )
        val out = ArrayList<Byte>(256)
        SIGNING_DOMAIN_TAG.encodeToByteArray().forEach(out::add)
        fields.forEach { (k, v) ->
            val kb = k.encodeToByteArray()
            val vb = v.encodeToByteArray()
            "${kb.size}:".encodeToByteArray().forEach(out::add)
            kb.forEach(out::add)
            '='.code.toByte().let(out::add)
            "${vb.size}:".encodeToByteArray().forEach(out::add)
            vb.forEach(out::add)
            '\n'.code.toByte().let(out::add)
        }
        return out.toByteArray()
    }

    /**
     * Validates structural metadata fields (without requiring signature verification yet)
     * and returns a normalized copy inside [ManifestV2ValidationResult.Valid].
     */
    fun validateStructure(
        manifest: PackManifestV2,
        policy: PackValidationPolicy = PackValidationPolicy.Default,
    ): ManifestV2ValidationResult {
        if (manifest.schemaVersion != SUPPORTED_SCHEMA_VERSION) {
            return ManifestV2ValidationResult.UnsupportedSchema(manifest.schemaVersion)
        }
        val normalized = normalizeFields(manifest)
        if (!isSafePackId(normalized.id)) {
            return ManifestV2ValidationResult.UnsafeId(manifest.id)
        }
        if (policy.expectedPackId != null && normalized.id != policy.expectedPackId) {
            return ManifestV2ValidationResult.PackIdMismatch(
                expectedId = policy.expectedPackId,
                actualId = normalized.id,
            )
        }
        val allowedKindsLower = policy.allowedKinds.map { it.trim().lowercase() }.toSet()
        if (normalized.kind !in allowedKindsLower) {
            return ManifestV2ValidationResult.UnsupportedKind(manifest.kind)
        }
        if (normalized.title.isEmpty() || normalized.title.length > MAX_TITLE_LEN || normalized.title.any(::isUnsafeTextChar)) {
            return ManifestV2ValidationResult.InvalidField("title", "Title must be 1..$MAX_TITLE_LEN safe printable chars")
        }
        if (
            normalized.version.isEmpty() ||
            normalized.version.length > MAX_VERSION_LEN ||
            !SAFE_VERSION_REGEX.matches(normalized.version) ||
            normalized.version.contains("..") ||
            normalized.version.endsWith('.')
        ) {
            return ManifestV2ValidationResult.InvalidField("version", "Version must be safe alphanumeric/semver text")
        }
        if (
            normalized.license.isEmpty() ||
            normalized.license.length > MAX_LICENSE_LEN ||
            normalized.license.any(::isUnsafeTextChar)
        ) {
            return ManifestV2ValidationResult.InvalidField("license", "License must be 1..$MAX_LICENSE_LEN safe printable chars")
        }
        if (!SHA256_HEX_REGEX.matches(normalized.sha256)) {
            return ManifestV2ValidationResult.InvalidSha256(manifest.sha256)
        }
        if (normalized.sizeBytes <= 0L) {
            return ManifestV2ValidationResult.InvalidField("sizeBytes", "Pack size must be positive")
        }
        if (policy.maxPackSizeBytes > 0L && normalized.sizeBytes > policy.maxPackSizeBytes) {
            return ManifestV2ValidationResult.InvalidField("sizeBytes", "Pack size exceeds maximum allowed limit")
        }
        if (normalized.minRamMb < 0L) {
            return ManifestV2ValidationResult.InvalidField("minRamMb", "Minimum RAM must be non-negative")
        }
        return ManifestV2ValidationResult.Valid(
            manifest = normalized,
            normalizedSha256 = normalized.sha256,
            canonicalPayloadBytes = canonicalSigningPayload(normalized),
        )
    }

    /**
     * Full fail-closed verification for signed `.pack` v2 manifests.
     * Rejects missing/malformed signatures, absent verifiers, swap mismatches, or invalid Ed25519 signatures.
     */
    fun verifySignedManifest(
        manifest: PackManifestV2,
        verifier: PackSignatureVerifier?,
        policy: PackValidationPolicy = PackValidationPolicy.Default,
    ): ManifestV2ValidationResult {
        val structural = validateStructure(manifest, policy)
        if (structural !is ManifestV2ValidationResult.Valid) return structural

        val sig = structural.manifest.ed25519SignatureHex
        if (!ED25519_SIG_HEX_REGEX.matches(sig)) {
            return ManifestV2ValidationResult.MissingOrInvalidSignature("Expected 128-character hex Ed25519 signature")
        }
        if (verifier == null) {
            return ManifestV2ValidationResult.VerifierUnavailable
        }
        val ok = try {
            verifier.verifyEd25519(structural.canonicalPayloadBytes, sig)
        } catch (_: Exception) {
            false
        }
        return if (ok) structural else ManifestV2ValidationResult.SignatureRejected
    }

    /**
     * Checks whether the current device safely meets a pack's RAM and storage requirements.
     */
    fun checkDeviceCompatibility(
        manifest: PackManifestV2,
        profile: DeviceProfile,
        freeStorageBytes: Long = profile.freeStorageBytes,
        policy: PackCompatibilityPolicy = PackCompatibilityPolicy.Default,
    ): PackDeviceCompatibility {
        if (manifest.sizeBytes <= 0L || manifest.minRamMb < 0L) {
            return PackDeviceCompatibility.InvalidRequirement("Manifest size must be positive and minRamMb non-negative")
        }
        if (freeStorageBytes < 0L || (freeStorageBytes == 0L && policy.treatZeroStorageAsUnknown)) {
            return PackDeviceCompatibility.UnknownHardware
        }
        val requiredBytes = DiskPreflight.requiredBytes(listOf(manifest.sizeBytes))
        if (freeStorageBytes < requiredBytes) {
            return PackDeviceCompatibility.InsufficientStorage(
                requiredBytes = requiredBytes,
                availableBytes = freeStorageBytes,
            )
        }
        val kindLower = manifest.kind.trim().lowercase()
        val blockedKindsLower = policy.blockLowRamFlagForKinds.map { it.trim().lowercase() }.toSet()
        if (profile.isLowRamDevice && kindLower in blockedKindsLower) {
            return PackDeviceCompatibility.LowRamDeviceBlocked(kindLower)
        }
        val headroom = policy.extraRamHeadroomMb.coerceAtLeast(0L)
        val requiredRamMb = if (manifest.minRamMb > 0L) {
            if (Long.MAX_VALUE - manifest.minRamMb < headroom) Long.MAX_VALUE else manifest.minRamMb + headroom
        } else {
            0L
        }
        if (requiredRamMb > 0L) {
            if (profile.totalRamMb <= 0L) {
                return PackDeviceCompatibility.UnknownHardware
            }
            if (profile.totalRamMb < requiredRamMb) {
                return PackDeviceCompatibility.InsufficientRam(
                    requiredMb = requiredRamMb,
                    availableMb = profile.totalRamMb,
                )
            }
        }
        return PackDeviceCompatibility.Compatible
    }

    private fun normalizeFields(manifest: PackManifestV2): PackManifestV2 = manifest.copy(
        id = manifest.id,
        kind = manifest.kind.trim().lowercase(),
        title = manifest.title.trim(),
        version = manifest.version.trim(),
        license = manifest.license.trim(),
        sha256 = manifest.sha256.trim().lowercase(),
        ed25519SignatureHex = manifest.ed25519SignatureHex.trim().lowercase(),
    )

    private fun isSafePackId(id: String): Boolean {
        if (!SAFE_ID_REGEX.matches(id)) return false
        if (id.contains("..") || id.endsWith('.')) return false
        val baseName = id.substringBefore('.').lowercase()
        return baseName !in WINDOWS_RESERVED_NAMES
    }

    private fun isUnsafeTextChar(ch: Char): Boolean {
        val code = ch.code
        return code < 0x20 ||
            code in 0x7F..0x9F ||
            code == 0x061C ||
            code in 0x200B..0x200F ||
            code in 0x202A..0x202E ||
            code in 0x2066..0x2069 ||
            code == 0xFEFF
    }
}
