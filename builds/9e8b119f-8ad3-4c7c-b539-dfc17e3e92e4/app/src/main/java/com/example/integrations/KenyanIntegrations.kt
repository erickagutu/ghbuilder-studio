package com.example.integrations

import com.example.model.PricingRule
import kotlin.math.roundToLong

enum class IntegrationState(val label: String) {
    COMPLETED("Completed & Active"),
    AWAITING_CREDENTIALS("Implemented — Awaiting Credentials"),
    IN_DEVELOPMENT("In Development"),
    BLOCKED_EXTERNAL("Blocked by External Approval")
}

data class ExternalIntegrationStatus(
    val id: String,
    val provider: String,
    val category: String,
    val state: IntegrationState,
    val portalUrl: String,
    val requiredCredentials: String,
    val notes: String
)

object KenyanIntegrationsCatalog {
    val statuses: List<ExternalIntegrationStatus> = listOf(
        ExternalIntegrationStatus(
            id = "firebase_core",
            provider = "Firebase Auth, Firestore & AI Logic",
            category = "Google Services",
            state = IntegrationState.COMPLETED,
            portalUrl = "https://console.firebase.google.com/",
            requiredCredentials = "Provisioned (google-services.json & App Check)",
            notes = "Google Sign-In, zero-trust Firestore rules, and Gemini AI Logic active."
        ),
        ExternalIntegrationStatus(
            id = "google_maps",
            provider = "Google Maps SDK, Places & Routes API",
            category = "Google Services",
            state = IntegrationState.AWAITING_CREDENTIALS,
            portalUrl = "https://console.cloud.google.com/google/maps-apis",
            requiredCredentials = "Android-restricted MAPS_API_KEY in Secrets panel + Billing enabled",
            notes = "GPS location detection via Play Services Location is active; interactive map tiles & Places autocomplete await Maps API key."
        ),
        ExternalIntegrationStatus(
            id = "mpesa_daraja",
            provider = "Safaricom M-Pesa Daraja (STK Push, C2B, B2C)",
            category = "Kenyan Payments",
            state = IntegrationState.AWAITING_CREDENTIALS,
            portalUrl = "https://developer.safaricom.co.ke/",
            requiredCredentials = "Daraja Consumer Key, Consumer Secret, Business Shortcode, Passkey & Cloud Run Callback URL",
            notes = "Payment adapter creates 'initiated_awaiting_callback' ledger records; orders are never marked paid until verified server callback."
        ),
        ExternalIntegrationStatus(
            id = "card_gateway",
            provider = "PCI-Compliant Kenya Card Gateway (Visa / Mastercard)",
            category = "Kenyan Payments",
            state = IntegrationState.AWAITING_CREDENTIALS,
            portalUrl = "https://dashboard.paystack.com/ or https://dashboard.flutterwave.com/",
            requiredCredentials = "Merchant Public/Secret Keys & Webhook Signing Secret in Backend Secret Manager",
            notes = "Checkout adapter supports card gateway selection; server tokenization activates upon credentials."
        ),
        ExternalIntegrationStatus(
            id = "fcm_comms",
            provider = "Firebase Cloud Messaging, SMS (Africa's Talking) & Email",
            category = "Communications",
            state = IntegrationState.AWAITING_CREDENTIALS,
            portalUrl = "https://account.africastalking.com/",
            requiredCredentials = "Africa's Talking API Key + Sender ID, SMTP/SendGrid Key, FCM Server Registration",
            notes = "In-app notification history and Android 13+ notification permissions active; server push & SMS dispatch await gateway keys."
        ),
        ExternalIntegrationStatus(
            id = "cloud_backend_admin",
            provider = "Cloud Run Backend & Separate Web Admin Dashboard",
            category = "Deployment",
            state = IntegrationState.IN_DEVELOPMENT,
            portalUrl = "https://console.cloud.google.com/run",
            requiredCredentials = "Cloud Run service URL (BACKEND_BASE_URL) & Production Web Hosting",
            notes = "Privileged ledger, Daraja webhooks, and automated dispatch engine endpoints ready for Cloud Run deployment."
        )
    )
}

/**
 * Pure Kenyan KES fare estimator backed by live Firestore [PricingRule] values.
 * Server-side Cloud Run recalculates authoritatively before payment settlement.
 */
object FareEstimator {
    fun defaultRules(): List<PricingRule> = listOf(
        PricingRule(
            id = "boda_ride",
            serviceType = "boda_ride",
            baseFareKes = 80L,
            perKmKes = 35L,
            minimumFareKes = 120L,
            peakMultiplier = 1.0,
            platformCommissionPct = 15.0,
            cancellationFeeKes = 50L
        ),
        PricingRule(
            id = "car_ride",
            serviceType = "car_ride",
            baseFareKes = 200L,
            perKmKes = 55L,
            minimumFareKes = 300L,
            peakMultiplier = 1.0,
            platformCommissionPct = 18.0,
            cancellationFeeKes = 100L
        ),
        PricingRule(
            id = "parcel_boda",
            serviceType = "parcel_boda",
            baseFareKes = 120L,
            perKmKes = 30L,
            minimumFareKes = 180L,
            peakMultiplier = 1.0,
            platformCommissionPct = 15.0,
            cancellationFeeKes = 50L
        ),
        PricingRule(
            id = "courier_logistics",
            serviceType = "courier_logistics",
            baseFareKes = 350L,
            perKmKes = 45L,
            minimumFareKes = 450L,
            peakMultiplier = 1.0,
            platformCommissionPct = 12.0,
            cancellationFeeKes = 150L
        )
    )

    fun estimateRideFareKes(
        vehicleType: String,
        distanceKm: Double,
        rules: List<PricingRule>,
        isPeakHour: Boolean = false
    ): Long {
        val ruleKey = if (vehicleType == "car") "car_ride" else "boda_ride"
        val rule = rules.firstOrNull { it.serviceType == ruleKey }
            ?: defaultRules().first { it.serviceType == ruleKey }
        val raw = (rule.baseFareKes + (distanceKm * rule.perKmKes)).roundToLong()
        val multiplier = if (isPeakHour) maxOf(rule.peakMultiplier, 1.25) else rule.peakMultiplier
        return maxOf(rule.minimumFareKes, (raw * multiplier).roundToLong())
    }

    fun estimateParcelFareKes(
        distanceKm: Double,
        urgency: String,
        weightKg: Double,
        rules: List<PricingRule>
    ): Long {
        val rule = rules.firstOrNull { it.serviceType == "parcel_boda" }
            ?: defaultRules().first { it.serviceType == "parcel_boda" }
        val urgencyFactor = when (urgency) {
            "express" -> 1.4
            "same_day" -> 1.15
            "scheduled" -> 1.0
            else -> 1.0
        }
        val weightSurcharge = if (weightKg > 5.0) ((weightKg - 5.0) * 25.0).roundToLong() else 0L
        val raw = ((rule.baseFareKes + distanceKm * rule.perKmKes) * urgencyFactor).roundToLong() + weightSurcharge
        return maxOf(rule.minimumFareKes, raw)
    }

    fun estimateCourierKes(
        stopCount: Int,
        serviceKind: String,
        rules: List<PricingRule>
    ): Long {
        val rule = rules.firstOrNull { it.serviceType == "courier_logistics" }
            ?: defaultRules().first { it.serviceType == "courier_logistics" }
        val kindBase = when (serviceKind) {
            "bulk_parcel" -> 950L
            "b2b" -> 1200L
            "dedicated_rider" -> 2800L
            "recurring" -> 1500L
            else -> rule.baseFareKes
        }
        return maxOf(rule.minimumFareKes, kindBase + (stopCount.coerceAtLeast(1) - 1) * 180L)
    }
}
