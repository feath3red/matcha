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
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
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
    Streak(R.string.streak_title), Ghost(R.string.ghost), General(R.string.general), Faq(R.string.faq),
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
    val content = rememberGraphicsLayer()
    val background = MaterialTheme.colorScheme.surface
    BackHandler(screen != Screen.Home) { screen = Screen.Home }
    Surface(Modifier.fillMaxSize(), color = background) {
        Box {
            AnimatedContent(
                screen,
                Modifier.captureTo(content).background(background),
                transitionSpec = { (fadeIn() + slideInVertically { it / 14 }) togetherWith fadeOut() },
                label = "screen",
            ) { shown ->
                val isTab = Tab.entries.any { it.screen == shown }
                Page(shown.title.takeIf { shown != Screen.Home }, onBack = if (isTab) null else ({ screen = Screen.Home })) {
                    when (shown) {
                        Screen.Home -> HomePage(settings) { screen = it }
                        Screen.Feed -> FeedPage(settings)
                        Screen.Look -> LookPage(settings)
                        Screen.Player -> PlayerPage(settings)
                        Screen.Streak -> StreakPage(settings)
                        Screen.Ghost -> GhostPage(settings)
                        Screen.General -> GeneralPage(settings, onLanguageChanged)
                        Screen.Faq -> FaqPage()
                    }
                }
            }
            FluentBar(
                selected = if (Tab.entries.any { it.screen == screen }) screen else Screen.Home,
                behind = content,
                modifier = Modifier.align(Alignment.BottomCenter),
            ) { screen = it }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Page(@StringRes title: Int?, onBack: (() -> Unit)?, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().imePadding()) {
        if (title != null) {
            TopAppBar(
                title = { Text(stringResource(title), Modifier.semantics { heading() }) },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onBack) { Icon(painterResource(R.drawable.ic_back), stringResource(R.string.back)) }
                    }
                },
            )
        }
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            content()
            Spacer(Modifier.navigationBarsPadding().height(BarSpace))
        }
    }
}

@Composable
private fun HomePage(settings: Settings, open: (Screen) -> Unit) {
    val context = LocalContext.current
    Hero()
    Notice(stringResource(R.string.preview_title), stringResource(R.string.preview_text))
    Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        val tile = Modifier.weight(1f).fillMaxHeight()
        val reminder =
            if (settings[Keys.streakReminder]) stringResource(R.string.streak_at, clock(settings[Keys.streakMinute]))
            else stringResource(R.string.streak_off)
        Tile(R.drawable.ic_flame, stringResource(R.string.streak_title), reminder, tile) { open(Screen.Streak) }
        Tile(R.drawable.ic_tune, stringResource(R.string.general), stringResource(R.string.general_sub), tile) { open(Screen.General) }
    }
    SectionTitle(R.string.community)
    ActionCard(R.drawable.ic_send, stringResource(R.string.telegram), "@matchamod") { openLink(context, "https://t.me/matchamod") }
    ActionCard(R.drawable.ic_code, stringResource(R.string.github), "feath3red/matcha") { openLink(context, REPO_URL) }
    ActionCard(R.drawable.ic_help, stringResource(R.string.faq)) { open(Screen.Faq) }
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

// The logo has white parts, so its badge stays dark in both themes.
private val HeroGreen = Color(0xFF2A3A24)

@Composable
private fun Hero() {
    val context = LocalContext.current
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
                else toast(context, context.getString(R.string.up_to_date))
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                toast(context, context.getString(R.string.update_failed))
            } finally {
                checking = false
            }
        }
    }

    Column(
        Modifier.fillMaxWidth().statusBarsPadding().padding(top = 28.dp, bottom = 26.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        MorphingBadge(HeroGreen)
        Spacer(Modifier.height(10.dp))
        Text(
            stringResource(R.string.app_name),
            Modifier.semantics { heading() },
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.Bold,
        )
        Text(
            stringResource(R.string.version_line, BuildConfig.VERSION_NAME),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(16.dp))
        FilledTonalButton(::check, enabled = !checking) {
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
