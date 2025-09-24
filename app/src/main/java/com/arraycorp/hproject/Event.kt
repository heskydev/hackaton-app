package com.arraycorp.hproject

import com.google.gson.annotations.SerializedName
import retrofit2.Call
import retrofit2.http.Body
import retrofit2.http.POST
import java.time.Instant

data class Event(
    val name: String,
    @SerializedName("tagId")
    val mac: String,
    val battery: Int,
    @SerializedName("signalStrenth")
    val rssi: Int,
    @SerializedName("timestamp")
    val timestamp: Instant,
    @SerializedName("readerId")
    val readerId: Int = 1,
)

data class EventResponse(
    @SerializedName("success")
    val success: Boolean)

interface ApiService {
    @POST("/ble/events")
    fun postEvent(@Body event: Event): Call<EventResponse>
}
