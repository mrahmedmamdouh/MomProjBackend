package com.evelolvetech.data.repository.impl.admin

import com.evelolvetech.data.models.*
import com.evelolvetech.data.repository.api.admin.*
import com.mongodb.client.MongoCollection
import com.mongodb.client.MongoDatabase
import org.litote.kmongo.*

class TherapyEventRepositoryImpl(db: MongoDatabase) : TherapyEventRepository {
    private val events: MongoCollection<TherapyEvent> = db.getCollection<TherapyEvent>("therapy_events")

    override suspend fun create(event: TherapyEvent) = try { events.insertOne(event); true } catch (e: Exception) { false }
    override suspend fun getById(id: String) = events.findOne(TherapyEvent::id eq id)
    override suspend fun getPublished(page: Int, size: Int) = events.find(TherapyEvent::status eq EventStatus.PUBLISHED.name).sort(ascending(TherapyEvent::scheduledAt)).skip(page * size).limit(size).toList()
    override suspend fun getUpcoming(page: Int, size: Int) = events.find(and(TherapyEvent::status `in` listOf(EventStatus.PUBLISHED.name, EventStatus.ONGOING.name), TherapyEvent::scheduledAt gte System.currentTimeMillis())).sort(ascending(TherapyEvent::scheduledAt)).skip(page * size).limit(size).toList()
    override suspend fun getAll(page: Int, size: Int) = events.find().sort(descending(TherapyEvent::createdAt)).skip(page * size).limit(size).toList()
    override suspend fun update(id: String, event: TherapyEvent) = try { events.replaceOne(TherapyEvent::id eq id, event.copy(updatedAt = System.currentTimeMillis())).modifiedCount > 0 } catch (e: Exception) { false }
    override suspend fun updateStatus(id: String, status: String) = try { events.updateOne(TherapyEvent::id eq id, combine(setValue(TherapyEvent::status, status), setValue(TherapyEvent::updatedAt, System.currentTimeMillis()))).modifiedCount > 0 } catch (e: Exception) { false }
    override suspend fun incrementAttendees(id: String) = try { events.updateOne(TherapyEvent::id eq id, inc(TherapyEvent::currentAttendees, 1)).modifiedCount > 0 } catch (e: Exception) { false }
    override suspend fun decrementAttendees(id: String) = try { events.updateOne(TherapyEvent::id eq id, inc(TherapyEvent::currentAttendees, -1)).modifiedCount > 0 } catch (e: Exception) { false }
    override suspend fun delete(id: String) = try { events.deleteOne(TherapyEvent::id eq id).deletedCount > 0 } catch (e: Exception) { false }
}

class EventRegistrationRepositoryImpl(db: MongoDatabase) : EventRegistrationRepository {
    private val regs: MongoCollection<EventRegistration> = db.getCollection<EventRegistration>("event_registrations")

    override suspend fun create(reg: EventRegistration) = try { regs.insertOne(reg); true } catch (e: Exception) { false }
    override suspend fun getByEventId(eventId: String, page: Int, size: Int) = regs.find(EventRegistration::eventId eq eventId).skip(page * size).limit(size).toList()
    override suspend fun getByMomId(momId: String) = regs.find(EventRegistration::momId eq momId).sort(descending(EventRegistration::createdAt)).toList()
    override suspend fun getByEventAndMom(eventId: String, momId: String) = regs.findOne(and(EventRegistration::eventId eq eventId, EventRegistration::momId eq momId))
    override suspend fun updateStatus(id: String, status: String) = try { regs.updateOne(EventRegistration::id eq id, setValue(EventRegistration::status, status)).modifiedCount > 0 } catch (e: Exception) { false }
    override suspend fun countByEvent(eventId: String) = regs.countDocuments(EventRegistration::eventId eq eventId)
    override suspend fun delete(id: String) = try { regs.deleteOne(EventRegistration::id eq id).deletedCount > 0 } catch (e: Exception) { false }
}

class PrivateSessionRepositoryImpl(db: MongoDatabase) : PrivateSessionRepository {
    private val sessions: MongoCollection<PrivateSession> = db.getCollection<PrivateSession>("private_sessions")

    override suspend fun create(session: PrivateSession) = try { sessions.insertOne(session); true } catch (e: Exception) { false }
    override suspend fun getById(id: String) = sessions.findOne(PrivateSession::id eq id)
    override suspend fun getByDoctorId(doctorId: String, page: Int, size: Int) = sessions.find(PrivateSession::doctorId eq doctorId).sort(descending(PrivateSession::scheduledAt)).skip(page * size).limit(size).toList()
    override suspend fun getByMomId(momId: String, page: Int, size: Int) = sessions.find(PrivateSession::momId eq momId).sort(descending(PrivateSession::scheduledAt)).skip(page * size).limit(size).toList()
    override suspend fun getByDoctorAndStatus(doctorId: String, status: String) = sessions.find(and(PrivateSession::doctorId eq doctorId, PrivateSession::status eq status)).toList()
    override suspend fun update(id: String, session: PrivateSession) = try { sessions.replaceOne(PrivateSession::id eq id, session.copy(updatedAt = System.currentTimeMillis())).modifiedCount > 0 } catch (e: Exception) { false }
    override suspend fun updateStatus(id: String, status: String) = try { sessions.updateOne(PrivateSession::id eq id, combine(setValue(PrivateSession::status, status), setValue(PrivateSession::updatedAt, System.currentTimeMillis()))).modifiedCount > 0 } catch (e: Exception) { false }
    override suspend fun countCompletedByMom(momId: String) = sessions.countDocuments(and(PrivateSession::momId eq momId, PrivateSession::status eq PrivateSessionStatus.COMPLETED.name))
    override suspend fun delete(id: String) = try { sessions.deleteOne(PrivateSession::id eq id).deletedCount > 0 } catch (e: Exception) { false }
}

class SubscriptionRepositoryImpl(db: MongoDatabase) : SubscriptionRepository {
    private val subs: MongoCollection<Subscription> = db.getCollection<Subscription>("subscriptions")

    override suspend fun create(sub: Subscription) = try { subs.insertOne(sub); true } catch (e: Exception) { false }
    override suspend fun getByMomId(momId: String) = subs.findOne(Subscription::momId eq momId)
    override suspend fun update(id: String, sub: Subscription) = try { subs.replaceOne(Subscription::id eq id, sub.copy(updatedAt = System.currentTimeMillis())).modifiedCount > 0 } catch (e: Exception) { false }
    override suspend fun updateStatus(id: String, status: String) = try { subs.updateOne(Subscription::id eq id, combine(setValue(Subscription::status, status), setValue(Subscription::updatedAt, System.currentTimeMillis()))).modifiedCount > 0 } catch (e: Exception) { false }
    override suspend fun getActive(page: Int, size: Int) = subs.find(Subscription::status eq SubscriptionStatus.ACTIVE.name).skip(page * size).limit(size).toList()
    override suspend fun getExpiring(beforeTimestamp: Long) = subs.find(and(Subscription::status eq SubscriptionStatus.ACTIVE.name, Subscription::expiresAt lte beforeTimestamp)).toList()
    override suspend fun countByStatus(status: String) = subs.countDocuments(Subscription::status eq status)
    override suspend fun delete(id: String) = try { subs.deleteOne(Subscription::id eq id).deletedCount > 0 } catch (e: Exception) { false }
}
