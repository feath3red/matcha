package com.feath3red.matcha

import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ReplyTest {
    @Test fun selectedFreshAndOnceOnly() {
        val app = RuntimeEnvironment.getApplication()
        val store = ReplyStore(app)
        val now = 1800000000000L
        val sent = mutableListOf<String>()
        fun target(id: String) = ReplyTarget(id, id, now) { _, text -> sent.add(id + text) }
        val list = listOf(target("a"), target("b"))
        store.configure(ReplyPlan(mapOf("a" to "a"), "🔥", false, 60))
        assertEquals(0, store.run(app, 60, list, now))
        store.configure(store.plan().copy(enabled = true))
        assertEquals(0, store.run(app, 61, list, now))
        assertEquals(0, store.run(app, 60, listOf(target("a").copy(name = "wrong")), now))
        assertEquals(0, store.run(app, 60, listOf(target("a").copy(timestamp = now - 86400000)), now))
        assertEquals(1, store.run(app, 60, list, now))
        assertEquals(0, ReplyStore(app).run(app, 60, list, now + 100))
        assertEquals(listOf("a🔥"), sent)
        store.disable()
        assertFalse(store.plan().enabled)
    }

    @Test fun unknownChatsAndFailedDispatchAreNotRetried() {
        val app = RuntimeEnvironment.getApplication()
        val store = ReplyStore(app)
        val now = 1800000000000L
        var calls = 0
        val bad = ReplyTarget("abc", "ABC", now) { _, _ -> calls++; error("cancelled") }
        store.configure(ReplyPlan(mapOf("abc" to "ABC"), "🔥", true, 80))
        assertEquals(0, store.run(app, 80, emptyList(), now))
        assertEquals(0, store.run(app, 80, listOf(bad), now))
        assertEquals(0, store.run(app, 80, listOf(bad), now + 1))
        assertEquals(1, calls)
        assertTrue(store.status("abc").endsWith("×"))
        store.disable()
    }
}
