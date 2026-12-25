package cc.xdan.materialtv.data

import kotlin.math.roundToInt

/**
 * Pure-Kotlin thread-safe LRU cache bounded by total entry weight (e.g., bitmap bytes).
 * Kept framework-free so eviction and access-order behavior can be unit-tested on the JVM.
 */
class WeightedLruCache<K : Any, V : Any>(
    private val maxWeight: Long,
    private val weightOf: (K, V) -> Long = { _, _ -> 1L },
) {
    init {
        require(maxWeight > 0L) { "maxWeight must be > 0" }
    }

    private val lock = Any()
    private val map = LinkedHashMap<K, V>(0, 0.75f, true)
    private var totalWeight: Long = 0L

    val currentWeight: Long
        get() = synchronized(lock) { totalWeight }

    val size: Int
        get() = synchronized(lock) { map.size }

    fun get(key: K): V? = synchronized(lock) { map[key] }

    fun put(key: K, value: V): V? = synchronized(lock) {
        val entryWeight = weightOf(key, value).coerceAtLeast(1L)
        val previous = map.remove(key)
        if (previous != null) {
            totalWeight -= weightOf(key, previous).coerceAtLeast(1L)
        }
        // Skip caching single entries larger than the entire cache budget.
        if (entryWeight > maxWeight) {
            return previous
        }
        map[key] = value
        totalWeight += entryWeight
        trimLocked()
        previous
    }

    fun getOrPut(key: K, provider: () -> V): V {
        get(key)?.let { return it }
        val computed = provider()
        synchronized(lock) {
            map[key]?.let { return it }
            putLocked(key, computed)
            return computed
        }
    }

    fun remove(key: K): V? = synchronized(lock) {
        val removed = map.remove(key)
        if (removed != null) {
            totalWeight -= weightOf(key, removed).coerceAtLeast(1L)
        }
        removed
    }

    fun clear() = synchronized(lock) {
        map.clear()
        totalWeight = 0L
    }

    private fun putLocked(key: K, value: V) {
        val entryWeight = weightOf(key, value).coerceAtLeast(1L)
        val previous = map.remove(key)
        if (previous != null) {
            totalWeight -= weightOf(key, previous).coerceAtLeast(1L)
        }
        if (entryWeight > maxWeight) return
        map[key] = value
        totalWeight += entryWeight
        trimLocked()
    }

    private fun trimLocked() {
        val iter = map.entries.iterator()
        while (totalWeight > maxWeight && iter.hasNext()) {
            val eldest = iter.next()
            totalWeight -= weightOf(eldest.key, eldest.value).coerceAtLeast(1L)
            iter.remove()
        }
    }
}

/**
 * Computes aspect-preserving target dimensions that fit within [maxW] x [maxH],
 * never upscaling sources that already fit.
 */
fun calculateDownsampledSize(srcW: Int, srcH: Int, maxW: Int, maxH: Int): Pair<Int, Int> {
    if (srcW <= 0 || srcH <= 0) return maxW.coerceAtLeast(1) to maxH.coerceAtLeast(1)
    if (srcW <= maxW && srcH <= maxH) return srcW to srcH
    val scale = minOf(maxW.toFloat() / srcW.toFloat(), maxH.toFloat() / srcH.toFloat())
    val w = (srcW * scale).roundToInt().coerceIn(1, maxW.coerceAtLeast(1))
    val h = (srcH * scale).roundToInt().coerceIn(1, maxH.coerceAtLeast(1))
    return w to h
}
