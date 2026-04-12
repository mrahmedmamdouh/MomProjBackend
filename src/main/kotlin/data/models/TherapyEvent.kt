package com.evelolvetech.data.models

import kotlinx.serialization.Serializable
import org.bson.codecs.pojo.annotations.BsonId
import org.bson.types.ObjectId

enum class EventType { ONLINE, PHYSICAL }
enum class EventStatus { DRAFT, PUBLISHED, ONGOING, COMPLETED, CANCELLED }

@Serializable
data class TherapyEvent(
    @BsonId
    val id: String = ObjectId().toString(),
    val title: String,
    val titleAr: String = "",
    val description: String,
    val descriptionAr: String = "",
    val eventType: String = EventType.PHYSICAL.name,
    val topic: String = "",
    val speakers: List<EventSpeaker> = emptyList(),
    val scheduledAt: Long,
    val endAt: Long = 0,
    val durationMinutes: Int = 120,
    val venueId: String? = null,
    val venue: SessionVenue? = null,
    val onlineLink: String? = null,
    val coverImageUrl: String = "",
    val maxAttendees: Int = 100,
    val currentAttendees: Int = 0,
    val isFree: Boolean = true,
    val ticketPrice: Double = 0.0,
    val status: String = EventStatus.DRAFT.name,
    val tags: List<String> = emptyList(),
    val targetAudience: String = "ALL_MOMS",
    val isPublic: Boolean = true,
    val createdBy: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
data class EventSpeaker(
    val name: String,
    val title: String = "",
    val specialization: String = "",
    val bio: String = "",
    val photoUrl: String = "",
    val isExternal: Boolean = false,
    val doctorId: String? = null
)

@Serializable
data class EventRegistration(
    @BsonId
    val id: String = ObjectId().toString(),
    val eventId: String,
    val momId: String,
    val momName: String,
    val status: String = "REGISTERED",
    val attendedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)
