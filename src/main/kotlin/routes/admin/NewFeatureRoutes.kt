package com.evelolvetech.routes.admin

import com.evelolvetech.auth.adminRoute
import com.evelolvetech.auth.getCurrentUserIdSafe
import com.evelolvetech.auth.momRouteBasic
import com.evelolvetech.auth.doctorRoute
import com.evelolvetech.data.models.*
import com.evelolvetech.service.admin.TherapyEventService
import com.evelolvetech.service.session.PrivateSessionService
import com.evelolvetech.service.session.SubscriptionService
import com.evelolvetech.service.mom.MomService
import com.evelolvetech.service.doctor.DoctorService
import com.evelolvetech.data.repository.api.admin.SystemConfigRepository
import com.evelolvetech.util.respondWithError
import com.evelolvetech.util.respondWithMapping
import com.evelolvetech.data.responses.BasicApiResponse
import io.ktor.http.*
import io.ktor.server.request.*
import io.ktor.server.routing.*

fun Route.therapyEventAdminRoutes(eventService: TherapyEventService) {
    adminRoute("/api/admin/events") {
        get { call.respondWithMapping(eventService.getAllEvents(call.request.queryParameters["page"]?.toIntOrNull() ?: 0)) }
        get("/{id}") { call.respondWithMapping(eventService.getEventById(call.parameters["id"]!!)) }
        get("/{id}/registrations") { call.respondWithMapping(eventService.getEventRegistrations(call.parameters["id"]!!)) }
        post {
            val adminId = call.getCurrentUserIdSafe()
            val event = call.receive<TherapyEvent>()
            call.respondWithMapping(eventService.createEvent(event, adminId), statusCode = HttpStatusCode.Created)
        }
        put("/{id}") {
            val adminId = call.getCurrentUserIdSafe()
            val event = call.receive<TherapyEvent>()
            call.respondWithMapping(eventService.updateEvent(call.parameters["id"]!!, event, adminId))
        }
        post("/{id}/publish") { call.respondWithMapping(eventService.publishEvent(call.parameters["id"]!!, call.getCurrentUserIdSafe())) }
        post("/{id}/cancel") { call.respondWithMapping(eventService.cancelEvent(call.parameters["id"]!!, call.getCurrentUserIdSafe())) }
    }
}

fun Route.therapyEventPublicRoutes(eventService: TherapyEventService, momService: MomService) {
    route("/api/events") {
        get { call.respondWithMapping(eventService.getPublishedEvents(call.request.queryParameters["page"]?.toIntOrNull() ?: 0)) }
        get("/upcoming") { call.respondWithMapping(eventService.getUpcomingEvents()) }
        get("/{id}") { call.respondWithMapping(eventService.getEventById(call.parameters["id"]!!)) }
    }

    momRouteBasic(momService) {
        route("/api/events") {
            post("/{id}/register") {
                val momId = call.getCurrentUserIdSafe()
                call.respondWithMapping(eventService.registerForEvent(call.parameters["id"]!!, momId))
            }
            post("/{id}/cancel") {
                val momId = call.getCurrentUserIdSafe()
                call.respondWithMapping(eventService.cancelRegistration(call.parameters["id"]!!, momId))
            }
            get("/my-registrations") {
                val momId = call.getCurrentUserIdSafe()
                call.respondWithMapping(eventService.getMyRegistrations(momId))
            }
        }
    }
}

fun Route.privateSessionMomRoutes(privateSessionService: PrivateSessionService, momService: MomService) {
    momRouteBasic(momService) {
        route("/api/private-sessions") {
            get { call.respondWithMapping(privateSessionService.getMomSessions(call.getCurrentUserIdSafe())) }
            get("/{id}") { call.respondWithMapping(privateSessionService.getSessionById(call.parameters["id"]!!)) }
            post("/request") {
                val momId = call.getCurrentUserIdSafe()
                data class RequestBody(val doctorId: String, val scheduledAt: Long, val sessionType: String = "ONLINE_VIDEO", val notes: String = "")
                val body = call.receive<RequestBody>()
                call.respondWithMapping(privateSessionService.requestSession(momId, body.doctorId, body.scheduledAt, body.sessionType, body.notes))
            }
            post("/{id}/cancel") { call.respondWithMapping(privateSessionService.cancelSession(call.parameters["id"]!!, call.getCurrentUserIdSafe())) }
        }
    }
}

fun Route.privateSessionDoctorRoutes(privateSessionService: PrivateSessionService, doctorService: DoctorService) {
    doctorRoute("/api/doctor/private-sessions", doctorService) {
        get { call.respondWithMapping(privateSessionService.getDoctorSessions(call.getCurrentUserIdSafe())) }
        get("/requests") { call.respondWithMapping(privateSessionService.getDoctorRequests(call.getCurrentUserIdSafe())) }
        post("/{id}/accept") {
            data class AcceptBody(val meetingUrl: String? = null)
            val body = call.receive<AcceptBody>()
            call.respondWithMapping(privateSessionService.doctorAccept(call.parameters["id"]!!, call.getCurrentUserIdSafe(), body.meetingUrl))
        }
        post("/{id}/reject") {
            data class RejectBody(val reason: String = "")
            val body = call.receive<RejectBody>()
            call.respondWithMapping(privateSessionService.doctorReject(call.parameters["id"]!!, call.getCurrentUserIdSafe(), body.reason))
        }
        post("/{id}/complete") {
            data class CompleteBody(val doctorNotes: String? = null)
            val body = call.receive<CompleteBody>()
            call.respondWithMapping(privateSessionService.doctorComplete(call.parameters["id"]!!, call.getCurrentUserIdSafe(), body.doctorNotes))
        }
    }
}

fun Route.subscriptionRoutes(subscriptionService: SubscriptionService, momService: MomService) {
    momRouteBasic(momService) {
        route("/api/subscription") {
            get { call.respondWithMapping(subscriptionService.getSubscriptionStatus(call.getCurrentUserIdSafe())) }
            post("/subscribe") {
                data class SubscribeBody(val plan: String, val paymentId: String? = null)
                val body = call.receive<SubscribeBody>()
                call.respondWithMapping(subscriptionService.subscribe(call.getCurrentUserIdSafe(), body.plan, body.paymentId))
            }
            post("/cancel") { call.respondWithMapping(subscriptionService.cancelSubscription(call.getCurrentUserIdSafe())) }
        }
    }

    // Admin subscription management
    adminRoute("/api/admin/subscriptions") {
        get { call.respondWithMapping(subscriptionService.getAllSubscriptions()) }
        get("/stats") { call.respondWithMapping(subscriptionService.getSubscriptionStats()) }
    }
}

fun Route.featureFlagsRoute(configRepo: SystemConfigRepository) {
    route("/api/config/features") {
        get {
            try {
                val config = configRepo.getConfig()
                call.respondWithMapping(BasicApiResponse(success = true, data = config.featuresEnabled))
            } catch (e: Exception) {
                call.respondWithError("Error: ${e.message}", HttpStatusCode.InternalServerError)
            }
        }
    }
}
