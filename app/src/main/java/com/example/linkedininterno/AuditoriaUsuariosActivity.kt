package com.example.linkedininterno

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.linkedininterno.network.RetrofitClient
import com.google.android.material.chip.ChipGroup
import com.google.android.material.textfield.TextInputEditText
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class AuditoriaUsuariosActivity : AppCompatActivity() {

    private lateinit var etBuscar: TextInputEditText
    private lateinit var chipGroupRoles: ChipGroup
    private lateinit var pbAuditoria: ProgressBar
    private lateinit var tvEstadoAuditoria: TextView
    private lateinit var rvUsuarios: RecyclerView
    private lateinit var adapter: AuditoriaUsuariosAdapter

    private val resultadosCompletos = mutableListOf<Usuario>()
    private val resultadosFiltrados = mutableListOf<Usuario>()

    private val searchHandler = Handler(Looper.getMainLooper())
    private var searchRunnable: Runnable? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_auditoria_usuarios)

        val toolbar = findViewById<Toolbar>(R.id.toolbarAuditoria)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { finish() }

        etBuscar = findViewById(R.id.etBuscarUsuarioAuditoria)
        chipGroupRoles = findViewById(R.id.chipGroupRolesAuditoria)
        pbAuditoria = findViewById(R.id.pbAuditoria)
        tvEstadoAuditoria = findViewById(R.id.tvEstadoAuditoria)
        rvUsuarios = findViewById(R.id.rvUsuariosAuditoria)

        rvUsuarios.layoutManager = LinearLayoutManager(this)
        adapter = AuditoriaUsuariosAdapter(
            usuarios = resultadosFiltrados,
            onVerPerfilClick = { usuario ->
                val idUsuario = usuario.idUsuario ?: return@AuditoriaUsuariosAdapter
                val intent = Intent(this, ProfileActivity::class.java).apply {
                    putExtra("ID_USUARIO", idUsuario)
                }
                startActivity(intent)
            },
            onVerActividadClick = { usuario ->
                consultarActividadUsuario(usuario)
            }
        )
        rvUsuarios.adapter = adapter

        chipGroupRoles.setOnCheckedStateChangeListener { _, _ ->
            aplicarFiltroLocal()
        }

        etBuscar.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val query = s?.toString()?.trim() ?: ""
                searchRunnable?.let { searchHandler.removeCallbacks(it) }
                searchRunnable = Runnable {
                    if (query.length >= 2) {
                        buscarUsuariosEnServidor(query)
                    } else {
                        resultadosCompletos.clear()
                        resultadosFiltrados.clear()
                        adapter.notifyDataSetChanged()
                        tvEstadoAuditoria.visibility = View.VISIBLE
                        tvEstadoAuditoria.text = "Ingresa al menos 2 caracteres para buscar usuarios."
                    }
                }
                searchHandler.postDelayed(searchRunnable!!, 350)
            }
        })
    }

    private fun obtenerToken(): String {
        val prefs = getSharedPreferences("SesionUsuario", MODE_PRIVATE)
        return prefs.getString("TOKEN", "") ?: ""
    }

    private fun buscarUsuariosEnServidor(query: String) {
        val token = obtenerToken()
        if (token.isEmpty()) return

        pbAuditoria.visibility = View.VISIBLE
        tvEstadoAuditoria.visibility = View.GONE

        RetrofitClient.instance.buscarUsuarios("Bearer $token", query)
            .enqueue(object : Callback<RespuestaUsuariosBuscados> {
                override fun onResponse(
                    call: Call<RespuestaUsuariosBuscados>,
                    response: Response<RespuestaUsuariosBuscados>
                ) {
                    pbAuditoria.visibility = View.GONE
                    if (response.isSuccessful && response.body() != null) {
                        resultadosCompletos.clear()
                        resultadosCompletos.addAll(response.body()!!.usuarios ?: emptyList())
                        aplicarFiltroLocal()
                    } else {
                        tvEstadoAuditoria.visibility = View.VISIBLE
                        tvEstadoAuditoria.text = "Error al buscar usuarios (${response.code()})"
                    }
                }

                override fun onFailure(call: Call<RespuestaUsuariosBuscados>, t: Throwable) {
                    pbAuditoria.visibility = View.GONE
                    tvEstadoAuditoria.visibility = View.VISIBLE
                    tvEstadoAuditoria.text = "Error de red: ${t.message}"
                }
            })
    }

    private fun aplicarFiltroLocal() {
        val chipId = chipGroupRoles.checkedChipId
        resultadosFiltrados.clear()

        val filtrados = resultadosCompletos.filter { u ->
            val rol = u.idRol ?: when {
                u.empresa != null || u.tipo.equals("empresa", ignoreCase = true) -> 2
                u.tipo.equals("administrador", ignoreCase = true) -> 3
                else -> 1
            }

            when (chipId) {
                R.id.chipAlumnos -> rol == 1
                R.id.chipEmpresas -> rol == 2
                R.id.chipAdmins -> rol == 3
                else -> true
            }
        }

        resultadosFiltrados.addAll(filtrados)
        adapter.notifyDataSetChanged()

        if (resultadosFiltrados.isEmpty()) {
            tvEstadoAuditoria.visibility = View.VISIBLE
            tvEstadoAuditoria.text = if (resultadosCompletos.isEmpty()) {
                "No se encontraron usuarios con ese criterio."
            } else {
                "No hay usuarios de este rol en los resultados actuales."
            }
        } else {
            tvEstadoAuditoria.visibility = View.GONE
        }
    }

    private fun consultarActividadUsuario(usuario: Usuario) {
        val token = obtenerToken()
        val idUsuario = usuario.idUsuario ?: return
        if (token.isEmpty()) return

        val nombreUsuario = usuario.titulo?.takeIf { it.isNotBlank() }
            ?: usuario.email
            ?: "Usuario #$idUsuario"

        Toast.makeText(this, "Consultando actividad de $nombreUsuario...", Toast.LENGTH_SHORT).show()

        RetrofitClient.instance.obtenerFeedCompleto("Bearer $token")
            .enqueue(object : Callback<RespuestaFeed> {
                override fun onResponse(
                    call: Call<RespuestaFeed>,
                    response: Response<RespuestaFeed>
                ) {
                    if (response.isSuccessful && response.body() != null) {
                        val items = response.body()!!.feed?.data ?: emptyList()
                        val actividadUsuario = items.filter { item ->
                            val autorId = item.idUsuario ?: item.usuario?.idUsuario
                            autorId == idUsuario
                        }

                        val resumen = actividadUsuario.map { item ->
                            val esVacante = item.idVacante != null || !item.puesto.isNullOrBlank()
                            val tituloItem = if (esVacante) {
                                "💼 Vacante: ${item.puesto ?: "Sin puesto"}"
                            } else {
                                "📝 Publicación: ${item.titulo ?: "Sin título"}"
                            }
                            val fecha = (item.publishedAt ?: item.createdAt)?.take(10) ?: ""
                            if (fecha.isNotEmpty()) "$tituloItem ($fecha)" else tituloItem
                        }

                        val mensajeDialogo = if (resumen.isEmpty()) {
                            "Este usuario aún no registra publicaciones ni vacantes activas en el feed."
                        } else {
                            "Registros encontrados (${resumen.size}):\n\n" +
                                    resumen.joinToString("\n• ", prefix = "• ")
                        }

                        AlertDialog.Builder(this@AuditoriaUsuariosActivity)
                            .setTitle("Actividad: $nombreUsuario")
                            .setMessage(mensajeDialogo)
                            .setPositiveButton("Ver perfil completo") { _, _ ->
                                val intent = Intent(this@AuditoriaUsuariosActivity, ProfileActivity::class.java).apply {
                                    putExtra("ID_USUARIO", idUsuario)
                                }
                                startActivity(intent)
                            }
                            .setNegativeButton("Cerrar", null)
                            .show()
                    } else {
                        Toast.makeText(
                            this@AuditoriaUsuariosActivity,
                            "No se pudo consultar la actividad (${response.code()})",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }

                override fun onFailure(call: Call<RespuestaFeed>, t: Throwable) {
                    Toast.makeText(
                        this@AuditoriaUsuariosActivity,
                        "Error de red: ${t.message}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            })
    }
}