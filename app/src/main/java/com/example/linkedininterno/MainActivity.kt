package com.example.linkedininterno

import android.annotation.SuppressLint
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import android.widget.VideoView
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.edit
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.linkedininterno.network.RetrofitClient
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.gson.JsonObject
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.io.File
import java.io.FileOutputStream
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var rvPublicaciones: RecyclerView
    private lateinit var adapter: FeedAdapter
    private val listaFeed = mutableListOf<FeedItem>()

    private lateinit var etTituloPost: TextInputEditText
    private lateinit var etContenidoPost: TextInputEditText
    private lateinit var btnSeleccionarImagen: Button
    private lateinit var btnSeleccionarVideo: Button
    private lateinit var ivPreviewImagen: ImageView
    private lateinit var vvPreviewVideo: VideoView
    private lateinit var btnPublicar: Button
    private lateinit var btnCrearVacante: Button
    private lateinit var btnBuscarCandidatos: MaterialButton
    private lateinit var btnBuscarVacantes: MaterialButton
    private lateinit var btnAuditarUsuarios: MaterialButton

    private lateinit var tvFechaProgramada: TextView
    private lateinit var btnLimpiarFecha: ImageButton

    private var mediaUri: Uri? = null
    private var esVideoSeleccionado: Boolean = false

    private var nuevaMediaUri: Uri? = null
    private var esNuevoVideoEdicion: Boolean = false
    private var ivEditarPreviewRef: ImageView? = null

    private var fechaProgramadaFormateada: String? = null

    // Selector para Imagen
    private val seleccionarImagenLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            mediaUri = uri
            esVideoSeleccionado = false
            vvPreviewVideo.visibility = View.GONE
            vvPreviewVideo.stopPlayback()

            ivPreviewImagen.setImageURI(uri)
            ivPreviewImagen.visibility = View.VISIBLE
        }
    }

    // Selector para Video
    private val seleccionarVideoLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            mediaUri = uri
            esVideoSeleccionado = true
            ivPreviewImagen.visibility = View.GONE

            vvPreviewVideo.visibility = View.VISIBLE
            vvPreviewVideo.setVideoURI(uri)
            vvPreviewVideo.setOnPreparedListener { mp ->
                mp.isLooping = true
                vvPreviewVideo.start()
            }
        }
    }

    // Selector para Edición de Publicaciones
    private var tvEditarMultimediaHintRef: TextView? = null
    private val selectorEdicionLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            nuevaMediaUri = uri
            val mimeType = contentResolver.getType(uri) ?: ""
            esNuevoVideoEdicion = mimeType.startsWith("video")

            ivEditarPreviewRef?.let { imageView ->
                imageView.visibility = View.VISIBLE
                com.bumptech.glide.Glide.with(this)
                    .load(uri)
                    .centerCrop()
                    .into(imageView)
            }
            tvEditarMultimediaHintRef?.text = if (esNuevoVideoEdicion) {
                "Nuevo video seleccionado"
            } else {
                "Nueva imagen seleccionada"
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main_activity)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val btnProfile = findViewById<ImageButton>(R.id.btnGoToProfile)
        val btnLogout = findViewById<ImageButton>(R.id.btnLogout)
        val layoutAcciones = findViewById<View>(R.id.layoutCompanyActions)
        etTituloPost = findViewById(R.id.etTituloPost)
        etContenidoPost = findViewById(R.id.etContenidoPost)
        btnSeleccionarImagen = findViewById(R.id.btnSeleccionarImagen)
        btnSeleccionarVideo = findViewById(R.id.btnSeleccionarVideo)
        ivPreviewImagen = findViewById(R.id.ivPreviewImagen)
        vvPreviewVideo = findViewById(R.id.vvPreviewVideo)
        btnPublicar = findViewById(R.id.btnPublicar)
        btnCrearVacante = findViewById(R.id.btnCrearVacante)
        btnBuscarCandidatos = findViewById(R.id.btnBuscarCandidatos)
        btnBuscarVacantes = findViewById(R.id.btnBuscarVacantes)
        btnAuditarUsuarios = findViewById(R.id.btnAuditarUsuarios)
        rvPublicaciones = findViewById(R.id.rvPublicaciones)
        tvFechaProgramada = findViewById(R.id.tvFechaProgramada)
        btnLimpiarFecha = findViewById(R.id.btnLimpiarFecha)

        val prefs = getSharedPreferences("SesionUsuario", MODE_PRIVATE)
        val idRol = prefs.getInt("ID_ROL", prefs.getInt("idRol", 1))

        // Mostrar tarjeta de accesos rápidos para Alumnos (1), Empresas (2) y Administradores (3)
        layoutAcciones.visibility = if (idRol in listOf(1, 2, 3)) View.VISIBLE else View.GONE

        // Solo empresas (rol 2) pueden crear vacantes
        btnCrearVacante.visibility = if (idRol == 2) View.VISIBLE else View.GONE

        // Empresas (rol 2) y Administradores (rol 3) pueden buscar y filtrar candidatos
        btnBuscarCandidatos.visibility = if (idRol == 2 || idRol == 3) View.VISIBLE else View.GONE

        // Alumnos (rol 1) y Administradores (rol 3) pueden buscar y filtrar vacantes
        btnBuscarVacantes.visibility = if (idRol == 1 || idRol == 3) View.VISIBLE else View.GONE

        // Solo Administradores (rol 3) pueden auditar perfiles de usuarios
        btnAuditarUsuarios.visibility = if (idRol == 3) View.VISIBLE else View.GONE

        btnCrearVacante.setOnClickListener {
            val intent = Intent(this, CrearVacanteActivity::class.java)
            startActivity(intent)
        }

        btnBuscarCandidatos.setOnClickListener {
            val intent = Intent(this, BuscadorAlumnosActivity::class.java)
            startActivity(intent)
        }

        btnBuscarVacantes.setOnClickListener {
            val intent = Intent(this, BuscadorVacantesActivity::class.java)
            startActivity(intent)
        }

        btnAuditarUsuarios.setOnClickListener {
            val intent = Intent(this, AuditoriaUsuariosActivity::class.java)
            startActivity(intent)
        }

        rvPublicaciones.layoutManager = LinearLayoutManager(this)

        // Inicializamos el FeedAdapter unificado
        adapter = FeedAdapter(
            listaFeed = listaFeed,
            onEditarPublicacion = { item -> mostrarDialogoEditarPublicacion(item) },
            onEliminarPublicacion = { item -> mostrarDialogoEliminarPublicacion(item) },
            onEditarVacante = { item ->
                if (item.idVacante != null) {
                    val intent = Intent(this, EditarVacanteActivity::class.java).apply {
                        putExtra("ID_VACANTE", item.idVacante)
                        putExtra("TITULO", item.puesto ?: item.titulo ?: "")
                        putExtra("DESCRIPCION", item.contenido ?: item.descripcion ?: "")
                        putExtra("SUELDO_MIN", item.sueldoMin ?: "")
                        putExtra("SUELDO_MAX", item.sueldoMax ?: "")
                        putExtra("MULTIMEDIA", item.multimedia ?: "")
                    }
                    startActivity(intent)
                } else {
                    Toast.makeText(this, "Error: ID de vacante no encontrado", Toast.LENGTH_SHORT).show()
                }
            },
            onEliminarVacante = { item ->
                mostrarDialogoEliminarVacante(item)
            },
            onPerfilClick = { idUsuario -> abrirPerfilUsuario(idUsuario) },
            onVerVacanteClick = { item -> mostrarDetalleVacanteFeed(item) },
            onVerPostulacionesClick = { item ->
                if (item.idVacante != null) {
                    val intent = Intent(this, PostulantesVacanteActivity::class.java).apply {
                        putExtra("ID_VACANTE", item.idVacante)
                        putExtra("TITULO_VACANTE", item.puesto ?: item.titulo ?: "Postulantes")
                    }
                    startActivity(intent)
                } else {
                    Toast.makeText(this, "Error: ID de vacante no encontrado", Toast.LENGTH_SHORT).show()
                }
            }
        )
        rvPublicaciones.adapter = adapter

        tvFechaProgramada.setOnClickListener {
            mostrarSelectorFechaHora()
        }

        btnLimpiarFecha.setOnClickListener {
            limpiarFechaProgramada()
        }

        btnSeleccionarImagen.setOnClickListener {
            seleccionarImagenLauncher.launch("image/*")
        }

        btnSeleccionarVideo.setOnClickListener {
            seleccionarVideoLauncher.launch("video/*")
        }

        btnProfile.setOnClickListener {
            abrirPerfilSegunRol()
        }

        btnLogout.setOnClickListener {
            cerrarSesion()
        }

        btnPublicar.setOnClickListener {
            crearNuevaPublicacion()
        }

        val btnGoToNotifications = findViewById<ImageButton>(R.id.btnGoToNotifications)
        btnGoToNotifications.setOnClickListener {
            startActivity(Intent(this, NotificacionesActivity::class.java))
        }

        val btnGoToMessaging = findViewById<ImageButton>(R.id.btnGoToMessaging)
        btnGoToMessaging.setOnClickListener {
            val intent = Intent(this, MessagingActivity::class.java)
            startActivity(intent)
        }

        cargarFeedUnificado()
    }

    // Refrescar el feed automáticamente al regresar de crear o editar una vacante
    override fun onResume() {
        super.onResume()
        cargarFeedUnificado()
    }

    private fun abrirPerfilUsuario(idUsuario: Int) {
        val intent = Intent(this, ProfileActivity::class.java).apply {
            putExtra("ID_USUARIO", idUsuario)
        }
        startActivity(intent)
    }

    private fun mostrarDetalleVacanteFeed(vacante: FeedItem) {
        val empresa = vacante.usuario?.empresa?.nombreEmpresa ?: "Empresa"
        val modalidad = vacante.modalidadObj?.nombre ?: vacante.modalidadTexto ?: "No especificada"
        val tituloVacante = vacante.puesto?.takeIf { it.isNotBlank() }
            ?: vacante.titulo?.takeIf { it.isNotBlank() }
            ?: "Detalle de vacante"

        val minimo = vacante.sueldoMin?.trim()?.toBigDecimalOrNull()
        val maximo = vacante.sueldoMax?.trim()?.toBigDecimalOrNull()
        val formato = NumberFormat.getNumberInstance(Locale("es", "MX"))

        val salarioTexto = when {
            minimo != null && maximo != null -> "\$${formato.format(minimo)} - \$${formato.format(maximo)} MXN"
            minimo != null -> "Desde \$${formato.format(minimo)} MXN"
            maximo != null -> "Hasta \$${formato.format(maximo)} MXN"
            !vacante.salario.isNullOrBlank() -> vacante.salario
            else -> "No especificado"
        }

        val mensaje = buildString {
            appendLine("Empresa: $empresa")
            appendLine("Modalidad: $modalidad")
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

    private fun mostrarSelectorFechaHora() {
        val calendario = Calendar.getInstance()
        val anio = calendario.get(Calendar.YEAR)
        val mes = calendario.get(Calendar.MONTH)
        val dia = calendario.get(Calendar.DAY_OF_MONTH)

        val datePickerDialog = DatePickerDialog(this, { _, year, month, dayOfMonth ->
            val hora = calendario.get(Calendar.HOUR_OF_DAY)
            val minuto = calendario.get(Calendar.MINUTE)

            val timePickerDialog = TimePickerDialog(this, { _, hourOfDay, minute ->
                fechaProgramadaFormateada = String.format(
                    Locale.US,
                    "%04d-%02d-%02d %02d:%02d:00",
                    year, month + 1, dayOfMonth, hourOfDay, minute
                )

                val minutoStr = String.format(Locale.US, "%02d", minute)
                tvFechaProgramada.text = "Programado para: $dayOfMonth/${month + 1}/$year $hourOfDay:$minutoStr"
                tvFechaProgramada.setTextColor(Color.parseColor("#0A66C2"))
                btnLimpiarFecha.visibility = View.VISIBLE

            }, hora, minuto, true)

            timePickerDialog.show()
        }, anio, mes, dia)

        datePickerDialog.datePicker.minDate = System.currentTimeMillis()
        datePickerDialog.show()
    }

    private fun limpiarFechaProgramada() {
        fechaProgramadaFormateada = null
        tvFechaProgramada.text = "Programar publicación (Opcional)"
        tvFechaProgramada.setTextColor(Color.parseColor("#536471"))
        btnLimpiarFecha.visibility = View.GONE
    }

    private fun obtenerToken(): String {
        val prefs = getSharedPreferences("SesionUsuario", MODE_PRIVATE)
        return prefs.getString("TOKEN", "") ?: ""
    }

    private fun abrirPerfilSegunRol() {
        val prefs = getSharedPreferences("SesionUsuario", MODE_PRIVATE)
        val idRol = prefs.getInt("ID_ROL", prefs.getInt("idRol", 1))

        val intent = Intent(this, ProfileActivity::class.java).apply {
            putExtra("ID_ROL", idRol)
        }
        startActivity(intent)
    }

    private fun cargarFeedUnificado() {
        val token = obtenerToken()
        if (token.isEmpty()) return

        RetrofitClient.instance.obtenerFeedCompleto("Bearer $token").enqueue(object : Callback<RespuestaFeed> {
            @SuppressLint("NotifyDataSetChanged")
            override fun onResponse(call: Call<RespuestaFeed>, response: Response<RespuestaFeed>) {
                if (response.isSuccessful && response.body() != null) {
                    val respuesta = response.body()!!
                    val feedObtenido = respuesta.feed?.data ?: emptyList()

                    val ahora = java.util.Date()
                    val formatoIso = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", java.util.Locale.getDefault())
                    val formatoStandard = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault())

                    val feedVisible = feedObtenido.filter { item ->
                        val fechaStr = item.publishedAt ?: return@filter true
                        try {
                            val fechaPost = if (fechaStr.contains("T")) {
                                formatoIso.parse(fechaStr.substring(0, 19))
                            } else {
                                formatoStandard.parse(fechaStr)
                            }
                            fechaPost != null && !fechaPost.after(ahora)
                        } catch (e: Exception) {
                            true
                        }
                    }

                    listaFeed.clear()
                    listaFeed.addAll(feedVisible)
                    adapter.notifyDataSetChanged()
                } else {
                    Toast.makeText(this@MainActivity, "Error al cargar feed unificado", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<RespuestaFeed>, t: Throwable) {
                Toast.makeText(this@MainActivity, "Error de red: ${t.message}", Toast.LENGTH_LONG).show()
            }
        })
    }

    private fun crearNuevaPublicacion() {
        val titulo = etTituloPost.text.toString().trim()
        val contenido = etContenidoPost.text.toString().trim()

        val prefs = getSharedPreferences("SesionUsuario", MODE_PRIVATE)
        val token = prefs.getString("TOKEN", "") ?: ""
        val idUsuario = prefs.getInt("ID_USUARIO", -1)

        if (titulo.isEmpty() || contenido.isEmpty()) {
            Toast.makeText(this, "Escribe un título y contenido", Toast.LENGTH_SHORT).show()
            return
        }

        if (idUsuario == -1) {
            Toast.makeText(this, "Falta el ID del usuario. Cierra sesión y vuelve a entrar.", Toast.LENGTH_LONG).show()
            return
        }

        val idUsuarioBody = idUsuario.toString().toRequestBody("text/plain".toMediaTypeOrNull())
        val tituloBody = titulo.toRequestBody("text/plain".toMediaTypeOrNull())
        val contenidoBody = contenido.toRequestBody("text/plain".toMediaTypeOrNull())
        val publishedAtBody = fechaProgramadaFormateada?.toRequestBody("text/plain".toMediaTypeOrNull())

        var multimediaPart: MultipartBody.Part? = null

        if (mediaUri != null) {
            try {
                val mimeType = contentResolver.getType(mediaUri!!) ?: if (esVideoSeleccionado) "video/mp4" else "image/jpeg"
                val nombreArchivo = if (esVideoSeleccionado) "post_temp_video.mp4" else "post_temp_image.jpg"

                val file = File(cacheDir, nombreArchivo)
                contentResolver.openInputStream(mediaUri!!)?.use { inputStream ->
                    FileOutputStream(file).use { outputStream ->
                        inputStream.copyTo(outputStream)
                    }
                }
                val requestFile = file.asRequestBody(mimeType.toMediaTypeOrNull())
                multimediaPart = MultipartBody.Part.createFormData("multimedia", file.name, requestFile)
            } catch (_: Exception) {
                Toast.makeText(this, "Error al procesar el archivo multimedia", Toast.LENGTH_SHORT).show()
            }
        }

        RetrofitClient.instance.crearPublicacionConImagen(
            token = "Bearer $token",
            idUsuario = idUsuarioBody,
            titulo = tituloBody,
            contenido = contenidoBody,
            multimedia = multimediaPart,
            publishedAt = publishedAtBody
        ).enqueue(object : Callback<JsonObject> {
            override fun onResponse(call: Call<JsonObject>, response: Response<JsonObject>) {
                if (response.isSuccessful) {
                    val mensaje = if (fechaProgramadaFormateada != null) "¡Publicación programada!" else "¡Publicado con éxito!"
                    Toast.makeText(this@MainActivity, mensaje, Toast.LENGTH_SHORT).show()

                    etTituloPost.text?.clear()
                    etContenidoPost.text?.clear()
                    limpiarFechaProgramada()
                    mediaUri = null
                    ivPreviewImagen.visibility = View.GONE
                    vvPreviewVideo.stopPlayback()
                    vvPreviewVideo.visibility = View.GONE
                    cargarFeedUnificado()
                } else {
                    Toast.makeText(this@MainActivity, "Error al publicar", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<JsonObject>, t: Throwable) {
                Toast.makeText(this@MainActivity, "Error de red: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun mostrarDialogoEditarPublicacion(itemFeed: FeedItem) {
        val dialogView = layoutInflater.inflate(R.layout.activity_edit_company_publication, null)

        val tvHeaderTitle = dialogView.findViewById<TextView>(R.id.tvCompanyPublicationEditHeaderTitle)
        val tvIntro = dialogView.findViewById<TextView>(R.id.tvEditCompanyPublicationIntro)
        val etTitulo = dialogView.findViewById<TextInputEditText>(R.id.etTituloPublicacion)
        val etContenido = dialogView.findViewById<TextInputEditText>(R.id.etContenidoPublicacion)
        val ivPreview = dialogView.findViewById<ImageView>(R.id.ivCompanyPublicationPreview)
        val tvMultimediaHint = dialogView.findViewById<TextView>(R.id.tvEditMultimediaSelectionHint)
        val btnSelectMultimedia = dialogView.findViewById<com.google.android.material.button.MaterialButton>(R.id.btnSelectMultimedia)
        val tilPublishedAt = dialogView.findViewById<com.google.android.material.textfield.TextInputLayout>(R.id.tilPublishedAt)
        val etPublishedAt = dialogView.findViewById<TextInputEditText>(R.id.etPublishedAt)
        val btnCancelar = dialogView.findViewById<com.google.android.material.button.MaterialButton>(R.id.btnCancelEditCompanyPublication)
        val btnGuardar = dialogView.findViewById<com.google.android.material.button.MaterialButton>(R.id.btnSaveCompanyPublicationChanges)

        val etIdPublicacion = dialogView.findViewById<TextView>(R.id.etIdPublicacion)
        val etIdUsuario = dialogView.findViewById<TextView>(R.id.etIdUsuario)
        val etMultimediaPublicacion = dialogView.findViewById<TextView>(R.id.etMultimediaPublicacion)
        val etCreatedAt = dialogView.findViewById<TextView>(R.id.etCreatedAt)
        val etUpdatedAt = dialogView.findViewById<TextView>(R.id.etUpdatedAt)

        val esEmpresa = itemFeed.usuario?.empresa != null
        tvHeaderTitle.text = if (esEmpresa) "Editar publicación corporativa" else "Editar publicación"
        tvIntro.text = if (esEmpresa) "Actualiza la publicación de tu organización" else "Actualiza tu publicación"

        etTitulo.setText(itemFeed.titulo ?: "")
        etContenido.setText(itemFeed.contenido ?: "")
        etIdPublicacion.text = (itemFeed.idPublicacion ?: "").toString()
        etIdUsuario.text = (itemFeed.idUsuario ?: "").toString()
        etMultimediaPublicacion.text = itemFeed.multimedia ?: ""
        etCreatedAt.text = itemFeed.createdAt ?: ""
        etUpdatedAt.text = itemFeed.updatedAt ?: ""

        nuevaMediaUri = null
        esNuevoVideoEdicion = false
        ivEditarPreviewRef = ivPreview
        tvEditarMultimediaHintRef = tvMultimediaHint

        val pathMultimedia = itemFeed.multimedia
        if (!pathMultimedia.isNullOrEmpty()) {
            val urlCompleta = if (pathMultimedia.startsWith("http")) {
                pathMultimedia
            } else {
                "http://10.0.2.2:8000/storage/${pathMultimedia.trimStart('/')}"
            }
            ivPreview.visibility = View.VISIBLE
            com.bumptech.glide.Glide.with(this)
                .load(urlCompleta)
                .centerCrop()
                .into(ivPreview)
        } else {
            ivPreview.visibility = View.GONE
            tvMultimediaHint.text = "Seleccionar imagen o video (opcional)"
        }

        var fechaEdicionApi: String? = itemFeed.publishedAt
        if (!fechaEdicionApi.isNullOrBlank() && fechaEdicionApi.length >= 16) {
            val limpia = fechaEdicionApi.substring(0, 16).replace("T", " ")
            val partes = limpia.split(" ")
            val fechaPartes = partes[0].split("-")
            if (fechaPartes.size == 3 && partes.size == 2) {
                etPublishedAt.setText("${fechaPartes[2]}/${fechaPartes[1]}/${fechaPartes[0]} ${partes[1]}")
            } else {
                etPublishedAt.setText(limpia)
            }
        }

        val abrirSelectorFechaEdicion = View.OnClickListener {
            val cal = Calendar.getInstance()
            DatePickerDialog(this, { _, year, month, dayOfMonth ->
                TimePickerDialog(this, { _, hourOfDay, minute ->
                    fechaEdicionApi = String.format(
                        Locale.US,
                        "%04d-%02d-%02d %02d:%02d:00",
                        year, month + 1, dayOfMonth, hourOfDay, minute
                    )
                    etPublishedAt.setText(
                        String.format(Locale.US, "%02d/%02d/%04d %02d:%02d", dayOfMonth, month + 1, year, hourOfDay, minute)
                    )
                }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), true).show()
            }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
        }

        etPublishedAt.setOnClickListener(abrirSelectorFechaEdicion)
        tilPublishedAt.setEndIconOnClickListener(abrirSelectorFechaEdicion)

        btnSelectMultimedia.setOnClickListener {
            selectorEdicionLauncher.launch("*/*")
        }

        val dialog = android.app.Dialog(
            this,
            com.google.android.material.R.style.Theme_MaterialComponents_Light_NoActionBar
        )
        dialog.setContentView(dialogView)
        dialog.window?.setLayout(
            android.view.ViewGroup.LayoutParams.MATCH_PARENT,
            android.view.ViewGroup.LayoutParams.MATCH_PARENT
        )

        btnCancelar.setOnClickListener {
            dialog.dismiss()
        }

        btnGuardar.setOnClickListener {
            val nuevoTitulo = etTitulo.text.toString().trim()
            val nuevoContenido = etContenido.text.toString().trim()
            val token = obtenerToken()

            if (nuevoTitulo.isEmpty() || nuevoContenido.isEmpty()) {
                Toast.makeText(this, "Completa el título y el contenido", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (itemFeed.idPublicacion == null) {
                Toast.makeText(this, "Error: ID de publicación no encontrado", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            btnGuardar.isEnabled = false
            btnGuardar.text = "Guardando..."

            val methodBody = "PUT".toRequestBody("text/plain".toMediaTypeOrNull())
            val tituloBody = nuevoTitulo.toRequestBody("text/plain".toMediaTypeOrNull())
            val contenidoBody = nuevoContenido.toRequestBody("text/plain".toMediaTypeOrNull())
            val publishedAtBody = fechaEdicionApi?.toRequestBody("text/plain".toMediaTypeOrNull())

            var multimediaPart: MultipartBody.Part? = null
            if (nuevaMediaUri != null) {
                try {
                    val mimeType = contentResolver.getType(nuevaMediaUri!!)
                        ?: if (esNuevoVideoEdicion) "video/mp4" else "image/jpeg"
                    val nombreArchivo = if (esNuevoVideoEdicion) "edit_temp_video.mp4" else "edit_temp_image.jpg"

                    val file = File(cacheDir, nombreArchivo)
                    contentResolver.openInputStream(nuevaMediaUri!!)?.use { inputStream ->
                        FileOutputStream(file).use { outputStream ->
                            inputStream.copyTo(outputStream)
                        }
                    }
                    val requestFile = file.asRequestBody(mimeType.toMediaTypeOrNull())
                    multimediaPart = MultipartBody.Part.createFormData("multimedia", file.name, requestFile)
                } catch (_: Exception) {
                    Toast.makeText(this, "Error al procesar el archivo multimedia", Toast.LENGTH_SHORT).show()
                }
            }

            RetrofitClient.instance.editarPublicacion(
                token = "Bearer $token",
                idPublicacion = itemFeed.idPublicacion,
                method = methodBody,
                titulo = tituloBody,
                contenido = contenidoBody,
                multimedia = multimediaPart,
                publishedAt = publishedAtBody
            ).enqueue(object : Callback<JsonObject> {
                override fun onResponse(call: Call<JsonObject>, response: Response<JsonObject>) {
                    if (response.isSuccessful) {
                        Toast.makeText(this@MainActivity, "Publicación actualizada", Toast.LENGTH_SHORT).show()
                        dialog.dismiss()
                        cargarFeedUnificado()
                    } else {
                        btnGuardar.isEnabled = true
                        btnGuardar.text = "Guardar cambios"
                        Toast.makeText(this@MainActivity, "Error al actualizar (${response.code()})", Toast.LENGTH_SHORT).show()
                    }
                }

                override fun onFailure(call: Call<JsonObject>, t: Throwable) {
                    btnGuardar.isEnabled = true
                    btnGuardar.text = "Guardar cambios"
                    Toast.makeText(this@MainActivity, "Error de red: ${t.message}", Toast.LENGTH_SHORT).show()
                }
            })
        }

        dialog.show()
    }

    private fun mostrarDialogoEliminarPublicacion(itemFeed: FeedItem) {
        val idPublicacion = itemFeed.idPublicacion
        if (idPublicacion == null) {
            Toast.makeText(this, "Error: ID de publicación no encontrado", Toast.LENGTH_SHORT).show()
            return
        }

        val dialogView = layoutInflater.inflate(R.layout.activity_delete_company_publication, null)

        val tvHeader = dialogView.findViewById<TextView>(R.id.tvDeleteCompanyPublicationHeader)
        val tvTitulo = dialogView.findViewById<TextView>(R.id.tvDeleteCompanyPublicationTitle)
        val tvContenido = dialogView.findViewById<TextView>(R.id.tvDeleteCompanyPublicationContent)
        val ivMedia = dialogView.findViewById<ImageView>(R.id.ivDeleteCompanyPublicationMedia)
        val tvFecha = dialogView.findViewById<TextView>(R.id.tvDeleteCompanyPublicationDate)
        val tvIdOculto = dialogView.findViewById<TextView>(R.id.tvDeleteCompanyPublicationId)
        val tvUserIdOculto = dialogView.findViewById<TextView>(R.id.tvDeleteCompanyPublicationUserId)
        val btnCancelar = dialogView.findViewById<com.google.android.material.button.MaterialButton>(R.id.btnCancelDeleteCompanyPublication)
        val btnConfirmar = dialogView.findViewById<com.google.android.material.button.MaterialButton>(R.id.btnConfirmDeleteCompanyPublication)

        val esEmpresa = itemFeed.usuario?.empresa != null
        tvHeader.text = if (esEmpresa) "Eliminar publicación corporativa" else "Eliminar publicación"

        tvTitulo.text = itemFeed.titulo?.takeIf { it.isNotBlank() } ?: "Sin título"
        tvContenido.text = itemFeed.contenido ?: ""
        tvIdOculto.text = idPublicacion.toString()
        tvUserIdOculto.text = (itemFeed.idUsuario ?: "").toString()

        val fechaRaw = itemFeed.publishedAt ?: itemFeed.createdAt ?: itemFeed.updatedAt ?: ""
        tvFecha.text = if (fechaRaw.length >= 10) {
            val partes = fechaRaw.substring(0, 10).split("-")
            if (partes.size == 3) "Publicado el ${partes[2]}/${partes[1]}/${partes[0]}" else "Publicado el $fechaRaw"
        } else {
            "Publicado recientemente"
        }

        val pathMultimedia = itemFeed.multimedia
        if (!pathMultimedia.isNullOrEmpty()) {
            val urlCompleta = if (pathMultimedia.startsWith("http")) {
                pathMultimedia
            } else {
                "http://10.0.2.2:8000/storage/${pathMultimedia.trimStart('/')}"
            }

            val esVideo = urlCompleta.endsWith(".mp4", true) ||
                    urlCompleta.endsWith(".mov", true) ||
                    urlCompleta.endsWith(".mkv", true) ||
                    urlCompleta.endsWith(".avi", true)

            if (!esVideo) {
                ivMedia.visibility = View.VISIBLE
                com.bumptech.glide.Glide.with(this)
                    .load(urlCompleta)
                    .centerCrop()
                    .into(ivMedia)
            } else {
                ivMedia.visibility = View.GONE
            }
        } else {
            ivMedia.visibility = View.GONE
        }

        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .create()
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        btnCancelar.setOnClickListener {
            dialog.dismiss()
        }

        btnConfirmar.setOnClickListener {
            btnConfirmar.isEnabled = false
            btnConfirmar.text = "Eliminando..."
            eliminarPublicacionServer(idPublicacion)
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun eliminarPublicacionServer(idPublicacion: Int) {
        val token = obtenerToken()
        RetrofitClient.instance.eliminarPublicacion("Bearer $token", idPublicacion).enqueue(object : Callback<JsonObject> {
            override fun onResponse(call: Call<JsonObject>, response: Response<JsonObject>) {
                if (response.isSuccessful) {
                    Toast.makeText(this@MainActivity, "Publicación eliminada", Toast.LENGTH_SHORT).show()
                    cargarFeedUnificado()
                }
            }

            override fun onFailure(call: Call<JsonObject>, t: Throwable) {
                Toast.makeText(this@MainActivity, "Error de red", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun mostrarDialogoEliminarVacante(itemFeed: FeedItem) {
        val idVacante = itemFeed.idVacante
        if (idVacante == null) {
            Toast.makeText(this, "Error: ID de vacante no encontrado", Toast.LENGTH_SHORT).show()
            return
        }

        val dialogView = layoutInflater.inflate(R.layout.activity_delete_employment_offer, null)

        val tvTitulo = dialogView.findViewById<TextView>(R.id.tvEmploymentOfferDeleteTitle)
        val tvDescripcion = dialogView.findViewById<TextView>(R.id.tvEmploymentOfferDeleteDescription)
        val tvDetalles = dialogView.findViewById<TextView>(R.id.tvEmploymentOfferDeleteDetails)
        val ivPreview = dialogView.findViewById<ImageView>(R.id.ivEmploymentOfferDeletePreview)
        val btnCerrarVacante = dialogView.findViewById<com.google.android.material.button.MaterialButton>(R.id.btnCloseEmploymentOffer)
        val btnEliminarDefinitivo = dialogView.findViewById<com.google.android.material.button.MaterialButton>(R.id.btnDeleteEmploymentOffer)
        val btnCancelar = dialogView.findViewById<com.google.android.material.button.MaterialButton>(R.id.btnCancelDeleteEmploymentOffer)
        val tvIdOculto = dialogView.findViewById<TextView>(R.id.tvDeleteEmploymentOfferId)
        val tvCompanyIdOculto = dialogView.findViewById<TextView>(R.id.tvDeleteEmploymentOfferCompanyId)

        tvTitulo.text = itemFeed.puesto?.takeIf { it.isNotBlank() }
            ?: itemFeed.titulo?.takeIf { it.isNotBlank() }
                    ?: "Vacante sin título"
        tvDescripcion.text = itemFeed.contenido?.takeIf { it.isNotBlank() }
            ?: itemFeed.descripcion
                    ?: ""
        tvIdOculto.text = idVacante.toString()
        tvCompanyIdOculto.text = (itemFeed.idUsuario ?: "").toString()

        val modalidad = itemFeed.modalidadObj?.nombre ?: itemFeed.modalidadTexto ?: ""
        val min = itemFeed.sueldoMin?.trim()?.toBigDecimalOrNull()
        val max = itemFeed.sueldoMax?.trim()?.toBigDecimalOrNull()
        val formatoMoneda = NumberFormat.getNumberInstance(Locale("es", "MX")).apply {
            maximumFractionDigits = 0
        }

        val textoSueldo = when {
            min != null && max != null -> "\$${formatoMoneda.format(min)}–\$${formatoMoneda.format(max)}"
            min != null -> "Desde \$${formatoMoneda.format(min)}"
            max != null -> "Hasta \$${formatoMoneda.format(max)}"
            !itemFeed.salario.isNullOrBlank() -> itemFeed.salario
            else -> ""
        }

        tvDetalles.text = when {
            modalidad.isNotBlank() && textoSueldo.isNotBlank() -> "$modalidad · $textoSueldo"
            modalidad.isNotBlank() -> modalidad
            textoSueldo.isNotBlank() -> textoSueldo
            else -> "Detalles de la oferta"
        }

        val pathMultimedia = itemFeed.multimedia
        if (!pathMultimedia.isNullOrEmpty()) {
            val urlCompleta = if (pathMultimedia.startsWith("http")) {
                pathMultimedia
            } else {
                "http://10.0.2.2:8000/storage/${pathMultimedia.trimStart('/')}"
            }
            val esVideo = urlCompleta.endsWith(".mp4", true) ||
                    urlCompleta.endsWith(".mov", true) ||
                    urlCompleta.endsWith(".mkv", true) ||
                    urlCompleta.endsWith(".avi", true)

            if (!esVideo) {
                ivPreview.visibility = View.VISIBLE
                com.bumptech.glide.Glide.with(this)
                    .load(urlCompleta)
                    .centerCrop()
                    .into(ivPreview)
            } else {
                ivPreview.visibility = View.GONE
            }
        } else {
            ivPreview.visibility = View.GONE
        }

        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .create()
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        btnCerrarVacante.setOnClickListener {
            btnCerrarVacante.isEnabled = false
            btnCerrarVacante.text = "Cerrando..."
            cerrarVacanteServer(idVacante)
            dialog.dismiss()
        }

        btnEliminarDefinitivo.setOnClickListener {
            btnEliminarDefinitivo.isEnabled = false
            btnEliminarDefinitivo.text = "Eliminando..."
            eliminarVacanteServer(idVacante)
            dialog.dismiss()
        }

        btnCancelar.setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun cerrarVacanteServer(idVacante: Int) {
        Toast.makeText(
            this@MainActivity,
            "La opción para cerrar vacantes estará disponible próximamente",
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun eliminarVacanteServer(idVacante: Int) {
        val token = obtenerToken()
        RetrofitClient.instance.eliminarVacante("Bearer $token", idVacante).enqueue(object : Callback<JsonObject> {
            override fun onResponse(call: Call<JsonObject>, response: Response<JsonObject>) {
                if (response.isSuccessful) {
                    Toast.makeText(this@MainActivity, "Vacante eliminada", Toast.LENGTH_SHORT).show()
                    cargarFeedUnificado()
                } else {
                    Toast.makeText(this@MainActivity, "Error al eliminar vacante", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<JsonObject>, t: Throwable) {
                Toast.makeText(this@MainActivity, "Error de red", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun cerrarSesion() {
        val prefs = getSharedPreferences("SesionUsuario", MODE_PRIVATE)
        prefs.edit {
            clear()
        }

        val intent = Intent(this, LoginActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
}