package com.fr.husi.bg

import android.content.pm.PackageManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Build.VERSION.SDK_INT
import android.os.Process
import android.provider.Settings
import android.system.OsConstants
import com.fr.husi.ktx.Logs
import com.fr.husi.ktx.blankAsNull
import com.fr.husi.ktx.defaultOr
import com.fr.husi.ktx.toPrefix
import com.fr.husi.libcore.ConnectionOwner
import com.fr.husi.libcore.InterfaceTypeCellular
import com.fr.husi.libcore.InterfaceTypeEthernet
import com.fr.husi.libcore.InterfaceTypeOther
import com.fr.husi.libcore.InterfaceTypeWIFI
import com.fr.husi.libcore.InterfaceUpdateListenerRef
import com.fr.husi.libcore.LocalDNSTransport
import com.fr.husi.libcore.PlatformInterface
import com.fr.husi.libcore.WIFIState
import com.fr.husi.libcore.findConnectionOwnerUid
import com.fr.husi.repository.resolveAndroidRepository
import com.fr.husi.utils.PackageCache
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.util.*
import com.fr.husi.libcore.NetworkInterface as LibcoreNetworkInterface

class AndroidPlatformInterface : PlatformInterface {

    //  libbox interface

    override fun autoDetectInterfaceControl(fd: Int): Boolean {
        return ServiceRegistry.vpnService?.protect(fd) == true
    }

    override fun startDefaultInterfaceMonitor(listener: InterfaceUpdateListenerRef?) {
        DefaultNetworkMonitor.setListener(listener)
    }

    override fun closeDefaultInterfaceMonitor(listener: InterfaceUpdateListenerRef?) {
        DefaultNetworkMonitor.clearListener(listener)
    }

    override fun openTun(): Int {
        if (ServiceRegistry.vpnService == null) throw NullPointerException("no vpnService")
        return ServiceRegistry.vpnService!!.startVpn()
    }

    override fun findConnectionOwner(
        ipProtocol: Int,
        sourceAddress: String,
        sourcePort: Int,
        destinationAddress: String,
        destinationPort: Int,
    ): ConnectionOwner {
        // 内核查不到属主是常态竞态（短命 UDP/DNS 流、TCP 已关闭），
        // 连接列表每条都会查一次，刷 ERROR 日志没有价值。
        //
        // 2026-10-26 实机日志复核：2 秒内仍有 30+ 条
        // `ERROR [AndroidPlatformInterface] java.lang.IllegalStateException:
        // android: connection owner not found` —— 上一轮的"只抛错"注释落地时
        // 漏掉了 Logs.e(e)，异常仍按 ERROR 打印。这里保留抛错语义（Go 侧
        // route 的 processCache 会把这条 5-tuple 连同错误一起缓存，不会重复
        // 查询），但降级为 debug 日志，日志页不再被它淹掉。
        try {
            val uid = if (SDK_INT >= Build.VERSION_CODES.Q) {
                resolveAndroidRepository().connectivity.getConnectionOwnerUid(
                    ipProtocol,
                    InetSocketAddress(sourceAddress, sourcePort),
                    InetSocketAddress(destinationAddress, destinationPort),
                )
            } else {
                findConnectionOwnerUid(
                    ipProtocol,
                    sourceAddress,
                    sourcePort,
                    destinationAddress,
                    destinationPort,
                )
            }
            if (uid == Process.INVALID_UID) error("android: connection owner not found")
            PackageCache.awaitLoadSync()
            val packages = PackageCache.uidMap[uid]
            return ConnectionOwner(uid, packages?.toList().orEmpty())
        } catch (e: Exception) {
            Logs.d(
                "findConnectionOwner miss: $sourceAddress:$sourcePort -> " +
                    "$destinationAddress:$destinationPort",
                e,
            )
            throw e
        }
    }

    override fun readWIFIState(): WIFIState {
        if (!resolveAndroidRepository().packageManager.hasSystemFeature(PackageManager.FEATURE_WIFI)) {
            return WIFIState("", "")
        }
        // TODO API 34
        @Suppress("DEPRECATION")
        val wifiInfo = resolveAndroidRepository().wifi.connectionInfo
            ?: return WIFIState("", "")
        var ssid = wifiInfo.ssid
        if (ssid == "<unknown ssid>") return WIFIState("", "")
        if (ssid.startsWith("\"") && ssid.endsWith("\"")) {
            ssid = ssid.substring(1, ssid.length - 1)
        }
        return WIFIState(ssid, wifiInfo.bssid.orEmpty())
    }

    override fun getInterfaces(): List<LibcoreNetworkInterface> {
        @Suppress("DEPRECATION") val networks = resolveAndroidRepository().connectivity.allNetworks
        val networkInterfaces = NetworkInterface.getNetworkInterfaces().toList()
        val interfaces = mutableListOf<LibcoreNetworkInterface>()
        for (network in networks) {
            val linkProperties = resolveAndroidRepository().connectivity.getLinkProperties(network) ?: continue
            val networkCapabilities =
                resolveAndroidRepository().connectivity.getNetworkCapabilities(network) ?: continue
            val interfaceName = linkProperties.interfaceName ?: continue
            val networkInterface = networkInterfaces.find { it.name == interfaceName } ?: continue
            val dnsServer = linkProperties.dnsServers.mapNotNull { it.hostAddress }
            // LinkProperties joins the search domains with spaces.
            val dnsSearchDomain = linkProperties.domains.orEmpty()
                .split(' ')
                .filter { it.isNotEmpty() }
            val type = when {
                networkCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> InterfaceTypeWIFI
                networkCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> InterfaceTypeCellular
                networkCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> InterfaceTypeEthernet
                else -> InterfaceTypeOther
            }
            val mtu = runCatching {
                networkInterface.mtu
            }.onFailure { e ->
                Logs.e("failed to get mtu for interface $interfaceName", e)
            }.getOrDefault(0)
            val addresses = networkInterface.interfaceAddresses.map {
                it.toPrefix()
            }
            var dumpFlags = 0
            if (networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
                dumpFlags = OsConstants.IFF_UP or OsConstants.IFF_RUNNING
            }
            if (networkInterface.isLoopback) {
                dumpFlags = dumpFlags or OsConstants.IFF_LOOPBACK
            }
            if (networkInterface.isPointToPoint) {
                dumpFlags = dumpFlags or OsConstants.IFF_POINTOPOINT
            }
            if (networkInterface.supportsMulticast()) {
                dumpFlags = dumpFlags or OsConstants.IFF_MULTICAST
            }
            interfaces.add(
                LibcoreNetworkInterface(
                    index = networkInterface.index,
                    mtu = mtu,
                    name = interfaceName,
                    addresses = addresses,
                    flags = dumpFlags,
                    type = type,
                    dnsServer = dnsServer,
                    dnsSearchDomain = dnsSearchDomain,
                    metered = !networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED),
                ),
            )
        }
        return interfaces
    }

    override fun localDNSTransport(): LocalDNSTransport = LocalResolver

    override fun tailscaleHostname(): String {
        return defaultOr(
            "",
            {
                if (SDK_INT >= Build.VERSION_CODES.N_MR1) {
                    Settings.Global.getString(
                        resolveAndroidRepository().context.contentResolver,
                        Settings.Global.DEVICE_NAME,
                    ).blankAsNull()
                } else {
                    null
                }
            },
            {
                val manu = Build.MANUFACTURER
                var model = Build.MODEL
                // Strip manufacturer from model.
                val index = model.lowercase(Locale.getDefault()).indexOf(manu.lowercase(Locale.getDefault()))
                if (index != -1) {
                    model = model.substring(index + manu.length).trim()
                }
                "$manu $model"
            },
        )
    }
}
