package com.example.linkedininterno

import com.google.gson.annotations.SerializedName

data class Notificacion(
    @SerializedName(value = "id", alternate = ["_id"])
    val id: String?,
    val titulo: String?,
    val mensaje: String?,
    val tipo: String?,
    val data: NotificacionData?,
    val leido: Boolean?,
    val empresa: EmpresaInfo?,
    val created_at: String?
)

data class NotificacionData(
    val idVacante: Int?,
    val idPostulacion: Int?,
    val idUsuarioAlumno: Int?
)

data class EmpresaInfo(
    val id: String?,
    val nombreEmpresa: String?,
    val avatar: String?
)