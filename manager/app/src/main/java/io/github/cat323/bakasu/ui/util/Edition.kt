package io.github.cat323.bakasu.ui.util

import android.os.Build
import io.github.cat323.bakasu.Natives

/**
 * Which edition of the kernel driver is running: the common one (Mochi) or the Samsung one (Hoshi).
 *
 * The kernel reports it through GET_INFO (private bits 16-19, see uapi/supercall.h). That only works when
 * the driver answers; when it does not, [isSamsungDevice] still lets the failure screen show the right advice.
 */
object Edition {
    /** The edition this APK was built as ("mochi", "hoshi" or "kitsune"); see the product flavors in app/build.gradle.kts. */
    val apkEdition: String get() = io.github.cat323.bakasu.BuildConfig.EDITION

    private const val HOSHI = 1 shl 16
    private const val KDP = 1 shl 17
    private const val RKP = 1 shl 18
    private const val DEFEX = 1 shl 19

    /** True when the running kernel is the Samsung (Hoshi) edition. */
    val isHoshiKernel: Boolean
        get() = Natives.getEditionFlags() and HOSHI != 0

    /** Samsung protections the Hoshi driver has switched its compatibility layer on for, e.g. "KDP, RKP, DEFEX". */
    val hoshiLayers: String
        get() {
            val f = Natives.getEditionFlags()
            return listOfNotNull(
                "KDP".takeIf { f and KDP != 0 },
                "RKP".takeIf { f and RKP != 0 },
                "DEFEX".takeIf { f and DEFEX != 0 },
            ).joinToString(", ")
        }

    /** The phone is a Samsung, whatever kernel it runs. Used for advice when the kernel does not answer. */
    val isSamsungDevice: Boolean
        get() = Build.MANUFACTURER.equals("samsung", ignoreCase = true)
}
