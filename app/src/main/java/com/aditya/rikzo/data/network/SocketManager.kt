package com.aditya.rikzo.data.network

import com.aditya.rikzo.data.local.TokenManager
import com.aditya.rikzo.data.model.LocationDto
import com.google.gson.Gson
import io.socket.client.IO
import io.socket.client.Socket
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import org.json.JSONObject

sealed class SocketEvent {
    data class RoomJoined(val room: String) : SocketEvent()
    data class GroupFormed(val groupId: String, val requestIds: List<String>) : SocketEvent()
    data class OfferReceived(val offerId: String, val groupId: String, val expiresAt: String) : SocketEvent()
    data class OfferAccepted(val offerId: String, val groupId: String, val driverId: String?) : SocketEvent()
    data class OfferRejected(val offerId: String, val groupId: String) : SocketEvent()
    data class OfferExpired(val offerId: String, val groupId: String) : SocketEvent()
    data class TripStarted(val tripId: String, val groupId: String, val driverId: String) : SocketEvent()
    data class TripUpdated(
        val tripId: String,
        val status: String,
        val distanceTravelledKm: Double?,
        val remainingDistanceKm: Double?,
        val lastLocation: LocationDto?
    ) : SocketEvent()
    data class TripCompleted(val tripId: String, val state: String) : SocketEvent()
    data class TripCancelled(val tripId: String, val state: String) : SocketEvent()
    data class DriverLocationUpdate(val driverId: String, val lat: Double, val lng: Double) : SocketEvent()
    data class ErrorEvent(val message: String) : SocketEvent()
}

class SocketManager(
    private val tokenManager: TokenManager,
    private val serverUrl: String = "http://10.0.2.2:4000"
) {
    private var socket: Socket? = null
    private val gson = Gson()
    private val scope = CoroutineScope(Dispatchers.IO)

    private val _socketEvents = MutableSharedFlow<SocketEvent>(extraBufferCapacity = 64)
    val socketEvents: SharedFlow<SocketEvent> = _socketEvents.asSharedFlow()

    fun connect() {
        if (socket?.connected() == true) return

        val token = tokenManager.getToken() ?: return
        try {
            val options = IO.Options().apply {
                auth = mapOf("token" to token)
                forceNew = true
                reconnection = true
            }

            socket = IO.socket(serverUrl, options).apply {
                on(Socket.EVENT_CONNECT) {
                    // Connected
                }

                on("room_joined") { args ->
                    if (args.isNotEmpty() && args[0] is JSONObject) {
                        val json = args[0] as JSONObject
                        val room = json.optString("room", "")
                        emitEvent(SocketEvent.RoomJoined(room))
                    }
                }

                on("offer:received") { args ->
                    if (args.isNotEmpty() && args[0] is JSONObject) {
                        val json = args[0] as JSONObject
                        emitEvent(
                            SocketEvent.OfferReceived(
                                offerId = json.optString("offerId"),
                                groupId = json.optString("groupId"),
                                expiresAt = json.optString("expiresAt")
                            )
                        )
                    }
                }

                on("trip:started") { args ->
                    if (args.isNotEmpty() && args[0] is JSONObject) {
                        val json = args[0] as JSONObject
                        emitEvent(
                            SocketEvent.TripStarted(
                                tripId = json.optString("tripId"),
                                groupId = json.optString("groupId"),
                                driverId = json.optString("driverId")
                            )
                        )
                    }
                }

                on("trip:updated") { args ->
                    if (args.isNotEmpty() && args[0] is JSONObject) {
                        val json = args[0] as JSONObject
                        val locObj = json.optJSONObject("lastLocation")
                        val loc = if (locObj != null) {
                            LocationDto(locObj.optDouble("lat", 0.0), locObj.optDouble("lng", 0.0))
                        } else null

                        emitEvent(
                            SocketEvent.TripUpdated(
                                tripId = json.optString("tripId"),
                                status = json.optString("status"),
                                distanceTravelledKm = if (json.has("distanceTravelledKm")) json.optDouble("distanceTravelledKm") else null,
                                remainingDistanceKm = if (json.has("remainingDistanceKm")) json.optDouble("remainingDistanceKm") else null,
                                lastLocation = loc
                            )
                        )
                    }
                }

                on("trip:completed") { args ->
                    if (args.isNotEmpty() && args[0] is JSONObject) {
                        val json = args[0] as JSONObject
                        emitEvent(
                            SocketEvent.TripCompleted(
                                tripId = json.optString("tripId"),
                                state = json.optString("state", "completed")
                            )
                        )
                    }
                }

                on("driver:location") { args ->
                    if (args.isNotEmpty() && args[0] is JSONObject) {
                        val json = args[0] as JSONObject
                        emitEvent(
                            SocketEvent.DriverLocationUpdate(
                                driverId = json.optString("driverId"),
                                lat = json.optDouble("lat", 0.0),
                                lng = json.optDouble("lng", 0.0)
                            )
                        )
                    }
                }

                on("error") { args ->
                    if (args.isNotEmpty() && args[0] is JSONObject) {
                        val json = args[0] as JSONObject
                        emitEvent(SocketEvent.ErrorEvent(json.optString("message", "Socket error")))
                    }
                }

                connect()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun joinRoom(room: String) {
        val payload = JSONObject().put("room", room)
        socket?.emit("join", payload)
    }

    fun leaveRoom(room: String) {
        val payload = JSONObject().put("room", room)
        socket?.emit("leave", payload)
    }

    fun sendDriverLocation(lat: Double, lng: Double) {
        val payload = JSONObject().put("lat", lat).put("lng", lng)
        socket?.emit("driver:location", payload)
    }

    fun disconnect() {
        socket?.disconnect()
        socket = null
    }

    private fun emitEvent(event: SocketEvent) {
        scope.launch {
            _socketEvents.emit(event)
        }
    }
}
