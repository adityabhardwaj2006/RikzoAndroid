package com.aditya.rikzo

import com.aditya.rikzo.data.model.LocationDto
import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LocationUnitTest {

    private val gson = Gson()

    @Test
    fun locationDto_serializationAndDeserialization_isCorrect() {
        val location = LocationDto(
            lat = 37.7749,
            lng = -122.4194,
            address = "Market St, San Francisco, CA"
        )

        val json = gson.toJson(location)
        assertTrue(json.contains("37.7749"))
        assertTrue(json.contains("-122.4194"))
        assertTrue(json.contains("Market St"))

        val deserialized = gson.fromJson(json, LocationDto::class.java)
        assertEquals(37.7749, deserialized.lat, 0.0001)
        assertEquals(-122.4194, deserialized.lng, 0.0001)
        assertEquals("Market St, San Francisco, CA", deserialized.address)
    }

    @Test
    fun locationDto_coordinateRangeChecks() {
        fun isValidLocation(loc: LocationDto): Boolean {
            return loc.lat in -90.0..90.0 && loc.lng in -180.0..180.0
        }

        val validLoc = LocationDto(37.7749, -122.4194, "San Francisco")
        val invalidLat = LocationDto(95.0, -122.4194, "Invalid Lat")
        val invalidLng = LocationDto(37.7749, -185.0, "Invalid Lng")

        assertTrue(isValidLocation(validLoc))
        assertFalse(isValidLocation(invalidLat))
        assertFalse(isValidLocation(invalidLng))
    }

    @Test
    fun locationPreset_formatCheck() {
        val preset = LocationDto(
            lat = 37.6213,
            lng = -122.3790,
            address = "SFO Airport Terminal 1"
        )

        assertNotNull(preset.address)
        assertTrue(preset.address?.contains("SFO") == true)
        assertEquals(37.6213, preset.lat, 0.0001)
    }
}
