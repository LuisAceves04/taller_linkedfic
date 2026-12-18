package com.example.linkedininterno

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.linkedininterno.network.RetrofitClient
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import org.json.JSONObject
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class PostulantesVacanteActivity : AppCompatActivity() {

    private data class EstadoOpcion(val id: Int, val nombre: String)

    private lateinit var rvPostulantes: RecyclerView
    private lateinit var tvSinPostulantes: TextView
    private lateinit var adapter: PostulantesAdapter

    private val listaPostulantes = mutableListOf<PostulacionItem>()
    private val listaEstados = mutableListOf<EstadoOpcion>()

    private var idVacante: Int = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_postulantes_vacante)

        idVacante = intent.getIntExtra("ID_VACANTE", -1)
        val tituloVacante = intent.getStringExtra("TITULO_VACANTE") ?: "Postulantes"

        val toolbar = findViewById<Toolbar>(R.id.toolbarPostulantes)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = tituloVacante
        toolbar.setNavigationOnClickListener { finish() }

        rvPostulantes = findViewById(R.id.rvPostulantes)
        tvSinPostulantes = findViewById(R.id.tvSinPostulantes)

        rvPostulantes.layoutManager = LinearLayoutManager(this)
        adapter = PostulantesAdapter(
            listaPostulantes = listaPostulantes,
            onVerPerfilClick = { idUsuarioAlumno ->
                val intent = Intent(this, ProfileActivity::class.java).apply {
                    putExtra("ID_USUARIO", idUsuarioAlumno)
                }
                startActivity(intent)
            },
            onChatearClick = { postulacion ->
                val intent = Intent(this, ChatActivity::class.java).apply {
                    putExtra("DESTINATARIO_ID", postulacion.idUsuarioAlumno.toString())
                    putExtra("DESTINATARIO_NOMBRE", postulacion.nombreCompleto)
                }
                startActivity(intent)
            },
            onCambiarEstadoClick = { postulacion, posicion ->
                mostrarDialogoCambiarEstado(postulacion, posicion)
            }
        )
        rvPostulantes.adapter = adapter

        if (idVacante == -1) {
            Toast.makeText(this, "Vacante no válida", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        cargarEstadosPorDefecto()
        cargarCatalogoEstados()
        cargarPostulantes()
    }

    private fun obtenerToken(): String {
        val prefs = getSharedPreferences("SesionUsuario", MODE_PRIVATE)
        return prefs.getString("TOKEN", "") ?: ""
    }

    private fun cargarEstadosPorDefecto() {
        listaEstados.clear()
        listaEstados.addAll(
            listOf(
                EstadoOpcion(1, "Pendiente"),
                EstadoOpcion(2, "En revisión"),
                EstadoOpcion(3, "Aceptado"),
                EstadoOpcion(4, "Rechazado")
            )
        )
    }

    private fun cargarCatalogoEstados() {
        RetrofitClient.instance.obtenerEstadosPostulacion().enqueue(object : Callback<JsonElement> {
            override fun onResponse(call: Call<JsonElement>, response: Response<JsonElement>) {
                if (response.isSuccessful && response.body() != null) {
                    val body = response.body()!!
                    val array = when {
                        body.isJsonArray -> body.asJsonArray
                        body.isJsonObject -> {
                            val obj = body.asJsonObject
                            obj.getAsJsonArray("estados")
                                ?: obj.getAsJsonArray("data")
                                ?: obj.getAsJsonArray("estados_postulacion")
                                ?: obj.getAsJsonArray("estadosPostulacion")
                        }
                        else -> null
                    }
                    if (array != null && array.size() > 0) {
                        val nuevosEstados = mutableListOf<EstadoOpcion>()
                        for (el in array) {
                            if (el.isJsonObject) {
                                val obj = el.asJsonObject
                                val id = obj.get("idEstadoPostulacion")?.asInt
                                    ?: obj.get("id")?.asInt
                                    ?: continue
                                val nombre = obj.get("nombre")?.asString
                                    ?: obj.get("estado")?.asString
                                    ?: "Estado $id"
                                nuevosEstados.add(EstadoOpcion(id, nombre))
                            }
                        }
                        if (nuevosEstados.isNotEmpty()) {
                            listaEstados.clear()
                            listaEstados.addAll(nuevosEstados)
                        }
                    }
                }
            }

            override fun onFailure(call: Call<JsonElement>, t: Throwable) {}
        })
    }

    private fun cargarPostulantes() {
        val token = obtenerToken()
        if (token.isEmpty()) return

        RetrofitClient.instance.obtenerPostulacionesVacante("Bearer $token", idVacante)
            .enqueue(object : Callback<JsonObject> {
                override fun onResponse(call: Call<JsonObject>, response: Response<JsonObject>) {
                    if (response.isSuccessful && response.body() != null) {
                        val root = response.body()!!
                        val postulacionesEl = root.get("postulaciones")
                        val dataArray = when {
                            postulacionesEl != null && postulacionesEl.isJsonObject ->
                                postulacionesEl.asJsonObject.getAsJsonArray("data")
                            postulacionesEl != null && postulacionesEl.isJsonArray ->
                                postulacionesEl.asJsonArray
                            root.has("data") && root.get("data").isJsonArray ->
                                root.getAsJsonArray("data")
                            else -> null
                        }

                        listaPostulantes.clear()

                        dataArray?.forEach { el ->
                            if (el.isJsonObject) {
                                val obj = el.asJsonObject
                                val idPostulacion = obj.get("idPostulacion")?.asInt ?: return@forEach
                                val idUsuario = obj.get("idUsuario")?.asInt ?: 0
                                val mensaje = if (obj.has("mensaje") && !obj.get("mensaje").isJsonNull) {
                                    obj.get("mensaje").asString
                                } else ""

                                val fechaRaw = if (obj.has("created_at") && !obj.get("created_at").isJsonNull) {
                                    obj.get("created_at").asString
                                } else ""
                                val fecha = if (fechaRaw.length >= 16) {
                                    fechaRaw.substring(0, 16).replace("T", " ")
                                } else {
                                    fechaRaw.ifEmpty { "Reciente" }
                                }

                                var nombreCompleto = "Alumno #$idUsuario"
                                var avatar: String? = null
                                if (obj.has("usuario") && obj.get("usuario").isJsonObject) {
                                    val userObj = obj.getAsJsonObject("usuario")
                                    if (userObj.has("avatar") && !userObj.get("avatar").isJsonNull) {
                                        avatar = userObj.get("avatar").asString
                                    }
                                    if (userObj.has("alumno") && userObj.get("alumno").isJsonObject) {
                                        val alumnoObj = userObj.getAsJsonObject("alumno")
                                        val nom = alumnoObj.get("nombre")?.takeIf { !it.isJsonNull }?.asString ?: ""
                                        val pat = (alumnoObj.get("apellidoPaterno") ?: alumnoObj.get("apellido_paterno"))
                                            ?.takeIf { !it.isJsonNull }?.asString ?: ""
                                        val mat = (alumnoObj.get("apellidoMaterno") ?: alumnoObj.get("apellido_materno"))
                                            ?.takeIf { !it.isJsonNull }?.asString ?: ""
                                        val armado = "$nom $pat $mat".trim()
                                        if (armado.isNotEmpty()) nombreCompleto = armado
                                    }
                                }

                                var idEstado = obj.get("idEstadoPostulacion")?.asInt ?: 1
                                var nombreEstado = listaEstados.find { it.id == idEstado }?.nombre ?: "Pendiente"
                                if (obj.has("estado") && obj.get("estado").isJsonObject) {
                                    val estObj = obj.getAsJsonObject("estado")
                                    idEstado = estObj.get("idEstadoPostulacion")?.asInt ?: idEstado
                                    nombreEstado = estObj.get("nombre")?.takeIf { !it.isJsonNull }?.asString
                                        ?: estObj.get("estado")?.takeIf { !it.isJsonNull }?.asString
                                                ?: nombreEstado
                                }

                                listaPostulantes.add(
                                    PostulacionItem(
                                        idPostulacion = idPostulacion,
                                        idUsuarioAlumno = idUsuario,
                                        nombreCompleto = nombreCompleto,
                                        avatar = avatar,
                                        mensaje = mensaje,
                                        fecha = fecha,
                                        idEstado = idEstado,
                                        nombreEstado = nombreEstado
                                    )
                                )
                            }
                        }

                        adapter.notifyDataSetChanged()

                        if (listaPostulantes.isEmpty()) {
                            tvSinPostulantes.visibility = View.VISIBLE
                            rvPostulantes.visibility = View.GONE
                        } else {
                            tvSinPostulantes.visibility = View.GONE
                            rvPostulantes.visibility = View.VISIBLE
                        }
                    } else {
                        Toast.makeText(this@PostulantesVacanteActivity, "Error al cargar postulantes (${response.code()})", Toast.LENGTH_SHORT).show()
                    }
                }

                override fun onFailure(call: Call<JsonObject>, t: Throwable) {
                    Toast.makeText(this@PostulantesVacanteActivity, "Error de red: ${t.message}", Toast.LENGTH_SHORT).show()
                }
            })
    }

    private fun mostrarDialogoCambiarEstado(postulacion: PostulacionItem, posicion: Int) {
        if (listaEstados.isEmpty()) {
            cargarEstadosPorDefecto()
        }

        val nombresEstados = listaEstados.map { it.nombre }.toTypedArray()
        val indiceActual = listaEstados.indexOfFirst { it.id == postulacion.idEstado }.coerceAtLeast(0)

        AlertDialog.Builder(this)
            .setTitle("Estado de ${postulacion.nombreCompleto}")
            .setSingleChoiceItems(nombresEstados, indiceActual) { dialog, which ->
                val estadoSeleccionado = listaEstados[which]
                if (estadoSeleccionado.id != postulacion.idEstado) {
                    actualizarEstadoEnServidor(postulacion, estadoSeleccionado, posicion)
                }
                dialog.dismiss()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun actualizarEstadoEnServidor(
        postulacion: PostulacionItem,
        nuevoEstado: EstadoOpcion,
        posicion: Int
    ) {
        val token = obtenerToken()
        val body = JsonObject().apply {
            addProperty("idEstadoPostulacion", nuevoEstado.id)
        }

        RetrofitClient.instance.actualizarEstadoPostulacion(
            token = "Bearer $token",
            idPostulacion = postulacion.idPostulacion,
            body = body
        ).enqueue(object : Callback<JsonObject> {
            override fun onResponse(call: Call<JsonObject>, response: Response<JsonObject>) {
                if (response.isSuccessful) {
                    postulacion.idEstado = nuevoEstado.id
                    postulacion.nombreEstado = nuevoEstado.nombre
                    adapter.notifyItemChanged(posicion)
                    Toast.makeText(this@PostulantesVacanteActivity, "Estado actualizado a: ${nuevoEstado.nombre}", Toast.LENGTH_SHORT).show()
                } else {
                    val errorMsg = try {
                        val raw = response.errorBody()?.string() ?: ""
                        JSONObject(raw).optString("message", "Error al actualizar (${response.code()})")
                    } catch (_: Exception) {
                        "Error al actualizar (${response.code()})"
                    }
                    Toast.makeText(this@PostulantesVacanteActivity, errorMsg, Toast.LENGTH_LONG).show()
                }
            }

            override fun onFailure(call: Call<JsonObject>, t: Throwable) {
                Toast.makeText(this@PostulantesVacanteActivity, "Error de red: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }
}