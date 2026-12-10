package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class DrlFirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Usuário deve estar autenticado com Google antes de acessar o Cloud Firestore.")
    }

    // 1. Observação em Tempo Real do Host Node (/users/{userId}/hosts)
    fun observeHostNodes(userId: String): Flow<List<DrlHostNode>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "UID de sessão divergente." }
        val path = "users/$uid/hosts"
        emitAll(
            db.collection("users").document(uid).collection("hosts")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        DrlHostNode::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    // 2. Observação em Tempo Real dos Aplicativos Liberados (/users/{userId}/apps)
    fun observeWhitelistedApps(userId: String): Flow<List<DrlWhitelistedApp>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "UID de sessão divergente." }
        val path = "users/$uid/apps"
        emitAll(
            db.collection("users").document(uid).collection("apps")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        DrlWhitelistedApp::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    // 3. Observação em Tempo Real das Sessões Virtuais (/users/{userId}/sessions)
    fun observeVirtualSessions(userId: String): Flow<List<DrlVirtualSession>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "UID de sessão divergente." }
        val path = "users/$uid/sessions"
        emitAll(
            db.collection("users").document(uid).collection("sessions")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        DrlVirtualSession::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    // 4. Sincronizar ou Atualizar Host Node (respeitando createdAt imutável em updates)
    suspend fun upsertHostNode(host: DrlHostNode): Result<Unit> {
        val safeDeviceId = host.deviceId.replace(Regex("[^a-zA-Z0-9_.\\-]"), "_").take(120).ifBlank { "drl_host_default" }
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/hosts/$safeDeviceId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("hosts").document(safeDeviceId)
            docPath = docRef.path
            val existingSnap = docRef.get().await()

            val clampedBattery = host.batteryLevel.coerceIn(0L, 100L)
            val clampedTemp = host.batteryTempCelsius.coerceIn(-20.0, 100.0)
            val clampedFreeRam = host.freeRamMb.coerceIn(0L, 131072L)
            val clampedTotalRam = host.totalRamMb.coerceIn(128L, 131072L)
            val clampedLatency = host.networkLatencyMs.coerceIn(0L, 10000L)
            val clampedDisplays = host.activeVirtualDisplays.coerceIn(0L, 32L)
            val validStatus = if (host.serverStatus in listOf("ONLINE", "STANDBY", "OFFLINE")) host.serverStatus else "STANDBY"
            val validRes = if (host.videoResolution in listOf("480p", "720p", "1080p", "Native")) host.videoResolution else "1080p"
            val validFps = if (host.targetFps == 30L || host.targetFps == 60L) host.targetFps else 60L
            val clampedBitrate = host.bitrateMbps.coerceIn(1L, 12L)
            val validCodec = if (host.preferredCodec in listOf("H.264 Hardware", "VP8")) host.preferredCodec else "H.264 Hardware"

            if (!existingSnap.exists()) {
                val createPayload = mapOf(
                    "ownerId" to uid,
                    "deviceId" to safeDeviceId,
                    "deviceModel" to host.deviceModel.take(120).ifBlank { "Android Host DRL" },
                    "serverStatus" to validStatus,
                    "directAccessLink" to host.directAccessLink.take(512).ifBlank { "http://127.0.0.1:8989" },
                    "localLanUrl" to host.localLanUrl.take(256).ifBlank { "http://127.0.0.1:8989" },
                    "batteryLevel" to clampedBattery,
                    "batteryTempCelsius" to clampedTemp,
                    "freeRamMb" to clampedFreeRam,
                    "totalRamMb" to clampedTotalRam,
                    "networkLatencyMs" to clampedLatency,
                    "activeVirtualDisplays" to clampedDisplays,
                    "videoResolution" to validRes,
                    "targetFps" to validFps,
                    "bitrateMbps" to clampedBitrate,
                    "preferredCodec" to validCodec,
                    "remoteAudioEnabled" to host.remoteAudioEnabled,
                    "mutePhoneSpeaker" to host.mutePhoneSpeaker,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(createPayload).await()
            } else {
                val updatePayload = mapOf(
                    "deviceModel" to host.deviceModel.take(120).ifBlank { "Android Host DRL" },
                    "serverStatus" to validStatus,
                    "directAccessLink" to host.directAccessLink.take(512).ifBlank { "http://127.0.0.1:8989" },
                    "localLanUrl" to host.localLanUrl.take(256).ifBlank { "http://127.0.0.1:8989" },
                    "batteryLevel" to clampedBattery,
                    "batteryTempCelsius" to clampedTemp,
                    "freeRamMb" to clampedFreeRam,
                    "totalRamMb" to clampedTotalRam,
                    "networkLatencyMs" to clampedLatency,
                    "activeVirtualDisplays" to clampedDisplays,
                    "videoResolution" to validRes,
                    "targetFps" to validFps,
                    "bitrateMbps" to clampedBitrate,
                    "preferredCodec" to validCodec,
                    "remoteAudioEnabled" to host.remoteAudioEnabled,
                    "mutePhoneSpeaker" to host.mutePhoneSpeaker,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    // 5. Sincronizar ou Atualizar App na Whitelist (/users/{userId}/apps/{packageName})
    suspend fun upsertWhitelistedApp(app: DrlWhitelistedApp): Result<Unit> {
        val safeDocId = app.packageName.replace(Regex("[^a-zA-Z0-9_.\\-]"), "_").take(128)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/apps/$safeDocId"
        return try {
            val uid = requireUserId()
            require(safeDocId.length >= 3) { "PackageName inválido" }
            val docRef = db.collection("users").document(uid).collection("apps").document(safeDocId)
            docPath = docRef.path
            val existingSnap = docRef.get().await()
            val validOrientation = if (app.preferredOrientation in listOf("PORTRAIT", "LANDSCAPE")) app.preferredOrientation else "PORTRAIT"

            if (!existingSnap.exists()) {
                val createPayload = mapOf(
                    "ownerId" to uid,
                    "packageName" to app.packageName.take(180),
                    "appName" to app.appName.take(120).ifBlank { app.packageName },
                    "category" to app.category.take(60).ifBlank { "Aplicativo" },
                    "allowedRemote" to app.allowedRemote,
                    "favorite" to app.favorite,
                    "preferredOrientation" to validOrientation,
                    "accentColorHex" to app.accentColorHex.take(16).ifBlank { "#00E5FF" },
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(createPayload).await()
            } else {
                val updatePayload = mapOf(
                    "appName" to app.appName.take(120).ifBlank { app.packageName },
                    "category" to app.category.take(60).ifBlank { "Aplicativo" },
                    "allowedRemote" to app.allowedRemote,
                    "favorite" to app.favorite,
                    "preferredOrientation" to validOrientation,
                    "accentColorHex" to app.accentColorHex.take(16).ifBlank { "#00E5FF" },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    // 6. Registrar Nova Sessão de VirtualDisplay (/users/{userId}/sessions/{sessionId})
    suspend fun createVirtualSession(sessionId: String, session: DrlVirtualSession): Result<Unit> {
        val safeSessionId = sessionId.replace(Regex("[^a-zA-Z0-9_.\\-]"), "_").take(120)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/sessions/$safeSessionId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("sessions").document(safeSessionId)
            docPath = docRef.path
            val safeDisplayId = session.virtualDisplayId.coerceIn(1L, 999999L)
            val validOrientation = if (session.orientation in listOf("PORTRAIT", "LANDSCAPE")) session.orientation else "PORTRAIT"
            val validState = if (session.sessionState in listOf("STARTING", "STREAMING", "PAUSED", "TERMINATED")) session.sessionState else "STREAMING"
            val validIce = if (session.iceState in listOf("NEW", "CHECKING", "CONNECTED", "COMPLETED", "DISCONNECTED")) session.iceState else "CONNECTED"

            val payload = mapOf(
                "ownerId" to uid,
                "packageName" to session.packageName.take(180),
                "appName" to session.appName.take(120).ifBlank { session.packageName },
                "virtualDisplayId" to safeDisplayId,
                "resolution" to session.resolution.take(32).ifBlank { "1080x1920" },
                "orientation" to validOrientation,
                "currentFps" to session.currentFps.coerceIn(0L, 120L),
                "estimatedRamMb" to session.estimatedRamMb.coerceIn(0L, 32768L),
                "bitrateKbps" to session.bitrateKbps.coerceIn(0L, 50000L),
                "sessionState" to validState,
                "webrtcOfferSdp" to session.webrtcOfferSdp.take(16384),
                "webrtcAnswerSdp" to session.webrtcAnswerSdp.take(16384),
                "iceState" to validIce,
                "lastInputAction" to session.lastInputAction.take(512),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    // 7. Atualizar Estado / Gestos / Orientação de Sessão Virtual
    suspend fun updateVirtualSession(
        sessionId: String,
        orientation: String? = null,
        resolution: String? = null,
        lastInputAction: String? = null,
        currentFps: Long? = null,
        sessionState: String? = null
    ): Result<Unit> {
        val safeSessionId = sessionId.replace(Regex("[^a-zA-Z0-9_.\\-]"), "_").take(120)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/sessions/$safeSessionId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("sessions").document(safeSessionId)
            docPath = docRef.path
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (orientation != null && orientation in listOf("PORTRAIT", "LANDSCAPE")) {
                updates["orientation"] = orientation
            }
            if (resolution != null) {
                updates["resolution"] = resolution.take(32)
            }
            if (lastInputAction != null) {
                updates["lastInputAction"] = lastInputAction.take(512)
            }
            if (currentFps != null) {
                updates["currentFps"] = currentFps.coerceIn(0L, 120L)
            }
            if (sessionState != null && sessionState in listOf("STARTING", "STREAMING", "PAUSED", "TERMINATED")) {
                updates["sessionState"] = sessionState
            }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // 8. Encerrar e Deletar Sessão Virtual do Firestore
    suspend fun deleteVirtualSession(sessionId: String): Result<Unit> {
        val safeSessionId = sessionId.replace(Regex("[^a-zA-Z0-9_.\\-]"), "_").take(120)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/sessions/$safeSessionId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("sessions").document(safeSessionId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
