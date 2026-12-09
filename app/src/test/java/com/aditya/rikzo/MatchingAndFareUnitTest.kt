package com.aditya.rikzo

import com.aditya.rikzo.data.model.FareSummaryDto
import com.aditya.rikzo.data.model.LocationDto
import com.aditya.rikzo.data.model.MatchingStatusDto
import com.aditya.rikzo.data.model.RideRequestCreate
import com.aditya.rikzo.data.model.TripDto
import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MatchingAndFareUnitTest {

    private val gson = Gson()

    @Test
    fun matchingStatusDto_deserialization_isCorrect() {
        val jsonMatching = """
            {
                "requestId": "req123",
                "requestState": "grouped",
                "phase": "searching_for_group",
                "explanation": "Scanning for nearby passengers along route",
                "dispatchMode": "auto",
                "matchingAttempts": 3,
                "simulation": {
                    "enabled": true,
                    "seeded": true,
                    "dummyRidersCreated": 5,
                    "availableNearbyDrivers": 2,
                    "availableNearbySimulatedDrivers": 1
                },
                "candidatePool": {
                    "pendingSharedRequests": 4,
                    "compatiblePendingRequests": 2
                },
                "group": {
                    "id": "grp789",
                    "state": "forming",
                    "memberCount": 2,
                    "driverId": "drv001"
                }
            }
        """.trimIndent()

        val status = gson.fromJson(jsonMatching, MatchingStatusDto::class.java)
        assertEquals("req123", status.requestId)
        assertEquals("searching_for_group", status.phase)
        assertEquals(3, status.matchingAttempts)
        assertEquals(5, status.simulation?.dummyRidersCreated)
        assertEquals(2, status.candidatePool?.compatiblePendingRequests)
        assertEquals("grp789", status.group?.id)
    }

    @Test
    fun fareSummaryDto_deserialization_isCorrect() {
        val jsonTripWithFare = """
            {
                "_id": "trip123",
                "group": "grp789",
                "driver": "drv001",
                "state": "completed",
                "totalDistanceKm": 3.5,
                "fareSummary": {
                    "currency": "INR",
                    "distanceKm": 3.5,
                    "baseFare": 20.0,
                    "perKmRate": 10.0,
                    "distanceFare": 35.0,
                    "subtotal": 55.0,
                    "promoCode": "BOOKNEW",
                    "discountRate": 0.2,
                    "discountAmount": 11.0,
                    "totalFare": 44.0
                }
            }
        """.trimIndent()

        val trip = gson.fromJson(jsonTripWithFare, TripDto::class.java)
        assertNotNull(trip.fareSummary)

        val fare = trip.fareSummary!!
        assertEquals("INR", fare.currency)
        assertEquals(20.0, fare.baseFare ?: 0.0, 0.01)
        assertEquals(35.0, fare.distanceFare ?: 0.0, 0.01)
        assertEquals(55.0, fare.subtotal ?: 0.0, 0.01)
        assertEquals("BOOKNEW", fare.promoCode)
        assertEquals(11.0, fare.discountAmount ?: 0.0, 0.01)
        assertEquals(44.0, fare.totalFare ?: 0.0, 0.01)
    }

    @Test
    fun rideRequestCreate_withPromoCode_serialization_isCorrect() {
        val request = RideRequestCreate(
            pickup = LocationDto(37.7749, -122.4194, "Market St"),
            dropoff = LocationDto(37.7849, -122.4094, "Financial District"),
            passengers = 1,
            share = true,
            fallbackChoice = "wait",
            promoCode = "BOOKNEW"
        )

        val json = gson.toJson(request)
        assertTrue(json.contains("BOOKNEW"))

        val deserialized = gson.fromJson(json, RideRequestCreate::class.java)
        assertEquals("BOOKNEW", deserialized.promoCode)
    }

    @Test
    fun rideRequestCreate_withoutPromoCode_serialization_isCorrect() {
        val request = RideRequestCreate(
            pickup = LocationDto(37.7749, -122.4194),
            dropoff = LocationDto(37.7849, -122.4094)
        )

        assertNull(request.promoCode)
    }
}
