package com.example.linkedininterno

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.edit
import androidx.fragment.app.Fragment
import com.bumptech.glide.Glide
import com.example.linkedininterno.network.RetrofitClient
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class PerfilAdminFragment : Fragment() {

    private lateinit var tvHeaderUsernameAdmin: TextView
    private lateinit var tvProfileNameAdmin: TextView
    private lateinit var tvProfileRoleBadgeAdmin: TextView
    private lateinit var tvAdminUsernameValue: TextView
    private lateinit var tvAdminNumeroEmpleadoValue: TextView
    private lateinit var tvAdminIdUsuarioValue: TextView
    private lateinit var tvAdminEmailValue: TextView
    private lateinit var tvAdminPhoneValue: TextView
    private lateinit var tvAdminAboutValue: TextView
    private lateinit var tvAvatarInitialAdmin: TextView
    private lateinit var ivAvatarProfileAdmin: ImageView
    private lateinit var btnLogoutProfileAdmin: Button
    private lateinit var btnEditProfileAdmin: Button
    private lateinit var btnSendMessageAdmin: Button

    private var idUsuarioVisitado: Int = -1
    private var esMiPropioPerfil: Boolean = true

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_perfil_admin, container, false)

        val prefs = requireContext().getSharedPreferences("SesionUsuario", Context.MODE_PRIVATE)
        val miIdUsuario = prefs.getInt("ID_USUARIO", -1)

        idUsuarioVisitado = arguments?.getInt("ID_USUARIO", -1) ?: -1
        esMiPropioPerfil = (idUsuarioVisitado == -1 || idUsuarioVisitado == miIdUsuario)

        tvHeaderUsernameAdmin = view.findViewById(R.id.tvHeaderUsernameAdmin)
        tvProfileNameAdmin = view.findViewById(R.id.tvProfileNameAdmin)
        tvProfileRoleBadgeAdmin = view.findViewById(R.id.tvProfileRoleBadgeAdmin)
        tvAdminUsernameValue = view.findViewById(R.id.tvAdminUsernameValue)
        tvAdminNumeroEmpleadoValue = view.findViewById(R.id.tvAdminNumeroEmpleadoValue)
        tvAdminIdUsuarioValue = view.findViewById(R.id.tvAdminIdUsuarioValue)
        tvAdminEmailValue = view.findViewById(R.id.tvAdminEmailValue)
        tvAdminPhoneValue = view.findViewById(R.id.tvAdminPhoneValue)
        tvAdminAboutValue = view.findViewById(R.id.tvAdminAboutValue)
        tvAvatarInitialAdmin = view.findViewById(R.id.tvAvatarInitialAdmin)
        ivAvatarProfileAdmin = view.findViewById(R.id.ivAvatarProfileAdmin)
        btnLogoutProfileAdmin = view.findViewById(R.id.btnLogoutProfileAdmin)
        btnEditProfileAdmin = view.findViewById(R.id.btnEditProfileAdmin)
        btnSendMessageAdmin = view.findViewById(R.id.btnSendMessageAdmin)

        if (esMiPropioPerfil) {
            btnEditProfileAdmin.visibility = View.VISIBLE
            btnLogoutProfileAdmin.visibility = View.VISIBLE
            btnSendMessageAdmin.visibility = View.GONE

            btnEditProfileAdmin.setOnClickListener {
                startActivity(Intent(requireContext(), EditProfileAdminActivity::class.java))
            }

            btnLogoutProfileAdmin.setOnClickListener {
                prefs.edit { clear() }
                val intent = Intent(requireContext(), LoginActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                }
                startActivity(intent)
                requireActivity().finish()
            }
        } else {
            btnEditProfileAdmin.visibility = View.GONE
            btnLogoutProfileAdmin.visibility = View.GONE
            btnSendMessageAdmin.visibility = View.VISIBLE

            btnSendMessageAdmin.setOnClickListener {
                val intent = Intent(requireContext(), ChatActivity::class.java).apply {
                    putExtra("DESTINATARIO_ID", idUsuarioVisitado.toString())
                }
                startActivity(intent)
            }
        }

        cargarDatosAdministrador()

        return view
    }

    override fun onResume() {
        super.onResume()
        cargarDatosAdministrador()
    }

    private fun cargarDatosAdministrador() {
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
                    val usuario = response.body()?.usuario ?: return
                    val admin = usuario.administrador

                    val username = admin?.username?.takeIf { it.isNotBlank() }
                        ?: usuario.email?.substringBefore("@")
                        ?: "Administrador"

                    tvHeaderUsernameAdmin.text = username
                    tvProfileNameAdmin.text = username
                    tvProfileRoleBadgeAdmin.text = usuario.rol?.rol?.takeIf { it.isNotBlank() } ?: "Administrador"

                    tvAdminUsernameValue.text = admin?.username?.takeIf { it.isNotBlank() } ?: "No asignado"
                    tvAdminNumeroEmpleadoValue.text = admin?.numeroEmpleado?.takeIf { it.isNotBlank() } ?: "No registrado"
                    tvAdminIdUsuarioValue.text = "#${usuario.idUsuario}"

                    tvAdminEmailValue.text = usuario.email ?: "Sin correo"
                    tvAdminPhoneValue.text = usuario.telefono?.takeIf { it.isNotBlank() } ?: "No registrado"
                    tvAdminAboutValue.text = usuario.sobreMi?.takeIf { it.isNotBlank() } ?: "Sin descripción"

                    val avatarUrl = usuario.avatar
                    if (!avatarUrl.isNullOrEmpty()) {
                        tvAvatarInitialAdmin.visibility = View.GONE
                        ivAvatarProfileAdmin.visibility = View.VISIBLE
                        val urlCompleta = if (avatarUrl.startsWith("http")) {
                            avatarUrl
                        } else {
                            "http://10.0.2.2:8000/storage/${avatarUrl.trimStart('/')}"
                        }
                        Glide.with(this@PerfilAdminFragment)
                            .load(urlCompleta)
                            .centerCrop()
                            .into(ivAvatarProfileAdmin)
                    } else {
                        tvAvatarInitialAdmin.visibility = View.VISIBLE
                        ivAvatarProfileAdmin.visibility = View.GONE
                        tvAvatarInitialAdmin.text = (username.firstOrNull() ?: 'A').toString().uppercase()
                    }
                } else {
                    Toast.makeText(requireContext(), "Error al cargar perfil (${response.code()})", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<RespuestaPerfil>, t: Throwable) {
                if (isAdded) {
                    Toast.makeText(requireContext(), "Error de red: ${t.message}", Toast.LENGTH_SHORT).show()
                }
            }
        })
    }
}