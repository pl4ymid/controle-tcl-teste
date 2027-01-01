package br.com.controle.tcl.protocol

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import java.net.InetAddress

internal data class TvDevice(val name: String, val address: String, val port: Int)

internal class TvDiscovery(context: Context) {
    private val manager = context.applicationContext.getSystemService(Context.NSD_SERVICE) as NsdManager
    private var listener: NsdManager.DiscoveryListener? = null
    private val seen = mutableSetOf<String>()

    @Suppress("DEPRECATION")
    fun start(onDevice: (TvDevice) -> Unit, onStatus: (String) -> Unit) {
        stop()
        seen.clear()
        val discovery = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(serviceType: String) { onStatus("Buscando TVs na rede Wi‑Fi…") }
            override fun onServiceFound(service: NsdServiceInfo) {
                if (!service.serviceType.contains("androidtvremote2", ignoreCase = true)) return
                val key = service.serviceName + service.serviceType
                if (!seen.add(key)) return
                manager.resolveService(service, object : NsdManager.ResolveListener {
                    override fun onResolveFailed(info: NsdServiceInfo, errorCode: Int) { seen.remove(key) }
                    override fun onServiceResolved(info: NsdServiceInfo) {
                        val address: InetAddress = info.host ?: return
                        onDevice(TvDevice(info.serviceName, address.hostAddress ?: return, info.port))
                        onStatus("TV encontrada na rede")
                    }
                })
            }
            override fun onServiceLost(service: NsdServiceInfo) { onStatus("A busca continua…") }
            override fun onDiscoveryStopped(serviceType: String) {}
            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) { onStatus("Não foi possível buscar TVs ($errorCode)"); stop() }
            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) { stop() }
        }
        listener = discovery
        try { manager.discoverServices("_androidtvremote2._tcp.", NsdManager.PROTOCOL_DNS_SD, discovery) }
        catch (e: Exception) { onStatus(e.message ?: "Falha ao iniciar busca"); listener = null }
    }

    fun stop() {
        val current = listener ?: return
        listener = null
        try { manager.stopServiceDiscovery(current) } catch (_: Exception) {}
    }
}
