package com.rnfverse.rnfmusic.notifications

import com.rnfverse.domain.data.entities.NotificationEntity
import com.rnfverse.domain.extension.epochMillisToLocalDateTime
import com.rnfverse.domain.extension.now
import com.rnfverse.domain.repository.CommonRepository
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

data class RemoteAnnouncement(
    val id: String,
    val title: String,
    val message: String,
    val link: String?,
    val createdAtMs: Long,
)

object AnnouncementsBridge {
    /** Platform hook fetching read-only documents from Firestore `/announcements`. */
    var fetchAll: (suspend () -> List<RemoteAnnouncement>)? = null
}

/**
 * Pulls admin-authored announcements from Firestore `/announcements` into the local
 * Notifications database (shown under **Updates** on both Android & Desktop).
 * Uses `link` (or `rnfmusic://announcement/<id>` when no URL is given) to deduplicate so each
 * announcement is added exactly once even if the user deletes it later? — wait: if already stored,
 * it won't be duplicated while present.
 */
suspend fun syncFirestoreAnnouncements(commonRepository: CommonRepository) {
    val fetcher = AnnouncementsBridge.fetchAll ?: return
    val items = runCatching { fetcher() }.getOrNull().orEmpty()
    if (items.isEmpty()) return
    items.sortedBy { it.createdAtMs }.forEach { item ->
        val dedupLink = item.link?.takeIf { it.isNotBlank() } ?: "rnfmusic://announcement/${item.id}"
        if (!commonRepository.isNotificationExists(dedupLink)) {
            commonRepository.insertNotification(
                NotificationEntity(
                    channelId = "",
                    name = item.title,
                    type = NotificationEntity.TYPE_BLOG,
                    link = dedupLink,
                    description = item.message,
                    time = if (item.createdAtMs > 0L) epochMillisToLocalDateTime(item.createdAtMs) else now(),
                ),
            )
        }
    }
}

/** Parses Firestore REST `GET .../documents/announcements` JSON into [RemoteAnnouncement] items. */
@OptIn(ExperimentalTime::class)
fun parseFirestoreAnnouncements(body: String): List<RemoteAnnouncement> {
    val root = runCatching { Json.parseToJsonElement(body) as? JsonObject }.getOrNull() ?: return emptyList()
    val docs = root["documents"] as? JsonArray ?: return emptyList()
    return docs.mapNotNull { elem ->
        val doc = elem as? JsonObject ?: return@mapNotNull null
        val name = (doc["name"] as? JsonPrimitive)?.content ?: return@mapNotNull null
        val id = name.substringAfterLast('/').takeIf { it.isNotBlank() } ?: return@mapNotNull null
        val fields = doc["fields"] as? JsonObject ?: return@mapNotNull null
        val enabled = ((fields["enabled"] as? JsonObject)?.get("booleanValue") as? JsonPrimitive)?.content?.toBooleanStrictOrNull() ?: true
        if (!enabled) return@mapNotNull null
        val title = ((fields["title"] as? JsonObject)?.get("stringValue") as? JsonPrimitive)?.content?.trim().orEmpty()
        if (title.isBlank()) return@mapNotNull null
        val message = ((fields["message"] as? JsonObject)?.get("stringValue") as? JsonPrimitive)?.content?.trim().orEmpty()
        val link = ((fields["link"] as? JsonObject)?.get("stringValue") as? JsonPrimitive)?.content?.trim()?.takeIf { it.isNotBlank() }
        val explicitMs = ((fields["createdAtMs"] as? JsonObject)?.get("integerValue") as? JsonPrimitive)?.content?.toLongOrNull()
        val createTimeIso = (doc["createTime"] as? JsonPrimitive)?.content
        val createdAtMs =
            explicitMs
                ?: createTimeIso?.let { runCatching { Instant.parse(it).toEpochMilliseconds() }.getOrNull() }
                ?: 0L
        RemoteAnnouncement(
            id = id,
            title = title,
            message = message,
            link = link,
            createdAtMs = createdAtMs,
        )
    }
}
