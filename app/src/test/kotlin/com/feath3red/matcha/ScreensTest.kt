package com.feath3red.matcha

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Opens every screen in both languages and saves pictures to build/screens. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h1000dp-xhdpi")
class ScreensTest {
    @get:Rule val compose = createEmptyComposeRule()

    private fun visit(language: String, theme: String) {
        val app = RuntimeEnvironment.getApplication()
        app.getSharedPreferences("matcha", Context.MODE_PRIVATE).edit().clear().commit()
        Settings.open(app).apply {
            this[Keys.language] = language
            this[Keys.theme] = theme
            this[Keys.avatarShape] = "flower"
        }
        val text = localized(app, Settings.open(app))
        val folder = File(System.getProperty("matcha.screens") ?: "build/screens").apply { mkdirs() }
        compose.mainClock.autoAdvance = false
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            fun shot(name: String) {
                // Small steps let navigation redraw before the next check.
                repeat(12) {
                    compose.mainClock.advanceTimeBy(100)
                    compose.waitForIdle()
                }
                scenario.onActivity { activity ->
                    val view = activity.window.decorView
                    val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
                    view.draw(Canvas(bitmap))
                    File(folder, "$language-$theme-$name.png").outputStream()
                        .use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
                }
            }
            fun press(title: Int) =
                compose.onNode(hasText(text.getString(title)) and hasClickAction()).performClick()

            shot("home")
            listOf(R.string.feed, R.string.tab_look, R.string.player, R.string.tab_ghost).forEach { tab ->
                press(tab)
                shot(text.resources.getResourceEntryName(tab))
            }
            press(R.string.tab_home)
            shot("home")
            listOf(R.string.streak_title, R.string.general, R.string.faq).forEach { page ->
                press(page)
                shot(text.resources.getResourceEntryName(page))
                compose.onNodeWithContentDescription(text.getString(R.string.back)).performClick()
                shot("home")
                compose.onNode(hasText(text.getString(R.string.check_updates))).assertExists()
            }
        }
    }

    @Test fun russianDark() = visit("ru", "dark")

    @Test fun englishLight() = visit("en", "light")
}
