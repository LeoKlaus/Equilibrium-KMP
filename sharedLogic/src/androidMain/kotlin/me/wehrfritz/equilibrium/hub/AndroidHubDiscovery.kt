package me.wehrfritz.equilibrium.hub

import android.content.Context
import android.net.wifi.WifiManager
import android.os.Handler
import android.os.Looper
import android.util.Log
import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface
import javax.jmdns.JmDNS
import javax.jmdns.ServiceEvent
import javax.jmdns.ServiceListener
import kotlin.concurrent.thread

private const val TAG = "HubDiscovery"
private const val SERVICE_TYPE = "_equilibrium._tcp.local."

/**
 * Android [HubDiscovery]. Uses jmDNS rather than [android.net.nsd.NsdManager] — the
 * platform resolver's `getaddrinfo` step hangs on `.local` hostnames on pre-API-31
 * devices (notably EMUI), so `onServiceResolved` never fires. jmDNS does its own
 * SRV + A resolution and works across all supported API levels.
 *
 * Watch progress with `adb logcat -s HubDiscovery`. Needs `INTERNET`,
 * `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE` and `CHANGE_WIFI_MULTICAST_STATE`.
 */
class AndroidHubDiscovery(context: Context) : HubDiscovery {

    private val wifiManager =
        context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
    private val main = Handler(Looper.getMainLooper())

    private val found = LinkedHashMap<String, DiscoveredService>()
    private var jmdns: JmDNS? = null
    private var listener: ServiceListener? = null
    private var multicastLock: WifiManager.MulticastLock? = null
    private var onServices: ((List<DiscoveredService>) -> Unit)? = null
    private var onError: ((Throwable) -> Unit)? = null

    override fun start(
        onServices: (List<DiscoveredService>) -> Unit,
        onError: (Throwable) -> Unit,
    ) {
        this.onServices = onServices
        this.onError = onError
        found.clear()
        emit()

        multicastLock = wifiManager.createMulticastLock("equilibrium-jmdns").apply {
            setReferenceCounted(true)
            runCatching { acquire() }
            Log.i(TAG, "multicast lock held=$isHeld")
        }

        thread(name = "jmdns-start") {
            try {
                val address = localWifiAddress()
                Log.i(TAG, "JmDNS.create($address)")
                val dns = JmDNS.create(address, "equilibrium-android")
                jmdns = dns

                val serviceListener = object : ServiceListener {
                    override fun serviceAdded(event: ServiceEvent) {
                        Log.i(TAG, "serviceAdded '${event.name}'")
                        // Trigger SRV/A resolution -> serviceResolved.
                        dns.requestServiceInfo(event.type, event.name, 4000)
                    }

                    override fun serviceRemoved(event: ServiceEvent) {
                        Log.i(TAG, "serviceRemoved '${event.name}'")
                        main.post { if (found.remove(event.name) != null) emit() }
                    }

                    override fun serviceResolved(event: ServiceEvent) {
                        val info = event.info
                        val v4 = info.inet4Addresses.orEmpty()
                        Log.i(
                            TAG,
                            "serviceResolved '${event.name}' addrs=${v4.map { it.hostAddress }} " +
                                "server=${info.server} port=${info.port}",
                        )
                        // The hub may advertise a bogus loopback A record (Debian /etc/hosts);
                        // prefer a real LAN address, else fall back to the `.local` hostname.
                        val host = v4.firstOrNull {
                            !it.isLoopbackAddress && !it.isLinkLocalAddress && !it.isAnyLocalAddress
                        }?.hostAddress ?: info.server?.trimEnd('.')?.let {
                            if (it.contains('.')) it else "$it.local"
                        }
                        val port = info.port
                        Log.i(TAG, "using host=$host port=$port")
                        if (!host.isNullOrBlank() && port > 0) {
                            main.post {
                                found[event.name] =
                                    DiscoveredService(name = event.name, host = host, port = port)
                                emit()
                            }
                        }
                    }
                }
                listener = serviceListener
                dns.addServiceListener(SERVICE_TYPE, serviceListener)
                Log.i(TAG, "listening for $SERVICE_TYPE")
            } catch (e: Exception) {
                Log.e(TAG, "jmDNS start failed", e)
                main.post { onError(e) }
            }
        }
    }

    override fun stop() {
        val dns = jmdns
        val l = listener
        jmdns = null
        listener = null
        if (dns != null && l != null) {
            thread(name = "jmdns-stop") {
                runCatching { dns.removeServiceListener(SERVICE_TYPE, l) }
                runCatching { dns.close() }
            }
        }
        multicastLock?.let { lock -> runCatching { if (lock.isHeld) lock.release() } }
        multicastLock = null
        found.clear()
        onServices = null
        onError = null
    }

    /** jmDNS must bind to a real (non-loopback) interface address. */
    private fun localWifiAddress(): InetAddress {
        NetworkInterface.getNetworkInterfaces()?.toList().orEmpty().forEach { nif ->
            if (!nif.isUp || nif.isLoopback) return@forEach
            nif.inetAddresses.toList().forEach { addr ->
                if (addr is Inet4Address && !addr.isLoopbackAddress && addr.isSiteLocalAddress) {
                    return addr
                }
            }
        }
        return InetAddress.getByName("0.0.0.0")
    }

    private fun emit() {
        onServices?.invoke(found.values.toList())
    }
}
