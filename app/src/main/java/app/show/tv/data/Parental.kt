package app.show.tv.data

import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * 2.0.0 channel management and parental lock.
 *
 *  - Hidden channels: the viewer hides a channel from every row and search. Stored by [Channel.identity], so a
 *    hidden channel stays hidden when iptv-org rotates its link.
 *  - Locked categories: with a PIN set and the lock on, channels in these categories disappear, and Settings
 *    asks for the PIN. Unlocking lasts until the app is closed or locked again.
 *  - The PIN is stored only as a salted PBKDF2 hash; five wrong tries lock entry for 30 s.
 */
data class ParentalState(
    val hiddenIds: Set<String> = emptySet(),
    val lockedCategories: Set<String> = emptySet(),
    val hasPin: Boolean = false,
    val unlocked: Boolean = false,
) {
    val locked: Boolean get() = hasPin && !unlocked
    /** True when [ch] should not be shown right now. */
    fun hides(ch: Channel): Boolean =
        ch.identity in hiddenIds || (locked && ch.categories.any { it in lockedCategories })
}

class ParentalStore(private val prefs: SharedPreferences, private val clock: () -> Long = System::currentTimeMillis) {
    private var unlocked = false
    private var failures = 0
    private var blockedUntil = 0L
    private val _state = MutableStateFlow(read())
    val state: StateFlow<ParentalState> = _state.asStateFlow()

    fun hide(ch: Channel) = setHidden(_state.value.hiddenIds + ch.identity)
    fun unhide(identity: String) = setHidden(_state.value.hiddenIds - identity)
    fun unhideAll() = setHidden(emptySet())
    private fun setHidden(ids: Set<String>) { prefs.edit().putStringSet(K_HIDDEN, ids.take(MAX_HIDDEN).toSet()).apply(); publish() }

    fun toggleCategory(category: String) {
        val cur = _state.value.lockedCategories
        prefs.edit().putStringSet(K_CATS, if (category in cur) cur - category else cur + category).apply(); publish()
    }

    sealed interface PinResult {
        data object Ok : PinResult
        data class Error(val reason: String) : PinResult
    }

    /** Sets or changes the PIN (4–8 digits). Changing an existing PIN needs the session unlocked. */
    fun setPin(pin: String): PinResult {
        if (!PIN_SHAPE.matches(pin)) return PinResult.Error("Use 4 to 8 digits.")
        if (_state.value.hasPin && !unlocked) return PinResult.Error("Unlock first.")
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        prefs.edit().putString(K_SALT, salt.hex()).putString(K_HASH, hash(pin, salt).hex()).apply()
        unlocked = true; publish(); return PinResult.Ok // the person who just chose it stays in until they lock
    }

    fun unlock(pin: String): PinResult {
        val now = clock()
        if (now < blockedUntil) return PinResult.Error("Too many tries. Wait ${(blockedUntil - now + 999) / 1000} s.")
        val salt = prefs.getString(K_SALT, null)?.unhex() ?: return PinResult.Ok.also { unlocked = true; publish() }
        val want = prefs.getString(K_HASH, null)?.unhex() ?: return PinResult.Error("No PIN set.")
        if (MessageDigest.isEqual(hash(pin, salt), want)) { failures = 0; unlocked = true; publish(); return PinResult.Ok }
        failures++
        if (failures >= MAX_TRIES) { failures = 0; blockedUntil = now + BLOCK_MS }
        return PinResult.Error("Wrong PIN.")
    }

    fun lock() { unlocked = false; publish() }

    /** Removes the PIN and the category lock (session must be unlocked). Hidden channels stay hidden. */
    fun removePin(): Boolean {
        if (!unlocked) return false
        prefs.edit().remove(K_SALT).remove(K_HASH).apply(); publish(); return true
    }

    private fun publish() { _state.value = read() }

    private fun read() = ParentalState(
        hiddenIds = prefs.getStringSet(K_HIDDEN, null)?.toSet().orEmpty(),
        lockedCategories = prefs.getStringSet(K_CATS, null)?.toSet().orEmpty(),
        hasPin = prefs.contains(K_HASH),
        unlocked = unlocked,
    )

    private fun hash(pin: String, salt: ByteArray): ByteArray =
        SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1").generateSecret(PBEKeySpec(pin.toCharArray(), salt, ITERATIONS, 256)).encoded

    private fun ByteArray.hex() = joinToString("") { "%02x".format(it) }
    private fun String.unhex(): ByteArray? = runCatching { chunked(2).map { it.toInt(16).toByte() }.toByteArray() }.getOrNull()

    companion object {
        private const val K_HIDDEN = "hidden_ids"; private const val K_CATS = "locked_categories"
        private const val K_SALT = "pin_salt"; private const val K_HASH = "pin_hash"
        private val PIN_SHAPE = Regex("\\d{4,8}")
        const val ITERATIONS = 20_000
        const val MAX_TRIES = 5
        const val BLOCK_MS = 30_000L
        const val MAX_HIDDEN = 2_000
        /** Keys a backup must never carry. */
        val SECRET_KEYS = setOf(K_SALT, K_HASH)
    }
}
