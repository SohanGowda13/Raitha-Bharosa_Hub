package com.raithabharosa.hub.data.repository

import android.content.Context
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.ServerValue
import com.google.firebase.database.ValueEventListener
import com.google.firebase.database.database
import com.raithabharosa.hub.data.local.FarmerProfile
import com.raithabharosa.hub.data.model.ChatAlert
import com.raithabharosa.hub.data.model.ChatMessage
import com.raithabharosa.hub.data.model.ChatRole
import com.raithabharosa.hub.data.model.CropLog
import com.raithabharosa.hub.data.model.FirebaseChatRecord
import com.raithabharosa.hub.data.model.FirebaseFieldData
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

interface FirebaseSyncRepository {
    val isConfigured: Boolean
    fun bindProfile(profile: FarmerProfile?)
    suspend fun syncProfile(profile: FarmerProfile)
    suspend fun updateSoilData(
        moisture: Float,
        npk: Map<String, Int>,
        sowingIndex: Int,
        weatherSignal: String = "",
    )

    suspend fun saveCropHistory(log: CropLog)
    fun getLiveDashboardData(): Flow<FirebaseFieldData?>
    fun observeChatMessages(): Flow<List<ChatMessage>>
    fun createChatMessageKey(): String?
    suspend fun saveChatMessage(key: String, message: ChatMessage)
}

class OptionalFirebaseSyncRepository(
    context: Context,
) : FirebaseSyncRepository {
    private val activeUserId = MutableStateFlow(DefaultUid)
    private val firebaseApp = runCatching { FirebaseApp.initializeApp(context) }.getOrNull()

    override val isConfigured: Boolean = firebaseApp != null

    init {
        if (isConfigured) {
            runCatching {
                Firebase.database.setPersistenceEnabled(true)
            }
        }
    }

    override fun bindProfile(profile: FarmerProfile?) {
        activeUserId.value = profile.toFirebaseUid()
        if (isConfigured) {
            userRoot(activeUserId.value).child("profile").keepSynced(true)
            userRoot(activeUserId.value).child("field_data").keepSynced(true)
            userRoot(activeUserId.value).child("chats").keepSynced(true)
            userRoot(activeUserId.value).child("history").keepSynced(true)
        }
    }

    override suspend fun syncProfile(profile: FarmerProfile) {
        if (!isConfigured) return
        bindProfile(profile)
        val profileNode = userRoot(activeUserId.value).child("profile")
        profileNode.updateChildren(
            mapOf(
                "name" to profile.name,
                "languageTag" to profile.languageTag,
                "primaryCrop" to profile.primaryCrop,
                "updatedAt" to ServerValue.TIMESTAMP,
            ),
        ).awaitUnit()
    }

    override suspend fun updateSoilData(
        moisture: Float,
        npk: Map<String, Int>,
        sowingIndex: Int,
        weatherSignal: String,
    ) {
        if (!isConfigured) return
        userRoot(activeUserId.value).child("field_data").updateChildren(
            mapOf(
                "moisture" to moisture,
                "sowingIndex" to sowingIndex,
                "nitrogen" to (npk["nitrogen"] ?: 0),
                "phosphorus" to (npk["phosphorus"] ?: 0),
                "potassium" to (npk["potassium"] ?: 0),
                "weatherSignal" to weatherSignal,
                "updatedAt" to ServerValue.TIMESTAMP,
            ),
        ).awaitUnit()
    }

    override suspend fun saveCropHistory(log: CropLog) {
        if (!isConfigured) return
        val key = userRoot(activeUserId.value).child("history").push().key ?: return
        userRoot(activeUserId.value).child("history").child(key).setValue(
            mapOf(
                "seasonLabel" to log.seasonLabel,
                "cropKey" to log.cropKey,
                "yieldSummary" to log.yieldSummary,
                "notes" to log.notes,
                "timestamp" to ServerValue.TIMESTAMP,
            ),
        ).awaitUnit()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun getLiveDashboardData(): Flow<FirebaseFieldData?> {
        if (!isConfigured) return emptyFlow()
        return activeUserId.flatMapLatest { uid ->
            callbackFlow {
                val ref = userRoot(uid).child("field_data")
                ref.keepSynced(true)
                val listener = object : ValueEventListener {
                    override fun onDataChange(snapshot: DataSnapshot) {
                        trySend(snapshot.getValue(FirebaseFieldData::class.java))
                    }

                    override fun onCancelled(error: DatabaseError) {
                        close(error.toException())
                    }
                }
                ref.addValueEventListener(listener)
                awaitClose { ref.removeEventListener(listener) }
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeChatMessages(): Flow<List<ChatMessage>> {
        if (!isConfigured) return emptyFlow()
        return activeUserId.flatMapLatest { uid ->
            callbackFlow {
                val ref = userRoot(uid).child("chats")
                ref.keepSynced(true)
                val listener = object : ValueEventListener {
                    override fun onDataChange(snapshot: DataSnapshot) {
                        val messages = snapshot.children.mapNotNull { child ->
                            val record = child.getValue(FirebaseChatRecord::class.java) ?: return@mapNotNull null
                            ChatMessage(
                                id = child.key.hashCode().toLong(),
                                role = if (record.sender == "farmer") {
                                    ChatRole.USER
                                } else {
                                    ChatRole.ASSISTANT
                                },
                                text = record.text,
                                alert = if (!record.alertTitle.isNullOrBlank() && !record.alertSummary.isNullOrBlank()) {
                                    ChatAlert(
                                        title = record.alertTitle,
                                        summary = record.alertSummary,
                                    )
                                } else {
                                    null
                                },
                                timestamp = record.timestamp.takeIf { it > 0L } ?: System.currentTimeMillis(),
                                senderId = record.senderId,
                                syncKey = child.key,
                            )
                        }.sortedBy { it.timestamp }
                        trySend(messages)
                    }

                    override fun onCancelled(error: DatabaseError) {
                        close(error.toException())
                    }
                }
                ref.orderByChild("timestamp").addValueEventListener(listener)
                awaitClose { ref.removeEventListener(listener) }
            }
        }
    }

    override fun createChatMessageKey(): String? {
        if (!isConfigured) return null
        return userRoot(activeUserId.value).child("chats").push().key
    }

    override suspend fun saveChatMessage(key: String, message: ChatMessage) {
        if (!isConfigured) return
        val record = mutableMapOf<String, Any>(
            "text" to message.text,
            "sender" to if (message.role == ChatRole.USER) "farmer" else "bot",
            "senderId" to message.senderId,
            "timestamp" to ServerValue.TIMESTAMP,
        )
        message.alert?.let {
            record["alertTitle"] = it.title
            record["alertSummary"] = it.summary
        }
        userRoot(activeUserId.value).child("chats").child(key).setValue(record).awaitUnit()
    }

    private fun userRoot(uid: String): DatabaseReference {
        return Firebase.database.getReference("users").child(uid)
    }

    private suspend fun com.google.android.gms.tasks.Task<Void>.awaitUnit() {
        suspendCancellableCoroutine<Unit> { continuation ->
            addOnCompleteListener { task ->
                val exception = task.exception
                if (exception != null) {
                    continuation.resumeWithException(exception)
                } else {
                    continuation.resume(Unit)
                }
            }
        }
    }

    private fun FarmerProfile?.toFirebaseUid(): String {
        val name = this?.name
            ?.trim()
            ?.lowercase()
            ?.replace("[^a-z0-9]+".toRegex(), "-")
            ?.trim('-')
        return if (name.isNullOrBlank()) DefaultUid else "local-$name"
    }

    private companion object {
        const val DefaultUid = "local-demo-user"
    }
}
