// Updated VoxStageRepository helpers for DirectThread safe deserialization & DM_DEBUG logging
// Paste `toSafeDirectThread` inside `class VoxStageRepository` and replace `observeMyDirectThreads`.

    private fun DocumentSnapshot.toSafeDirectThread(
        behavior: DocumentSnapshot.ServerTimestampBehavior = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
    ): DirectThread? {
        if (!exists()) return null
        val direct = runCatching {
            toObject(DirectThread::class.java, behavior)
        }.onFailure { err ->
            Log.w(TAG, "DM_DEBUG toObject failed for doc=$id (${err.javaClass.simpleName}): ${err.message}")
        }.getOrNull()
        if (direct != null) {
            return if (direct.id.isBlank()) direct.copy(id = id) else direct
        }
        val raw = data ?: return null
        fun str(key: String, default: String = ""): String =
            (raw[key] as? String)?.trim() ?: default
        fun bool(key: String, default: Boolean = false): Boolean =
            (raw[key] as? Boolean) ?: default
        fun lng(key: String, default: Long = 0L): Long =
            (raw[key] as? Number)?.toLong() ?: default
        fun intVal(key: String, default: Int = 0): Int =
            (raw[key] as? Number)?.toInt() ?: default
        fun strList(key: String): List<String> =
            (raw[key] as? List<*>)?.mapNotNull { (it as? String)?.takeIf { s -> s.isNotBlank() } }.orEmpty()
        fun strMap(key: String): Map<String, String> {
            val map = raw[key] as? Map<*, *> ?: return emptyMap()
            return buildMap {
                map.forEach { (k, v) ->
                    val keyStr = (k as? String)?.takeIf { it.isNotBlank() } ?: return@forEach
                    val valStr = (v as? String)?.trim() ?: return@forEach
                    put(keyStr, valStr)
                }
            }
        }
        fun longMap(key: String): Map<String, Long> {
            val map = raw[key] as? Map<*, *> ?: return emptyMap()
            return buildMap {
                map.forEach { (k, v) ->
                    val keyStr = (k as? String)?.takeIf { it.isNotBlank() } ?: return@forEach
                    val valNum = (v as? Number)?.toLong() ?: return@forEach
                    put(keyStr, valNum)
                }
            }
        }
        fun ts(key: String): Timestamp? {
            runCatching { getTimestamp(key, behavior) }.getOrNull()?.let { return it }
            val value = raw[key]
            return when (value) {
                is Timestamp -> value
                is Number -> {
                    val millis = value.toLong()
                    if (millis > 0L) Timestamp(millis / 1000L, ((millis % 1000L) * 1_000_000L).toInt()) else null
                }
                else -> null
            }
        }
        Log.w(TAG, "DM_DEBUG used fallback parser for DirectThread doc=$id")
        return DirectThread(
            id = id,
            participantIds = strList("participantIds"),
            isGroup = bool("isGroup", false),
            groupName = str("groupName"),
            creatorId = str("creatorId"),
            hostId = str("hostId"),
            groupAdminId = str("groupAdminId"),
            adminId = str("adminId"),
            companyOwnerId = str("companyOwnerId"),
            participantNamesById = strMap("participantNamesById"),
            kickedUserIds = strList("kickedUserIds"),
            mutedUserIds = strList("mutedUserIds"),
            bannedUserIds = strList("bannedUserIds"),
            blockedByUserIds = strList("blockedByUserIds"),
            userAId = str("userAId"),
            userAName = str("userAName"),
            userAColorHex = str("userAColorHex", "#0088FF").ifBlank { "#0088FF" },
            userATier = str("userATier", StaffTier.USER.name).ifBlank { StaffTier.USER.name },
            userBId = str("userBId"),
            userBName = str("userBName"),
            userBColorHex = str("userBColorHex", "#0088FF").ifBlank { "#0088FF" },
            userBTier = str("userBTier", StaffTier.USER.name).ifBlank { StaffTier.USER.name },
            lastMessageText = str("lastMessageText"),
            lastMessageSenderId = str("lastMessageSenderId"),
            lastSenderId = str("lastSenderId"),
            lastSenderName = str("lastSenderName"),
            unreadByUserIds = strList("unreadByUserIds"),
            pttEnabledUserIds = strList("pttEnabledUserIds"),
            pttDndUserIds = strList("pttDndUserIds"),
            pttListenOnlyUserIds = strList("pttListenOnlyUserIds"),
            readTimestampsByUserId = longMap("readTimestampsByUserId"),
            talkStreakCount = intVal("talkStreakCount", 0),
            talkStreakLastMutualDay = str("talkStreakLastMutualDay"),
            lastMessageDayByUserId = strMap("lastMessageDayByUserId"),
            voxOfficial = bool("voxOfficial", false),
            createdAt = ts("createdAt"),
            updatedAt = ts("updatedAt")
        )
    }

    fun observeMyDirectThreads(userId: String): Flow<List<DirectThread>> = flow {
        val uid = requireUserId()
        require(uid == userId) { "Cross-user direct thread observation denied." }
        val path = "directThreads"
        emitAll(
            db.collection("directThreads")
                .whereArrayContains("participantIds", userId)
                .snapshots()
                .map { snap ->
                    Log.w(
                        TAG,
                        "DM_DEBUG uid=$userId rawDocs=${snap.documents.size} fromCache=${snap.metadata.isFromCache}"
                    )
                    val threads = runCatching {
                        snap.documents.mapNotNull { doc ->
                            runCatching { doc.toSafeDirectThread(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                                .onFailure { err ->
                                    Log.w(TAG, "Skipping malformed DirectThread doc=${doc.id}", err)
                                }
                                .getOrNull()
                        }.sortedByDescending { it.updatedAt ?: Timestamp(0, 0) }
                    }.onFailure { err ->
                        Log.e(TAG, "DM_DEBUG failed to map threads", err)
                    }.getOrElse { emptyList() }
                    Log.w(TAG, "DM_DEBUG mappedThreads=${threads.size}")
                    runCatching { DirectChatFastCache.putThreads(userId, threads) }
                    threads
                }
                .catch { error ->
                    val unwrapped = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(unwrapped, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }
