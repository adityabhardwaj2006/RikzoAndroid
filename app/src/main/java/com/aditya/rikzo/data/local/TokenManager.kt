package com.aditya.rikzo.data.local

import android.content.Context
import android.content.SharedPreferences
import com.aditya.rikzo.data.model.LocationDto
import com.aditya.rikzo.data.model.UserData

class TokenManager(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    fun saveSession(token: String, user: UserData) {
        prefs.edit().apply {
            putString(KEY_TOKEN, token)
            putString(KEY_USER_ID, user.id)
            putString(KEY_USER_NAME, user.name)
            putString(KEY_USER_EMAIL, user.email)
            putString(KEY_USER_ROLE, user.role)
            apply()
        }
    }

    fun getToken(): String? = prefs.getString(KEY_TOKEN, null)

    fun getUserData(): UserData? {
        val id = prefs.getString(KEY_USER_ID, null) ?: return null
        val name = prefs.getString(KEY_USER_NAME, null) ?: return null
        val email = prefs.getString(KEY_USER_EMAIL, null) ?: return null
        val role = prefs.getString(KEY_USER_ROLE, null) ?: return null
        return UserData(id = id, name = name, email = email, role = role)
    }

    fun isLoggedIn(): Boolean {
        return !getToken().isNullOrBlank() && getUserData() != null
    }

    fun clearSession() {
        prefs.edit().clear().apply()
    }

    fun saveActiveRequestId(requestId: String?) {
        prefs.edit().putString(KEY_ACTIVE_REQUEST_ID, requestId).apply()
    }

    fun getActiveRequestId(): String? = prefs.getString(KEY_ACTIVE_REQUEST_ID, null)

    fun saveActiveLocations(pickup: LocationDto?, dropoff: LocationDto?) {
        val editor = prefs.edit()
        if (pickup != null) {
            editor.putString(KEY_PICKUP_LAT, pickup.lat.toString())
            editor.putString(KEY_PICKUP_LNG, pickup.lng.toString())
            editor.putString(KEY_PICKUP_ADDR, pickup.address ?: "")
        }
        if (dropoff != null) {
            editor.putString(KEY_DROPOFF_LAT, dropoff.lat.toString())
            editor.putString(KEY_DROPOFF_LNG, dropoff.lng.toString())
            editor.putString(KEY_DROPOFF_ADDR, dropoff.address ?: "")
        }
        editor.apply()
    }

    fun getActivePickupLocation(): LocationDto? {
        val latStr = prefs.getString(KEY_PICKUP_LAT, null) ?: return null
        val lngStr = prefs.getString(KEY_PICKUP_LNG, null) ?: return null
        val addr = prefs.getString(KEY_PICKUP_ADDR, null)
        val lat = latStr.toDoubleOrNull() ?: return null
        val lng = lngStr.toDoubleOrNull() ?: return null
        return LocationDto(lat = lat, lng = lng, address = addr?.ifBlank { null })
    }

    fun getActiveDropoffLocation(): LocationDto? {
        val latStr = prefs.getString(KEY_DROPOFF_LAT, null) ?: return null
        val lngStr = prefs.getString(KEY_DROPOFF_LNG, null) ?: return null
        val addr = prefs.getString(KEY_DROPOFF_ADDR, null)
        val lat = latStr.toDoubleOrNull() ?: return null
        val lng = lngStr.toDoubleOrNull() ?: return null
        return LocationDto(lat = lat, lng = lng, address = addr?.ifBlank { null })
    }

    companion object {
        private const val PREF_NAME = "rikzo_session_prefs"
        private const val KEY_TOKEN = "jwt_token"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_USER_NAME = "user_name"
        private const val KEY_USER_EMAIL = "user_email"
        private const val KEY_USER_ROLE = "user_role"
        private const val KEY_ACTIVE_REQUEST_ID = "active_request_id"
        private const val KEY_PICKUP_LAT = "active_pickup_lat"
        private const val KEY_PICKUP_LNG = "active_pickup_lng"
        private const val KEY_PICKUP_ADDR = "active_pickup_addr"
        private const val KEY_DROPOFF_LAT = "active_dropoff_lat"
        private const val KEY_DROPOFF_LNG = "active_dropoff_lng"
        private const val KEY_DROPOFF_ADDR = "active_dropoff_addr"
    }
}
