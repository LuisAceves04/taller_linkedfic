package com.example.linkedininterno

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import com.bumptech.glide.Glide
import com.example.linkedininterno.network.RetrofitClient
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import org.json.JSONObject
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class PerfilAlumnoFragment : Fragment() {

    private lateinit var tvHeaderUsername: TextView
    private lateinit var tvProfileName: TextView
    private lateinit var tvProfileRoleBadge: TextView
    private lateinit var tvProfileMajorValue: TextView
    private lateinit var tvProfileSemesterValue: TextView
    private lateinit var tvProfileEmailValue: TextView
    private lateinit var tvProfilePhoneValue: TextView
    private lateinit var tvProfileAboutValue: TextView
    private lateinit var tvProfileSkillsValue: TextView
    private lateinit var tvAvatarInitial: TextView
    private lateinit var cardAvatar: MaterialCardView
    private var ivAvatarPerfil: ImageView? = null
    private lateinit var btnLogoutProfile: Button
    private lateinit var btnVerCurriculum: Button
    private lateinit var btnEditProfile: Button
    private lateinit var btnAddSkill: Button
    private lateinit var btnSendMessage: Button
    private lateinit var btnMostrarInteres: MaterialButton

    private var tieneCurriculum: Boolean = false
    private var idUsuarioVisitado: Int = -1
    private var esMiPropioPerfil: Boolean = true

    private data class NivelOpcion(val id: Int, val nombre: String)

    private val catalogoHabilidades = mutableListOf<Habilidad>()
    private val catalogoNiveles = mutableListOf<NivelOpcion>()
    private var habilidadesActualesAlumno: List<Habilidad> = emptyList()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.activity_profile, container, false)

        val prefs = requireContext().getSharedPreferences("SesionUsuario", Context.MODE_PRIVATE)
        val miIdUsuario = prefs.getInt("ID_USUARIO", -1)
        val miIdRol = prefs.getInt("ID_ROL", 1)
        val miToken = prefs.getString("TOKEN", "") ?: ""

        idUsuarioVisitado = arguments?.getInt("ID_USUARIO", -1) ?: -1
        esMiPropioPerfil = (idUsuarioVisitado == -1 || idUsuarioVisitado == miIdUsuario)

        // Vincular componentes
        tvHeaderUsername = view.findViewById(R.id.tvHeaderUsername)
        tvProfileName = view.findViewById(R.id.tvProfileName)
        tvProfileRoleBadge = view.findViewById(R.id.tvProfileRoleBadge)
        tvProfileMajorValue = view.findViewById(R.id.tvProfileMajorValue)
        tvProfileSemesterValue = view.findViewById(R.id.tvProfileSemesterValue)
        tvProfileEmailValue = view.findViewById(R.id.tvProfileEmailValue)
        tvProfilePhoneValue = view.findViewById(R.id.tvProfilePhoneValue)
        tvProfileAboutValue = view.findViewById(R.id.tvProfileAboutValue)
        tvProfileSkillsValue = view.findViewById(R.id.tvProfileSkillsValue)
        tvAvatarInitial = view.findViewById(R.id.tvAvatarInitial)
        cardAvatar = view.findViewById(R.id.cardAvatar)
        btnLogoutProfile = view.findViewById(R.id.btnLogoutProfile)
        btnVerCurriculum = view.findViewById(R.id.btnDownloadCv)
        btnEditProfile = view.findViewById(R.id.btnEditProfile)
        btnAddSkill = view.findViewById(R.id.btnAddSkill)
        btnSendMessage = view.findViewById(R.id.btnSendMessage)
        btnMostrarInteres = view.findViewById(R.id.btnMostrarInteres)

        if (!esMiPropioPerfil) {
            btnEditProfile.visibility = View.GONE
            btnAddSkill.visibility = View.GONE
            btnLogoutProfile.visibility = View.GONE

            btnSendMessage.visibility = View.VISIBLE
            btnSendMessage.setOnClickListener {
                val intent = Intent(requireContext(), ChatActivity::class.java)
                intent.putExtra("DESTINATARIO_ID", idUsuarioVisitado.toString())
                startActivity(intent)
            }

            if (miIdRol == 2 && idUsuarioVisitado != -1) {
                btnMostrarInteres.visibility = View.VISIBLE

                btnMostrarInteres.setOnClickListener {
                    btnMostrarInteres.text = "Enviando..."
                    btnMostrarInteres.isEnabled = false

                    RetrofitClient.instance.mostrarInteres("Bearer $miToken", idUsuarioVisitado)
                        .enqueue(object : Callback<JsonObject> {
                            override fun onResponse(call: Call<JsonObject>, response: Response<JsonObject>) {
                                if (response.isSuccessful) {
                                    Toast.makeText(requireContext(), "Interés enviado con éxito", Toast.LENGTH_SHORT).show()
                                    btnMostrarInteres.text = "Interés Enviado"
                                    btnMostrarInteres.setBackgroundColor(Color.parseColor("#2E7D32"))
                                } else {
                                    Toast.makeText(requireContext(), "Error ${response.code()} al enviar interés", Toast.LENGTH_SHORT).show()
                                    btnMostrarInteres.text = "Destacar Interes"
                                    btnMostrarInteres.isEnabled = true
                                }
                            }

                            override fun onFailure(call: Call<JsonObject>, t: Throwable) {
                                Toast.makeText(requireContext(), "Error de red", Toast.LENGTH_SHORT).show()
                                btnMostrarInteres.text = "Destacar Interes"
                                btnMostrarInteres.isEnabled = true
                            }
                        })
                }
            } else {
                btnMostrarInteres.visibility = View.GONE
            }
        } else {
            btnSendMessage.visibility = View.GONE
            btnMostrarInteres.visibility = View.GONE
            btnAddSkill.visibility = View.VISIBLE

            // Cargar catálogos de habilidades y niveles desde la API
            cargarCatalogosHabilidadesYNiveles()

            btnAddSkill.setOnClickListener {
                abrirDialogoAgregarHabilidad()
            }

            // Permitir eliminar habilidades al tocar la lista en el perfil propio
            tvProfileSkillsValue.setOnClickListener {
                if (habilidadesActualesAlumno.isNotEmpty()) {
                    abrirDialogoEliminarHabilidad()
                }
            }
        }

        // Configuración del avatar
        ivAvatarPerfil = ImageView(requireContext()).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            scaleType = ImageView.ScaleType.CENTER_CROP
            visibility = View.GONE
        }
        cardAvatar.addView(ivAvatarPerfil)

        btnEditProfile.setOnClickListener {
            startActivity(Intent(requireContext(), EditProfileActivity::class.java))
        }

        btnLogoutProfile.setOnClickListener {
            prefs.edit().clear().apply()
            startActivity(Intent(requireContext(), LoginActivity::class.java))
            requireActivity().finish()
        }

        cargarDatosAlumno()

        return view
    }

    override fun onResume() {
        super.onResume()
        cargarDatosAlumno()
    }

    private fun cargarCatalogosHabilidadesYNiveles() {
        RetrofitClient.instance.obtenerHabilidades().enqueue(object : Callback<RespuestaHabilidades> {
            override fun onResponse(call: Call<RespuestaHabilidades>, response: Response<RespuestaHabilidades>) {
                if (response.isSuccessful && response.body() != null) {
                    val lista = response.body()!!.habilidades ?: response.body()!!.data ?: emptyList()
                    catalogoHabilidades.clear()
                    catalogoHabilidades.addAll(lista)
                }
            }

            override fun onFailure(call: Call<RespuestaHabilidades>, t: Throwable) {}
        })

        RetrofitClient.instance.obtenerNiveles().enqueue(object : Callback<JsonElement> {
            override fun onResponse(call: Call<JsonElement>, response: Response<JsonElement>) {
                if (response.isSuccessful && response.body() != null) {
                    val body = response.body()!!
                    val array = when {
                        body.isJsonArray -> body.asJsonArray
                        body.isJsonObject -> {
                            val obj = body.asJsonObject
                            obj.getAsJsonArray("niveles") ?: obj.getAsJsonArray("data")
                        }
                        else -> null
                    }
                    if (array != null) {
                        catalogoNiveles.clear()
                        for (item in array) {
                            if (item.isJsonObject) {
                                val obj = item.asJsonObject
                                val id = obj.get("idNivel")?.asInt ?: obj.get("id")?.asInt ?: continue
                                val nombre = obj.get("nivel")?.asString
                                    ?: obj.get("nombre")?.asString
                                    ?: "Nivel $id"
                                catalogoNiveles.add(NivelOpcion(id, nombre))
                            }
                        }
                    }
                }
            }

            override fun onFailure(call: Call<JsonElement>, t: Throwable) {}
        })
    }

    private fun abrirDialogoAgregarHabilidad() {
        if (catalogoHabilidades.isEmpty()) {
            Toast.makeText(requireContext(), "Cargando habilidades, intenta en un segundo...", Toast.LENGTH_SHORT).show()
            cargarCatalogosHabilidadesYNiveles()
            return
        }

        val nivelesDisponibles = if (catalogoNiveles.isNotEmpty()) {
            catalogoNiveles
        } else {
            listOf(
                NivelOpcion(1, "Básico"),
                NivelOpcion(2, "Intermedio"),
                NivelOpcion(3, "Avanzado")
            )
        }

        val context = requireContext()
        val paddingPx = (20 * resources.displayMetrics.density).toInt()
        val contenedor = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(paddingPx, paddingPx / 2, paddingPx, 0)
        }

        val lblHabilidad = TextView(context).apply {
            text = "Habilidad o tecnología"
            textSize = 14f
            setTextColor(Color.parseColor("#334155"))
        }
        val spinnerHabilidad = Spinner(context).apply {
            adapter = ArrayAdapter(
                context,
                android.R.layout.simple_spinner_dropdown_item,
                catalogoHabilidades.map { it.nombre ?: "Sin nombre" }
            )
        }

        val lblNivel = TextView(context).apply {
            text = "Nivel de dominio"
            textSize = 14f
            setTextColor(Color.parseColor("#334155"))
            setPadding(0, paddingPx / 2, 0, 0)
        }
        val spinnerNivel = Spinner(context).apply {
            adapter = ArrayAdapter(
                context,
                android.R.layout.simple_spinner_dropdown_item,
                nivelesDisponibles.map { it.nombre }
            )
        }

        contenedor.addView(lblHabilidad)
        contenedor.addView(spinnerHabilidad)
        contenedor.addView(lblNivel)
        contenedor.addView(spinnerNivel)

        AlertDialog.Builder(context)
            .setTitle("Agregar habilidad")
            .setView(contenedor)
            .setPositiveButton("Guardar") { _, _ ->
                val habilidadSeleccionada = catalogoHabilidades[spinnerHabilidad.selectedItemPosition]
                val nivelSeleccionado = nivelesDisponibles[spinnerNivel.selectedItemPosition]
                val idHabilidad = habilidadSeleccionada.id

                if (idHabilidad != null) {
                    guardarHabilidadEnServidor(idHabilidad, nivelSeleccionado.id)
                } else {
                    Toast.makeText(context, "Habilidad no válida", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun guardarHabilidadEnServidor(idHabilidad: Int, idNivel: Int) {
        val prefs = requireContext().getSharedPreferences("SesionUsuario", Context.MODE_PRIVATE)
        val token = prefs.getString("TOKEN", null) ?: return

        btnAddSkill.isEnabled = false
        RetrofitClient.instance.agregarHabilidad("Bearer $token", idHabilidad, idNivel)
            .enqueue(object : Callback<JsonObject> {
                override fun onResponse(call: Call<JsonObject>, response: Response<JsonObject>) {
                    btnAddSkill.isEnabled = true
                    if (response.isSuccessful) {
                        Toast.makeText(requireContext(), "Habilidad agregada", Toast.LENGTH_SHORT).show()
                        cargarDatosAlumno()
                    } else {
                        val errorMsg = try {
                            val raw = response.errorBody()?.string()
                            if (!raw.isNullOrEmpty()) JSONObject(raw).optString("message", "Error ${response.code()}")
                            else "Error ${response.code()}"
                        } catch (_: Exception) {
                            "No se pudo agregar (${response.code()})"
                        }
                        Toast.makeText(requireContext(), errorMsg, Toast.LENGTH_LONG).show()
                    }
                }

                override fun onFailure(call: Call<JsonObject>, t: Throwable) {
                    btnAddSkill.isEnabled = true
                    Toast.makeText(requireContext(), "Error de red: ${t.message}", Toast.LENGTH_SHORT).show()
                }
            })
    }

    private fun abrirDialogoEliminarHabilidad() {
        val nombres = habilidadesActualesAlumno.map { it.nombre ?: "Habilidad" }.toTypedArray()

        AlertDialog.Builder(requireContext())
            .setTitle("Selecciona una habilidad para eliminar")
            .setItems(nombres) { _, which ->
                val seleccionada = habilidadesActualesAlumno[which]
                val idPivot = seleccionada.pivot?.idAlumnoHabilidad
                if (idPivot != null) {
                    eliminarHabilidadEnServidor(idPivot)
                } else {
                    Toast.makeText(requireContext(), "No se encontró el ID de la relación", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun eliminarHabilidadEnServidor(idAlumnoHabilidad: Int) {
        val prefs = requireContext().getSharedPreferences("SesionUsuario", Context.MODE_PRIVATE)
        val token = prefs.getString("TOKEN", null) ?: return

        RetrofitClient.instance.eliminarHabilidad("Bearer $token", idAlumnoHabilidad)
            .enqueue(object : Callback<JsonObject> {
                override fun onResponse(call: Call<JsonObject>, response: Response<JsonObject>) {
                    if (response.isSuccessful) {
                        Toast.makeText(requireContext(), "Habilidad eliminada", Toast.LENGTH_SHORT).show()
                        cargarDatosAlumno()
                    } else {
                        Toast.makeText(requireContext(), "Error al eliminar (${response.code()})", Toast.LENGTH_SHORT).show()
                    }
                }

                override fun onFailure(call: Call<JsonObject>, t: Throwable) {
                    Toast.makeText(requireContext(), "Error de red: ${t.message}", Toast.LENGTH_SHORT).show()
                }
            })
    }

    private fun cargarDatosAlumno() {
        if (!isAdded) return
        val prefs = requireContext().getSharedPreferences("SesionUsuario", Context.MODE_PRIVATE)
        val token = prefs.getString("TOKEN", null) ?: return

        val call: Call<RespuestaPerfil> = if (esMiPropioPerfil) {
            RetrofitClient.instance.obtenerPerfil("Bearer $token")
        } else {
            RetrofitClient.instance.obtenerPerfilPorId("Bearer $token", idUsuarioVisitado)
        }

        call.enqueue(object : Callback<RespuestaPerfil> {
            override fun onResponse(call: Call<RespuestaPerfil>, response: Response<RespuestaPerfil>) {
                if (!isAdded) return
                if (response.isSuccessful && response.body() != null) {
                    val usuario = response.body()!!.usuario ?: return
                    val alumno = usuario.alumno ?: return

                    tvProfileName.text = "${alumno.nombre ?: ""} ${alumno.apellidoPaterno ?: ""} ${alumno.apellidoMaterno ?: ""}".trim()
                    tvHeaderUsername.text = alumno.nombre ?: "Usuario"
                    tvProfileRoleBadge.text = "Alumno"
                    tvProfileMajorValue.text = alumno.carrera?.carrera ?: "Sin carrera"
                    tvProfileSemesterValue.text = (alumno.semestre ?: 0).toString()

                    tvProfileEmailValue.text = usuario.email ?: "Sin correo"
                    tvProfilePhoneValue.text = usuario.telefono ?: "No registrado"
                    tvProfileAboutValue.text = usuario.sobreMi ?: "Sin descripción"

                    tieneCurriculum = !alumno.curriculum.isNullOrEmpty()
                    btnVerCurriculum.visibility = if (tieneCurriculum) View.VISIBLE else View.GONE

                    val habilidades = alumno.habilidades ?: emptyList()
                    habilidadesActualesAlumno = habilidades
                    tvProfileSkillsValue.text = if (habilidades.isNotEmpty()) {
                        habilidades.joinToString(", ") { it.nombre ?: "" }
                    } else {
                        "Sin habilidades registradas"
                    }

                    val avatarUrl = usuario.avatar
                    if (!avatarUrl.isNullOrEmpty()) {
                        tvAvatarInitial.visibility = View.GONE
                        ivAvatarPerfil?.visibility = View.VISIBLE
                        val urlCompleta = if (avatarUrl.startsWith("http")) avatarUrl else "http://10.0.2.2:8000/storage/$avatarUrl"
                        Glide.with(this@PerfilAlumnoFragment).load(urlCompleta).centerCrop().into(ivAvatarPerfil!!)
                    } else {
                        tvAvatarInitial.visibility = View.VISIBLE
                        ivAvatarPerfil?.visibility = View.GONE
                        tvAvatarInitial.text = (alumno.nombre?.firstOrNull() ?: 'U').toString().uppercase()
                    }
                }
            }

            override fun onFailure(call: Call<RespuestaPerfil>, t: Throwable) {
                if (isAdded) {
                    Toast.makeText(context, "Error de red: ${t.message}", Toast.LENGTH_SHORT).show()
                }
            }
        })
    }
}