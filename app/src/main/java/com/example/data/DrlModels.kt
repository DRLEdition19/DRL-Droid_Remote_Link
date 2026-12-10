package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class DrlHostNode(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val deviceId: String = "",
    val deviceModel: String = "",
    val serverStatus: String = "STANDBY",
    val directAccessLink: String = "",
    val localLanUrl: String = "",
    val batteryLevel: Long = 100L,
    val batteryTempCelsius: Double = 30.0,
    val freeRamMb: Long = 4096L,
    val totalRamMb: Long = 8192L,
    val networkLatencyMs: Long = 12L,
    val activeVirtualDisplays: Long = 0L,
    val videoResolution: String = "1080p",
    val targetFps: Long = 60L,
    val bitrateMbps: Long = 6L,
    val preferredCodec: String = "H.264 Hardware",
    val remoteAudioEnabled: Boolean = true,
    val mutePhoneSpeaker: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DrlWhitelistedApp(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val packageName: String = "",
    val appName: String = "",
    val category: String = "Utilitários",
    val allowedRemote: Boolean = true,
    val favorite: Boolean = false,
    val preferredOrientation: String = "PORTRAIT",
    val accentColorHex: String = "#00E5FF",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DrlVirtualSession(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val packageName: String = "",
    val appName: String = "",
    val virtualDisplayId: Long = 100L,
    val resolution: String = "1080x1920",
    val orientation: String = "PORTRAIT",
    val currentFps: Long = 60L,
    val estimatedRamMb: Long = 280L,
    val bitrateKbps: Long = 6000L,
    val sessionState: String = "STREAMING",
    val webrtcOfferSdp: String = "",
    val webrtcAnswerSdp: String = "",
    val iceState: String = "CONNECTED",
    val lastInputAction: String = "DISPLAY_READY",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class DrlHostSettings(
    val videoResolution: String = "1080p",
    val targetFps: Int = 60,
    val bitrateMbps: Int = 6,
    val adaptiveBitrate: Boolean = true,
    val preferredCodec: String = "H.264 Hardware",
    val remoteAudioEnabled: Boolean = true,
    val mutePhoneSpeaker: Boolean = true,
    val autoStartOnBoot: Boolean = true,
    val lowBatteryCutoffPercent: Int = 15,
    val lowLatencyWifiLock: Boolean = true,
    val screenOffPowerSaving: Boolean = true,
    val requirePinLock: Boolean = false,
    val pinCode: String = "2026",
    val bidirectionalClipboard: Boolean = true,
    val autoLockTimeoutMinutes: Int = 15,
    val stunServerUrl: String = "stun:stun.l.google.com:19302",
    val turnServerUrl: String = "turn:relay.drl-remote.io:3478",
    val turnUsername: String = "drl_webrtc_node",
    val turnCredential: String = "drl_ultra_low_latency_key",
    val streamPriorityMode: String = "Menor Latência (Ultra-Fast)"
)
