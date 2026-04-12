package com.evelolvetech.data.models

import kotlinx.serialization.Serializable
import org.bson.codecs.pojo.annotations.BsonId
import org.bson.types.ObjectId

enum class SubscriptionPlan { MONTHLY, ANNUAL }
enum class SubscriptionStatus { TRIAL, ACTIVE, EXPIRED, CANCELLED, PAUSED }

@Serializable
data class Subscription(
    @BsonId
    val id: String = ObjectId().toString(),
    val momId: String,
    val plan: String = SubscriptionPlan.MONTHLY.name,
    val status: String = SubscriptionStatus.TRIAL.name,
    val trialSessionsUsed: Int = 0,
    val trialSessionsAllowed: Int = 3,
    val monthlyPrice: Double = 299.0,
    val annualPrice: Double = 2499.0,
    val currency: String = "EGP",
    val startedAt: Long? = null,
    val expiresAt: Long? = null,
    val cancelledAt: Long? = null,
    val autoRenew: Boolean = true,
    val paymentMethod: String? = null,
    val lastPaymentId: String? = null,
    val lastPaymentAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
data class SubscriptionConfig(
    val trialSessions: Int = 3,
    val monthlyPrice: Double = 299.0,
    val annualPrice: Double = 2499.0,
    val currency: String = "EGP",
    val benefits: List<String> = listOf(
        "Unlimited group therapy sessions",
        "Private one-on-one sessions with doctors",
        "Access to exclusive therapy events",
        "E-commerce store access",
        "Priority support circle matching",
        "Session recordings (when available)"
    )
)
