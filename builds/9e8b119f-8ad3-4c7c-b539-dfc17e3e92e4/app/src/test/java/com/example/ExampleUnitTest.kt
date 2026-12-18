package com.example

import com.example.core.TembezaStrings
import com.example.core.formatKes
import com.example.integrations.FareEstimator
import com.example.integrations.IntegrationState
import com.example.integrations.KenyanIntegrationsCatalog
import com.example.model.AppRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun rideFareEstimator_calculatesBodaAndCarInKes() {
        val rules = FareEstimator.defaultRules()
        val bodaFare = FareEstimator.estimateRideFareKes("boda", 4.0, rules, isPeakHour = false)
        val carFare = FareEstimator.estimateRideFareKes("car", 4.0, rules, isPeakHour = false)
        val peakBoda = FareEstimator.estimateRideFareKes("boda", 4.0, rules, isPeakHour = true)

        assertEquals(220L, bodaFare) // 80 + 4*35
        assertEquals(420L, carFare) // 200 + 4*55
        assertTrue(peakBoda > bodaFare)
    }

    @Test
    fun parcelAndCourierEstimators_applyMinimumsAndMultiStop() {
        val rules = FareEstimator.defaultRules()
        val standardParcel = FareEstimator.estimateParcelFareKes(2.0, "standard", 2.0, rules)
        val heavyExpressParcel = FareEstimator.estimateParcelFareKes(5.0, "express", 10.0, rules)
        val multiStopCourier = FareEstimator.estimateCourierKes(3, "multi_stop", rules)

        assertEquals(180L, standardParcel)
        assertTrue(heavyExpressParcel > standardParcel)
        assertEquals(710L, multiStopCourier) // 350 + 2*180
    }

    @Test
    fun localizationAndCurrency_formatKesAndKiswahili() {
        val en = TembezaStrings.forLanguage("en")
        val sw = TembezaStrings.forLanguage("sw")

        assertEquals("KES 1,250", formatKes(1250L))
        assertEquals("Home", en.navHome)
        assertEquals("Nyumbani", sw.navHome)
        assertEquals("Safari", sw.serviceRide)
    }

    @Test
    fun integrationCatalog_tracksHonestReadinessStates() {
        val statuses = KenyanIntegrationsCatalog.statuses
        assertTrue(statuses.any { it.id == "firebase_core" && it.state == IntegrationState.COMPLETED })
        assertTrue(statuses.any { it.id == "mpesa_daraja" && it.state == IntegrationState.AWAITING_CREDENTIALS })
        assertEquals(AppRole.ADMIN, AppRole.fromKey("admin"))
    }
}
