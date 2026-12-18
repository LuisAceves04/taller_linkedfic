package com.example.linkedininterno

import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.example.linkedininterno.network.RetrofitClient
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.gson.JsonObject
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.io.File
import java.io.FileOutputStream

class EditProfileAdminActivity : AppCompatActivity() {

    private lateinit var ivEditAvatarAdmin: ImageView
    private lateinit var tvEditAvatarInitialAdmin: TextView
    private lateinit var btnCambiarAvatarAdmin: MaterialButton
    private lateinit var etEditAdminUsername: TextInputEditText
    private lateinit var etEditAdminNumeroEmpleado: TextInputEditText
    private lateinit var etEditAdminTelefono: TextInputEditText
    private lateinit var etEditAdminSobreMi: TextInputEditText
    private lateinit var etEditAdminPassword: TextInputEditText
    private lateinit var btnGuardarPerfilAdmin: MaterialButton
    private lateinit var btnCancelarEditAdmin: MaterialButton

    private var avatarUriSeleccionado: Uri? = null

    private val seleccionarAvatarLauncher =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            if (uri != null) {
                avatarUriSeleccionado = uri
                tvEditAvatarInitialAdmin.visibility = View.GONE
                ivEditAvatarAdmin.visibility = View.VISIBLE
                Glide.with(this)
                    .load(uri)
                    .centerCrop()
                    .into(ivEditAvatarAdmin)
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit_profile_admin)

        ivEditAvatarAdmin = findViewById(R.id.ivEditAvatarAdmin)
        tvEditAvatarInitialAdmin = findViewById(R.id.tvEditAvatarInitialAdmin)
        btnCambiarAvatarAdmin = findViewById(R.id.btnCambiarAvatarAdmin)
        etEditAdminUsername = findViewById(R.id.etEditAdminUsername)
        etEditAdminNumeroEmpleado = findViewById(R.id.etEditAdminNumeroEmpleado)
        etEditAdminTelefono = findViewById(R.id.etEditAdminTelefono)
        etEditAdminSobreMi = findViewById(R.id.etEditAdminSobreMi)
        etEditAdminPassword = findViewById(R.id.etEditAdminPassword)
        btnGuardarPerfilAdmin = findViewById(R.id.btnGuardarPerfilAdmin)
        btnCancelarEditAdmin = findViewById(R.id.btnCancelarEditAdmin)

        btnCambiarAvatarAdmin.setOnClickListener {
            seleccionarAvatarLauncher.launch("image/*")
        }

        btnCancelarEditAdmin.setOnClickListener {
            finish()
        }

        btnGuardarPerfilAdmin.setOnClickListener {
            guardarCambiosPerfil()
        }

        cargarDatosActuales()
    }

    private fun obtenerToken(): String {
        val prefs = getSharedPreferences("SesionUsuario", MODE_PRIVATE)
        return prefs.getString("TOKEN", "") ?: ""
    }

    private fun cargarDatosActuales() {
        val token = obtenerToken()
        if (token.isEmpty()) return

        RetrofitClient.instance.obtenerPerfil("Bearer $token")
            .enqueue(object : Callback<RespuestaPerfil> {
                override fun onResponse(
                    call: Call<RespuestaPerfil>,
                    response: Response<RespuestaPerfil>
                ) {
                    if (response.isSuccessful && response.body() != null) {
                        val usuario = response.body()?.usuario ?: return
                        val admin = usuario.administrador

                        val username = admin?.username ?: ""
                        etEditAdminUsername.setText(username)
                        etEditAdminNumeroEmpleado.setText(admin?.numeroEmpleado ?: "")
                        etEditAdminTelefono.setText(usuario.telefono ?: "")
                        etEditAdminSobreMi.setText(usuario.sobreMi ?: "")

                        val avatarUrl = usuario.avatar
                        if (!avatarUrl.isNullOrEmpty()) {
                            tvEditAvatarInitialAdmin.visibility = View.GONE
                            ivEditAvatarAdmin.visibility = View.VISIBLE
                            val urlCompleta = if (avatarUrl.startsWith("http")) {
                                avatarUrl
                            } else {
                                "http://10.0.2.2:8000/storage/${avatarUrl.trimStart('/')}"
                            }
                            Glide.with(this@EditProfileAdminActivity)
                                .load(urlCompleta)
                                .centerCrop()
                                .into(ivEditAvatarAdmin)
                        } else {
                            tvEditAvatarInitialAdmin.visibility = View.VISIBLE
                            ivEditAvatarAdmin.visibility = View.GONE
                            val inicial = (username.firstOrNull()
                                ?: usuario.email?.firstOrNull()
                                ?: 'A').toString().uppercase()
                            tvEditAvatarInitialAdmin.text = inicial
                        }
                    }
                }

                override fun onFailure(call: Call<RespuestaPerfil>, t: Throwable) {
                    Toast.makeText(
                        this@EditProfileAdminActivity,
                        "Error al cargar datos: ${t.message}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            })
    }

    private fun guardarCambiosPerfil() {
        val token = obtenerToken()
        if (token.isEmpty()) {
            Toast.makeText(this, "Sesión no válida", Toast.LENGTH_SHORT).show()
            return
        }

        val username = etEditAdminUsername.text.toString().trim()
        val numeroEmpleado = etEditAdminNumeroEmpleado.text.toString().trim()
        val telefono = etEditAdminTelefono.text.toString().trim()
        val sobreMi = etEditAdminSobreMi.text.toString().trim()
        val password = etEditAdminPassword.text.toString().trim()

        if (username.isEmpty()) {
            Toast.makeText(this, "El usuario de gestión no puede estar vacío", Toast.LENGTH_SHORT).show()
            return
        }

        btnGuardarPerfilAdmin.isEnabled = false
        btnGuardarPerfilAdmin.text = "Guardando..."

        val textPlain = "text/plain".toMediaTypeOrNull()
        val methodBody = "PUT".toRequestBody(textPlain)
        val usernameBody = username.toRequestBody(textPlain)
        val numeroEmpleadoBody = if (numeroEmpleado.isNotEmpty()) numeroEmpleado.toRequestBody(textPlain) else null
        val telefonoBody = telefono.toRequestBody(textPlain)
        val sobreMiBody = sobreMi.toRequestBody(textPlain)
        val passwordBody = if (password.isNotEmpty()) password.toRequestBody(textPlain) else null

        var avatarPart: MultipartBody.Part? = null
        if (avatarUriSeleccionado != null) {
            try {
                val mimeType = contentResolver.getType(avatarUriSeleccionado!!) ?: "image/jpeg"
                val file = File(cacheDir, "admin_avatar_temp.jpg")
                contentResolver.openInputStream(avatarUriSeleccionado!!)?.use { input ->
                    FileOutputStream(file).use { output ->
                        input.copyTo(output)
                    }
                }
                val requestFile = file.asRequestBody(mimeType.toMediaTypeOrNull())
                avatarPart = MultipartBody.Part.createFormData("avatar", file.name, requestFile)
            } catch (_: Exception) {
                Toast.makeText(this, "Error al procesar la imagen", Toast.LENGTH_SHORT).show()
            }
        }

        RetrofitClient.instance.updatePerfilAdmin(
            token = "Bearer $token",
            method = methodBody,
            username = usernameBody,
            numeroEmpleado = numeroEmpleadoBody,
            telefono = telefonoBody,
            sobreMi = sobreMiBody,
            password = passwordBody,
            avatar = avatarPart
        ).enqueue(object : Callback<JsonObject> {
            override fun onResponse(call: Call<JsonObject>, response: Response<JsonObject>) {
                btnGuardarPerfilAdmin.isEnabled = true
                btnGuardarPerfilAdmin.text = "Guardar cambios"

                if (response.isSuccessful) {
                    Toast.makeText(
                        this@EditProfileAdminActivity,
                        "Perfil actualizado correctamente",
                        Toast.LENGTH_SHORT
                    ).show()
                    finish()
                } else {
                    val errorMsg = try {
                        val raw = response.errorBody()?.string() ?: ""
                        JSONObject(raw).optString("message", "Error al actualizar (${response.code()})")
                    } catch (_: Exception) {
                        "Error al actualizar (${response.code()})"
                    }
                    Toast.makeText(this@EditProfileAdminActivity, errorMsg, Toast.LENGTH_LONG).show()
                }
            }

            override fun onFailure(call: Call<JsonObject>, t: Throwable) {
                btnGuardarPerfilAdmin.isEnabled = true
                btnGuardarPerfilAdmin.text = "Guardar cambios"
                Toast.makeText(
                    this@EditProfileAdminActivity,
                    "Error de red: ${t.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        })
    }
}