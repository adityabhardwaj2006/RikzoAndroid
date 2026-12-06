package com.aditya.rikzo

import com.aditya.rikzo.data.model.AuthResponse
import com.aditya.rikzo.data.model.ErrorResponse
import com.aditya.rikzo.data.model.LoginRequest
import com.aditya.rikzo.data.model.RegisterRequest
import com.aditya.rikzo.data.model.UserData
import com.aditya.rikzo.data.network.NetworkResult
import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthUnitTest {

    private val gson = Gson()

    @Test
    fun loginRequest_serialization_isCorrect() {
        val request = LoginRequest(email = "passenger@example.com", password = "secretpassword")
        val json = gson.toJson(request)

        assertTrue(json.contains("passenger@example.com"))
        assertTrue(json.contains("secretpassword"))

        val deserialized = gson.fromJson(json, LoginRequest::class.java)
        assertEquals("passenger@example.com", deserialized.email)
        assertEquals("secretpassword", deserialized.password)
    }

    @Test
    fun registerRequest_passenger_isCorrect() {
        val request = RegisterRequest(
            name = "Test Passenger",
            email = "passenger@test.com",
            password = "password123",
            role = "passenger"
        )
        val json = gson.toJson(request)

        assertTrue(json.contains("Test Passenger"))
        assertTrue(json.contains("passenger"))
        assertNull(request.vehicleNumber)
        assertNull(request.capacity)
    }

    @Test
    fun registerRequest_driver_isCorrect() {
        val request = RegisterRequest(
            name = "Test Driver",
            email = "driver@test.com",
            password = "driverpassword",
            role = "driver",
            vehicleNumber = "ABC-1234",
            capacity = 4
        )
        val json = gson.toJson(request)

        assertTrue(json.contains("driver"))
        assertTrue(json.contains("ABC-1234"))
        assertEquals(4, request.capacity)
    }

    @Test
    fun authResponse_deserialization_isCorrect() {
        val jsonResponse = """
            {
                "token": "header.payload.signature",
                "user": {
                    "id": "60d5ec49f1b2c81234567890",
                    "name": "Jane Driver",
                    "email": "jane@example.com",
                    "role": "driver"
                }
            }
        """.trimIndent()

        val response = gson.fromJson(jsonResponse, AuthResponse::class.java)
        assertEquals("header.payload.signature", response.token)
        assertEquals("60d5ec49f1b2c81234567890", response.user.id)
        assertEquals("Jane Driver", response.user.name)
        assertEquals("jane@example.com", response.user.email)
        assertEquals("driver", response.user.role)
    }

    @Test
    fun errorResponse_deserialization_isCorrect() {
        val jsonError = """{"error": "Invalid credentials"}"""
        val response = gson.fromJson(jsonError, ErrorResponse::class.java)
        assertEquals("Invalid credentials", response.error)
    }

    @Test
    fun networkResult_sealedClass_handlesTypes() {
        val user = UserData(id = "1", name = "Test", email = "test@test.com", role = "passenger")
        val successResult: NetworkResult<UserData> = NetworkResult.Success(user)
        val errorResult: NetworkResult<UserData> = NetworkResult.Error("Bad request", 400)
        val exceptionResult: NetworkResult<UserData> = NetworkResult.Exception(RuntimeException("Network failure"))

        assertTrue(successResult is NetworkResult.Success)
        assertEquals("Test", (successResult as NetworkResult.Success).data.name)

        assertTrue(errorResult is NetworkResult.Error)
        assertEquals(400, (errorResult as NetworkResult.Error).code)

        assertTrue(exceptionResult is NetworkResult.Exception)
        assertEquals("Network failure", (exceptionResult as NetworkResult.Exception).e.message)
    }
}
