package com.example.ecoresiduosmobile

import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Call
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part

interface LoteApiService {
    @Multipart
    @POST("api/lotes/clasificar")
    fun enviarLote(
        @Part foto: MultipartBody.Part,
        @Part("material_sugerido") materialSugerido: RequestBody,
        @Part("confianza") confianza: RequestBody,
        @Part("operario_id") operarioId: RequestBody
    ): Call<ResponseBody>
}