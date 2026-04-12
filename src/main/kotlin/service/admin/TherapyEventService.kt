package com.evelolvetech.service.admin

import com.evelolvetech.data.models.*
import com.evelolvetech.data.repository.api.admin.*
import com.evelolvetech.data.repository.api.mom.MomRepository
import com.evelolvetech.data.responses.BasicApiResponse

class TherapyEventService(
    private val eventRepo: TherapyEventRepository,
    private val regRepo: EventRegistrationRepository,
    private val momRepo: MomRepository,
    private val auditLogRepo: AuditLogRepository
) {
    // === ADMIN ===
    suspend fun createEvent(event: TherapyEvent, adminId: String): BasicApiResponse<TherapyEvent> {
        if (event.title.isBlank()) return BasicApiResponse(success = false, message = "Title is required")
        val created = event.copy(createdBy = adminId)
        eventRepo.create(created)
        auditLogRepo.log(com.evelolvetech.data.models.admin.AuditLog(adminId = adminId, adminEmail = "", action = "CREATE_EVENT", targetType = "EVENT", targetId = created.id, details = "Created: ${created.title}"))
        return BasicApiResponse(success = true, data = created, message = "Event created")
    }

    suspend fun updateEvent(id: String, event: TherapyEvent, adminId: String): BasicApiResponse<TherapyEvent> {
        eventRepo.getById(id) ?: return BasicApiResponse(success = false, message = "Event not found")
        val updated = event.copy(id = id)
        eventRepo.update(id, updated)
        return BasicApiResponse(success = true, data = updated, message = "Event updated")
    }

    suspend fun publishEvent(id: String, adminId: String): BasicApiResponse<Unit> {
        eventRepo.updateStatus(id, EventStatus.PUBLISHED.name)
        return BasicApiResponse(success = true, message = "Event published")
    }

    suspend fun cancelEvent(id: String, adminId: String): BasicApiResponse<Unit> {
        eventRepo.updateStatus(id, EventStatus.CANCELLED.name)
        return BasicApiResponse(success = true, message = "Event cancelled")
    }

    suspend fun getAllEvents(page: Int = 0) = BasicApiResponse(success = true, data = eventRepo.getAll(page))
    suspend fun getEventById(id: String) = BasicApiResponse(success = true, data = eventRepo.getById(id))
    suspend fun getEventRegistrations(eventId: String) = BasicApiResponse(success = true, data = regRepo.getByEventId(eventId))

    // === MOM (PUBLIC) ===
    suspend fun getUpcomingEvents(page: Int = 0) = BasicApiResponse(success = true, data = eventRepo.getUpcoming(page))
    suspend fun getPublishedEvents(page: Int = 0) = BasicApiResponse(success = true, data = eventRepo.getPublished(page))

    suspend fun registerForEvent(eventId: String, momId: String): BasicApiResponse<EventRegistration> {
        val event = eventRepo.getById(eventId) ?: return BasicApiResponse(success = false, message = "Event not found")
        if (event.status != EventStatus.PUBLISHED.name) return BasicApiResponse(success = false, message = "Event is not open for registration")
        if (event.currentAttendees >= event.maxAttendees) return BasicApiResponse(success = false, message = "Event is full")
        regRepo.getByEventAndMom(eventId, momId)?.let { return BasicApiResponse(success = false, message = "Already registered") }

        val mom = momRepo.getMomById(momId) ?: return BasicApiResponse(success = false, message = "Mom not found")
        val reg = EventRegistration(eventId = eventId, momId = momId, momName = mom.fullName)
        regRepo.create(reg)
        eventRepo.incrementAttendees(eventId)
        return BasicApiResponse(success = true, data = reg, message = "Registered successfully")
    }

    suspend fun cancelRegistration(eventId: String, momId: String): BasicApiResponse<Unit> {
        val reg = regRepo.getByEventAndMom(eventId, momId) ?: return BasicApiResponse(success = false, message = "Registration not found")
        regRepo.updateStatus(reg.id, "CANCELLED")
        eventRepo.decrementAttendees(eventId)
        return BasicApiResponse(success = true, message = "Registration cancelled")
    }

    suspend fun getMyRegistrations(momId: String) = BasicApiResponse(success = true, data = regRepo.getByMomId(momId))
}
