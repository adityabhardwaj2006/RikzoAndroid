package com.aditya.rikzo.data.network

import com.aditya.rikzo.data.model.AuthResponse
import com.aditya.rikzo.data.model.AvailabilityRequest
import com.aditya.rikzo.data.model.DriverProfileDto
import com.aditya.rikzo.data.model.GroupDispatchResponse
import com.aditya.rikzo.data.model.GroupDto
import com.aditya.rikzo.data.model.LocationUpdateRequest
import com.aditya.rikzo.data.model.LocationUpdateResponse
import com.aditya.rikzo.data.model.LoginRequest
import com.aditya.rikzo.data.model.MatchingStatusDto
import com.aditya.rikzo.data.model.OfferDto
import com.aditya.rikzo.data.model.RegisterRequest
import com.aditya.rikzo.data.model.RideRequestCreate
import com.aditya.rikzo.data.model.RideRequestDto
import com.aditya.rikzo.data.model.SimulationResponse
import com.aditya.rikzo.data.model.SimulationStartRequest
import com.aditya.rikzo.data.model.TripCancelRequest
import com.aditya.rikzo.data.model.TripDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

interface RikzoApiService {

    @POST("api/auth/register")
    suspend fun register(
        @Body request: RegisterRequest
    ): Response<AuthResponse>

    @POST("api/auth/login")
    suspend fun login(
        @Body request: LoginRequest
    ): Response<AuthResponse>

    @POST("api/requests")
    suspend fun createRideRequest(
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body request: RideRequestCreate
    ): Response<RideRequestDto>

    @GET("api/requests/{id}")
    suspend fun getRideRequest(
        @Path("id") requestId: String
    ): Response<RideRequestDto>

    @GET("api/requests/{id}/matching")
    suspend fun getRequestMatchingStatus(
        @Path("id") requestId: String
    ): Response<MatchingStatusDto>

    @POST("api/requests/{id}/cancel")
    suspend fun cancelRideRequest(
        @Path("id") requestId: String
    ): Response<RideRequestDto>

    @GET("api/requests/{id}/group")
    suspend fun getRequestGroup(
        @Path("id") requestId: String
    ): Response<GroupDto>

    // Driver Endpoints
    @PUT("api/drivers/availability")
    suspend fun setDriverAvailability(
        @Body request: AvailabilityRequest
    ): Response<DriverProfileDto>

    @PUT("api/drivers/location")
    suspend fun updateDriverLocation(
        @Body request: LocationUpdateRequest
    ): Response<LocationUpdateResponse>

    @GET("api/drivers/offers")
    suspend fun getDriverOffers(): Response<List<OfferDto>>

    @POST("api/drivers/offers/{id}/accept")
    suspend fun acceptOffer(
        @Path("id") offerId: String
    ): Response<OfferDto>

    @POST("api/drivers/offers/{id}/reject")
    suspend fun rejectOffer(
        @Path("id") offerId: String
    ): Response<OfferDto>

    @POST("api/drivers/groups/form")
    suspend fun triggerGroupDispatch(): Response<GroupDispatchResponse>

    // Trip Endpoints
    @GET("api/drivers/trips/active")
    suspend fun getActiveTrip(): Response<TripDto>

    @POST("api/drivers/trips/{id}/start")
    suspend fun startTrip(
        @Path("id") groupId: String
    ): Response<TripDto>

    @POST("api/drivers/trips/{id}/complete")
    suspend fun completeTrip(
        @Path("id") tripId: String
    ): Response<TripDto>

    @POST("api/drivers/trips/{id}/cancel")
    suspend fun cancelTrip(
        @Path("id") tripId: String,
        @Body request: TripCancelRequest
    ): Response<TripDto>

    @GET("api/requests/trips/{id}")
    suspend fun getPassengerTrip(
        @Path("id") tripId: String
    ): Response<TripDto>

    // Simulation Endpoints
    @POST("api/simulation/start")
    suspend fun startSimulation(
        @Body request: SimulationStartRequest
    ): Response<SimulationResponse>

    @GET("api/simulation/{simulationId}")
    suspend fun getSimulation(
        @Path("simulationId") simulationId: String
    ): Response<SimulationResponse>

    @POST("api/simulation/{simulationId}/restart")
    suspend fun restartSimulation(
        @Path("simulationId") simulationId: String,
        @Body request: Map<String, Any> = emptyMap()
    ): Response<SimulationResponse>
}
