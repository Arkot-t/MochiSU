package io.github.cat323.bakasu.ui.util

/**
 * Reads a handful of read-only system properties that explain, before anything is flashed,
 * whether this device can realistically run a custom kernel at all: an unlocked bootloader is a
 * requirement for every install method MochiSU offers, not an optional extra.
 */
object BootloaderInfo {
    data class Snapshot(
        val verifiedBootState: String?,
        val flashLocked: String?,
        val secure: String?,
        val debuggable: String?,
        val buildType: String?,
    ) {
        /** Best-effort summary for the diagnostics report. Never a hard guarantee either way. */
        fun summary(): String {
            val lockedIndicators = listOfNotNull(
                flashLocked?.let { it == "1" },
                verifiedBootState?.let { it.equals("green", ignoreCase = true) },
            )
            val looksSecureRetail = secure == "1" && debuggable != "1" &&
                (buildType == null || buildType == "user")
            val looksUnlocked = flashLocked == "0" ||
                verifiedBootState?.lowercase() in setOf("orange", "red")

            return when {
                lockedIndicators.any { it } && looksSecureRetail ->
                    "This looks like a LOCKED, secure retail build. A custom kernel will very " +
                        "likely be refused at boot (reboot loop) or not take effect at all. " +
                        "MochiSU, like the kernel it is built from, only supports phones " +
                        "with an UNLOCKED bootloader - this is not something the app or the " +
                        "kernel build can work around."
                looksUnlocked ->
                    "Looks unlocked or in a permissive (non-secure) build. A custom kernel can " +
                        "still fail to boot for other reasons, but the bootloader itself should " +
                        "accept one."
                debuggable == "1" || secure == "0" ->
                    "This is a non-secure/debuggable build (ro.secure=$secure, " +
                        "ro.debuggable=$debuggable). Some unbranded devices ship like this: a " +
                        "custom kernel may load, but Android's own safety checks can still keep " +
                        "the system read-only to avoid a bad flash. That is the device protecting " +
                        "itself, not a MochiSU setting."
                else -> "Could not determine the lock state from these properties alone."
            }
        }
    }

    private fun prop(name: String): String? = runCatching {
        val p = ProcessBuilder("getprop", name).redirectErrorStream(true).start()
        val out = p.inputStream.bufferedReader().readText().trim()
        p.waitFor()
        out.ifBlank { null }
    }.getOrNull()

    fun read(): Snapshot = Snapshot(
        verifiedBootState = prop("ro.boot.verifiedbootstate"),
        flashLocked = prop("ro.boot.flash.locked"),
        secure = prop("ro.secure"),
        debuggable = prop("ro.debuggable"),
        buildType = prop("ro.build.type"),
    )
}
