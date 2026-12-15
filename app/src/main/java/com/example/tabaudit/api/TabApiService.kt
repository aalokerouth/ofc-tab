package com.example.tabaudit.api

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST

interface TabApiService {

    @POST("api/token/")
    suspend fun login(@Body request: LoginRequest): Response<AuthResponse>

    // --- User Endpoints ---
    @GET("api/possession/")
    suspend fun getMyDevices(@Header("Authorization") token: String): Response<List<DevicePossession>>

    @GET("api/tablets/available/")
    suspend fun getAvailableTablets(@Header("Authorization") token: String): Response<List<AvailableTablet>>

    @POST("api/assign/")
    suspend fun assignTablet(
        @Header("Authorization") token: String,
        @Body request: AssignRequest
    ): Response<ApiMessageResponse>

    @POST("api/return/initiate/")
    suspend fun initiateReturn(
        @Header("Authorization") token: String,
        @Body request: ReturnInitRequest
    ): Response<ApiMessageResponse>

    // --- Admin Endpoints ---
    @GET("api/admin/dashboard/")
    suspend fun getDashboardStats(@Header("Authorization") token: String): Response<AdminStats>

    @POST("api/return/verify/")
    suspend fun verifyReturn(
        @Header("Authorization") token: String,
        @Body request: ReturnVerifyRequest
    ): Response<ApiMessageResponse>

    @POST("api/transfer/initiate/")
    suspend fun initiateTransfer(
        @Header("Authorization") token: String,
        @Body request: TransferInitRequest
    ): Response<TransferInitResponse>

    @POST("api/transfer/accept/")
    suspend fun acceptTransfer(
        @Header("Authorization") token: String,
        @Body request: TransferAcceptRequest
    ): Response<ApiMessageResponse>

    @POST("api/admin/force-return/")
    suspend fun adminForceReturn(
        @Header("Authorization") token: String,
        @Body request: ForceReturnRequest
    ): Response<ApiMessageResponse>

    @GET("api/user/history/")
    suspend fun getUserHistory(
        @Header("Authorization") token: String
    ): Response<List<UserHistoryItem>>
}