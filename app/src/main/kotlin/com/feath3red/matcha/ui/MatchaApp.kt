package com.feath3red.matcha.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.feath3red.matcha.*
import com.feath3red.matcha.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class Screen(@StringRes val title: Int) {
    Home(R.string.app_name), Feed(R.string.feed), Look(R.string.look), Player(R.string.player),
    Streak(R.string.streak_title), Region(R.string.region), Ghost(R.string.ghost), General(R.string.general), Faq(R.string.faq),
}

fun toast(context: Context, text: String) = Toast.makeText(context, text, Toast.LENGTH_LONG).show()

private fun openLink(context: Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (_: ActivityNotFoundException) {
        toast(context, context.getString(R.string.no_app))
    }
}

fun clock(minuteOfDay: Int) = "%02d:%02d".format(minuteOfDay / 60, minuteOfDay % 60)

@Composable
fun MatchaApp(settings: Settings, onLanguageChanged: () -> Unit) {
    var screen by rememberSaveable { mutableStateOf(Screen.Home) }
    val homeScroll = rememberScrollState()
    var dismissed by rememberSaveable { mutableStateOf(false) }
    var update by remember { mutableStateOf<Release?>(null) }
    LaunchedEffect(Unit) {
        if (!dismissed) update = withContext(Dispatchers.IO) { LaunchUpdates.check() }
    }
    BackHandler(screen != Screen.Home) { screen = Screen.Home }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        AnimatedContent(
            screen,
            transitionSpec = { (fadeIn() + slideInVertically { it / 14 }) togetherWith fadeOut() },
            label = "screen",
        ) { shown ->
            if (shown == Screen.Home) {
                HomePage(settings, homeScroll, update, { dismissed = true; update = null }) { screen = it }
            } else {
                Page(shown.title, onBack = { screen = Screen.Home }) {
                    when (shown) {
                        Screen.Feed -> FeedPage(settings)
                        Screen.Look -> LookPage(settings)
                        Screen.Player -> PlayerPage(settings)
                        Screen.Streak -> StreakPage(settings)
                        Screen.Region -> RegionPage(settings)
                        Screen.Ghost -> GhostPage(settings)
                        Screen.General -> GeneralPage(settings, onLanguageChanged)
                        Screen.Faq -> FaqPage()
                        Screen.Home -> Unit
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Page(@StringRes title: Int, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().imePadding()) {
        TopAppBar(
            title = { Text(stringResource(title), Modifier.semantics { heading() }) },
            navigationIcon = {
                IconButton(onBack) { Icon(painterResource(R.drawable.ic_back), stringResource(R.string.back)) }
            },
        )
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            content()
            Spacer(Modifier.navigationBarsPadding().height(16.dp))
        }
    }
}

/** A flat matcha header with the settings on a rounded sheet below it. */
@Composable
private fun HomePage(settings: Settings, scroll: ScrollState, update: Release?, dismiss: () -> Unit, open: (Screen) -> Unit) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val supported = patchInfo(context)?.second.orEmpty()
    Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
        Column(Modifier.background(colors.primaryContainer)) {
            Hero()
            update?.let { release ->
                UpdateBanner(release, dismiss) { openLink(context, release.url) }
            }
            // The rounded top edge of the sheet
            Box(
                Modifier.fillMaxWidth().height(28.dp)
                    .background(colors.surface, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.size(width = 48.dp, height = 4.dp).background(colors.outlineVariant, CircleShape))
            }
        }
        Column(
            Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            TileRow {
                Tile(R.drawable.ic_filter, stringResource(R.string.feed), it) { open(Screen.Feed) }
                Tile(R.drawable.ic_palette, stringResource(R.string.look), it) { open(Screen.Look) }
            }
            TileRow {
                val reminder =
                    if (settings[Keys.streakReminder]) stringResource(R.string.streak_at, clock(settings[Keys.streakMinute])) else null
                Tile(R.drawable.ic_play, stringResource(R.string.player), it) { open(Screen.Player) }
                Tile(R.drawable.ic_flame, stringResource(R.string.streak_title), it, reminder) { open(Screen.Streak) }
            }
            MatchaCard {
                ActionRow(
                    R.drawable.ic_region, stringResource(R.string.region), settings[Keys.regionCode].ifEmpty { null },
                ) { open(Screen.Region) }
                ActionRow(
                    R.drawable.ic_ghost, stringResource(R.string.ghost),
                    stringResource(R.string.ghost_count, Keys.ghost.count { settings[it] && it.id in supported }, Keys.ghost.size),
                ) { open(Screen.Ghost) }
                ActionRow(R.drawable.ic_tune, stringResource(R.string.general)) { open(Screen.General) }
            }
            PatchNotice()
            SectionTitle(R.string.community)
            MatchaCard {
                ActionRow(R.drawable.ic_send, stringResource(R.string.telegram)) {
                    openLink(context, "https://t.me/matchamod")
                }
                ActionRow(R.drawable.ic_code, stringResource(R.string.github)) { openLink(context, REPO_URL) }
                ActionRow(R.drawable.ic_help, stringResource(R.string.faq)) { open(Screen.Faq) }
            }
        }
    }
}

@Composable
private fun TileRow(content: @Composable RowScope.(Modifier) -> Unit) {
    Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        content(Modifier.weight(1f).fillMaxHeight())
    }
}

@Composable
fun Notice(title: String?, text: String) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.shapes.extraLarge)
            .padding(16.dp),
    ) {
        val color = MaterialTheme.colorScheme.onPrimaryContainer
        title?.let { Text(it, style = MaterialTheme.typography.titleSmall, color = color) }
        Text(text, style = MaterialTheme.typography.bodyMedium, color = color)
    }
}

@Composable
private fun Hero() {
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    var checking by remember { mutableStateOf(false) }
    var found by remember { mutableStateOf<Release?>(null) }

    fun check() {
        if (checking) return
        checking = true
        scope.launch {
            try {
                val release = withContext(Dispatchers.IO) { fetchLatestRelease() }
                if (release != null && isNewer(release.version, BuildConfig.VERSION_NAME)) found = release
                else toast(context, resources.getString(R.string.up_to_date))
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                toast(context, resources.getString(R.string.update_failed))
            } finally {
                checking = false
            }
        }
    }

    Column(
        Modifier.fillMaxWidth().statusBarsPadding().padding(top = 28.dp, bottom = 26.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        MorphingBadge(Moss) // The logo has white parts, so this stays dark in both themes
        Spacer(Modifier.height(10.dp))
        Text(
            stringResource(R.string.app_name),
            Modifier.semantics { heading() },
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.Bold,
        )
        Text(
            stringResource(R.string.version_line, BuildConfig.VERSION_NAME),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
        Spacer(Modifier.height(16.dp))
        val colors = MaterialTheme.colorScheme
        Button(::check, colors = ButtonDefaults.buttonColors(colors.surface, colors.onSurface)) {
            Icon(painterResource(R.drawable.ic_refresh), null, Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(if (checking) R.string.checking else R.string.check_updates))
        }
    }

    found?.let { release ->
        AlertDialog(
            onDismissRequest = { found = null },
            title = { Text(stringResource(R.string.update_found, release.version)) },
            text = { Text(release.notes, Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState())) },
            confirmButton = {
                TextButton({ found = null; openLink(context, release.url) }) { Text(stringResource(R.string.open_release)) }
            },
            dismissButton = { TextButton({ found = null }) { Text(stringResource(R.string.close)) } },
        )
    }
}

@Composable
internal fun UpdateBanner(release: Release, dismiss: () -> Unit, open: () -> Unit) {
    ElevatedCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Column(Modifier.padding(16.dp)) {
            Text(stringResource(R.string.update_found, release.version), style = MaterialTheme.typography.titleMedium)
            if (release.notes.isNotBlank()) {
                Text(release.notes, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium)
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onClick = open) { Text(stringResource(R.string.open_release)) }
                TextButton(onClick = dismiss) { Text(stringResource(R.string.close)) }
            }
        }
    }
}
