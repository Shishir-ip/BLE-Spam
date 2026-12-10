package com.shishirip.blespam.ble

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import kotlin.random.Random

/** Anything that can be switched on, broadcast for a while and switched off again. */
interface BleSpammer {
    fun start()
    fun stop()
}

/**
 * Single source of truth for what is currently broadcasting.
 *
 * Spammers run on their own coroutines, so [start]/[stop] never block the UI
 * thread and a mode keeps running while the user browses other screens.
 */
object SpamEngine {

    const val MIN_INTERVAL_MS = 10
    const val MAX_INTERVAL_MS = 1000
    private const val DEFAULT_INTERVAL_MS = 20

    private var appContext: Context? = null

    val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val spammers = ConcurrentHashMap<String, BleSpammer>()
    private val sent = AtomicLong(0)

    private val _active = MutableStateFlow<Set<String>>(emptySet())
    val active: StateFlow<Set<String>> = _active.asStateFlow()

    private val _interval = MutableStateFlow(DEFAULT_INTERVAL_MS)
    val interval: StateFlow<Int> = _interval.asStateFlow()

    private val _packets = MutableStateFlow(0L)
    val packets: StateFlow<Long> = _packets.asStateFlow()

    fun init(context: Context) {
        if (appContext == null) appContext = context.applicationContext
    }

    fun context(): Context? = appContext

    fun setInterval(milliseconds: Int) {
        _interval.value = milliseconds.coerceIn(MIN_INTERVAL_MS, MAX_INTERVAL_MS)
    }

    fun isActive(id: String): Boolean = spammers.containsKey(id)

    fun start(id: String, factory: (Context) -> BleSpammer): Boolean {
        if (spammers.containsKey(id)) return true
        val context = appContext ?: return false
        val spammer = factory(context)
        spammers[id] = spammer
        spammer.start()
        publish()
        return true
    }

    fun stop(id: String) {
        spammers.remove(id)?.stop()
        publish()
    }

    fun toggle(id: String, factory: (Context) -> BleSpammer) {
        if (isActive(id)) stop(id) else start(id, factory)
    }

    fun stopAll() {
        val snapshot = spammers.keys.toList()
        snapshot.forEach { key -> spammers.remove(key)?.stop() }
        publish()
    }

    /** Drops every running mode that belongs to the supplied group of ids. */
    fun stopGroup(ids: Collection<String>) {
        ids.forEach { id -> spammers.remove(id)?.stop() }
        publish()
    }

    fun countPacket() {
        val total = sent.incrementAndGet()
        _packets.value = total
    }

    fun resetPackets() {
        sent.set(0)
        _packets.value = 0
    }

    /** Interval before the next packet, optionally spread so bursts do not look uniform. */
    fun nextDelay(jitter: Boolean): Long {
        val base = _interval.value.toLong()
        if (!jitter) return base
        val spread = (base / 2).coerceAtLeast(1)
        return base + Random.nextInt(spread.toInt() + 1)
    }

    private fun publish() {
        _active.value = spammers.keys.toSet()
    }
}
