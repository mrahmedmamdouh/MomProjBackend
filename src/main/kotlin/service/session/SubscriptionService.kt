package com.evelolvetech.service.session

import com.evelolvetech.data.models.*
import com.evelolvetech.data.repository.api.admin.SubscriptionRepository
import com.evelolvetech.data.repository.api.admin.SystemConfigRepository
import com.evelolvetech.data.responses.BasicApiResponse

class SubscriptionService(
    private val subRepo: SubscriptionRepository,
    private val configRepo: SystemConfigRepository
) {

    suspend fun getSubscriptionStatus(momId: String): BasicApiResponse<Map<String, Any?>> {
        val config = configRepo.getConfig()
        val sub = subRepo.getByMomId(momId)

        return BasicApiResponse(success = true, data = mapOf(
            "subscription" to sub,
            "isSubscribed" to (sub != null && sub.status == SubscriptionStatus.ACTIVE.name),
            "isTrial" to (sub == null || sub.status == SubscriptionStatus.TRIAL.name),
            "trialSessionsUsed" to (sub?.trialSessionsUsed ?: 0),
            "trialSessionsAllowed" to config.trialSessions,
            "trialExpired" to (sub != null && sub.trialSessionsUsed >= config.trialSessions && sub.status == SubscriptionStatus.TRIAL.name),
            "subscriptionRequired" to config.featuresEnabled.subscriptionRequired,
            "plans" to mapOf(
                "monthly" to mapOf("price" to config.monthlySubscriptionPrice, "currency" to config.subscriptionCurrency),
                "annual" to mapOf("price" to config.annualSubscriptionPrice, "currency" to config.subscriptionCurrency, "savings" to "${((config.monthlySubscriptionPrice * 12 - config.annualSubscriptionPrice) / (config.monthlySubscriptionPrice * 12) * 100).toInt()}%")
            ),
            "benefits" to SubscriptionConfig().benefits
        ))
    }

    suspend fun subscribe(momId: String, plan: String, paymentId: String?): BasicApiResponse<Subscription> {
        val config = configRepo.getConfig()
        val existing = subRepo.getByMomId(momId)
        val now = System.currentTimeMillis()

        val duration = when (plan.uppercase()) {
            "MONTHLY" -> 30L * 24 * 60 * 60 * 1000
            "ANNUAL" -> 365L * 24 * 60 * 60 * 1000
            else -> return BasicApiResponse(success = false, message = "Invalid plan. Use MONTHLY or ANNUAL")
        }

        val price = when (plan.uppercase()) {
            "MONTHLY" -> config.monthlySubscriptionPrice
            "ANNUAL" -> config.annualSubscriptionPrice
            else -> 0.0
        }

        if (existing != null) {
            val updated = existing.copy(
                plan = plan.uppercase(), status = SubscriptionStatus.ACTIVE.name,
                startedAt = now, expiresAt = now + duration,
                lastPaymentId = paymentId, lastPaymentAt = now,
                autoRenew = true
            )
            subRepo.update(existing.id, updated)
            return BasicApiResponse(success = true, data = updated, message = "Subscription activated — $plan plan")
        }

        val sub = Subscription(
            momId = momId, plan = plan.uppercase(), status = SubscriptionStatus.ACTIVE.name,
            monthlyPrice = config.monthlySubscriptionPrice, annualPrice = config.annualSubscriptionPrice,
            currency = config.subscriptionCurrency, startedAt = now, expiresAt = now + duration,
            lastPaymentId = paymentId, lastPaymentAt = now
        )
        subRepo.create(sub)
        return BasicApiResponse(success = true, data = sub, message = "Subscription activated — $plan plan")
    }

    suspend fun cancelSubscription(momId: String): BasicApiResponse<Unit> {
        val sub = subRepo.getByMomId(momId) ?: return BasicApiResponse(success = false, message = "No subscription found")
        subRepo.update(sub.id, sub.copy(status = SubscriptionStatus.CANCELLED.name, cancelledAt = System.currentTimeMillis(), autoRenew = false))
        return BasicApiResponse(success = true, message = "Subscription cancelled. Access continues until ${sub.expiresAt}")
    }

    suspend fun initTrialIfNeeded(momId: String): Subscription {
        val existing = subRepo.getByMomId(momId)
        if (existing != null) return existing
        val config = configRepo.getConfig()
        val trial = Subscription(momId = momId, status = SubscriptionStatus.TRIAL.name, trialSessionsAllowed = config.trialSessions)
        subRepo.create(trial)
        return trial
    }

    // Admin
    suspend fun getAllSubscriptions(page: Int = 0) = BasicApiResponse(success = true, data = subRepo.getActive(page))
    suspend fun getSubscriptionStats(): BasicApiResponse<Map<String, Any>> = BasicApiResponse(success = true, data = mapOf(
        "active" to subRepo.countByStatus(SubscriptionStatus.ACTIVE.name),
        "trial" to subRepo.countByStatus(SubscriptionStatus.TRIAL.name),
        "expired" to subRepo.countByStatus(SubscriptionStatus.EXPIRED.name),
        "cancelled" to subRepo.countByStatus(SubscriptionStatus.CANCELLED.name)
    ))
}
