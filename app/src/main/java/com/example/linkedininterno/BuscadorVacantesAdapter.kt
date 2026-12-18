package com.example.linkedininterno

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import android.widget.VideoView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import java.text.NumberFormat
import java.util.Locale

class BuscadorVacantesAdapter(
    private var listaVacantes: List<FeedItem>,
    private val mapaModalidades: Map<Int, String>,
    private val onVerVacanteClick: (FeedItem) -> Unit
) : RecyclerView.Adapter<BuscadorVacantesAdapter.VacanteBuscadaViewHolder>() {

    private val BASE_STORAGE_URL = "http://10.0.2.2:8000/storage/"

    class VacanteBuscadaViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val ivLogoEmpresa: ImageView = itemView.findViewById(R.id.ivLogoEmpresaVacante)
        val tvTituloVacante: TextView = itemView.findViewById(R.id.tvTituloVacante)
        val tvEmpresaUbicacion: TextView = itemView.findViewById(R.id.tvEmpresaUbicacion)
        val tvTiempoVacante: TextView = itemView.findViewById(R.id.tvTiempoVacante)
        val tvSalarioVacante: TextView = itemView.findViewById(R.id.tvSalarioVacante)
        val tvDescripcionVacante: TextView = itemView.findViewById(R.id.tvDescripcionVacante)
        val ivImagenVacante: ImageView = itemView.findViewById(R.id.ivImagenVacante)
        val vvVideoVacante: VideoView = itemView.findViewById(R.id.vvVideoVacante)
        val btnOpcionesVacante: ImageButton = itemView.findViewById(R.id.btnOpcionesVacante)
        val btnVerVacante: Button = itemView.findViewById(R.id.btnVerVacante)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VacanteBuscadaViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_vacante, parent, false)
        return VacanteBuscadaViewHolder(view)
    }

    override fun onBindViewHolder(holder: VacanteBuscadaViewHolder, position: Int) {
        val item = listaVacantes[position]

        val nombreEmpresa = item.usuario?.empresa?.nombreEmpresa ?: "Oportunidad LinkedFIC"
        val nombreModalidad = item.modalidadObj?.nombre
            ?: item.modalidadTexto
            ?: item.idModalidad?.let { mapaModalidades[it] }
            ?: ""

        holder.tvEmpresaUbicacion.text = if (nombreModalidad.isNotBlank()) {
            "$nombreEmpresa · $nombreModalidad"
        } else {
            nombreEmpresa
        }

        holder.tvTituloVacante.text = item.puesto?.takeIf { it.isNotBlank() }
            ?: item.titulo?.takeIf { it.isNotBlank() }
                    ?: "Vacante sin título"

        holder.tvSalarioVacante.text = formatearSalario(item)

        holder.tvDescripcionVacante.text = item.contenido?.takeIf { it.isNotBlank() }
            ?: item.descripcion
                    ?: ""

        val fechaOriginal = item.publishedAt ?: item.createdAt ?: item.updatedAt ?: ""
        holder.tvTiempoVacante.text = if (fechaOriginal.length >= 16) {
            fechaOriginal.substring(0, 16).replace("T", " ")
        } else {
            fechaOriginal.ifEmpty { "Reciente" }
        }

        // Logo empresa
        val avatar = item.usuario?.avatar
        if (!avatar.isNullOrEmpty()) {
            val urlAvatar = if (avatar.startsWith("http")) avatar else BASE_STORAGE_URL + avatar.trimStart('/')
            Glide.with(holder.itemView.context)
                .load(urlAvatar)
                .circleCrop()
                .into(holder.ivLogoEmpresa)
        } else {
            holder.ivLogoEmpresa.setImageResource(R.mipmap.ic_launcher_round)
        }

        // Multimedia (Imagen o Video)
        val pathMultimedia = item.multimedia
        if (!pathMultimedia.isNullOrEmpty()) {
            val urlCompleta = if (pathMultimedia.startsWith("http")) pathMultimedia else BASE_STORAGE_URL + pathMultimedia.trimStart('/')
            val esVideo = urlCompleta.endsWith(".mp4", true) ||
                    urlCompleta.endsWith(".mov", true) ||
                    urlCompleta.endsWith(".mkv", true) ||
                    urlCompleta.endsWith(".avi", true)

            if (esVideo) {
                holder.ivImagenVacante.visibility = View.GONE
                holder.vvVideoVacante.visibility = View.VISIBLE
                holder.vvVideoVacante.setVideoPath(urlCompleta)
                holder.vvVideoVacante.setOnPreparedListener { mp ->
                    mp.isLooping = true
                    holder.vvVideoVacante.start()
                }
            } else {
                holder.vvVideoVacante.stopPlayback()
                holder.vvVideoVacante.visibility = View.GONE
                holder.ivImagenVacante.visibility = View.VISIBLE
                Glide.with(holder.itemView.context)
                    .load(urlCompleta)
                    .into(holder.ivImagenVacante)
            }
        } else {
            holder.vvVideoVacante.stopPlayback()
            holder.vvVideoVacante.visibility = View.GONE
            holder.ivImagenVacante.visibility = View.GONE
        }

        // Ocultar menú de edición de empresa en la vista de búsqueda
        holder.btnOpcionesVacante.visibility = View.GONE

        holder.btnVerVacante.setOnClickListener {
            onVerVacanteClick(item)
        }
    }

    private fun formatearSalario(item: FeedItem): String {
        val minimo = item.sueldoMin?.trim()?.toBigDecimalOrNull()
        val maximo = item.sueldoMax?.trim()?.toBigDecimalOrNull()

        val formato = NumberFormat.getNumberInstance(Locale("es", "MX")).apply {
            maximumFractionDigits = 2
            minimumFractionDigits = 0
        }

        return when {
            minimo != null && maximo != null -> {
                if (minimo.compareTo(maximo) == 0) "\$${formato.format(minimo)} MXN"
                else "\$${formato.format(minimo)} - \$${formato.format(maximo)} MXN"
            }
            minimo != null -> "Desde \$${formato.format(minimo)} MXN"
            maximo != null -> "Hasta \$${formato.format(maximo)} MXN"
            !item.salario.isNullOrBlank() -> item.salario
            else -> "Salario no especificado"
        }
    }

    override fun getItemCount(): Int = listaVacantes.size
}