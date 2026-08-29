package me.wehrfritz.equilibrium.hub

/**
 * Browses the local network for `_equilibrium._tcp` hubs.
 *
 * mDNS has no cross-platform API, so each platform supplies its own implementation
 * (iOS/macOS `NWBrowser`, Android `NsdManager`, desktop JmDNS). This is the shared
 * contract the UI codes against — analogous to [HubStore].
 */
interface HubDiscovery {

    /**
     * Starts browsing. [onServices] receives the full current list whenever it changes;
     * [onError] receives a browser failure. Implementations invoke these on the platform's
     * main thread. Safe to call again after [stop].
     */
    fun start(
        onServices: (List<DiscoveredService>) -> Unit,
        onError: (Throwable) -> Unit,
    )

    /** Stops browsing and releases platform resources. */
    fun stop()
}

/** A [HubDiscovery] that never finds anything — for previews, tests, and unsupported targets. */
class NoOpHubDiscovery : HubDiscovery {
    override fun start(
        onServices: (List<DiscoveredService>) -> Unit,
        onError: (Throwable) -> Unit,
    ) {
        onServices(emptyList())
    }

    override fun stop() {}
}
