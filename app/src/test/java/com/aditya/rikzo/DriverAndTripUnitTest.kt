package com.aditya.rikzo

import com.aditya.rikzo.data.model.DriverProfileDto
import com.aditya.rikzo.data.model.LocationDto
import com.aditya.rikzo.data.model.OfferDto
import com.aditya.rikzo.data.model.TripDto
import com.aditya.rikzo.data.model.TripIncompleteErrorResponse
import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DriverAndTripUnitTest {

    private val gson = Gson()

    @Test
    fun offerDto_deserialization_isCorrect() {
        val jsonOffer = """
            {
                "_id": "offer123",
                "group": "group456",
                "driver": "driver789",
                "state": "pending",
                "expiresAt": "2026-12-06T20:30:00.000Z"
            }
        """.trimIndent()

        val offer = gson.fromJson(jsonOffer, OfferDto::class.java)
        assertEquals("offer123", offer.id)
        assertEquals("group456", offer.group)
        assertEquals("driver789", offer.driver)
        assertEquals("pending", offer.state)
    }

    @Test
    fun driverProfileDto_deserialization_isCorrect() {
        val jsonProfile = """
            {
                "_id": "driver789",
                "user": "user789",
                "vehicleNumber": "CAB-1234",
                "capacity": 4,
                "status": "available",
                "location": { "lat": 37.7749, "lng": -122.4194 }
            }
        """.trimIndent()

        val profile = gson.fromJson(jsonProfile, DriverProfileDto::class.java)
        assertEquals("CAB-1234", profile.vehicleNumber)
        assertEquals(4, profile.capacity)
        assertEquals("available", profile.status)
        assertNotNull(profile.location)
    }

    @Test
    fun tripDto_deserialization_isCorrect() {
        val jsonTrip = """
            {
                "_id": "trip999",
                "group": "group456",
                "driver": "driver789",
                "state": "in_progress",
                "startLocation": { "lat": 37.7749, "lng": -122.4194 },
                "lastLocation": { "lat": 37.7800, "lng": -122.4100 },
                "totalDistanceKm": 2.5,
                "distanceTravelledKm": 1.1,
                "remainingDistanceKm": 1.4,
                "speedKmh": 24.5
            }
        """.trimIndent()

        val trip = gson.fromJson(jsonTrip, TripDto::class.java)
        assertEquals("trip999", trip.id)
        assertEquals("in_progress", trip.state)
        assertEquals(2.5, trip.totalDistanceKm ?: 0.0, 0.01)
        assertEquals(1.1, trip.distanceTravelledKm ?: 0.0, 0.01)
        assertEquals(24.5, trip.speedKmh ?: 0.0, 0.01)
    }

    @Test
    fun tripIncompleteErrorResponse_deserialization_isCorrect() {
        val jsonIncomplete = """
            {
                "error": "Trip has not reached its expected completion time",
                "trip": {
                    "status": "in_progress",
                    "tripId": "trip999",
                    "lastLocation": { "lat": 37.7800, "lng": -122.4100 },
                    "distanceTravelledKm": 1.1,
                    "remainingDistanceKm": 1.4
                }
            }
        """.trimIndent()

        val errorResponse = gson.fromJson(jsonIncomplete, TripIncompleteErrorResponse::class.java)
        assertEquals("Trip has not reached its expected completion time", errorResponse.error)
        assertEquals("in_progress", errorResponse.trip?.status)
        assertEquals(1.1, errorResponse.trip?.distanceTravelledKm ?: 0.0, 0.01)
    }

    @Test
    fun fareCalculation_logic_isCorrect() {
        fun calculateFare(distanceKm: Double): Double {
            val baseFare = 20.0
            val perKmRate = 10.0
            val rawFare = baseFare + (distanceKm * perKmRate)
            return rawFare.coerceAtLeast(20.0)
        }

        assertEquals(20.0, calculateFare(0.0), 0.01)
        assertEquals(30.0, calculateFare(1.0), 0.01)
        assertEquals(45.0, calculateFare(2.5), 0.01)
    }

    @Test
    fun simulatedDriverMovement_coordinateStep_isCorrect() {
        var startLoc = LocationDto(37.7749, -122.4194)
        fun moveStep(current: LocationDto): LocationDto {
            return LocationDto(current.lat + 0.0005, current.lng + 0.0005)
        }

        val step1 = moveStep(startLoc)
        assertEquals(37.7754, step1.lat, 0.0001)
        assertEquals(-122.4189, step1.lng, 0.0001)

        val step2 = moveStep(step1)
        assertEquals(37.7759, step2.lat, 0.0001)
    }
}
