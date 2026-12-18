package com.fr.husi.database

import com.fr.husi.database.ProxyEntity.Companion.TYPE_ANYTLS
import com.fr.husi.database.ProxyEntity.Companion.TYPE_CHAIN
import com.fr.husi.database.ProxyEntity.Companion.TYPE_CONFIG
import com.fr.husi.database.ProxyEntity.Companion.TYPE_CUSTOM_PLUGIN
import com.fr.husi.database.ProxyEntity.Companion.TYPE_DIRECT
import com.fr.husi.database.ProxyEntity.Companion.TYPE_HTTP
import com.fr.husi.database.ProxyEntity.Companion.TYPE_HYSTERIA
import com.fr.husi.database.ProxyEntity.Companion.TYPE_IKEV2
import com.fr.husi.database.ProxyEntity.Companion.TYPE_JUICITY
import com.fr.husi.database.ProxyEntity.Companion.TYPE_MASQUE
import com.fr.husi.database.ProxyEntity.Companion.TYPE_MIERU
import com.fr.husi.database.ProxyEntity.Companion.TYPE_NAIVE
import com.fr.husi.database.ProxyEntity.Companion.TYPE_OPENCONNECT
import com.fr.husi.database.ProxyEntity.Companion.TYPE_OPENVPN
import com.fr.husi.database.ProxyEntity.Companion.TYPE_PROXY_SET
import com.fr.husi.database.ProxyEntity.Companion.TYPE_SHADOWQUIC
import com.fr.husi.database.ProxyEntity.Companion.TYPE_SHADOWTLS
import com.fr.husi.database.ProxyEntity.Companion.TYPE_SNELL
import com.fr.husi.database.ProxyEntity.Companion.TYPE_SOCKS
import com.fr.husi.database.ProxyEntity.Companion.TYPE_SS
import com.fr.husi.database.ProxyEntity.Companion.TYPE_SSH
import com.fr.husi.database.ProxyEntity.Companion.TYPE_SSTP
import com.fr.husi.database.ProxyEntity.Companion.TYPE_TAILCAT
import com.fr.husi.database.ProxyEntity.Companion.TYPE_TAILSCALE
import com.fr.husi.database.ProxyEntity.Companion.TYPE_TROJAN
import com.fr.husi.database.ProxyEntity.Companion.TYPE_TRUST_TUNNEL
import com.fr.husi.database.ProxyEntity.Companion.TYPE_TUIC
import com.fr.husi.database.ProxyEntity.Companion.TYPE_VLESS
import com.fr.husi.database.ProxyEntity.Companion.TYPE_VMESS
import com.fr.husi.database.ProxyEntity.Companion.TYPE_WG
import com.fr.husi.repository.resolveRepository
import com.fr.husi.resources.*
import kotlinx.coroutines.runBlocking

fun ProxyEntity.displayType(): String = when (type) {
    TYPE_SOCKS -> socksBean!!.protocolName()
    TYPE_HTTP -> if (httpBean!!.isTLS) "HTTPS" else "HTTP"
    TYPE_SS -> "Shadowsocks"
    TYPE_SNELL -> "Snell"
    TYPE_VMESS -> "VMess"
    TYPE_VLESS -> "VLESS"
    TYPE_TROJAN -> "Trojan"
    TYPE_MIERU -> "Mieru"
    TYPE_NAIVE -> "Naïve"
    TYPE_HYSTERIA -> "Hysteria" + hysteriaBean!!.protocolVersion
    TYPE_SSH -> "SSH"
    TYPE_WG -> "WireGuard"
    TYPE_OPENCONNECT -> "OpenConnect"
    TYPE_OPENVPN -> "OpenVPN"
    TYPE_IKEV2 -> "IKEv2"
    TYPE_SSTP -> "SSTP"
    TYPE_MASQUE -> "MASQUE"
    TYPE_TAILSCALE -> "Tailscale"
    TYPE_TAILCAT -> "Tailcat"
    TYPE_TUIC -> "TUIC"
    TYPE_JUICITY -> "Juicity"
    TYPE_SHADOWTLS -> "ShadowTLS"
    TYPE_DIRECT -> "Direct"
    TYPE_ANYTLS -> "AnyTLS"
    TYPE_SHADOWQUIC -> shadowQUICBean!!.displayType()
    TYPE_PROXY_SET -> proxySetBean!!.displayType()
    TYPE_TRUST_TUNNEL -> "Trust Tunnel"
    TYPE_CHAIN -> runBlocking {
        resolveRepository().getString(Res.string.proxy_chain)
    }
    TYPE_CONFIG -> configBean!!.displayType()
    TYPE_CUSTOM_PLUGIN -> runBlocking {
        resolveRepository().getString(Res.string.custom_plugin)
    }
    else -> "Undefined type $type"
}
