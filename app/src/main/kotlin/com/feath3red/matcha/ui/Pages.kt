package com.feath3red.matcha.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.feath3red.matcha.*
import com.feath3red.matcha.R
import java.io.IOException
import java.util.Locale

@Composable
private fun labels(vararg ids: Int) = ids.map { stringResource(it) }

@Composable
fun FeedPage(settings: Settings) {
    Notice(null, stringResource(R.string.feed_status))
    Section(R.string.hide_section) {
        FlagRow(settings, Keys.hideAds, R.string.hide_ads)
        FlagRow(settings, Keys.hideLive, R.string.hide_live)
        FlagRow(settings, Keys.hidePhotos, R.string.hide_photos)
        FlagRow(settings, Keys.hideStories, R.string.hide_stories)
    }
    Section(R.string.limits_section) {
        NumberRow(settings, Keys.maxAgeDays, R.string.age_limit)
        NumberRow(settings, Keys.minLikes, R.string.min_likes)
        NumberRow(settings, Keys.minViews, R.string.min_views)
        NumberRow(settings, Keys.minSeconds, R.string.min_seconds)
        NumberRow(settings, Keys.maxSeconds, R.string.max_seconds)
    }
    Section(R.string.words_section) {
        WordsRow(settings, Keys.stopWords, R.string.stop_words, R.string.stop_words_hint)
    }
    Section(R.string.sponsor_section) {
        FlagRow(settings, Keys.skipSponsors, R.string.skip_sponsors)
        WordsRow(settings, Keys.sponsorWords, R.string.sponsor_words, R.string.commas)
    }
}

@Composable
fun LookPage(settings: Settings) {
    val colors = MaterialTheme.colorScheme
    Notice(null, stringResource(R.string.look_status))
    Section(R.string.app_section) {
        ChoiceRow(settings, Keys.theme, labels(R.string.theme_system, R.string.theme_light, R.string.theme_dark))
        SwitchRow(
            stringResource(R.string.dynamic_color), settings[Keys.dynamicColor],
            stringResource(R.string.dynamic_sub), enabled = Build.VERSION.SDK_INT >= 31,
        ) { settings[Keys.dynamicColor] = it }
        ColorRow(settings, Keys.accent, R.string.accent)
        ColorRow(settings, Keys.likeColor, R.string.like_color)
    }
    Section(R.string.badges) {
        BadgePreview(settings)
        WordsRow(settings, Keys.badgeServer, R.string.badge_server, R.string.badge_hint)
        FlagRow(settings, Keys.particles, R.string.badge_particles)
        val origin = badgeOrigin(settings[Keys.badgeServer])
        val context = LocalContext.current
        if (origin != null) {
            FilledTonalButton(
                onClick = {
                    try {
                        context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("$origin/admin")))
                    } catch (_: android.content.ActivityNotFoundException) {
                        android.widget.Toast.makeText(context, R.string.no_browser, android.widget.Toast.LENGTH_SHORT).show()
                    }
                }, modifier = Modifier.padding(horizontal = 16.dp),
            ) { Text(stringResource(R.string.badge_admin)) }
        }
    }
    Section(R.string.tiktok_section) {
        TikTokBarPreview(settings[Keys.fluentTikTokBar], Modifier.padding(horizontal = 16.dp, vertical = 10.dp))
        FlagRow(settings, Keys.materialTikTok, R.string.material_tiktok)
        FlagRow(settings, Keys.fluentTikTokBar, R.string.fluent_tiktok_bar)
    }
    Section(R.string.avatars_section) {
        Box(Modifier.fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .size(96.dp)
                    .rotate(spinAngle(settings[Keys.avatarSpin], settings[Keys.avatarRpm]))
                    .clip(avatarShapes.getValue(settings[Keys.avatarShape]))
                    .background(colors.primary),
                contentAlignment = Alignment.Center,
            ) {
                Text("M", style = MaterialTheme.typography.displaySmall, color = colors.onPrimary, fontWeight = FontWeight.Bold)
            }
        }
        ChoiceRow(
            settings, Keys.avatarShape,
            labels(
                R.string.shape_circle, R.string.shape_squircle, R.string.shape_flower, R.string.shape_hexagon,
                R.string.shape_heart, R.string.shape_star, R.string.shape_diamond,
            ),
        )
        FlagRow(settings, Keys.avatarSpin, R.string.avatar_spin)
        AnimatedVisibility(settings[Keys.avatarSpin]) { SliderRow(settings, Keys.avatarRpm, R.string.avatar_rpm) }
    }
    Section(R.string.clean_section) {
        FlagRow(settings, Keys.hideShop, R.string.hide_shop)
        FlagRow(settings, Keys.hideFriends, R.string.hide_friends)
        FlagRow(settings, Keys.hidePromos, R.string.hide_promos)
    }
}

@Composable
fun PlayerPage(settings: Settings) {
    val colors = MaterialTheme.colorScheme
    Notice(null, stringResource(R.string.player_status))
    Section(R.string.bar_section) {
        SeekBarPreview(
            settings[Keys.wavyBar], settings[Keys.waveHeight], settings[Keys.waveLength], settings[Keys.waveSpeed],
            settings[Keys.waveThickness], colors.primary, colors.surfaceVariant,
            Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 16.dp),
        )
        FlagRow(settings, Keys.wavyBar, R.string.wavy_bar)
        AnimatedVisibility(settings[Keys.wavyBar]) {
            Column {
                SliderRow(settings, Keys.waveHeight, R.string.wave_height)
                SliderRow(settings, Keys.waveLength, R.string.wave_length)
                SliderRow(settings, Keys.waveSpeed, R.string.wave_speed)
            }
        }
        SliderRow(settings, Keys.waveThickness, R.string.wave_thickness)
    }
    Section(R.string.playback_section) {
        FlagRow(settings, Keys.autoScroll, R.string.auto_scroll)
        ChoiceRow(settings, Keys.holdSpeed, Keys.holdSpeed.options.map { "$it×" }, stringResource(R.string.hold_speed))
        NumberRow(settings, Keys.breakMinutes, R.string.break_minutes, R.string.zero_disables)
    }
}

@Composable
fun GhostPage(settings: Settings) {
    val matched = patchInfo(LocalContext.current)?.second.orEmpty()
    Notice(null, stringResource(R.string.ghost_support, Keys.ghost.count { it.id in matched }))
    MatchaCard {
        Column(Modifier.padding(vertical = 6.dp)) {
            PrivacyRow(settings, Keys.hideOnline, R.string.hide_online, matched)
            PrivacyRow(settings, Keys.hideRead, R.string.hide_read, matched)
            PrivacyRow(settings, Keys.hideStoryViews, R.string.hide_story_views, matched)
            PrivacyRow(settings, Keys.hideProfileViews, R.string.hide_profile_views, matched)
            PrivacyRow(settings, Keys.hideTyping, R.string.hide_typing, matched)
        }
    }
}

@Composable
fun RegionPage(settings: Settings) {
    val saved = settings[Keys.regionCode]
    val locale = LocalConfiguration.current.locales[0]
    Notice(null, stringResource(R.string.region_explain))
    Section(R.string.region_pick) {
        FlowRow(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(saved.isEmpty(), { settings[Keys.regionCode] = "" }, { Text(stringResource(R.string.region_phone)) })
            REGIONS.forEach { region ->
                FilterChip(
                    saved == region.code,
                    { settings[Keys.regionCode] = region.code },
                    { Text(Locale("", region.code).getDisplayCountry(locale)) },
                )
            }
        }
        CodeRow(settings, Keys.regionCode, R.string.region_code, R.string.region_code_hint, 2, KeyboardType.Ascii)
        AnimatedVisibility(saved.isNotEmpty() && REGIONS.none { it.code == saved }) {
            CodeRow(settings, Keys.regionOperator, R.string.region_operator, R.string.region_operator_hint, 6, KeyboardType.Number)
        }
        SwitchRow(
            stringResource(R.string.region_language), settings[Keys.regionLanguage], stringResource(R.string.region_language_sub),
        ) { settings[Keys.regionLanguage] = it }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StreakPage(settings: Settings) {
    val context = LocalContext.current
    val resources = LocalResources.current
    var picking by rememberSaveable { mutableStateOf(false) }
    fun turn(on: Boolean) {
        if (!on) ReplyStore(context).disable()
        settings[Keys.streakReminder] = on
        StreakReminder.schedule(context, settings)
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) turn(true) else toast(context, resources.getString(R.string.streak_denied))
    }
    Notice(null, stringResource(R.string.streak_explain))
    MatchaCard {
        Column(Modifier.padding(vertical = 6.dp)) {
            SwitchRow(stringResource(R.string.streak_switch), settings[Keys.streakReminder]) { on ->
                val allowed = Build.VERSION.SDK_INT < 33 ||
                    context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
                if (on && !allowed) permission.launch(Manifest.permission.POST_NOTIFICATIONS) else turn(on)
            }
            Row(
                Modifier.fillMaxWidth().clickable(role = Role.Button) { picking = true }.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.streak_time), style = MaterialTheme.typography.bodyLarge)
                    Text(
                        stringResource(R.string.streak_inexact),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    clock(settings[Keys.streakMinute]),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
    ReplyPanel(settings)
    if (picking) {
        val minute = settings[Keys.streakMinute]
        val state = rememberTimePickerState(minute / 60, minute % 60, is24Hour = true)
        AlertDialog(
            onDismissRequest = { picking = false },
            text = { TimeInput(state) },
            confirmButton = {
                TextButton({
                    ReplyStore(context).disable()
                    settings[Keys.streakMinute] = state.hour * 60 + state.minute
                    StreakReminder.schedule(context, settings)
                    picking = false
                }) { Text(stringResource(R.string.save)) }
            },
            dismissButton = { TextButton({ picking = false }) { Text(stringResource(R.string.close)) } },
        )
    }
}

@Composable
fun GeneralPage(settings: Settings, onLanguageChanged: () -> Unit) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val message = try {
            val stream = context.contentResolver.openOutputStream(uri, "wt") ?: throw IOException("No stream")
            stream.bufferedWriter().use { it.write(settings.export()) }
            R.string.exported
        } catch (_: Exception) {
            R.string.file_failed
        }
        toast(context, resources.getString(message))
    }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        try {
            val stream = context.contentResolver.openInputStream(uri) ?: throw IOException("No stream")
            val language = settings[Keys.language]
            ReplyStore(context).disable()
            val count = settings.import(stream.bufferedReader().use { it.readText() })
            StreakReminder.schedule(context, settings)
            toast(context, resources.getString(R.string.imported, count))
            if (settings[Keys.language] != language) onLanguageChanged()
        } catch (_: Exception) {
            toast(context, resources.getString(R.string.file_failed))
        }
    }
    Section(R.string.language) {
        ChoiceRow(settings, Keys.language, listOf(stringResource(R.string.lang_system), "English", "Русский"), onPicked = onLanguageChanged)
    }
    Section(R.string.backup_section) {
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button({ exporter.launch("matcha-settings.json") }, Modifier.weight(1f)) {
                Text(stringResource(R.string.export_settings))
            }
            OutlinedButton(
                { importer.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) },
                Modifier.weight(1f),
            ) { Text(stringResource(R.string.import_settings)) }
        }
    }
}

@Composable
fun FaqPage() {
    var open by rememberSaveable { mutableIntStateOf(0) }
    listOf(
        R.string.q1 to R.string.a1, R.string.q2 to R.string.a2, R.string.q3 to R.string.a3,
        R.string.q4 to R.string.a4, R.string.q5 to R.string.a5,
    ).forEachIndexed { index, (question, answer) ->
        MatchaCard(onClick = { open = if (open == index) -1 else index }) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(question), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                Icon(painterResource(R.drawable.ic_chevron), null, Modifier.rotate(if (open == index) 270f else 90f))
            }
            AnimatedVisibility(open == index) {
                Text(
                    stringResource(answer),
                    Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
