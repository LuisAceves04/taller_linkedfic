package com.example.linkedininterno

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.google.android.material.button.MaterialButton

data class PostulacionItem(
    val idPostulacion: Int,
    val idUsuarioAlumno: Int,
    val nombreCompleto: String,
    val avatar: String?,
    val mensaje: String,
    val fecha: String,
    var idEstado: Int,
    var nombreEstado: String
)

class PostulantesAdapter(
    private val listaPostulantes: List<PostulacionItem>,
    private val onVerPerfilClick: (Int) -> Unit,
    private val onChatearClick: (PostulacionItem) -> Unit,
    private val onCambiarEstadoClick: (PostulacionItem, Int) -> Unit
) : RecyclerView.Adapter<PostulantesAdapter.PostulanteViewHolder>() {

    private val BASE_STORAGE_URL = "http://10.0.2.2:8000/storage/"

    class PostulanteViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val ivAvatar: ImageView = itemView.findViewById(R.id.ivAvatarPostulante)
        val tvNombre: TextView = itemView.findViewById(R.id.tvNombrePostulante)
        val tvFecha: TextView = itemView.findViewById(R.id.tvFechaPostulacion)
        val tvEstado: TextView = itemView.findViewById(R.id.tvEstadoPostulacion)
        val tvMensaje: TextView = itemView.findViewById(R.id.tvMensajePostulacion)
        val btnVerPerfil: MaterialButton = itemView.findViewById(R.id.btnVerPerfilPostulante)
        val btnChatear: MaterialButton = itemView.findViewById(R.id.btnChatearPostulante)
        val btnCambiarEstado: MaterialButton = itemView.findViewById(R.id.btnCambiarEstadoPostulacion)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PostulanteViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_postulante, parent, false)
        return PostulanteViewHolder(view)
    }

    override fun onBindViewHolder(holder: PostulanteViewHolder, position: Int) {
        val item = listaPostulantes[position]

        holder.tvNombre.text = item.nombreCompleto
        holder.tvFecha.text = item.fecha
        holder.tvEstado.text = item.nombreEstado
        holder.tvMensaje.text = item.mensaje.ifBlank { "Sin mensaje adicional." }

        if (!item.avatar.isNullOrEmpty()) {
            val urlAvatar = if (item.avatar.startsWith("http")) {
                item.avatar
            } else {
                BASE_STORAGE_URL + item.avatar.trimStart('/')
            }
            Glide.with(holder.itemView.context)
                .load(urlAvatar)
                .circleCrop()
                .into(holder.ivAvatar)
        } else {
            holder.ivAvatar.setImageResource(R.mipmap.ic_launcher_round)
        }

        holder.btnVerPerfil.setOnClickListener {
            if (item.idUsuarioAlumno > 0) {
                onVerPerfilClick(item.idUsuarioAlumno)
            }
        }

        holder.btnChatear.setOnClickListener {
            if (item.idUsuarioAlumno > 0) {
                onChatearClick(item)
            }
        }

        holder.btnCambiarEstado.setOnClickListener {
            onCambiarEstadoClick(item, position)
        }
    }

    override fun getItemCount(): Int = listaPostulantes.size
}