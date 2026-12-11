package com.expense.android

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST

@JsonClass(generateAdapter = true)
data class CreateExpenseRequest(
    val date: String,
    val amount: Double,
    val description: String,
    @Json(name = "typeId") val typeId: String? = null,
    @Json(name = "subtypeId") val subtypeId: String? = null,
    @Json(name = "paymentMethodId") val paymentMethodId: String? = null
)

interface ExpenseApiService {
    @POST("expenses")
    suspend fun createExpense(
        @Header("Authorization") authorization: String,
        @Body request: CreateExpenseRequest
    ): Any
}

object ExpenseApi {
    private val moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    val service: ExpenseApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BuildConfig.API_BASE_URL)
            .client(OkHttpClient.Builder().build())
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(ExpenseApiService::class.java)
    }
}
