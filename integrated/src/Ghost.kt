package com.feath3red.matcha

/** Something TikTok tells other people about you, and the setting that stops it. */
enum class Signal(val key: Flag) {
    Online(Keys.hideOnline), Read(Keys.hideRead), Typing(Keys.hideTyping),
    StoryView(Keys.hideStoryViews), ProfileView(Keys.hideProfileViews),
}

fun Config.blocks(signal: Signal): Boolean = this[signal.key]
