package com.example.linkedininterno

import android.content.Context
import android.text.InputType
import android.view.Gravity
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import com.example.linkedininterno.network.RetrofitClient
import com.google.gson.JsonObject
import org.json.JSONObject
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

object PostulacionHelper {

    fun mostrarDialogoPostulacion(
        context: Context,
        idVacante: Int,
        tituloVacante: String,
        onPostulacionExitosa: (() -> Unit)? = null
    ) {
        val prefs = context.getSharedPreferences("SesionUsuario", Context.MODE_PRIVATE)
        val token = prefs.getString("TOKEN", "") ?: ""

        if (token.isEmpty()) {
            Toast.makeText(context, "Sesión no válida. Inicia sesión de nuevo.", Toast.LENGTH_SHORT).show()
            return
        }

        val paddingPx = (20 * context.resources.displayMetrics.density).toInt()
        val contenedor = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(paddingPx, paddingPx / 2, paddingPx, 0)
        }

        val etMensaje = EditText(context).apply {
            hint = "Escribe un breve mensaje de presentación para la empresa..."
            minLines = 3
            maxLines = 6
            gravity = Gravity.TOP or Gravity.START
            inputType = InputType.TYPE_CLASS_TEXT or
                    InputType.TYPE_TEXT_FLAG_MULTI_LINE or
                    InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        }
        contenedor.addView(etMensaje)

        AlertDialog.Builder(context)
            .setTitle("Postularse a: $tituloVacante")
            .setView(contenedor)
            .setPositiveButton("Enviar postulación") { _, _ ->
                val mensaje = etMensaje.text.toString().trim()
                if (mensaje.isEmpty()) {
                    Toast.makeText(context, "Por favor escribe un mensaje para la empresa", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                enviarPostulacion(context, token, idVacante, mensaje, onPostulacionExitosa)
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun enviarPostulacion(
        context: Context,
        token: String,
        idVacante: Int,
        mensaje: String,
        onPostulacionExitosa: (() -> Unit)?
    ) {
        RetrofitClient.instance.postularseAVacante("Bearer $token", idVacante, mensaje)
            .enqueue(object : Callback<JsonObject> {
                override fun onResponse(call: Call<JsonObject>, response: Response<JsonObject>) {
                    if (response.isSuccessful) {
                        Toast.makeText(context, "¡Postulación enviada con éxito!", Toast.LENGTH_SHORT).show()
                        onPostulacionExitosa?.invoke()
                    } else {
                        val errorRaw = response.errorBody()?.string() ?: ""
                        val mensajeError = try {
                            val json = JSONObject(errorRaw)
                            json.optString("message").ifBlank {
                                "No se pudo completar la postulación (${response.code()})"
                            }
                        } catch (_: Exception) {
                            "No se pudo completar la postulación (${response.code()})"
                        }

                        AlertDialog.Builder(context)
                            .setTitle("No se pudo postular")
                            .setMessage(mensajeError)
                            .setPositiveButton("Entendido", null)
                            .show()
                    }
                }

                override fun onFailure(call: Call<JsonObject>, t: Throwable) {
                    Toast.makeText(context, "Error de red: ${t.message}", Toast.LENGTH_SHORT).show()
                }
            })
    }
}