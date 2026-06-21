package com.example.ecoresiduosmobile

import android.graphics.Bitmap
import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.ResponseBody
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.File
import java.io.FileOutputStream

class MainActivity : AppCompatActivity() {

    private lateinit var ivPrevisualizacion: ImageView
    private lateinit var btnCamara: Button
    private lateinit var btnEnviar: Button
    private var capturedBitmap: Bitmap? = null

    // Contrato para capturar miniatura de la cámara
    private val takePicturePreview = registerForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
        if (bitmap != null) {
            capturedBitmap = bitmap
            ivPrevisualizacion.setImageBitmap(bitmap)
            btnEnviar.isEnabled = true
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        ivPrevisualizacion = findViewById(R.id.ivPrevisualizacion)
        btnCamara = findViewById(R.id.btnCamara)
        btnEnviar = findViewById(R.id.btnEnviar)

        btnCamara.setOnClickListener {
            takePicturePreview.launch(null)
        }

        btnEnviar.setOnClickListener {
            enviarImagen()
        }
    }

    private fun enviarImagen() {
        val bitmap = capturedBitmap ?: return

        // 1. Convertir Bitmap a File temporal
        val file = File(cacheDir, "temp_image.jpg")
        val os = FileOutputStream(file)
        bitmap.compress(Bitmap.CompressFormat.JPEG, 90, os)
        os.flush()
        os.close()

        // 2. Preparar Retrofit
        val interceptor = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }
        val client = OkHttpClient.Builder().addInterceptor(interceptor).build()

        val retrofit = Retrofit.Builder()
            .baseUrl("http://10.0.2.2:8000/")
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

        val service = retrofit.create(LoteApiService::class.java)

        // 3. Crear partes de la petición
        val requestFile = file.asRequestBody("image/jpeg".toMediaTypeOrNull())
        val body = MultipartBody.Part.createFormData("foto", file.name, requestFile)

        val material = "Aceite usado".toRequestBody("text/plain".toMediaTypeOrNull())
        val confianza = "95%".toRequestBody("text/plain".toMediaTypeOrNull())
        val operarioId = "1".toRequestBody("text/plain".toMediaTypeOrNull())

        // 4. Disparar petición
        btnEnviar.isEnabled = false
        service.enviarLote(body, material, confianza, operarioId).enqueue(object : Callback<ResponseBody> {
            override fun onResponse(call: Call<ResponseBody>, response: Response<ResponseBody>) {
                btnEnviar.isEnabled = true
                if (response.isSuccessful) {
                    val jsonResponse = response.body()?.string()
                    Toast.makeText(this@MainActivity, "Éxito: $jsonResponse", Toast.LENGTH_LONG).show()
                } else {
                    Toast.makeText(this@MainActivity, "Error: ${response.code()}", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<ResponseBody>, t: Throwable) {
                btnEnviar.isEnabled = true
                Toast.makeText(this@MainActivity, "Fallo de red: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }
}
