package com.example.mobile.data

import retrofit2.Call
import retrofit2.http.*

interface ApiService {
    @POST("register")
    fun registerUser(@Body request: RegisterRequest): Call<UserResponse>

    @FormUrlEncoded
    @POST("token")
    fun loginUser(
        @Field("username") email: String,
        @Field("password") pass: String
    ): Call<TokenResponse>

    @GET("devices/")
    fun getMyDevices(): Call<List<DeviceResponse>>

    @POST("devices/")
    fun createDevice(@Body device: DeviceCreate): Call<DeviceResponse>

    @POST("devices/{device_id}/logs/")
    fun createLog(
        @Path("device_id") deviceId: String,
        @Body log: LogCreate
    ): Call<LogCreate>

    @GET("devices/{device_id}/stats")
    fun getDeviceStats(
        @Path("device_id") deviceId: String,
        @Query("days") days: Int = 7
    ): Call<StatsResponse>
}