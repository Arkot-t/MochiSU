package io.github.cat323.bakasu.ui.screen

import android.content.Context
import android.os.Build
import android.os.PowerManager
import android.system.Os
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.pm.PackageInfoCompat
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.generated.NavGraphs
import com.ramcosta.composedestinations.generated.destinations.InstallScreenDestination
import com.ramcosta.composedestinations.generated.destinations.ModuleScreenDestination
import com.ramcosta.composedestinations.generated.destinations.SettingScreenDestination
import com.ramcosta.composedestinations.generated.destinations.SuperUserScreenDestination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import com.ramcosta.composedestinations.spec.Direction
import io.github.cat323.bakasu.BuildConfig
import io.github.cat323.bakasu.KernelVersion
import io.github.cat323.bakasu.Natives
import io.github.cat323.bakasu.R
import io.github.cat323.bakasu.getKernelType
import io.github.cat323.bakasu.getKernelVersion
import io.github.cat323.bakasu.ui.LocalNavBarEnabled
import io.github.cat323.bakasu.ui.LocalScrollState
import io.github.cat323.bakasu.ui.component.DiagnosticsDialog
import io.github.cat323.bakasu.ui.component.SusfsCard
import io.github.cat323.bakasu.ui.component.anime.pressClickable
import io.github.cat323.bakasu.ui.component.chart.PieSlice
import io.github.cat323.bakasu.ui.component.chart.ModulePieChart
import io.github.cat323.bakasu.ui.component.MorphDigits
import io.github.cat323.bakasu.ui.component.anime.BakaMascot
import io.github.cat323.bakasu.ui.component.anime.HeartBurst
import io.github.cat323.bakasu.ui.component.anime.Staggered
import io.github.cat323.bakasu.ui.component.anime.flowingGradient
import io.github.cat323.bakasu.ui.component.anime.twinkle
import io.github.cat323.bakasu.ui.component.anime.Kaomoji
import io.github.cat323.bakasu.ui.component.anime.MascotMood
import io.github.cat323.bakasu.ui.component.anime.SakuraPetals
import io.github.cat323.bakasu.ui.component.anime.greetingRes
import io.github.cat323.bakasu.ui.component.rememberConfirmDialog
import io.github.cat323.bakasu.ui.rememberScrollConnection
import io.github.cat323.bakasu.ui.theme.ThemeController
import io.github.cat323.bakasu.ui.theme.animeGradient
import io.github.cat323.bakasu.ui.theme.animeGradientColors
import io.github.cat323.bakasu.ui.theme.blend
import io.github.cat323.bakasu.ui.util.*
import io.github.cat323.bakasu.ui.util.module.LatestVersionInfo
import io.github.cat323.bakasu.ui.viewmodel.ModuleViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * The home screen keeps a single, already-loaded [ModuleViewModel] owned by the
 * activity. Upstream created a fresh per-screen instance here that was never
 * fetched, so module update counts and metamodule/Zygisk details were always empty.
 */
@Composable
private fun activityModuleViewModel(): ModuleViewModel {
    val owner = LocalContext.current as? ViewModelStoreOwner
    return if (owner != null) viewModel(viewModelStoreOwner = owner) else viewModel()
}

@OptIn(ExperimentalMaterial3Api::class)
@Destination<RootGraph>(start = true)
@Composable
fun HomeScreen(navigator: DestinationsNavigator) {
    val kernelVersion = remember { getKernelVersion() }
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(rememberTopAppBarState())

    val isManager = Natives.isManager
    val fullFeatured = Natives.isFullFeatured()
    val ksuVersion = if (isManager) Natives.version else null
    val ksuVersionTag = if (isManager) Natives.getVersionTag() else null
    val kernelUAPIVersion = if (isManager) Natives.kernelUAPIVersion else null
    val managerUAPIVersion = Natives.managerUAPIVersion

    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("settings", Context.MODE_PRIVATE) }
    val developerOptionsEnabled = prefs.getBoolean("enable_developer_options", false)
    val checkUpdate = prefs.getBoolean("check_update", true)

    val scrollState = LocalScrollState.current
    val navBarEnabled = LocalNavBarEnabled.current
    val isNavBarHidden = (scrollState?.isScrollingDown?.value ?: false) || (navBarEnabled?.value == false)
    val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
        if (isNavBarHidden) 0.dp else 112.dp

    val bottomBarScrollConnection = if (scrollState != null) {
        rememberScrollConnection(
            isScrollingDown = scrollState.isScrollingDown,
            scrollOffset = scrollState.scrollOffset,
            previousScrollOffset = scrollState.previousScrollOffset,
            threshold = 30f
        )
    } else null

    // Asking libsu whether root was granted can block on first use: do it off the main thread
    val rootGranted by produceState<Boolean?>(initialValue = null, ksuVersion) {
        value = if (ksuVersion == null) null else withContext(Dispatchers.IO) { rootAvailableBlocking() }
    }

    fun navigateTab(direction: Direction) {
        navigator.navigate(direction) {
            popUpTo(NavGraphs.root.startRoute) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        if (ThemeController.petals) {
            SakuraPetals(
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxSize()
            )
        }

        var showDiagnostics by remember { mutableStateOf(false) }
        if (showDiagnostics) {
            DiagnosticsDialog(onDismiss = { showDiagnostics = false })
        }

        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopBar(
                    ksuVersion = ksuVersion,
                    onInstallClick = { navigator.navigate(InstallScreenDestination) },
                    onSettingsClick = { navigateTab(SettingScreenDestination) },
                    navBarEnabled = navBarEnabled?.value ?: true,
                    scrollBehavior = scrollBehavior
                )
            },
            contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .padding(innerPadding)
                    .let { modifier ->
                        if (bottomBarScrollConnection != null) {
                            modifier
                                .nestedScroll(bottomBarScrollConnection)
                                .nestedScroll(scrollBehavior.nestedScrollConnection)
                        } else {
                            modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
                        }
                    }
                    .verticalScroll(rememberScrollState())
                    .padding(top = 8.dp)
                    .padding(bottom = navBarPadding)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                val lkmMode = ksuVersion?.let { Natives.isLkmMode }

                Staggered(0) {
                    HeroStatusCard(
                        kernelVersion = kernelVersion,
                        ksuVersion = ksuVersion,
                        uapiVersion = kernelUAPIVersion,
                        lkmMode = lkmMode,
                        versionTag = ksuVersionTag,
                        flags = remember(ksuVersion) {
                            if (ksuVersion == null) HeroFlags() else HeroFlags(
                                safeMode = Natives.isSafeMode,
                                customLkm = lkmMode == true && !Natives.isLkmBundled,
                                suCompatDisabled = isSuCompatDisabled(),
                                jailbreak = Natives.isLateLoadMode,
                            )
                        },
                        onClickDiagnose = { showDiagnostics = true },
                        onClickInstall = { navigator.navigate(InstallScreenDestination) }
                    )
                }

                if (fullFeatured) {
                    Staggered(1) {
                        StatsRow(
                            onSuperuserClick = { navigateTab(SuperUserScreenDestination) },
                            onModuleClick = { navigateTab(ModuleScreenDestination) }
                        )
                    }
                }

                // SuSFS edition (Kitsune): its own status card
                if (isManager && BuildConfig.EDITION == "kitsune") {
                    Staggered(2) {
                        SusfsCard(onOpenSettings = { navigateTab(SettingScreenDestination) })
                    }
                }

                val currentVersionCode = remember(context) { getManagerVersion(context).second }
                val requiresNewKernel = isManager && kernelUAPIVersion != null && managerUAPIVersion > kernelUAPIVersion
                val requiresNewManager = isManager && kernelUAPIVersion != null && managerUAPIVersion < kernelUAPIVersion

                // Jailbreak mode runs on locked bootloaders, so flashing a boot image would brick the device.
                val canInstallKernelUpdate = lkmMode == true && !Natives.isLateLoadMode

                if (requiresNewKernel) {
                    WarningCard(
                        stringResource(
                            id = if (canInstallKernelUpdate) R.string.require_kernel_version else R.string.require_kernel_version_gki,
                            kernelUAPIVersion!!,
                            managerUAPIVersion
                        ),
                        onClick = if (canInstallKernelUpdate) {
                            { navigator.navigate(InstallScreenDestination) }
                        } else null
                    )
                }

                if (requiresNewManager) {
                    WarningCard(
                        stringResource(
                            id = R.string.require_manager_version,
                            managerUAPIVersion,
                            kernelUAPIVersion!!
                        )
                    )
                }

                val showLkmUpdate = isManager && lkmMode == true && Natives.isLkmBundled &&
                    ksuVersion?.toLong() != currentVersionCode && !requiresNewKernel && !requiresNewManager

                if (showLkmUpdate) {
                    WarningCard(
                        message = stringResource(R.string.home_lkm_update_available),
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        onClick = { navigator.navigate(InstallScreenDestination) }
                    )
                }

                if (ksuVersion != null && rootGranted == false) {
                    WarningCard(
                        stringResource(id = R.string.grant_root_failed),
                        onClick = { restartActivity(context) }
                    )
                }

                if (checkUpdate) {
                    UpdateCard()
                }

                Staggered(2) { InfoCard(autoExpand = developerOptionsEnabled) }
                Staggered(3) { IssueReportCard() }
                Staggered(4) { ContributorsCard() }
                Spacer(Modifier)
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Hero status card with the mascot
// ---------------------------------------------------------------------------

/** Kernel state badges shown on the hero card, read once by the caller. */
@Immutable
internal data class HeroFlags(
    val safeMode: Boolean = false,
    val customLkm: Boolean = false,
    val suCompatDisabled: Boolean = false,
    val jailbreak: Boolean = false,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun HeroStatusCard(
    kernelVersion: KernelVersion,
    ksuVersion: Int?,
    uapiVersion: Int?,
    lkmMode: Boolean?,
    versionTag: String?,
    flags: HeroFlags = HeroFlags(),
    onClickDiagnose: (() -> Unit)? = null,
    onClickInstall: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val working = ksuVersion != null
    val gki = kernelVersion.isGKI()
    val mood = when {
        working -> MascotMood.HAPPY
        gki -> MascotMood.SLEEPY
        else -> MascotMood.SAD
    }
    val gradientColors = animeGradientColors()
    val background: Brush = when {
        working -> Brush.linearGradient(gradientColors)
        gki -> Brush.linearGradient(listOf(scheme.secondaryContainer, scheme.tertiaryContainer))
        else -> Brush.linearGradient(
            listOf(scheme.errorContainer, scheme.errorContainer.blend(scheme.tertiaryContainer, 0.35f))
        )
    }
    val contentColor = when {
        working -> scheme.onPrimary
        gki -> scheme.onSecondaryContainer
        else -> scheme.onErrorContainer
    }

    // Speech bubble and heart burst shown for a moment when the mascot is tapped
    var bubble by remember { mutableStateOf<String?>(null) }
    var hearts by remember { mutableIntStateOf(0) }
    val bakaText = stringResource(R.string.mascot_baka)
    LaunchedEffect(bubble) {
        if (bubble != null) {
            delay(1800)
            bubble = null
        }
    }

    val subtitle = when {
        working && Edition.isHoshiKernel -> Edition.hoshiLayers.let { layers ->
            if (layers.isEmpty()) stringResource(R.string.home_edition_hoshi_plain)
            else stringResource(R.string.home_edition_hoshi, layers)
        }
        working -> stringResource(R.string.home_mascot_working)
        gki -> stringResource(R.string.home_click_to_install)
        Edition.isSamsungDevice -> stringResource(R.string.home_failure_tip_samsung)
        else -> stringResource(R.string.home_failure_tip)
    }
    val idleKaomoji = remember(mood) { Kaomoji.random(mood) }

    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (working) Modifier.flowingGradient(gradientColors) else Modifier.background(background))
                .clickable(enabled = !working) { onClickInstall() }
        ) {
            Text(
                text = "✦ ✧",
                color = contentColor.copy(alpha = 0.7f),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = 14.dp, end = 18.dp)
                    .twinkle()
            )
            Row(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (ThemeController.mascot) {
                    Box(modifier = Modifier.size(100.dp), contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.22f))
                                .border(BorderStroke(2.dp, Color.White.copy(alpha = 0.35f)), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            BakaMascot(
                                mood = mood,
                                accent = if (working) scheme.primary else scheme.tertiary,
                                modifier = Modifier.size(88.dp),
                                onClick = {
                                    hearts++
                                    // Easter egg: poke her ten times in a row and she gets grumpy
                                    bubble = if (hearts % 10 == 0) bakaText else Kaomoji.random(MascotMood.LOVE)
                                }
                            )
                        }
                        // drawn outside the clipped circle so the hearts can fly out
                        HeartBurst(trigger = hearts, modifier = Modifier.matchParentSize())
                    }
                } else {
                    Icon(
                        imageVector = when (mood) {
                            MascotMood.SAD -> Icons.Filled.MoodBad
                            MascotMood.SLEEPY -> Icons.Filled.AutoFixHigh
                            else -> Icons.Filled.Mood
                        },
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(40.dp)
                    )
                }
                Spacer(Modifier.width(16.dp))

                CompositionLocalProvider(LocalContentColor provides contentColor) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = stringResource(greetingRes()),
                            style = MaterialTheme.typography.labelLarge,
                            color = contentColor.copy(alpha = 0.85f)
                        )
                        Text(
                            text = stringResource(
                                when {
                                    working -> R.string.home_working
                                    gki -> R.string.home_not_installed
                                    else -> R.string.home_failure
                                }
                            ),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Black
                        )
                        AnimatedContent(
                            targetState = bubble ?: "$subtitle  $idleKaomoji",
                            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(220)) },
                            label = "mascotBubble"
                        ) { text ->
                            Text(text = text, style = MaterialTheme.typography.bodyMedium)
                        }

                        if (!working && onClickDiagnose != null) {
                            androidx.compose.material3.TextButton(onClick = onClickDiagnose) {
                                Text(stringResource(R.string.diag_button))
                            }
                        }

                        if (working) {
                            val tag = "v${BuildConfig.VERSION_NAME}"
                            Text(
                                text = stringResource(
                                    R.string.home_working_version,
                                    tag,
                                    "${ksuVersion ?: 0}-${uapiVersion ?: 0}"
                                ),
                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                color = contentColor.copy(alpha = 0.85f)
                            )
                            Spacer(Modifier.height(4.dp))
                            val workingMode = when (lkmMode) {
                                true -> "LKM (${kernelVersion.getKernelType()})"
                                false -> "BUILT-IN (${kernelVersion.getKernelType()})"
                                null -> kernelVersion.getKernelType()
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                HeroChip(
                                    text = workingMode,
                                    icon = if (flags.safeMode) Icons.Filled.Security else Icons.Filled.VerifiedUser
                                )
                                if (flags.customLkm) {
                                    HeroChip(text = stringResource(R.string.home_lkm_custom))
                                }
                                if (flags.suCompatDisabled) {
                                    HeroChip(text = stringResource(R.string.sucompat_disabled), icon = Icons.Filled.Warning)
                                }
                                if (flags.jailbreak) {
                                    HeroChip(text = stringResource(R.string.jailbreak_mode), icon = Icons.Filled.Warning)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroChip(text: String, icon: ImageVector? = null) {
    val color = LocalContentColor.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.22f))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
        }
        Text(text = text, style = MaterialTheme.typography.labelMedium, color = color)
    }
}

// ---------------------------------------------------------------------------
// Superuser / module counters
// ---------------------------------------------------------------------------

@Composable
private fun StatsRow(onSuperuserClick: () -> Unit, onModuleClick: () -> Unit) {
    val moduleViewModel = activityModuleViewModel()
    val superuserCount by produceState(initialValue = 0) {
        value = withContext(Dispatchers.IO) { runCatching { getSuperuserCount() }.getOrDefault(0) }
    }
    val moduleCount = moduleViewModel.moduleList.size
    val moduleEnabledCount = remember(moduleViewModel.moduleList) { moduleViewModel.moduleList.count { it.enabled } }
    val moduleUpdateCount = remember(moduleViewModel.moduleList) {
        moduleViewModel.moduleList.count { module ->
            module.enabled && moduleViewModel.checkUpdate(module).first.isNotEmpty()
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        StatCard(
            icon = Icons.Filled.Shield,
            count = superuserCount,
            label = stringResource(
                if (superuserCount == 1) R.string.home_superuser_count_singular else R.string.home_superuser_count_plural
            ),
            container = MaterialTheme.colorScheme.primaryContainer,
            content = MaterialTheme.colorScheme.onPrimaryContainer,
            onClick = onSuperuserClick,
            modifier = Modifier.weight(1f)
        )
        StatCard(
            icon = Icons.Filled.Extension,
            count = moduleCount,
            label = stringResource(
                if (moduleCount == 1) R.string.home_module_count_singular else R.string.home_module_count_plural
            ),
            container = MaterialTheme.colorScheme.tertiaryContainer,
            content = MaterialTheme.colorScheme.onTertiaryContainer,
            badge = if (moduleUpdateCount > 0) "+$moduleUpdateCount" else null,
            // enabled vs disabled modules as a donut around the card icon (adapted from FinaSU, see NOTICE.md)
            pie = listOf(
                PieSlice(moduleEnabledCount, MaterialTheme.colorScheme.onTertiaryContainer),
                PieSlice(moduleCount - moduleEnabledCount, MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.3f)),
            ),
            onClick = onModuleClick,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
internal fun StatCard(
    icon: ImageVector,
    count: Int,
    label: String,
    container: Color,
    content: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badge: String? = null,
    pie: List<PieSlice>? = null,
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = container, contentColor = content),
        modifier = modifier
            .fillMaxHeight()
            .clip(MaterialTheme.shapes.large)
            .pressClickable(onClick)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (pie != null && pie.any { it.value > 0 }) {
                ModulePieChart(
                    slices = pie,
                    modifier = Modifier.size(42.dp),
                    strokeWidth = 4.dp,
                ) {
                    Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(content.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp))
                }
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // digits roll one by one when the count changes (adapted from FinaSU, see NOTICE.md)
                    MorphDigits(
                        value = count.toString(),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black),
                    )
                    if (badge != null) {
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.primary)
                                .padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                }
                // Long labels (e.g. Japanese) shrink to fit one line instead of breaking mid-word
                val labelStyle = MaterialTheme.typography.labelMedium
                BasicText(
                    text = label,
                    style = labelStyle.copy(color = LocalContentColor.current),
                    maxLines = 1,
                    autoSize = TextAutoSize.StepBased(
                        minFontSize = 8.sp,
                        maxFontSize = labelStyle.fontSize,
                        stepSize = 0.5.sp
                    )
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Update card
// ---------------------------------------------------------------------------

@Composable
fun UpdateCard() {
    val context = LocalContext.current
    var preferSpoofed by rememberSaveable { mutableStateOf(false) }

    val newVersion by produceState(initialValue = LatestVersionInfo(), key1 = preferSpoofed) {
        value = withContext(Dispatchers.IO) { checkNewVersionCached(preferSpoofed) }
    }

    val currentVersionCode = remember(context) { getManagerVersion(context).second }
    val uriHandler = LocalUriHandler.current
    val title = stringResource(id = R.string.module_changelog)
    val updateText = stringResource(id = R.string.module_update)

    AnimatedVisibility(
        visible = newVersion.versionCode > currentVersionCode,
        enter = fadeIn() + expandVertically(),
        exit = shrinkVertically() + fadeOut()
    ) {
        val updateDialog = rememberConfirmDialog(onConfirm = { uriHandler.openUri(newVersion.downloadUrl) })
        Card(
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.extraLarge)
                .clickable {
                    if (newVersion.changelog.isEmpty()) {
                        uriHandler.openUri(newVersion.downloadUrl)
                    } else {
                        updateDialog.showConfirm(
                            title = title,
                            content = newVersion.changelog,
                            markdown = true,
                            confirm = updateText
                        )
                    }
                }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(animeGradient())
                    .padding(20.dp)
            ) {
                val onColor = MaterialTheme.colorScheme.onPrimary
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Update, contentDescription = null, tint = onColor)
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = stringResource(
                                id = R.string.new_version_available,
                                newVersion.versionTag,
                                newVersion.versionCode
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            color = onColor
                        )
                        Text(
                            text = stringResource(R.string.update_source, BuildConfig.UPDATE_REPO),
                            style = MaterialTheme.typography.bodySmall,
                            color = onColor.copy(alpha = 0.8f)
                        )
                    }
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = onColor)
                }

                // Only offer the build type switch if the release actually ships a spoofed APK
                if (newVersion.hasSpoofed) {
                    Spacer(Modifier.height(16.dp))
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = !preferSpoofed,
                            onClick = { preferSpoofed = false },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                            icon = { Icon(Icons.Filled.Verified, null, Modifier.size(18.dp)) }
                        ) { Text(stringResource(R.string.main)) }
                        SegmentedButton(
                            selected = preferSpoofed,
                            onClick = { preferSpoofed = true },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                            icon = { Icon(Icons.Filled.VisibilityOff, null, Modifier.size(18.dp)) }
                        ) { Text(stringResource(R.string.spoofed)) }
                    }
                }
            }
        }
    }
}

@Composable
fun RebootDropdownItem(@StringRes id: Int, reason: String = "", onDone: () -> Unit = {}) {
    DropdownMenuItem(text = {
        Text(stringResource(id))
    }, onClick = {
        onDone()
        reboot(reason)
    })
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TopBar(
    ksuVersion: Int?,
    onInstallClick: () -> Unit,
    onSettingsClick: () -> Unit,
    navBarEnabled: Boolean,
    scrollBehavior: TopAppBarScrollBehavior? = null
) {
    TopAppBar(
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painter = painterResource(R.drawable.ic_bakasu),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .size(30.dp)
                )
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Black
                )
            }
        },
        actions = {
            if (!navBarEnabled) {
                IconButton(onClick = onSettingsClick) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = stringResource(id = R.string.settings)
                    )
                }
            }

            if (ksuVersion != null) {
                IconButton(onClick = onInstallClick) {
                    Icon(
                        imageVector = Icons.Filled.Archive,
                        contentDescription = stringResource(id = R.string.install)
                    )
                }

                var showDropdown by remember { mutableStateOf(false) }
                IconButton(onClick = { showDropdown = true }) {
                    Icon(
                        imageVector = Icons.Filled.PowerSettingsNew,
                        contentDescription = stringResource(id = R.string.reboot)
                    )

                    DropdownMenu(expanded = showDropdown, onDismissRequest = { showDropdown = false }) {
                        val dismiss = { showDropdown = false }
                        RebootDropdownItem(id = R.string.reboot, onDone = dismiss)
                        RebootDropdownItem(id = R.string.reboot_userspace, reason = "soft-reboot", onDone = dismiss)

                        val pm = LocalContext.current.getSystemService(Context.POWER_SERVICE) as PowerManager?
                        @Suppress("DEPRECATION")
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && pm?.isRebootingUserspaceSupported == true) {
                            // Distinct label: upstream showed two identical "Soft reboot" entries here
                            RebootDropdownItem(id = R.string.reboot_userspace_android, reason = "userspace", onDone = dismiss)
                        }
                        RebootDropdownItem(id = R.string.reboot_recovery, reason = "recovery", onDone = dismiss)
                        RebootDropdownItem(id = R.string.reboot_bootloader, reason = "bootloader", onDone = dismiss)
                        RebootDropdownItem(id = R.string.reboot_download, reason = "download", onDone = dismiss)
                        RebootDropdownItem(id = R.string.reboot_edl, reason = "edl", onDone = dismiss)
                    }
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Color.Transparent,
            scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.94f)
        ),
        windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
        scrollBehavior = scrollBehavior
    )
}

@Composable
fun WarningCard(
    message: String,
    color: Color = MaterialTheme.colorScheme.errorContainer,
    onClick: (() -> Unit)? = null
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = color,
            contentColor = contentColorFor(color)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(onClick?.let { Modifier.clickable { it() } } ?: Modifier)
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val kaomoji = remember { Kaomoji.random(MascotMood.SAD) }
            Text(
                text = kaomoji,
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(end = 14.dp)
            )
            Text(text = message, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

// ---------------------------------------------------------------------------
// Device / manager information
// ---------------------------------------------------------------------------

private data class HomeInfoSnapshot(
    val managerVersion: Pair<String, Long> = "" to 0L,
    val managerUAPIVersion: Int = 0,
    val managerAppId: Int = 0,
    val hookMode: String? = null,
    val metaModule: String? = null,
    val metaInfo: ModuleViewModel.ModuleInfo? = null,
    val suSFS: String? = null,
    val suSFSVersion: String? = null,
    val suSFSVariant: String? = null,
    val zygiskEnabled: Boolean = false,
    val zygiskInfo: ModuleViewModel.ModuleInfo? = null,
    val unameRelease: String = "",
    val unameMachine: String = "",
    val seccompStatus: String = "Unavailable",
    val selinuxStatusRes: Int = R.string.selinux_status_unknown,
    val signature: ManagerSignature.Status = ManagerSignature.Status.UNAVAILABLE,
    val signatureHash: String? = null,
)

private fun buildHomeInfoSnapshot(
    context: Context,
    ksuVersion: Int?,
    moduleList: List<ModuleViewModel.ModuleInfo>,
): HomeInfoSnapshot {
    val managerVersion = getManagerVersion(context)
    val managerUAPIVersion = Natives.managerUAPIVersion
    val managerAppId = Natives.getManagerAppid()
    val hookMode = if (ksuVersion == null) null else {
        Natives.getHookMode().takeUnless { it.isNullOrBlank() } ?: "Unavailable"
    }
    val metaModule = if (ksuVersion == null) null else getMetaModule()
    val metaInfo = if (metaModule == null) null else moduleList.firstOrNull { it.isMetaModule }
    val suSFS = if (ksuVersion == null) null else getSuSFS()
    val suSFSVersion = if (suSFS == "Supported") getSuSFSVersion() else null
    val suSFSVariant = if (suSFS == "Supported") getSuSFSVariant() else null
    val zygiskEnabled = if (ksuVersion == null) false else Natives.isZygiskEnabled()
    val zygiskInfo = if (!zygiskEnabled) null else moduleList.firstOrNull { it.isZygisk && it.enabled }
    val uname = runCatching { Os.uname() }.getOrNull()
    val statusInt = runCatching { Os.prctl(21, 0, 0, 0, 0) }.getOrDefault(-1)
    val seccompStatus = when (statusInt) {
        -1 -> "Unavailable"
        0 -> "Disabled"
        1 -> "Strict"
        2 -> "Filter"
        else -> "Unknown"
    }

    return HomeInfoSnapshot(
        managerVersion = managerVersion,
        managerUAPIVersion = managerUAPIVersion,
        managerAppId = managerAppId,
        hookMode = hookMode,
        metaModule = metaModule,
        metaInfo = metaInfo,
        suSFS = suSFS,
        suSFSVersion = suSFSVersion,
        suSFSVariant = suSFSVariant,
        zygiskEnabled = zygiskEnabled,
        zygiskInfo = zygiskInfo,
        unameRelease = uname?.release.orEmpty(),
        unameMachine = uname?.machine.orEmpty(),
        seccompStatus = seccompStatus,
        selinuxStatusRes = getSELinuxStatus(),
        signature = ManagerSignature.status(context),
        signatureHash = ManagerSignature.currentSha256(context),
    )
}

@Composable
internal fun InfoCardItem(label: String, content: String, icon: Any? = null) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                val tint = MaterialTheme.colorScheme.onPrimaryContainer
                when (icon) {
                    is ImageVector -> Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
                    is Painter -> Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
                }
            }
            Spacer(Modifier.width(14.dp))
        }
        Column {
            Text(text = label, style = MaterialTheme.typography.titleSmall)
            Text(
                text = content,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}

@Composable
private fun InfoCard(autoExpand: Boolean = false) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("settings", Context.MODE_PRIVATE) }

    val isManager = remember { Natives.isManager }
    val ksuVersion = remember(isManager) { if (isManager) Natives.version else null }

    var expanded by rememberSaveable { mutableStateOf(false) }
    val developerOptionsEnabled = remember(prefs) { prefs.getBoolean("enable_developer_options", false) }

    LaunchedEffect(autoExpand) {
        if (autoExpand) expanded = true
    }

    val moduleViewModel = activityModuleViewModel()
    var homeInfo by remember { mutableStateOf(HomeInfoSnapshot()) }

    LaunchedEffect(ksuVersion, moduleViewModel.moduleList) {
        homeInfo = withContext(Dispatchers.IO) {
            buildHomeInfoSnapshot(context, ksuVersion, moduleViewModel.moduleList)
        }
    }

    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            InfoCardItem(
                label = stringResource(R.string.home_manager_version),
                content = buildString {
                    append("${homeInfo.managerVersion.first} (${homeInfo.managerVersion.second}-${homeInfo.managerUAPIVersion})")
                    if (developerOptionsEnabled) append(" | UID: ${homeInfo.managerAppId}")
                },
                icon = Icons.Filled.AutoAwesomeMotion,
            )

            InfoCardItem(
                label = stringResource(R.string.signature_status),
                content = when (homeInfo.signature) {
                    ManagerSignature.Status.OFFICIAL -> stringResource(R.string.signature_official)
                    ManagerSignature.Status.UNKNOWN -> stringResource(R.string.signature_unknown)
                    ManagerSignature.Status.UNAVAILABLE -> stringResource(R.string.unavailable)
                } + if (developerOptionsEnabled && homeInfo.signatureHash != null) {
                    "\n" + homeInfo.signatureHash
                } else "",
                icon = if (homeInfo.signature == ManagerSignature.Status.OFFICIAL) Icons.Filled.Verified else Icons.Filled.GppMaybe,
            )

            if (ksuVersion != null) {
                InfoCardItem(
                    label = stringResource(R.string.hook_mode),
                    content = homeInfo.hookMode ?: stringResource(R.string.unavailable),
                    icon = Icons.Filled.Phishing,
                )

                val metaInfo = homeInfo.metaInfo
                val metaDetail = if (metaInfo != null) " | ${metaInfo.name} | ${metaInfo.version}" else ""
                InfoCardItem(
                    label = stringResource(R.string.home_metamodule_status),
                    content = when {
                        homeInfo.metaModule == "Installed" && metaInfo != null && !metaInfo.enabled ->
                            stringResource(R.string.disabled) + metaDetail
                        homeInfo.metaModule == "Installed" ->
                            stringResource(R.string.installed) + metaDetail
                        else ->
                            stringResource(R.string.home_not_installed)
                    },
                    icon = Icons.Filled.SettingsSuggest
                )

                if (homeInfo.suSFS == "Supported") {
                    InfoCardItem(
                        label = stringResource(R.string.home_susfs_version),
                        content = "${stringResource(R.string.supported)} | ${homeInfo.suSFSVersion ?: stringResource(R.string.unavailable)} (${homeInfo.suSFSVariant ?: stringResource(R.string.unavailable)})",
                        icon = painterResource(R.drawable.ic_sus),
                    )
                }

                if (homeInfo.zygiskEnabled) {
                    val zygiskInfo = homeInfo.zygiskInfo
                    val zygiskDetail = if (zygiskInfo != null) " | ${zygiskInfo.name} | ${zygiskInfo.version}" else ""
                    InfoCardItem(
                        label = stringResource(R.string.zygisk_status),
                        content = stringResource(R.string.enabled) + zygiskDetail,
                        icon = Icons.Filled.Vaccines
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    InfoCardItem(
                        label = stringResource(R.string.home_kernel),
                        content = "${homeInfo.unameRelease} (${homeInfo.unameMachine})",
                        icon = painterResource(R.drawable.ic_linux),
                    )
                    InfoCardItem(
                        label = stringResource(R.string.home_android),
                        content = "${Build.VERSION.RELEASE} (${Build.VERSION.SDK_INT})",
                        icon = Icons.Filled.Android,
                    )
                    InfoCardItem(
                        label = stringResource(R.string.home_abi),
                        content = Build.SUPPORTED_ABIS.joinToString(", "),
                        icon = Icons.Filled.Memory,
                    )
                    InfoCardItem(
                        label = stringResource(R.string.home_selinux_status),
                        content = stringResource(homeInfo.selinuxStatusRes),
                        icon = Icons.Filled.Security,
                    )
                    InfoCardItem(
                        label = stringResource(R.string.home_seccomp_status),
                        content = homeInfo.seccompStatus,
                        icon = Icons.Filled.LocalPolice
                    )
                }
            }

            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                val rotationAngle by animateFloatAsState(
                    targetValue = if (expanded) 180f else 0f,
                    animationSpec = tween(durationMillis = 200, easing = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)),
                    label = "infoExpand"
                )
                FilledTonalIconButton(
                    onClick = { expanded = !expanded },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = null,
                        modifier = Modifier.graphicsLayer { rotationZ = rotationAngle }
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Credits and support
// ---------------------------------------------------------------------------

data class Contributor(
    val login: String,
    val name: String? = null,
    val githubUrl: String,
    val role: String,
    val donationUrl: String? = null,
)

@Composable
fun ContributorsCard() {
    val uriHandler = LocalUriHandler.current

    val bakasuTeam = listOf(
        Contributor(
            login = "Arkot-t",
            githubUrl = "https://github.com/Arkot-t/MochiSU",
            role = stringResource(R.string.contributor_bakasu_maintainer),
        ),
    )

    // MochiSU is built on top of KernelSU-Next: keep crediting its authors
    val upstream = listOf(
        Contributor(
            login = "rifsxd",
            name = "Rifat Azad",
            githubUrl = "https://github.com/rifsxd",
            role = stringResource(R.string.contributor_lead_developer),
            donationUrl = "https://github.com/KernelSU-Next/KernelSU-Next/tree/dev?tab=readme-ov-file#-donations"
        ),
        Contributor(
            login = "tiann",
            name = "Weishu",
            githubUrl = "https://github.com/tiann",
            role = stringResource(R.string.contributor_kernel_author),
            donationUrl = "https://www.patreon.com/weishu"
        ),
        Contributor(
            login = "fatalcoder524",
            githubUrl = "https://github.com/fatalcoder524",
            role = stringResource(R.string.contributor_frontend_maintainer),
            donationUrl = "https://github.com/sponsors/fatalcoder524"
        ),
        Contributor(
            login = "pershoot",
            githubUrl = "https://github.com/pershoot",
            role = stringResource(R.string.contributor_backend_maintainer),
            donationUrl = "https://github.com/sponsors/pershoot"
        ),
        Contributor(
            login = "maxsteeel",
            name = "Max",
            githubUrl = "https://github.com/maxsteeel",
            role = stringResource(R.string.contributor_legacy_maintainer),
            donationUrl = "https://github.com/sponsors/maxsteeel"
        )
    )

    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.contributors) + "  ฅ^•ﻌ•^ฅ",
                style = MaterialTheme.typography.titleMedium
            )
            bakasuTeam.forEach { contributor ->
                ContributorRow(contributor, onProfileClick = { uriHandler.openUri(contributor.githubUrl) }, onDonateClick = null)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            Text(
                text = stringResource(R.string.about_based_on, "KernelSU Next"),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            upstream.forEach { contributor ->
                ContributorRow(
                    contributor = contributor,
                    onProfileClick = { uriHandler.openUri(contributor.githubUrl) },
                    onDonateClick = contributor.donationUrl?.let { url -> { uriHandler.openUri(url) } }
                )
            }
        }
    }
}

@Composable
private fun ContributorRow(
    contributor: Contributor,
    onProfileClick: () -> Unit,
    onDonateClick: (() -> Unit)?
) {
    var imageLoadFailed by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .clickable { onProfileClick() }
                .padding(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .border(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (!imageLoadFailed) {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data("https://avatars.githubusercontent.com/${contributor.login}?s=80")
                            .crossfade(true)
                            .build(),
                        contentDescription = contributor.login,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                        onError = { imageLoadFailed = true }
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.secondaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Person,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            Column {
                Text(
                    text = contributor.name?.takeIf { it.isNotBlank() }
                        ?.let { "${contributor.login} ($it)" }
                        ?: contributor.login,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = contributor.role,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (onDonateClick != null) {
            OutlinedButton(
                onClick = onDonateClick,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                modifier = Modifier.height(30.dp),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
            ) {
                Icon(
                    imageVector = Icons.Filled.Favorite,
                    contentDescription = null,
                    modifier = Modifier.size(13.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = stringResource(R.string.support),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
fun IssueReportCard() {
    val uriHandler = LocalUriHandler.current
    val githubIssueUrl = stringResource(R.string.issue_report_github_link)

    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.issue_report_title) + "  (・・ )?",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.issue_report_body),
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = stringResource(R.string.issue_report_body_2),
                    style = MaterialTheme.typography.bodySmall
                )
            }
            FilledTonalIconButton(onClick = { uriHandler.openUri(githubIssueUrl) }) {
                Icon(
                    painter = painterResource(R.drawable.ic_github),
                    contentDescription = stringResource(R.string.issue_report_github),
                )
            }
        }
    }
}

fun getManagerVersion(context: Context): Pair<String, Long> {
    val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)!!
    val versionCode = PackageInfoCompat.getLongVersionCode(packageInfo)
    return Pair(packageInfo.versionName.orEmpty(), versionCode)
}

@Preview
@Composable
private fun HeroStatusCardPreview() {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        HeroStatusCard(KernelVersion(5, 10, 101), 30051, 1, true, "v1.0.0", HeroFlags(customLkm = true)) {}
        HeroStatusCard(KernelVersion(5, 10, 101), null, null, null, null) {}
        HeroStatusCard(KernelVersion(4, 14, 101), null, null, null, null) {}
    }
}

@Preview
@Composable
private fun WarningCardPreview() {
    Column {
        WarningCard(message = "Warning message")
        WarningCard(
            message = "Warning message",
            MaterialTheme.colorScheme.outlineVariant,
            onClick = {})
    }
}
