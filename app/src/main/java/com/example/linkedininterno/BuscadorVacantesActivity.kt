package com.example.linkedininterno

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.LinearLayout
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
import java.text.NumberFormat
import java.util.Locale

class BuscadorVacantesActivity : AppCompatActivity() {

    private data class ModalidadOpcion(val id: Int, val nombre: String)

    private lateinit var etBuscar: TextInputEditText
    private lateinit var rvVacantes: RecyclerView
    private lateinit var tvSinResultados: TextView
    private lateinit var adapter: BuscadorVacantesAdapter

    private lateinit var chipModalidad: Chip
    private lateinit var chipSueldoMin: Chip
    private lateinit var chipSueldoMax: Chip
    private lateinit var chipLimpiarFiltros: Chip

    private val listaVacantes = mutableListOf<FeedItem>()
    private val listaModalidades = mutableListOf<ModalidadOpcion>()
    private val mapaModalidades = mutableMapOf<Int, String>()

    // Estado de filtros
    private var filtroQuery: String? = null
    private var filtroIdModalidad: Int? = null
    private var filtroSueldoMin: Double? = null
    private var filtroSueldoMax: Double? = null

    // Paginación
    private var paginaActual = 1
    private var ultimaPagina = 1
    private var cargando = false

    private val handlerBusqueda = Handler(Looper.getMainLooper())
    private var runnableBusqueda: Runnable? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_buscador_vacantes)

        val toolbar = findViewById<Toolbar>(R.id.toolbarBuscadorVacantes)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { finish() }

        etBuscar = findViewById(R.id.etBuscarVacante)
        rvVacantes = findViewById(R.id.rvVacantesBuscadas)
        tvSinResultados = findViewById(R.id.tvSinResultadosVacantes)

        chipModalidad = findViewById(R.id.chipModalidadVacante)
        chipSueldoMin = findViewById(R.id.chipSueldoMin)
        chipSueldoMax = findViewById(R.id.chipSueldoMax)
        chipLimpiarFiltros = findViewById(R.id.chipLimpiarFiltrosVacantes)

        val layoutManager = LinearLayoutManager(this)
        rvVacantes.layoutManager = layoutManager
        adapter = BuscadorVacantesAdapter(listaVacantes, mapaModalidades) { vacante ->
            mostrarDetalleVacante(vacante)
        }
        rvVacantes.adapter = adapter

        rvVacantes.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                super.onScrolled(recyclerView, dx, dy)
                if (dy > 0 && !cargando && paginaActual < ultimaPagina) {
                    val visibles = layoutManager.childCount
                    val totales = layoutManager.itemCount
                    val primero = layoutManager.findFirstVisibleItemPosition()
                    if ((visibles + primero) >= totales - 2) {
                        cargarVacantes(pagina = paginaActual + 1, reiniciar = false)
                    }
                }
            }
        })

        configurarBuscadorTexto()
        configurarBotonesFiltro()

        cargarCatalogoModalidades()
        cargarVacantes(pagina = 1, reiniciar = true)
    }

    private fun configurarBuscadorTexto() {
        etBuscar.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                runnableBusqueda?.let { handlerBusqueda.removeCallbacks(it) }
                runnableBusqueda = Runnable {
                    filtroQuery = s?.toString()?.trim()?.takeIf { it.isNotEmpty() }
                    cargarVacantes(pagina = 1, reiniciar = true)
                }
                handlerBusqueda.postDelayed(runnableBusqueda!!, 350)
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        etBuscar.setOnEditorActionListener { v, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH || actionId == EditorInfo.IME_ACTION_DONE) {
                runnableBusqueda?.let { handlerBusqueda.removeCallbacks(it) }
                filtroQuery = etBuscar.text?.toString()?.trim()?.takeIf { it.isNotEmpty() }
                cargarVacantes(pagina = 1, reiniciar = true)

                val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
                imm.hideSoftInputFromWindow(v.windowToken, 0)
                true
            } else {
                false
            }
        }
    }

    private fun configurarBotonesFiltro() {
        chipModalidad.setOnClickListener {
            chipModalidad.isChecked = filtroIdModalidad != null
            mostrarDialogoModalidades()
        }

        chipSueldoMin.setOnClickListener {
            chipSueldoMin.isChecked = filtroSueldoMin != null
            mostrarDialogoSueldo(esMinimo = true)
        }

        chipSueldoMax.setOnClickListener {
            chipSueldoMax.isChecked = filtroSueldoMax != null
            mostrarDialogoSueldo(esMinimo = false)
        }

        chipLimpiarFiltros.setOnClickListener {
            filtroIdModalidad = null
            filtroSueldoMin = null
            filtroSueldoMax = null

            chipModalidad.isChecked = false
            chipModalidad.text = "Modalidad"
            chipSueldoMin.isChecked = false
            chipSueldoMin.text = "Sueldo mín."
            chipSueldoMax.isChecked = false
            chipSueldoMax.text = "Sueldo máx."

            actualizarVisibilidadLimpiar()
            cargarVacantes(pagina = 1, reiniciar = true)
        }
    }

    private fun actualizarVisibilidadLimpiar() {
        val hayFiltros = filtroIdModalidad != null ||
                filtroSueldoMin != null ||
                filtroSueldoMax != null
        chipLimpiarFiltros.visibility = if (hayFiltros) View.VISIBLE else View.GONE
    }

    private fun mostrarDialogoModalidades() {
        if (listaModalidades.isEmpty()) {
            Toast.makeText(this, "Cargando catálogo de modalidades...", Toast.LENGTH_SHORT).show()
            cargarCatalogoModalidades()
            return
        }

        val opciones = mutableListOf("Todas las modalidades")
        opciones.addAll(listaModalidades.map { it.nombre })

        val indiceActual = if (filtroIdModalidad == null) 0 else {
            val pos = listaModalidades.indexOfFirst { it.id == filtroIdModalidad }
            if (pos >= 0) pos + 1 else 0
        }

        AlertDialog.Builder(this)
            .setTitle("Filtrar por modalidad")
            .setSingleChoiceItems(opciones.toTypedArray(), indiceActual) { dialog, which ->
                if (which == 0) {
                    filtroIdModalidad = null
                    chipModalidad.isChecked = false
                    chipModalidad.text = "Modalidad"
                } else {
                    val seleccionada = listaModalidades[which - 1]
                    filtroIdModalidad = seleccionada.id
                    chipModalidad.isChecked = true
                    chipModalidad.text = seleccionada.nombre
                }
                actualizarVisibilidadLimpiar()
                cargarVacantes(pagina = 1, reiniciar = true)
                dialog.dismiss()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun mostrarDialogoSueldo(esMinimo: Boolean) {
        val paddingPx = (20 * resources.displayMetrics.density).toInt()
        val contenedor = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(paddingPx, paddingPx / 2, paddingPx, 0)
        }

        val input = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            hint = if (esMinimo) "Ej. 8000" else "Ej. 20000"
            val valorActual = if (esMinimo) filtroSueldoMin else filtroSueldoMax
            if (valorActual != null) {
                setText(valorActual.toInt().toString())
            }
        }
        contenedor.addView(input)

        val titulo = if (esMinimo) "Sueldo mínimo deseado (MXN)" else "Sueldo máximo (MXN)"

        AlertDialog.Builder(this)
            .setTitle(titulo)
            .setView(contenedor)
            .setPositiveButton("Aplicar") { _, _ ->
                val valor = input.text.toString().trim().toDoubleOrNull()
                if (esMinimo) {
                    filtroSueldoMin = valor
                    chipSueldoMin.isChecked = valor != null
                    chipSueldoMin.text = if (valor != null) "Mín: \$${valor.toInt()}" else "Sueldo mín."
                } else {
                    filtroSueldoMax = valor
                    chipSueldoMax.isChecked = valor != null
                    chipSueldoMax.text = if (valor != null) "Máx: \$${valor.toInt()}" else "Sueldo máx."
                }
                actualizarVisibilidadLimpiar()
                cargarVacantes(pagina = 1, reiniciar = true)
            }
            .setNeutralButton("Quitar") { _, _ ->
                if (esMinimo) {
                    filtroSueldoMin = null
                    chipSueldoMin.isChecked = false
                    chipSueldoMin.text = "Sueldo mín."
                } else {
                    filtroSueldoMax = null
                    chipSueldoMax.isChecked = false
                    chipSueldoMax.text = "Sueldo máx."
                }
                actualizarVisibilidadLimpiar()
                cargarVacantes(pagina = 1, reiniciar = true)
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun mostrarDetalleVacante(vacante: FeedItem) {
        val modalidadNombre = vacante.modalidadObj?.nombre
            ?: vacante.modalidadTexto
            ?: vacante.idModalidad?.let { mapaModalidades[it] }
            ?: "No especificada"

        val minimo = vacante.sueldoMin?.trim()?.toBigDecimalOrNull()
        val maximo = vacante.sueldoMax?.trim()?.toBigDecimalOrNull()
        val formato = NumberFormat.getNumberInstance(Locale("es", "MX"))

        val salarioTexto = when {
            minimo != null && maximo != null -> "\$${formato.format(minimo)} - \$${formato.format(maximo)} MXN"
            minimo != null -> "Desde \$${formato.format(minimo)} MXN"
            maximo != null -> "Hasta \$${formato.format(maximo)} MXN"
            else -> "No especificado"
        }

        val tituloVacante = vacante.puesto ?: vacante.titulo ?: "Detalle de vacante"

        val mensaje = buildString {
            appendLine("Modalidad: $modalidadNombre")
            appendLine("Sueldo: $salarioTexto")
            appendLine()
            append(vacante.contenido ?: vacante.descripcion ?: "Sin descripción adicional.")
        }

        val prefs = getSharedPreferences("SesionUsuario", MODE_PRIVATE)
        val idRol = prefs.getInt("ID_ROL", prefs.getInt("idRol", 1))

        val builder = AlertDialog.Builder(this)
            .setTitle(tituloVacante)
            .setMessage(mensaje)
            .setPositiveButton("Cerrar", null)

        if (idRol == 1 && vacante.idVacante != null) {
            builder.setNeutralButton("Postularse") { _, _ ->
                PostulacionHelper.mostrarDialogoPostulacion(
                    context = this,
                    idVacante = vacante.idVacante,
                    tituloVacante = tituloVacante
                )
            }
        }

        builder.show()
    }

    private fun obtenerToken(): String {
        val prefs = getSharedPreferences("SesionUsuario", MODE_PRIVATE)
        return prefs.getString("TOKEN", "") ?: ""
    }

    private fun cargarCatalogoModalidades() {
        RetrofitClient.instance.obtenerModalidades().enqueue(object : Callback<JsonElement> {
            override fun onResponse(call: Call<JsonElement>, response: Response<JsonElement>) {
                if (response.isSuccessful && response.body() != null) {
                    val body = response.body()!!
                    val array = when {
                        body.isJsonArray -> body.asJsonArray
                        body.isJsonObject -> {
                            val obj = body.asJsonObject
                            obj.getAsJsonArray("modalidades") ?: obj.getAsJsonArray("data")
                        }
                        else -> null
                    }
                    if (array != null) {
                        listaModalidades.clear()
                        mapaModalidades.clear()

                        for (item in array) {
                            if (item.isJsonObject) {
                                val obj = item.asJsonObject
                                val id = obj.get("idModalidad")?.asInt ?: obj.get("id")?.asInt ?: continue
                                val nombre = obj.get("nombre")?.asString
                                    ?: obj.get("modalidad")?.asString
                                    ?: "Modalidad $id"
                                listaModalidades.add(ModalidadOpcion(id, nombre))
                                mapaModalidades[id] = nombre
                            }
                        }
                        adapter.notifyDataSetChanged()
                    }
                }
            }

            override fun onFailure(call: Call<JsonElement>, t: Throwable) {}
        })
    }

    private fun cumpleFiltroSueldo(vacante: FeedItem): Boolean {
        val minBuscado = filtroSueldoMin
        val maxBuscado = filtroSueldoMax

        if (minBuscado == null && maxBuscado == null) return true

        val minVacante = vacante.sueldoMin?.trim()?.toDoubleOrNull()
        val maxVacante = vacante.sueldoMax?.trim()?.toDoubleOrNull()

        if (minVacante == null && maxVacante == null) return false

        val sueldoInferior = minVacante ?: maxVacante!!
        val sueldoSuperior = maxVacante ?: minVacante!!

        if (minBuscado != null && sueldoSuperior < minBuscado) {
            return false
        }

        if (maxBuscado != null && sueldoInferior > maxBuscado) {
            return false
        }

        return true
    }

    private fun cargarVacantes(pagina: Int, reiniciar: Boolean) {
        val token = obtenerToken()
        if (token.isEmpty()) return

        cargando = true
        RetrofitClient.instance.buscarVacantes(
            token = "Bearer $token",
            query = filtroQuery,
            idModalidad = filtroIdModalidad,
            sueldoMin = filtroSueldoMin,
            sueldoMax = filtroSueldoMax,
            page = pagina
        ).enqueue(object : Callback<JsonObject> {
            override fun onResponse(call: Call<JsonObject>, response: Response<JsonObject>) {
                cargando = false
                if (response.isSuccessful && response.body() != null) {
                    val jsonObj = response.body()!!
                    val dataJson = jsonObj.getAsJsonArray("data")
                    val metaJson = jsonObj.getAsJsonObject("meta")

                    if (metaJson != null) {
                        paginaActual = metaJson.get("current_page")?.asInt ?: pagina
                        ultimaPagina = metaJson.get("last_page")?.asInt ?: 1
                    }

                    val type = object : TypeToken<List<FeedItem>>() {}.type
                    val vacantesRecibidas: List<FeedItem> = Gson().fromJson(dataJson, type) ?: emptyList()

                    val vacantesFiltradas = vacantesRecibidas.filter { cumpleFiltroSueldo(it) }

                    if (reiniciar) {
                        listaVacantes.clear()
                    }
                    listaVacantes.addAll(vacantesFiltradas)
                    adapter.notifyDataSetChanged()

                    if (listaVacantes.isEmpty()) {
                        tvSinResultados.visibility = View.VISIBLE
                        rvVacantes.visibility = View.GONE
                    } else {
                        tvSinResultados.visibility = View.GONE
                        rvVacantes.visibility = View.VISIBLE
                    }
                } else {
                    Toast.makeText(this@BuscadorVacantesActivity, "Error al consultar vacantes (${response.code()})", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<JsonObject>, t: Throwable) {
                cargando = false
                Toast.makeText(this@BuscadorVacantesActivity, "Error de red: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }
}