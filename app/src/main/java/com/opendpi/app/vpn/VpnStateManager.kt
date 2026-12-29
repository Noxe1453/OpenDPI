package com.opendpi.app.vpn

import com.opendpi.app.model.ConnectionStatus
import com.opendpi.app.model.DnsQueryLog
import com.opendpi.app.model.DnsQueryOutcome
import com.opendpi.app.model.LogEntry
import com.opendpi.app.model.NetworkKind
import com.opendpi.app.model.TrafficStats
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class VpnRuntimeState(
    val status: ConnectionStatus = ConnectionStatus.DISCONNECTED,
    val activeProfileId: String = "",
    val activeProfileName: String = "",
    val activeDnsLabel: String = "",
    val networkKind: NetworkKind = NetworkKind.OTHER,
    val activeSocksPort: Int = -1,
    val activeDohPort: Int = -1,
    val blockedAdsCount: Long = 0L,
    val livePingMs: Long? = null,
    val connectedSinceMs: Long? = null,
    val stats: TrafficStats = TrafficStats(),
    val errorMessage: String? = null
)

object VpnStateManager {
    private const val MAX_LOGS = 300
    private const val MAX_DNS_LOGS = 120
    private const val MAX_SPARKLINE_POINTS = 32
    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.US)

    private val _state = MutableStateFlow(VpnRuntimeState())
    val state: StateFlow<VpnRuntimeState> = _state.asStateFlow()

    private val _logs = MutableStateFlow<List<LogEntry>>(emptyList())
    val logs: StateFlow<List<LogEntry>> = _logs.asStateFlow()

    private val _dnsQueries = MutableStateFlow<List<DnsQueryLog>>(emptyList())
    val dnsQueries: StateFlow<List<DnsQueryLog>> = _dnsQueries.asStateFlow()

    private val _pingHistory = MutableStateFlow<List<Long>>(emptyList())
    val pingHistory: StateFlow<List<Long>> = _pingHistory.asStateFlow()

    private val _rxHistory = MutableStateFlow<List<Long>>(emptyList())
    val rxHistory: StateFlow<List<Long>> = _rxHistory.asStateFlow()

    fun setStatus(
        status: ConnectionStatus,
        profileId: String = _state.value.activeProfileId,
        profileName: String = _state.value.activeProfileName,
        dnsLabel: String = _state.value.activeDnsLabel,
        networkKind: NetworkKind = _state.value.networkKind,
        socksPort: Int = _state.value.activeSocksPort,
        dohPort: Int = _state.value.activeDohPort,
        errorMessage: String? = null
    ) {
        _state.update { prev ->
            val disconnected = status == ConnectionStatus.DISCONNECTED || status == ConnectionStatus.ERROR
            prev.copy(
                status = status,
                activeProfileId = if (disconnected) "" else profileId,
                activeProfileName = profileName,
                activeDnsLabel = dnsLabel,
                networkKind = networkKind,
                activeSocksPort = if (disconnected) -1 else socksPort,
                activeDohPort = if (disconnected) -1 else dohPort,
                blockedAdsCount = if (disconnected) 0L else prev.blockedAdsCount,
                livePingMs = if (disconnected) null else prev.livePingMs,
                connectedSinceMs = when (status) {
                    ConnectionStatus.CONNECTED -> prev.connectedSinceMs ?: System.currentTimeMillis()
                    ConnectionStatus.DISCONNECTED, ConnectionStatus.ERROR -> null
                    else -> prev.connectedSinceMs
                },
                stats = if (status == ConnectionStatus.DISCONNECTED) TrafficStats() else prev.stats,
                errorMessage = errorMessage
            )
        }
        if (status == ConnectionStatus.DISCONNECTED || status == ConnectionStatus.ERROR) {
            _pingHistory.value = emptyList()
            _rxHistory.value = emptyList()
        }
    }

    fun updateNetworkKind(kind: NetworkKind) {
        _state.update { it.copy(networkKind = kind) }
    }

    fun updateStats(stats: TrafficStats) {
        _state.update { it.copy(stats = stats) }
        _rxHistory.update { list ->
            val next = list + stats.rxBytesPerSec
            if (next.size > MAX_SPARKLINE_POINTS) next.drop(next.size - MAX_SPARKLINE_POINTS) else next
        }
    }

    fun updateBlockedAdsCount(count: Long) {
        _state.update { it.copy(blockedAdsCount = count) }
    }

    fun updateLivePing(ms: Long?) {
        _state.update { it.copy(livePingMs = ms) }
        if (ms != null) {
            _pingHistory.update { list ->
                val next = list + ms
                if (next.size > MAX_SPARKLINE_POINTS) next.drop(next.size - MAX_SPARKLINE_POINTS) else next
            }
        }
    }

    fun recordDnsQuery(domain: String, outcome: DnsQueryOutcome, latencyMs: Long) {
        val ts = synchronized(timeFormat) { timeFormat.format(Date()) }
        val entry = DnsQueryLog(timestamp = ts, domain = domain, outcome = outcome, latencyMs = latencyMs)
        _dnsQueries.update { current ->
            val next = current + entry
            if (next.size > MAX_DNS_LOGS) next.drop(next.size - MAX_DNS_LOGS) else next
        }
    }

    fun clearDnsQueries() {
        _dnsQueries.value = emptyList()
    }

    fun log(message: String, level: String = "INFO") {
        val ts = synchronized(timeFormat) { timeFormat.format(Date()) }
        val entry = LogEntry(timestamp = ts, level = level, message = message)
        _logs.update { current ->
            val next = current + entry
            if (next.size > MAX_LOGS) next.drop(next.size - MAX_LOGS) else next
        }
    }

    fun clearLogs() {
        _logs.value = emptyList()
    }
}
