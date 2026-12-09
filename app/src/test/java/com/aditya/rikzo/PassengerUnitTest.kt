package com.aditya.rikzo

import com.aditya.rikzo.data.model.GroupDto
import com.aditya.rikzo.data.model.LocationDto
import com.aditya.rikzo.data.model.RideRequestCreate
import com.aditya.rikzo.data.model.RideRequestDto
import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

class PassengerUnitTest {

    private val gson = Gson()

    @Test
    fun rideRequestCreate_serialization_isCorrect() {
        val pickup = LocationDto(lat = 28.6180, lng = 77.0340, address = "Mohan Garden, Delhi")
        val dropoff = LocationDto(lat = 28.6139, lng = 77.2090, address = "Connaught Place, Delhi")
        val request = RideRequestCreate(
            pickup = pickup,
            dropoff = dropoff,
            passengers = 2,
            share = true,
            fallbackChoice = "solo",
            promoCode = "BOOKNEW"
        )

        val json = gson.toJson(request)
        assertTrue(json.contains("28.618"))
        assertTrue(json.contains("77.034"))
        assertTrue(json.contains("Mohan Garden"))
        assertTrue(json.contains("BOOKNEW"))

        val deserialized = gson.fromJson(json, RideRequestCreate::class.java)
        assertEquals(2, deserialized.passengers)
        assertTrue(deserialized.share)
        assertEquals("solo", deserialized.fallbackChoice)
        assertEquals("BOOKNEW", deserialized.promoCode)
    }

    @Test
    fun rideRequestDto_deserialization_isCorrect() {
        val jsonResponse = """
            {
                "_id": "674ba1234567890abcdef123",
                "passenger": "user123",
                "pickup": { "lat": 28.6180, "lng": 77.0340, "address": "Mohan Garden" },
                "dropoff": { "lat": 28.6139, "lng": 77.2090, "address": "Connaught Place" },
                "passengers": 1,
                "share": true,
                "fallbackChoice": "wait",
                "state": "grouped",
                "group": "group999",
                "idempotencyKey": "a1b2c3d4-e5f6-7890-1234-567890abcdef"
            }
        """.trimIndent()

        val dto = gson.fromJson(jsonResponse, RideRequestDto::class.java)
        assertEquals("674ba1234567890abcdef123", dto.id)
        assertEquals("user123", dto.passenger)
        assertEquals("grouped", dto.state)
        assertEquals("group999", dto.group)
        assertEquals("a1b2c3d4-e5f6-7890-1234-567890abcdef", dto.idempotencyKey)
    }

    @Test
    fun groupDto_deserialization_isCorrect() {
        val jsonGroup = """
            {
                "_id": "group999",
                "state": "forming",
                "driver": null,
                "route": {
                    "pickupOrderIds": ["req1", "req2"],
                    "orderIds": ["req1", "req2"],
                    "totalDistance": 5.42
                }
            }
        """.trimIndent()

        val group = gson.fromJson(jsonGroup, GroupDto::class.java)
        assertEquals("group999", group.id)
        assertEquals("forming", group.state)
        assertNotNull(group.route)
        assertEquals(5.42, group.route?.totalDistance ?: 0.0, 0.01)
    }

    @Test
    fun coordinateValidation_logicChecks() {
        fun isValidCoordinate(lat: Double?, lng: Double?): Boolean {
            if (lat == null || lat !in -90.0..90.0) return false
            if (lng == null || lng !in -180.0..180.0) return false
            return true
        }

        fun areCoordinatesIdentical(pLat: Double, pLng: Double, dLat: Double, dLng: Double): Boolean {
            return pLat == dLat && pLng == dLng
        }

        assertTrue(isValidCoordinate(28.6180, 77.0340))
        assertFalse(isValidCoordinate(95.0, 77.0340))
        assertFalse(isValidCoordinate(28.6180, -190.0))
        assertFalse(isValidCoordinate(null, 77.0340))

        assertTrue(areCoordinatesIdentical(28.6180, 77.0340, 28.6180, 77.0340))
        assertFalse(areCoordinatesIdentical(28.6180, 77.0340, 28.6139, 77.2090))
    }

    @Test
    fun idempotencyKey_generationAndReuseLogic() {
        val key1 = UUID.randomUUID().toString()
        val key2 = UUID.randomUUID().toString()

        assertNotNull(key1)
        assertNotNull(key2)
        assertNotEquals(key1, key2)

        var retryKey: String? = key1
        val retryAttempt1Key = retryKey ?: UUID.randomUUID().toString()
        val retryAttempt2Key = retryKey ?: UUID.randomUUID().toString()

        assertEquals(retryAttempt1Key, retryAttempt2Key)
        assertEquals(key1, retryAttempt2Key)

        retryKey = null
        val nextSubmissionKey = retryKey ?: UUID.randomUUID().toString()
        assertNotEquals(key1, nextSubmissionKey)
    }

    @Test
    fun cancellationEligibility_rules() {
        fun isCancellationAllowed(state: String): Boolean {
            return state in listOf("pending", "grouped", "offered")
        }

        assertTrue(isCancellationAllowed("pending"))
        assertTrue(isCancellationAllowed("grouped"))
        assertTrue(isCancellationAllowed("offered"))

        assertFalse(isCancellationAllowed("accepted"))
        assertFalse(isCancellationAllowed("started"))
        assertFalse(isCancellationAllowed("completed"))
        assertFalse(isCancellationAllowed("cancelled"))
        assertFalse(isCancellationAllowed("expired"))
    }
}
