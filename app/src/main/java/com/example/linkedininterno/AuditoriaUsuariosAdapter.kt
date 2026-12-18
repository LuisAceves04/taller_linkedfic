package com.example.linkedininterno

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.google.android.material.button.MaterialButton

class AuditoriaUsuariosAdapter(
    private val usuarios: List<Usuario>,
    private val onVerPerfilClick: (Usuario) -> Unit,
    private val onVerActividadClick: (Usuario) -> Unit
) : RecyclerView.Adapter<AuditoriaUsuariosAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvInicial: TextView = view.findViewById(R.id.tvInicialUsuarioAuditoria)
        val ivAvatar: ImageView = view.findViewById(R.id.ivAvatarUsuarioAuditoria)
        val tvTitulo: TextView = view.findViewById(R.id.tvTituloUsuarioAuditoria)
        val tvSubtitulo: TextView = view.findViewById(R.id.tvSubtituloUsuarioAuditoria)
        val tvIdCuenta: TextView = view.findViewById(R.id.tvIdCuentaAuditoria)
        val tvBadgeRol: TextView = view.findViewById(R.id.tvBadgeRolAuditoria)
        val btnVerActividad: MaterialButton = view.findViewById(R.id.btnVerActividadUsuario)
        val btnVerPerfil: MaterialButton = view.findViewById(R.id.btnVerPerfilAuditoria)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_usuario_auditoria, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val usuario = usuarios[position]
        val idUsuario = usuario.idUsuario ?: 0

        val nombreMostrado = usuario.titulo?.takeIf { it.isNotBlank() }
            ?: usuario.empresa?.nombreEmpresa?.takeIf { it.isNotBlank() }
            ?: listOfNotNull(
                usuario.alumno?.nombre,
                usuario.alumno?.apellidoPaterno,
                usuario.alumno?.apellidoMaterno
            ).joinToString(" ").trim().takeIf { it.isNotEmpty() }
            ?: usuario.email
            ?: "Usuario #$idUsuario"

        val correoMostrado = usuario.subtitulo?.takeIf { it.isNotBlank() }
            ?: usuario.email
            ?: "Sin correo registrado"

        holder.tvTitulo.text = nombreMostrado
        holder.tvSubtitulo.text = correoMostrado
        holder.tvIdCuenta.text = "ID Cuenta: #$idUsuario"

        val idRol = usuario.idRol ?: when {
            usuario.empresa != null || usuario.tipo.equals("empresa", ignoreCase = true) -> 2
            usuario.tipo.equals("administrador", ignoreCase = true) -> 3
            else -> 1
        }

        when (idRol) {
            2 -> {
                holder.tvBadgeRol.text = "Empresa"
                holder.tvBadgeRol.setBackgroundColor(Color.parseColor("#0F766E"))
            }
            3 -> {
                holder.tvBadgeRol.text = "Administrador"
                holder.tvBadgeRol.setBackgroundColor(Color.parseColor("#1B365D"))
            }
            else -> {
                holder.tvBadgeRol.text = "Alumno"
                holder.tvBadgeRol.setBackgroundColor(Color.parseColor("#1860A8"))
            }
        }

        val avatarUrl = usuario.avatar
        if (!avatarUrl.isNullOrEmpty()) {
            holder.tvInicial.visibility = View.GONE
            holder.ivAvatar.visibility = View.VISIBLE
            val urlCompleta = if (avatarUrl.startsWith("http")) {
                avatarUrl
            } else {
                "http://10.0.2.2:8000/storage/${avatarUrl.trimStart('/')}"
            }
            Glide.with(holder.itemView.context)
                .load(urlCompleta)
                .centerCrop()
                .into(holder.ivAvatar)
        } else {
            holder.tvInicial.visibility = View.VISIBLE
            holder.ivAvatar.visibility = View.GONE
            holder.tvInicial.text = (nombreMostrado.firstOrNull() ?: 'U').toString().uppercase()
        }

        holder.btnVerPerfil.setOnClickListener { onVerPerfilClick(usuario) }
        holder.btnVerActividad.setOnClickListener { onVerActividadClick(usuario) }
    }

    override fun getItemCount(): Int = usuarios.size
}