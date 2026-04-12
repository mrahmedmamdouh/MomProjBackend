package com.evelolvetech.service.session

import com.evelolvetech.data.models.*
import com.evelolvetech.data.repository.api.admin.PrivateSessionRepository
import com.evelolvetech.data.repository.api.admin.SubscriptionRepository
import com.evelolvetech.data.repository.api.admin.SystemConfigRepository
import com.evelolvetech.data.repository.api.doctor.DoctorRepository
import com.evelolvetech.data.repository.api.mom.MomRepository
import com.evelolvetech.data.responses.BasicApiResponse

class PrivateSessionService(
    private val sessionRepo: PrivateSessionRepository,
    private val subscriptionRepo: SubscriptionRepository,
    private val configRepo: SystemConfigRepository,
    private val doctorRepo: DoctorRepository,
    private val momRepo: MomRepository
) {

    suspend fun requestSession(momId: String, doctorId: String, scheduledAt: Long, sessionType: String, notes: String): BasicApiResponse<PrivateSession> {
        val config = configRepo.getConfig()

        if (config.featuresEnabled.subscriptionRequired) {
            val sub = subscriptionRepo.getByMomId(momId)
            if (sub == null) {
                val totalSessions = sessionRepo.countCompletedByMom(momId)
                if (totalSessions >= config.trialSessions) {
                    return BasicApiResponse(success = false, message = "SUBSCRIPTION_REQUIRED", data = null)
                }
            } else if (sub.status == SubscriptionStatus.EXPIRED.name || sub.status == SubscriptionStatus.CANCELLED.name) {
                return BasicApiResponse(success = false, message = "SUBSCRIPTION_EXPIRED")
            }
        }

        val doctor = doctorRepo.getDoctorById(doctorId) ?: return BasicApiResponse(success = false, message = "Doctor not found")
        if (!doctor.isAuthorized) return BasicApiResponse(success = false, message = "Doctor is not authorized")
        val mom = momRepo.getMomById(momId) ?: return BasicApiResponse(success = false, message = "Mom not found")

        val session = PrivateSession(
            doctorId = doctorId, doctorName = doctor.name, doctorSpecialization = doctor.specialization,
            momId = momId, momName = mom.fullName, scheduledAt = scheduledAt,
            sessionType = sessionType, notes = notes,
            status = PrivateSessionStatus.REQUESTED.name
        )
        sessionRepo.create(session)
        return BasicApiResponse(success = true, data = session, message = "Session requested. Waiting for doctor confirmation.")
    }

    suspend fun doctorAccept(sessionId: String, doctorId: String, meetingUrl: String?): BasicApiResponse<PrivateSession> {
        val session = sessionRepo.getById(sessionId) ?: return BasicApiResponse(success = false, message = "Session not found")
        if (session.doctorId != doctorId) return BasicApiResponse(success = false, message = "Not your session")
        if (session.status != PrivateSessionStatus.REQUESTED.name) return BasicApiResponse(success = false, message = "Session already ${session.status}")

        val updated = session.copy(status = PrivateSessionStatus.CONFIRMED.name, meetingUrl = meetingUrl ?: session.meetingUrl)
        sessionRepo.update(sessionId, updated)
        return BasicApiResponse(success = true, data = updated, message = "Session confirmed")
    }

    suspend fun doctorReject(sessionId: String, doctorId: String, reason: String): BasicApiResponse<Unit> {
        val session = sessionRepo.getById(sessionId) ?: return BasicApiResponse(success = false, message = "Session not found")
        if (session.doctorId != doctorId) return BasicApiResponse(success = false, message = "Not your session")
        sessionRepo.updateStatus(sessionId, PrivateSessionStatus.REJECTED.name)
        return BasicApiResponse(success = true, message = "Session rejected: $reason")
    }

    suspend fun doctorComplete(sessionId: String, doctorId: String, doctorNotes: String?): BasicApiResponse<Unit> {
        val session = sessionRepo.getById(sessionId) ?: return BasicApiResponse(success = false, message = "Session not found")
        if (session.doctorId != doctorId) return BasicApiResponse(success = false, message = "Not your session")
        val updated = session.copy(status = PrivateSessionStatus.COMPLETED.name, doctorNotes = doctorNotes)
        sessionRepo.update(sessionId, updated)

        val sub = subscriptionRepo.getByMomId(session.momId)
        if (sub != null && sub.status == SubscriptionStatus.TRIAL.name) {
            subscriptionRepo.update(sub.id, sub.copy(trialSessionsUsed = sub.trialSessionsUsed + 1))
        }

        return BasicApiResponse(success = true, message = "Session completed")
    }

    suspend fun cancelSession(sessionId: String, userId: String): BasicApiResponse<Unit> {
        val session = sessionRepo.getById(sessionId) ?: return BasicApiResponse(success = false, message = "Session not found")
        if (session.doctorId != userId && session.momId != userId) return BasicApiResponse(success = false, message = "Not authorized")
        sessionRepo.updateStatus(sessionId, PrivateSessionStatus.CANCELLED.name)
        return BasicApiResponse(success = true, message = "Session cancelled")
    }

    suspend fun getMomSessions(momId: String) = BasicApiResponse(success = true, data = sessionRepo.getByMomId(momId))
    suspend fun getDoctorSessions(doctorId: String) = BasicApiResponse(success = true, data = sessionRepo.getByDoctorId(doctorId))
    suspend fun getDoctorRequests(doctorId: String) = BasicApiResponse(success = true, data = sessionRepo.getByDoctorAndStatus(doctorId, PrivateSessionStatus.REQUESTED.name))
    suspend fun getSessionById(id: String) = BasicApiResponse(success = true, data = sessionRepo.getById(id))
}
