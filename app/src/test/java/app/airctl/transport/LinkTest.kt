package app.airctl.transport

import app.airctl.protocol.Packet
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LinkTest {
    private val battery = "FF 03 00 03 03 4B 61 03 64 E4 28"

    /** runBlocking that also stops the state collector and any link job left running. */
    private fun test(block: suspend CoroutineScope.() -> Unit) = runBlocking {
        block()
        coroutineContext.cancelChildren()
    }

    private object Refused : ControlTransport {
        override suspend fun connect() = throw IOException("refused")
        override suspend fun send(bytes: ByteArray) {}
        override val incoming: Flow<ByteArray> = emptyFlow()
        override fun close() {}
    }

    private class Setup(scope: CoroutineScope, transports: List<() -> ControlTransport>, check: Long = 2_000, tick: Long = 60_000) {
        var opened = 0
        var opens = 0
        var ticks = 0
        val packets = mutableListOf<Packet>()
        val seen = mutableListOf<LinkState>()
        val link = Link(
            scope, open = { transports[minOf(opens++, transports.lastIndex)]() },
            onOpen = { opened++ }, onPacket = { packets += it }, onTick = { ticks++ },
            checkTimeoutMs = check, tickMs = tick, dropRetries = listOf(10L, 10L),
        )
        init { scope.launch { link.state.collect { seen += it } } }
        suspend fun await(s: LinkState) = withTimeout(3_000) { link.state.first { it == s } }
    }

    private fun replay() = ReplayTransport(listOf(battery))

    @Test fun manualConnectGoesThroughCheckingToConnected() = test {
        val s = Setup(this, listOf(::replay))
        s.link.connect()
        s.await(LinkState.Connected)
        assertEquals(1, s.opened)
        assertEquals(1, s.packets.size)
        // Checking may be conflated away here; silentEarbudsFailAfterCheckTimeout covers it
        s.link.disconnect(byUser = true)
        assertEquals(LinkState.Disconnected, s.link.state.value)
        assertFalse(s.link.isOpen)
    }

    @Test fun manualFailureStaysVisible() = test {
        val s = Setup(this, listOf({ Refused }))
        s.link.connect()
        val f = withTimeout(3_000) { s.link.state.first { it is LinkState.Failed } } as LinkState.Failed
        assertEquals("refused", f.error.message)
        assertEquals(0, s.opened)
    }

    @Test fun automaticRetriesStayConnectingUntilSuccess() = test {
        val s = Setup(this, listOf({ Refused }, { Refused }, ::replay))
        s.link.reconnect(listOf(10L, 10L, 10L))
        s.await(LinkState.Connected)
        assertEquals(3, s.opens)
        // no Disconnected/Failed flicker between the attempts
        assertTrue(s.seen.none { it == LinkState.Disconnected || it is LinkState.Failed })
        s.link.disconnect(byUser = true)
    }

    @Test fun automaticFailureEndsQuietly() = test {
        val s = Setup(this, listOf({ Refused }))
        s.link.reconnect(listOf(10L, 10L))
        withTimeout(3_000) { while (s.opens < 2) delay(5) }
        s.await(LinkState.Disconnected)
        assertEquals(2, s.opens)
    }

    @Test fun dropReconnectsButUserDisconnectDoesNot() = test {
        var current: ReplayTransport? = null
        val s = Setup(this, listOf({ replay().also { current = it } }))
        s.link.connect()
        s.await(LinkState.Connected)
        current!!.close() // link lost
        withTimeout(3_000) { while (s.opened < 2) delay(5) }
        s.await(LinkState.Connected)
        s.link.disconnect(byUser = true)
        s.link.reconnect(listOf(10L))
        delay(50)
        assertEquals(LinkState.Disconnected, s.link.state.value)
        assertEquals(2, s.opened)
        // the system (earbuds out of the case) may override a user disconnect
        s.link.reconnect(listOf(10L), force = true)
        s.await(LinkState.Connected)
        s.link.disconnect(byUser = true)
    }

    @Test fun silentEarbudsFailAfterCheckTimeout() = test {
        val s = Setup(this, listOf({ ReplayTransport(emptyList()) }), check = 50)
        s.link.connect()
        val f = withTimeout(3_000) { s.link.state.first { it is LinkState.Failed } } as LinkState.Failed
        assertEquals("Earbuds antworten nicht", f.error.message)
        assertFalse(s.link.isOpen)
    }

    @Test fun ticksOnlyWhileConnected() = test {
        val s = Setup(this, listOf(::replay), tick = 20)
        s.link.connect()
        s.await(LinkState.Connected)
        delay(110)
        s.link.disconnect(byUser = true)
        val n = s.ticks
        assertTrue("ticks=$n", n >= 3)
        delay(60)
        assertEquals(n, s.ticks)
    }

    @Test fun labels() {
        assertEquals("Verbinde …", LinkState.Connecting().label)
        assertEquals("Verbinde … (Versuch 2)", LinkState.Connecting(2).label)
        assertEquals("Verbindung fehlgeschlagen", LinkState.Failed(IOException("x")).label)
    }
}
