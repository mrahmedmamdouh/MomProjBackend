package com.evelolvetech.data.repository.api.admin

import com.evelolvetech.data.models.*

interface TherapyEventRepository {
    suspend fun create(event: TherapyEvent): Boolean
    suspend fun getById(id: String): TherapyEvent?
    suspend fun getPublished(page: Int = 0, size: Int = 20): List<TherapyEvent>
    suspend fun getUpcoming(page: Int = 0, size: Int = 20): List<TherapyEvent>
    suspend fun getAll(page: Int = 0, size: Int = 50): List<TherapyEvent>
    suspend fun update(id: String, event: TherapyEvent): Boolean
    suspend fun updateStatus(id: String, status: String): Boolean
    suspend fun incrementAttendees(id: String): Boolean
    suspend fun decrementAttendees(id: String): Boolean
    suspend fun delete(id: String): Boolean
}

interface EventRegistrationRepository {
    suspend fun create(reg: EventRegistration): Boolean
    suspend fun getByEventId(eventId: String, page: Int = 0, size: Int = 50): List<EventRegistration>
    suspend fun getByMomId(momId: String): List<EventRegistration>
    suspend fun getByEventAndMom(eventId: String, momId: String): EventRegistration?
    suspend fun updateStatus(id: String, status: String): Boolean
    suspend fun countByEvent(eventId: String): Long
    suspend fun delete(id: String): Boolean
}

interface PrivateSessionRepository {
    suspend fun create(session: PrivateSession): Boolean
    suspend fun getById(id: String): PrivateSession?
    suspend fun getByDoctorId(doctorId: String, page: Int = 0, size: Int = 50): List<PrivateSession>
    suspend fun getByMomId(momId: String, page: Int = 0, size: Int = 50): List<PrivateSession>
    suspend fun getByDoctorAndStatus(doctorId: String, status: String): List<PrivateSession>
    suspend fun update(id: String, session: PrivateSession): Boolean
    suspend fun updateStatus(id: String, status: String): Boolean
    suspend fun countCompletedByMom(momId: String): Long
    suspend fun delete(id: String): Boolean
}

interface SubscriptionRepository {
    suspend fun create(sub: Subscription): Boolean
    suspend fun getByMomId(momId: String): Subscription?
    suspend fun update(id: String, sub: Subscription): Boolean
    suspend fun updateStatus(id: String, status: String): Boolean
    suspend fun getActive(page: Int = 0, size: Int = 50): List<Subscription>
    suspend fun getExpiring(beforeTimestamp: Long): List<Subscription>
    suspend fun countByStatus(status: String): Long
    suspend fun delete(id: String): Boolean
}
