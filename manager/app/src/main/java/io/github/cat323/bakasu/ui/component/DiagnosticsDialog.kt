package io.github.cat323.bakasu.ui.component

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.cat323.bakasu.BuildConfig
import io.github.cat323.bakasu.Natives
import io.github.cat323.bakasu.R
import io.github.cat323.bakasu.ui.util.BootloaderInfo
import io.github.cat323.bakasu.ui.util.Edition
import io.github.cat323.bakasu.ui.util.ManagerSignature

/**
 * Builds a plain-text report explaining why the app cannot talk to the kernel: the device, this
 * app's signing certificate against the one the kernel was built to trust, and a step-by-step
 * trace of the driver link. Meant to be copied and pasted into a bug report.
 */
/**
 * One plain sentence that says what the native trace means and what to do next. The trace itself is
 * kept below for bug reports; this is for the person reading the dialog.
 */
internal fun diagnosticsVerdict(link: String): String = when {
    link.contains("the link works") ->
        "RESULT: OK. The kernel recognises this app as the manager."
    link.contains("NOT FOUND") ->
        "RESULT: the kernel did not hand this app the driver descriptor. Either this kernel has no MochiSU " +
            "driver, or it has one but did not recognise this app. To tell which, connect the phone with adb " +
            "(adb root) and run: dmesg | grep -i KernelSU\n" +
            "  - 'Found manager base.apk ... is_manager: 0'  = the kernel looked at this app and refused it\n" +
            "  - 'Crowning manager'                        = it recognised it (force-stop the app and reopen it)\n" +
            "  - no KernelSU lines at all                  = the driver is not in this kernel\n" +
            "See docs/KERNEL_BUILD.md, section Troubleshooting."
    link.contains("ioctl GET_INFO: ret=-1") ->
        "RESULT: the descriptor exists but the driver rejected the request. The app and the kernel speak " +
            "different protocol versions: use the kernel/module and the app from the same release."
    link.contains("manager=NO") ->
        "RESULT: the kernel answered but does not treat this app as the manager. The app's signature does not " +
            "match the one the kernel was built to trust."
    else -> "RESULT: unknown, see the trace at the end."
}

fun buildDiagnosticsReport(context: Context): String {
    val link = runCatching { Natives.diagnoseKernelLink() }.getOrElse { "native diagnostics failed: $it\n" }
    val sb = StringBuilder()
    sb.appendLine("MochiSU diagnostics")
    sb.appendLine("app: ${context.packageName} ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
    sb.appendLine("device: ${Build.MANUFACTURER} ${Build.MODEL} (${Build.DEVICE})")
    sb.appendLine("android: ${Build.VERSION.RELEASE} (sdk ${Build.VERSION.SDK_INT}), abi ${Build.SUPPORTED_ABIS.firstOrNull()}")
    sb.appendLine("kernel: ${System.getProperty("os.version")}")
    val driver = runCatching { "${Natives.getVersionTag() ?: "not reported"} (${Natives.version})" }.getOrElse { "unavailable" }
    sb.appendLine("driver in the kernel: $driver")
    val kernelEdition = runCatching {
        if (Edition.isHoshiKernel) "hoshi (Samsung layers: ${Edition.hoshiLayers.ifEmpty { "none reported" }})" else "mochi / not reported"
    }.getOrElse { "unavailable" }
    sb.appendLine("edition: app=${Edition.apkEdition}, kernel=$kernelEdition")
    sb.appendLine()
    sb.appendLine(diagnosticsVerdict(link))
    sb.appendLine()

    val size = ManagerSignature.currentCertSize(context)
    val hash = ManagerSignature.currentSha256(context)
    val expected = BuildConfig.EXPECTED_SIGNATURE_SHA256
    sb.appendLine("-- this app's signature --")
    sb.appendLine("certificate size: ${size?.let { "0x" + it.toString(16) } ?: "unavailable"}")
    sb.appendLine("certificate sha256: ${hash ?: "unavailable"}")
    sb.appendLine("pinned in this app build (what MochiSU kernels are built to trust): ${expected.ifBlank { "unavailable" }}")
    sb.appendLine(
        "matches the key MochiSU kernels trust: " + when {
            hash == null || expected.isBlank() -> "unknown"
            hash.equals(expected, ignoreCase = true) -> "YES"
            else -> "NO - this APK is not signed with the MochiSU release key"
        }
    )
    if (size != null && size > 1024) {
        sb.appendLine(
            "note: this certificate is $size bytes. Kernels and modules built before the 8192-byte certificate fix " +
                "refuse certificates over 1024 bytes, so they never recognise this app (it shows as " +
                "\"Not installed\"). Use a kernel or module built from this repository's current release."
        )
    }
    val boot = BootloaderInfo.read()
    sb.appendLine()
    sb.appendLine("-- bootloader / verified boot --")
    sb.appendLine("ro.boot.verifiedbootstate: ${boot.verifiedBootState ?: "unavailable"}")
    sb.appendLine("ro.boot.flash.locked: ${boot.flashLocked ?: "unavailable"}")
    sb.appendLine("ro.secure: ${boot.secure ?: "unavailable"}  ro.debuggable: ${boot.debuggable ?: "unavailable"}  ro.build.type: ${boot.buildType ?: "unavailable"}")
    sb.appendLine(boot.summary())
    sb.appendLine()
    sb.appendLine("-- link with the kernel --")
    sb.append(link)
    sb.appendLine()
    sb.appendLine("note: the line \"pinned in this app build\" is a fact about this APK, not about the running kernel. " +
        "A kernel from another project (or a ROM with its own KernelSU) trusts its own key.")
    return sb.toString()
}

@Composable
fun DiagnosticsDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val report = remember { buildDiagnosticsReport(context) }
    val copiedText = stringResource(R.string.diag_copied)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.diag_title)) },
        text = {
            Text(
                text = report,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                lineHeight = 15.sp,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 4.dp)
            )
        },
        confirmButton = {
            TextButton(onClick = {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("MochiSU diagnostics", report))
                Toast.makeText(context, copiedText, Toast.LENGTH_SHORT).show()
            }) { Text(stringResource(R.string.diag_copy)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.diag_close)) }
        }
    )
}
