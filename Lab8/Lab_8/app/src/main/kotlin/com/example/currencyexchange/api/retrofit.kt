package com.example.currencyexchange.api

import com.example.currencyexchange.api.model.AuthResponse
import com.example.currencyexchange.api.model.ExchangeRates
import com.example.currencyexchange.api.model.LoginRequest
import com.example.currencyexchange.api.model.RegisterRequest
import com.example.currencyexchange.api.model.Transaction
import com.example.currencyexchange.api.model.TransactionResponse
import com.example.currencyexchange.api.model.Wallet
import retrofit2.Call
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PUT

private const val BASE_URL = "http://10.0.2.2:5000/"

interface ExchangeInterface {
    @GET("exchangeRate")
    fun getExchangeRate(): Call<ExchangeRates>

    @POST("user")
    fun register(@Body request: RegisterRequest): Call<Void>

    @POST("authentication")
    fun login(@Body request: LoginRequest): Call<AuthResponse>

    @POST("transaction")
    fun addTransaction(
        @Header("Authorization") token: String,
        @Body transaction: Transaction
    ): Call<TransactionResponse>

    @PUT("wallet")
    fun updateWallet(
        @Header("Authorization") token: String,
        @Body wallet: Wallet
    ): Call<Wallet>
}

object ExchangeService {
    val instance: ExchangeInterface by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ExchangeInterface::class.java)
    }
}
