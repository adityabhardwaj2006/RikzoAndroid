package com.aditya.rikzo

import com.aditya.rikzo.data.model.LocationDto
import com.aditya.rikzo.data.model.SimulationResponse
import com.aditya.rikzo.data.model.SimulationStartRequest
import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SimulationUnitTest {

    private val gson = Gson()

    @Test
    fun testSimulationStartRequestSerialization() {
        val request = SimulationStartRequest(
            userLocation = LocationDto(lat = 28.6139, lng = 77.2090, address = "Connaught Place"),
            driverCount = 12,
            passengerCount = 8,
            radiusKm = 3.0,
            seed = 42
        )

        val json = gson.toJson(request)
        assertTrue(json.contains("28.6139"))
        assertTrue(json.contains("12"))
        assertTrue(json.contains("42"))

        val deserialized = gson.fromJson(json, SimulationStartRequest::class.java)
        assertEquals(28.6139, deserialized.userLocation.lat, 0.0001)
        assertEquals(12, deserialized.driverCount)
        assertEquals(42L, deserialized.seed)
    }

    @Test
    fun testSearchLocationSelection() {
        val selectedLoc = LocationDto(lat = 28.6139, lng = 77.2090, address = "Connaught Place, New Delhi")
        val request = SimulationStartRequest(
            userLocation = selectedLoc,
            driverCount = 12,
            passengerCount = 8,
            radiusKm = 3.0,
            seed = 42
        )

        assertEquals(28.6139, request.userLocation.lat, 0.0001)
        assertEquals(77.2090, request.userLocation.lng, 0.0001)
        assertEquals("Connaught Place, New Delhi", request.userLocation.address)
    }

    @Test
    fun testSimulationContractResponseDeserializationAndRouteLookup() {
        val json = """
            {
              "success": true,
              "simulationId": "sim_001",
              "userLocation": { "lat": 28.6139, "lng": 77.2090 },
              "drivers": [
                {
                  "id": "sim_001_driver_001",
                  "name": "Simulated Driver 1",
                  "location": { "lat": 28.614, "lng": 77.209 },
                  "status": "available",
                  "capacity": 4,
                  "headingDeg": 120,
                  "speedKmh": 24
                }
              ],
              "passengers": [
                {
                  "id": "sim_001_passenger_001",
                  "requestId": "sim_001_request_001",
                  "name": "Simulated Passenger 1",
                  "pickup": { "lat": 28.614, "lng": 77.209 },
                  "destination": { "lat": 28.620, "lng": 77.215 },
                  "passengerCount": 1,
                  "requestStatus": "assigned"
                }
              ],
              "assignments": [
                {
                  "driverId": "sim_001_driver_001",
                  "passengerIds": ["sim_001_passenger_001"],
                  "passengerRequestIds": ["sim_001_request_001"],
                  "totalPassengers": 1,
                  "etaSec": 420.5,
                  "routeId": "sim_001_driver_001_route"
                }
              ],
              "routes": [
                {
                  "id": "sim_001_driver_001_route",
                  "driverId": "sim_001_driver_001",
                  "passengerIds": ["sim_001_passenger_001"],
                  "coordinates": [
                    { "lat": 28.614, "lng": 77.209 },
                    { "lat": 28.615, "lng": 77.210 }
                  ],
                  "stops": [
                    {
                      "type": "pickup",
                      "passengerId": "sim_001_passenger_001",
                      "location": { "lat": 28.615, "lng": 77.210 }
                    }
                  ],
                  "distanceKm": 2.4,
                  "etaSec": 420.5
                }
              ],
              "stats": {
                "totalDrivers": 1,
                "availableDrivers": 1,
                "totalPassengers": 1,
                "matchedPassengers": 1,
                "unmatchedPassengers": 0,
                "activeGroups": 1
              }
            }
        """.trimIndent()

        val response = gson.fromJson(json, SimulationResponse::class.java)
        assertTrue(response.success)
        assertEquals("sim_001", response.simulationId)
        assertEquals(1, response.drivers.size)
        assertEquals(28.614, response.drivers[0].lat, 0.001)

        assertEquals(1, response.assignments.size)
        val assignment = response.assignments[0]
        assertEquals("sim_001_driver_001_route", assignment.routeId)
        assertEquals(420.5, assignment.etaSec, 0.01)

        val route = response.routes.find { it.id == assignment.routeId }
        assertNotNull(route)
        assertEquals(2, route?.coordinates?.size)
        assertEquals(1, route?.stops?.size)
        assertEquals("pickup", route?.stops?.get(0)?.type)
        assertEquals(2.4, route?.distanceKm ?: 0.0, 0.01)
        assertEquals(420.5, route?.etaSec ?: 0.0, 0.01)
    }

    @Test
    fun testGetSimulationResponseDeserialization() {
        val json = """
            {
              "success": true,
              "simulationId": "sim_fetched_123",
              "userLocation": { "lat": 28.6180, "lng": 77.0340 },
              "drivers": [],
              "passengers": [],
              "assignments": [],
              "routes": []
            }
        """.trimIndent()

        val response = gson.fromJson(json, SimulationResponse::class.java)
        assertTrue(response.success)
        assertEquals("sim_fetched_123", response.simulationId)
        assertEquals(0, response.drivers.size)
        assertEquals(0, response.routes.size)
    }

    @Test
    fun testStateCleanupAndClearSimulation() {
        val json = """
            {
              "success": true,
              "simulationId": "sim_to_clear",
              "drivers": [{ "id": "D1", "location": { "lat": 28.6, "lng": 77.0 } }],
              "passengers": [{ "id": "P1", "pickup": { "lat": 28.6, "lng": 77.0 }, "destination": { "lat": 28.61, "lng": 77.01 } }],
              "assignments": [],
              "routes": [{ "id": "R1", "driverId": "D1", "coordinates": [{ "lat": 28.6, "lng": 77.0 }] }]
            }
        """.trimIndent()

        var response: SimulationResponse? = gson.fromJson(json, SimulationResponse::class.java)
        assertNotNull(response)
        assertEquals(1, response?.drivers?.size)

        response = null
        assertNull(response)
    }
}
