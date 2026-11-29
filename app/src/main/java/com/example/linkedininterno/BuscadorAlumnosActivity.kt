package com.example.linkedininterno

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.linkedininterno.network.RetrofitClient
import com.google.android.material.chip.Chip
import com.google.android.material.textfield.TextInputEditText
import com.google.gson.Gson
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.reflect.TypeToken
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.text.Normalizer

class BuscadorAlumnosActivity : AppCompatActivity() {

    private lateinit var etBuscar: TextInputEditText
    private lateinit var rvAlumnos: RecyclerView
    private lateinit var tvSinResultados: TextView
    private lateinit var adapter: BuscadorAlumnosAdapter

    private lateinit var chipConCv: Chip
    private lateinit var chipCarrera: Chip
    private lateinit var chipSemestre: Chip
    private lateinit var chipHabilidades: Chip
    private lateinit var chipLimpiarFiltros: Chip

    private val listaCompleta = mutableListOf<Usuario>()
    private val listaFiltrada = mutableListOf<Usuario>()

    // Catálogos del servidor
    private val listaCarreras = mutableListOf<Carrera>()
    private val listaHabilidadesCatalogo = mutableListOf<Habilidad>()

    // Estado de los filtros activos
    private var filtroSoloConCv: Boolean = false
    private var filtroIdCarrera: Int? = null
    private var filtroSemestre: Int? = null
    private val filtroHabilidadesSeleccionadas = mutableSetOf<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_buscador_alumnos)

        val toolbar = findViewById<Toolbar>(R.id.toolbarBuscador)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { finish() }

        etBuscar = findViewById(R.id.etBuscarAlumno)
        rvAlumnos = findViewById(R.id.rvAlumnosBuscados)
        tvSinResultados = findViewById(R.id.tvSinResultados)

        chipConCv = findViewById(R.id.chipConCv)
        chipCarrera = findViewById(R.id.chipCarrera)
        chipSemestre = findViewById(R.id.chipSemestre)
        chipHabilidades = findViewById(R.id.chipHabilidades)
        chipLimpiarFiltros = findViewById(R.id.chipLimpiarFiltros)

        rvAlumnos.layoutManager = LinearLayoutManager(this)
        adapter = BuscadorAlumnosAdapter(listaFiltrada) { idUsuario ->
            val intent = Intent(this, ProfileActivity::class.java).apply {
                putExtra("ID_USUARIO", idUsuario)
            }
            startActivity(intent)
        }
        rvAlumnos.adapter = adapter

        configurarBuscadorTexto()
        configurarBotonesFiltro()

        cargarCatalogoCarreras()
        cargarCatalogoHabilidades()
        consultarAlumnosConFiltros()
    }

    private fun configurarBuscadorTexto() {
        etBuscar.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                filtrarLocalmente(s?.toString() ?: "")
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        etBuscar.setOnEditorActionListener { v, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH || actionId == EditorInfo.IME_ACTION_DONE) {
                val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
                imm.hideSoftInputFromWindow(v.windowToken, 0)
                true
            } else {
                false
            }
        }
    }

    private fun configurarBotonesFiltro() {
        chipConCv.setOnClickListener {
            filtroSoloConCv = chipConCv.isChecked
            actualizarVisibilidadLimpiar()
            consultarAlumnosConFiltros()
        }

        chipCarrera.setOnClickListener {
            chipCarrera.isChecked = filtroIdCarrera != null
            mostrarDialogoCarreras()
        }

        chipSemestre.setOnClickListener {
            chipSemestre.isChecked = filtroSemestre != null
            mostrarDialogoSemestres()
        }

        chipHabilidades.setOnClickListener {
            chipHabilidades.isChecked = filtroHabilidadesSeleccionadas.isNotEmpty()
            mostrarDialogoHabilidades()
        }

        chipLimpiarFiltros.setOnClickListener {
            filtroSoloConCv = false
            filtroIdCarrera = null
            filtroSemestre = null
            filtroHabilidadesSeleccionadas.clear()

            chipConCv.isChecked = false
            chipCarrera.isChecked = false
            chipCarrera.text = "Carrera"
            chipSemestre.isChecked = false
            chipSemestre.text = "Semestre"
            chipHabilidades.isChecked = false
            chipHabilidades.text = "Habilidades"

            actualizarVisibilidadLimpiar()
            consultarAlumnosConFiltros()
        }
    }

    private fun actualizarVisibilidadLimpiar() {
        val hayFiltros = filtroSoloConCv ||
                filtroIdCarrera != null ||
                filtroSemestre != null ||
                filtroHabilidadesSeleccionadas.isNotEmpty()

        chipLimpiarFiltros.visibility = if (hayFiltros) View.VISIBLE else View.GONE
    }

    private fun mostrarDialogoCarreras() {
        if (listaCarreras.isEmpty()) {
            Toast.makeText(this, "Cargando catálogo de carreras...", Toast.LENGTH_SHORT).show()
            return
        }

        val opciones = mutableListOf("Todas las carreras")
        opciones.addAll(listaCarreras.map { it.carrera })

        val indiceActual = if (filtroIdCarrera == null) 0 else {
            val pos = listaCarreras.indexOfFirst { it.idCarrera == filtroIdCarrera }
            if (pos >= 0) pos + 1 else 0
        }

        AlertDialog.Builder(this)
            .setTitle("Filtrar por carrera")
            .setSingleChoiceItems(opciones.toTypedArray(), indiceActual) { dialog, which ->
                if (which == 0) {
                    filtroIdCarrera = null
                    chipCarrera.isChecked = false
                    chipCarrera.text = "Carrera"
                } else {
                    val seleccionada = listaCarreras[which - 1]
                    filtroIdCarrera = seleccionada.idCarrera
                    chipCarrera.isChecked = true
                    chipCarrera.text = seleccionada.carrera
                }
                actualizarVisibilidadLimpiar()
                consultarAlumnosConFiltros()
                dialog.dismiss()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun mostrarDialogoSemestres() {
        val opciones = arrayOf(
            "Todos los semestres",
            "1° Semestre", "2° Semestre", "3° Semestre",
            "4° Semestre", "5° Semestre", "6° Semestre",
            "7° Semestre", "8° Semestre", "9° Semestre"
        )

        val indiceActual = filtroSemestre ?: 0

        AlertDialog.Builder(this)
            .setTitle("Filtrar por semestre")
            .setSingleChoiceItems(opciones, indiceActual) { dialog, which ->
                if (which == 0) {
                    filtroSemestre = null
                    chipSemestre.isChecked = false
                    chipSemestre.text = "Semestre"
                } else {
                    filtroSemestre = which
                    chipSemestre.isChecked = true
                    chipSemestre.text = "$which° Semestre"
                }
                actualizarVisibilidadLimpiar()
                consultarAlumnosConFiltros()
                dialog.dismiss()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun mostrarDialogoHabilidades() {
        val nombresSkills = listaHabilidadesCatalogo.mapNotNull { it.nombre }.filter { it.isNotBlank() }
        if (nombresSkills.isEmpty()) {
            Toast.makeText(this, "Cargando catálogo de habilidades...", Toast.LENGTH_SHORT).show()
            return
        }

        val marcados = BooleanArray(nombresSkills.size) { index ->
            filtroHabilidadesSeleccionadas.contains(nombresSkills[index])
        }

        AlertDialog.Builder(this)
            .setTitle("Filtrar por habilidades")
            .setMultiChoiceItems(nombresSkills.toTypedArray(), marcados) { _, which, isChecked ->
                val skill = nombresSkills[which]
                if (isChecked) {
                    filtroHabilidadesSeleccionadas.add(skill)
                } else {
                    filtroHabilidadesSeleccionadas.remove(skill)
                }
            }
            .setPositiveButton("Aplicar") { _, _ ->
                if (filtroHabilidadesSeleccionadas.isEmpty()) {
                    chipHabilidades.isChecked = false
                    chipHabilidades.text = "Habilidades"
                } else {
                    chipHabilidades.isChecked = true
                    chipHabilidades.text = if (filtroHabilidadesSeleccionadas.size == 1) {
                        filtroHabilidadesSeleccionadas.first()
                    } else {
                        "Habilidades (${filtroHabilidadesSeleccionadas.size})"
                    }
                }
                actualizarVisibilidadLimpiar()
                consultarAlumnosConFiltros()
            }
            .setNeutralButton("Limpiar") { _, _ ->
                filtroHabilidadesSeleccionadas.clear()
                chipHabilidades.isChecked = false
                chipHabilidades.text = "Habilidades"
                actualizarVisibilidadLimpiar()
                consultarAlumnosConFiltros()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun obtenerToken(): String {
        val prefs = getSharedPreferences("SesionUsuario", MODE_PRIVATE)
        return prefs.getString("TOKEN", "") ?: ""
    }

    private fun cargarCatalogoCarreras() {
        RetrofitClient.instance.obtenerCarrerasRaw().enqueue(object : Callback<JsonElement> {
            override fun onResponse(call: Call<JsonElement>, response: Response<JsonElement>) {
                if (response.isSuccessful && response.body() != null) {
                    val body = response.body()!!
                    val arrayJson = when {
                        body.isJsonArray -> body.asJsonArray
                        body.isJsonObject -> {
                            val obj = body.asJsonObject
                            obj.getAsJsonArray("carreras") ?: obj.getAsJsonArray("data")
                        }
                        else -> null
                    }
                    if (arrayJson != null) {
                        val type = object : TypeToken<List<Carrera>>() {}.type
                        val carreras: List<Carrera> = Gson().fromJson(arrayJson, type) ?: emptyList()
                        listaCarreras.clear()
                        listaCarreras.addAll(carreras)
                    }
                }
            }

            override fun onFailure(call: Call<JsonElement>, t: Throwable) {}
        })
    }

    private fun cargarCatalogoHabilidades() {
        RetrofitClient.instance.obtenerHabilidades().enqueue(object : Callback<RespuestaHabilidades> {
            override fun onResponse(call: Call<RespuestaHabilidades>, response: Response<RespuestaHabilidades>) {
                if (response.isSuccessful && response.body() != null) {
                    val body = response.body()!!
                    val skills = body.habilidades ?: body.data ?: emptyList()
                    listaHabilidadesCatalogo.clear()
                    listaHabilidadesCatalogo.addAll(skills)
                }
            }

            override fun onFailure(call: Call<RespuestaHabilidades>, t: Throwable) {}
        })
    }

    private fun consultarAlumnosConFiltros() {
        val token = obtenerToken()
        if (token.isEmpty()) return

        val skillsParam = if (filtroHabilidadesSeleccionadas.isNotEmpty()) {
            filtroHabilidadesSeleccionadas.joinToString(",")
        } else {
            null
        }

        RetrofitClient.instance.buscarAlumnos(
            token = "Bearer $token",
            query = null,
            idCarrera = filtroIdCarrera,
            semestre = filtroSemestre,
            tieneCurriculum = if (filtroSoloConCv) 1 else null,
            habilidades = skillsParam
        ).enqueue(object : Callback<JsonObject> {
            override fun onResponse(call: Call<JsonObject>, response: Response<JsonObject>) {
                if (response.isSuccessful && response.body() != null) {
                    val jsonObj = response.body()!!
                    val candidatosJson = jsonObj.getAsJsonArray("candidatos")

                    val type = object : TypeToken<List<Usuario>>() {}.type
                    val alumnosList: List<Usuario> = Gson().fromJson(candidatosJson, type) ?: emptyList()

                    listaCompleta.clear()
                    listaCompleta.addAll(alumnosList)

                    filtrarLocalmente(etBuscar.text?.toString() ?: "")
                } else {
                    Toast.makeText(this@BuscadorAlumnosActivity, "Error al filtrar candidatos", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<JsonObject>, t: Throwable) {
                Toast.makeText(this@BuscadorAlumnosActivity, "Error de red: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun filtrarLocalmente(textoBusqueda: String) {
        val consultaNormalizada = normalizar(textoBusqueda)
        listaFiltrada.clear()

        if (consultaNormalizada.isEmpty()) {
            listaFiltrada.addAll(listaCompleta)
        } else {
            val palabrasBuscadas = consultaNormalizada.split("\\s+".toRegex()).filter { it.isNotEmpty() }

            for (usuario in listaCompleta) {
                val nombre = usuario.alumno?.nombre ?: usuario.nombrePlano ?: ""
                val apPaterno = usuario.alumno?.apellidoPaterno ?: usuario.apellidoPaternoPlano ?: ""
                val apMaterno = usuario.alumno?.apellidoMaterno ?: usuario.apellidoMaternoPlano ?: ""
                val email = usuario.email ?: ""
                val semestre = (usuario.alumno?.semestre ?: usuario.semestrePlano)?.toString() ?: ""

                val textoCandidato = normalizar("$nombre $apPaterno $apMaterno $email $semestre")
                val coincide = palabrasBuscadas.all { palabra -> textoCandidato.contains(palabra) }
                if (coincide) {
                    listaFiltrada.add(usuario)
                }
            }
        }

        adapter.notifyDataSetChanged()

        if (listaFiltrada.isEmpty()) {
            tvSinResultados.visibility = View.VISIBLE
            rvAlumnos.visibility = View.GONE
        } else {
            tvSinResultados.visibility = View.GONE
            rvAlumnos.visibility = View.VISIBLE
        }
    }

    private fun normalizar(texto: String): String {
        val sinAcentos = Normalizer.normalize(texto, Normalizer.Form.NFD)
        return "\\p{InCombiningDiacriticalMarks}+".toRegex()
            .replace(sinAcentos, "")
            .lowercase()
            .trim()
    }
}