package com.fr.husi.ui.dashboard

import com.fr.husi.core.chainLabel
import com.fr.husi.core.formatConnectionTime
import com.fr.husi.core.inboundLabel
import com.fr.husi.core.matchedRuleOrFinal
import com.fr.husi.core.outboundLabel
import com.fr.husi.core.processNames
import com.fr.husi.core.processUid
import com.fr.husi.ktx.emptyAsNull
import com.fr.husi.proto.daemon.Connection

fun Connection.toDetailState(): ConnectionDetailState {
    return ConnectionDetailState(
        uuid = id,
        inbound = inboundLabel(),
        ipVersion = ipVersion.takeIf { it > 0 }?.toShort(),
        network = network,
        uploadTotal = uplinkTotal,
        downloadTotal = downlinkTotal,
        startedAt = formatConnectionTime(createdAt),
        closedAt = formatConnectionTime(closedAt),
        src = source,
        dst = destination,
        host = domain,
        matchedRule = matchedRuleOrFinal(),
        outbound = outboundLabel(),
        chain = chainLabel(),
        protocol = protocol.emptyAsNull(),
        processes = processNames(),
        uid = processUid(),
    )
}
