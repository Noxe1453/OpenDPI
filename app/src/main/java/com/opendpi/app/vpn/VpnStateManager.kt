package com.opendpi.app.vpn

import com.opendpi.app.model.ConnectionStatus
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
    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.US)

    private val _state = MutableStateFlow(VpnRuntimeState())
    val state: StateFlow<VpnRuntimeState> = _state.asStateFlow()

    private val _logs = MutableStateFlow<List<LogEntry>>(emptyList())
    val logs: StateFlow<List<LogEntry>> = _logs.asStateFlow()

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
    }

    fun updateNetworkKind(kind: NetworkKind) {
        _state.update { it.copy(networkKind = kind) }
    }

    fun updateStats(stats: TrafficStats) {
        _state.update { it.copy(stats = stats) }
    }

    fun updateBlockedAdsCount(count: Long) {
        _state.update { it.copy(blockedAdsCount = count) }
    }

    fun updateLivePing(ms: Long?) {
        _state.update { it.copy(livePingMs = ms) }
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
