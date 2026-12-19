package com.medical.dosely.data.remote

import com.squareup.moshi.Moshi
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.create

fun provideSupabaseApi(
    supabaseUrl: String,
    anonKey: String,
    accessToken: () -> String?
): SupabaseApi {
    val client = OkHttpClient.Builder()
        .addInterceptor { chain ->
            val token = accessToken() ?: anonKey
            val request = chain.request()
                .newBuilder()
                .header("apikey", anonKey)
                .header("Authorization", "Bearer $token")
                .build()
            chain.proceed(request)
        }
        .build()

    return Retrofit.Builder()
        .baseUrl("$supabaseUrl/rest/v1/")
        .client(client)
        .addConverterFactory(MoshiConverterFactory.create(Moshi.Builder().build()))
        .build()
        .create(SupabaseApi::class.java)
}