package com.arraycorp.hproject

import com.google.gson.annotations.SerializedName
import retrofit2.Call
import retrofit2.http.Body
import retrofit2.http.POST

data class Event(
    @SerializedName("name")
    val name: String,
    @SerializedName("tag")
    val mac: String,
    @SerializedName("battery")
    val battery: Int,
    @SerializedName("signalStrenth")
    val rssi: Int)

data class EventResponse(
    @SerializedName("success")
    val success: Boolean)

interface ApiService {
    @POST("/ble/events")
    fun postEvent(@Body event: Event): Call<EventResponse>
}
