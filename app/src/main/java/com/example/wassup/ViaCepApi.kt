package com.example.wassup

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path

data class ViaCepResponse(
    val localidade: String? = null,
    val uf: String? = null,
    val erro: Boolean? = null
)

interface ViaCepService {

    @GET("ws/{cep}/json/")
    suspend fun buscarCep(
        @Path("cep") cep: String
    ): ViaCepResponse
}

object ViaCepApi {

    private val api: ViaCepService = Retrofit.Builder()
        .baseUrl("https://viacep.com.br/")
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(ViaCepService::class.java)

    suspend fun buscar(cep: String): ViaCepResponse {
        return api.buscarCep(cep)
    }
}
