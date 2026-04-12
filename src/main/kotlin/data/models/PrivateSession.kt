package com.evelolvetech.data.models

import kotlinx.serialization.Serializable
import org.bson.codecs.pojo.annotations.BsonId
import org.bson.types.ObjectId

enum class PrivateSessionStatus { REQUESTED, CONFIRMED, SCHEDULED, IN_PROGRESS, COMPLETED, CANCELLED, REJECTED }

@Serializable
data class PrivateSession(
    @BsonId
    val id: String = ObjectId().toString(),
    val doctorId: String,
    val doctorName: String,
    val doctorSpecialization: String = "",
    val momId: String,
    val momName: String,
    val sessionType: String = SessionType.ONLINE_VIDEO.name,
    val title: String = "Private Therapy Session",
    val notes: String = "",
    val scheduledAt: Long,
    val durationMinutes: Int = 50,
    val meetingUrl: String? = null,
    val venue: SessionVenue? = null,
    val status: String = PrivateSessionStatus.REQUESTED.name,
    val momRating: Int? = null,
    val momFeedback: String? = null,
    val doctorNotes: String? = null,
    val requiresSubscription: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
