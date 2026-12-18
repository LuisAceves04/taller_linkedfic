package com.example.linkedininterno

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.google.android.material.button.MaterialButton

class BuscadorAlumnosAdapter(
    private var listaAlumnos: List<Usuario>,
    private val onVerPerfilClick: (Int) -> Unit
) : RecyclerView.Adapter<BuscadorAlumnosAdapter.AlumnoViewHolder>() {

    private val BASE_STORAGE_URL = "http://10.0.2.2:8000/storage/"

    class AlumnoViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val ivAvatar: ImageView = itemView.findViewById(R.id.ivAvatarAlumno)
        val tvNombre: TextView = itemView.findViewById(R.id.tvNombreAlumno)
        val tvDetalles: TextView = itemView.findViewById(R.id.tvCarreraSemestre)
        val btnVerPerfil: MaterialButton = itemView.findViewById(R.id.btnVerPerfilAlumno)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AlumnoViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_alumno_buscado, parent, false)
        return AlumnoViewHolder(view)
    }

    override fun onBindViewHolder(holder: AlumnoViewHolder, position: Int) {
        val usuario = listaAlumnos[position]

        val nombre = usuario.alumno?.nombre ?: usuario.nombrePlano ?: ""
        val apPaterno = usuario.alumno?.apellidoPaterno ?: usuario.apellidoPaternoPlano ?: ""
        val apMaterno = usuario.alumno?.apellidoMaterno ?: usuario.apellidoMaternoPlano ?: ""
        val semestre = usuario.alumno?.semestre ?: usuario.semestrePlano

        val nombreCompleto = "$nombre $apPaterno $apMaterno".trim()

        holder.tvNombre.text = if (nombreCompleto.isNotEmpty()) nombreCompleto else (usuario.email ?: "Candidato LinkedFIC")

        val semestreStr = if (semestre != null) "$semestre° Semestre" else ""
        holder.tvDetalles.text = if (semestreStr.isNotEmpty()) "$semestreStr · ${usuario.email ?: ""}" else (usuario.email ?: "Estudiante de la Facultad de Informática")

        val avatarPath = usuario.avatar
        if (!avatarPath.isNullOrEmpty()) {
            val urlCompleta = if (avatarPath.startsWith("http")) avatarPath else BASE_STORAGE_URL + avatarPath.trimStart('/')
            Glide.with(holder.itemView.context)
                .load(urlCompleta)
                .circleCrop()
                .into(holder.ivAvatar)
        } else {
            holder.ivAvatar.setImageResource(R.mipmap.ic_launcher_round)
        }

        val idUsuario = usuario.idUsuario ?: usuario.alumno?.idAlumno ?: -1
        holder.btnVerPerfil.setOnClickListener {
            if (idUsuario != -1) {
                onVerPerfilClick(idUsuario)
            }
        }
    }

    override fun getItemCount(): Int = listaAlumnos.size

    fun actualizarLista(nuevaLista: List<Usuario>) {
        listaAlumnos = nuevaLista
        notifyDataSetChanged()
    }
}