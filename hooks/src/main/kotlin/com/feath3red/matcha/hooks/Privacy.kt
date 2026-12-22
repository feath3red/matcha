package com.feath3red.matcha.hooks

import com.feath3red.matcha.*

/** These guards are called only at matching, void, outgoing signal methods. */
object Privacy {
    internal val installed = mutableSetOf<String>()
    @JvmStatic fun hasonline() { installed.add(Keys.hideOnline.id) }
    @JvmStatic fun hasread() { installed.add(Keys.hideRead.id) }
    @JvmStatic fun hastyping() { installed.add(Keys.hideTyping.id) }
    @JvmStatic fun hasstory() { installed.add(Keys.hideStoryViews.id) }
    @JvmStatic fun hasprofile() { installed.add(Keys.hideProfileViews.id) }
    @JvmStatic fun hasfeed() { installed.add("feed") }
    @JvmStatic fun online() = Matcha.config.blocks(Signal.Online)
    @JvmStatic fun read() = Matcha.config.blocks(Signal.Read)
    @JvmStatic fun typing() = Matcha.config.blocks(Signal.Typing)
    @JvmStatic fun story() = Matcha.config.blocks(Signal.StoryView)
    @JvmStatic fun profile() = Matcha.config.blocks(Signal.ProfileView)
}
