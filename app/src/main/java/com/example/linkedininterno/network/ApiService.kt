package com.example.linkedininterno.network

import com.example.linkedininterno.PeticionEnviarMensaje
import com.example.linkedininterno.RespuestaCarreras
import com.example.linkedininterno.RespuestaConversaciones
import com.example.linkedininterno.RespuestaEnviarMensaje
import com.example.linkedininterno.RespuestaFeed
import com.example.linkedininterno.RespuestaHabilidades
import com.example.linkedininterno.RespuestaIndustrias
import com.example.linkedininterno.RespuestaMensajes
import com.example.linkedininterno.RespuestaPerfil
import com.example.linkedininterno.RespuestaPublicaciones
import com.example.linkedininterno.RespuestaUsuariosBuscados
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Call
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Headers
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

interface ApiService {

    @Headers("Accept: application/json")
    @POST("login")
    fun login(
        @Body request: JsonObject
    ): Call<JsonObject>

    @Multipart
    @POST("alumnos")
    fun registrarAlumno(
        @Part("idRol") idRol: RequestBody,
        @Part("email") email: RequestBody,
        @Part("password") password: RequestBody,
        @Part("telefono") telefono: RequestBody,
        @Part("sobreMi") sobreMi: RequestBody?,
        @Part("nombre") nombre: RequestBody,
        @Part("apellidoPaterno") apellidoPaterno: RequestBody,
        @Part("apellidoMaterno") apellidoMaterno: RequestBody,
        @Part("idCarrera") idCarrera: RequestBody,
        @Part("semestre") semestre: RequestBody,
        @Part avatar: MultipartBody.Part?,
        @Part curriculum: MultipartBody.Part
    ): Call<JsonObject>

    @GET("carreras")
    fun obtenerCarreras(): Call<RespuestaCarreras>

    @GET("carreras")
    fun obtenerCarrerasRaw(): Call<JsonElement>

    @GET("perfil")
    fun obtenerPerfil(
        @Header("Authorization") token: String
    ): Call<RespuestaPerfil>

    @GET("perfil")
    fun obtenerPerfilJson(
        @Header("Authorization") token: String
    ): Call<JsonObject>

    @Multipart
    @POST("perfil")
    fun updatePerfil(
        @Header("Authorization") token: String,
        @Part("_method") method: RequestBody,
        @Part("nombre") nombre: RequestBody?,
        @Part("apellidoPaterno") apellidoPaterno: RequestBody?,
        @Part("apellidoMaterno") apellidoMaterno: RequestBody?,
        @Part("telefono") telefono: RequestBody?,
        @Part("semestre") semestre: RequestBody?,
        @Part("sobreMi") sobreMi: RequestBody?,
        @Part("idCarrera") idCarrera: RequestBody?,
        @Part avatar: MultipartBody.Part?,
        @Part curriculum: MultipartBody.Part?
    ): Call<JsonObject>

    @GET("publicaciones")
    fun obtenerPublicaciones(
        @Header("Authorization") token: String
    ): Call<RespuestaPublicaciones>

    @GET("publicaciones")
    fun obtenerPublicacionesRaw(
        @Header("Authorization") token: String
    ): Call<JsonElement>

    @Multipart
    @POST("publicaciones")
    fun crearPublicacionConImagen(
        @Header("Authorization") token: String,
        @Part("idUsuario") idUsuario: RequestBody,
        @Part("titulo") titulo: RequestBody,
        @Part("contenido") contenido: RequestBody,
        @Part multimedia: MultipartBody.Part?,
        @Part("published_at") publishedAt: RequestBody? = null
    ): Call<JsonObject>

    @Multipart
    @POST("publicaciones/{idPublicacion}")
    fun editarPublicacion(
        @Header("Authorization") token: String,
        @Path("idPublicacion") idPublicacion: Int,
        @Part("_method") method: RequestBody,
        @Part("titulo") titulo: RequestBody,
        @Part("contenido") contenido: RequestBody,
        @Part multimedia: MultipartBody.Part?,
        @Part("published_at") publishedAt: RequestBody? = null
    ): Call<JsonObject>

    @DELETE("publicaciones/{id}")
    fun eliminarPublicacion(
        @Header("Authorization") token: String,
        @Path("id") idPublicacion: Int
    ): Call<JsonObject>

    @GET("habilidades")
    fun obtenerHabilidades(): Call<RespuestaHabilidades>

    @GET("niveles")
    fun obtenerNiveles(): Call<JsonElement>

    @DELETE("alumnos/habilidades/{id_alumno_habilidad}")
    fun eliminarHabilidad(
        @Header("Authorization") token: String,
        @Path("id_alumno_habilidad") idAlumnoHabilidad: Int
    ): Call<JsonObject>

    @FormUrlEncoded
    @POST("alumnos/habilidades")
    fun agregarHabilidad(
        @Header("Authorization") token: String,
        @Field("idHabilidad") idHabilidad: Int,
        @Field("idNivel") idNivel: Int
    ): Call<JsonObject>

    @GET("alumnos/curriculum")
    fun descargarCurriculum(
        @Header("Authorization") token: String
    ): Call<ResponseBody>

    @Multipart
    @POST("empresas")
    fun registrarEmpresa(
        @Part("idRol") idRol: RequestBody,
        @Part("nombreEmpresa") nombreEmpresa: RequestBody,
        @Part("email") email: RequestBody,
        @Part("password") password: RequestBody,
        @Part("telefono") telefono: RequestBody?,
        @Part("paginaWeb") paginaWeb: RequestBody?,
        @Part("sobreMi") sobreMi: RequestBody?,
        @Part("idIndustria") idIndustria: RequestBody,
        @Part avatar: MultipartBody.Part? = null
    ): Call<JsonObject>

    @GET("industrias")
    fun obtenerIndustrias(): Call<RespuestaIndustrias>

    @Multipart
    @POST("perfil")
    fun updatePerfilEmpresa(
        @Header("Authorization") token: String,
        @Part("_method") method: RequestBody,
        @Part("nombreEmpresa") nombreEmpresa: RequestBody?,
        @Part("telefono") telefono: RequestBody?,
        @Part("paginaWeb") paginaWeb: RequestBody?,
        @Part("sobreMi") sobreMi: RequestBody?,
        @Part("idIndustria") idIndustria: RequestBody?,
        @Part avatar: MultipartBody.Part?
    ): Call<JsonObject>

    @GET("usuarios/{id}/perfil")
    fun obtenerPerfilPorId(
        @Header("Authorization") token: String,
        @Path("id") idUsuario: Int
    ): Call<RespuestaPerfil>

    @GET("conversaciones")
    fun obtenerConversaciones(
        @Header("Authorization") token: String
    ): Call<RespuestaConversaciones>

    @GET("mensajes/{destinatarioId}")
    fun obtenerMensajes(
        @Header("Authorization") token: String,
        @Path("destinatarioId") destinatarioId: String
    ): Call<RespuestaMensajes>

    @POST("mensajes")
    fun enviarMensaje(
        @Header("Authorization") token: String,
        @Body peticion: PeticionEnviarMensaje
    ): Call<RespuestaEnviarMensaje>

    @GET("usuarios/buscar")
    fun buscarUsuarios(
        @Header("Authorization") token: String,
        @Query("q") query: String
    ): Call<RespuestaUsuariosBuscados>

    @GET("feed")
    fun obtenerFeedCompleto(
        @Header("Authorization") token: String
    ): Call<RespuestaFeed>

    @Multipart
    @POST("vacantes")
    fun crearVacanteConMultimedia(
        @Header("Authorization") token: String,
        @Part("puesto") puesto: RequestBody,
        @Part("contenido") contenido: RequestBody,
        @Part("idModalidad") idModalidad: RequestBody,
        @Part("sueldo_min") sueldoMin: RequestBody?,
        @Part("sueldo_max") sueldoMax: RequestBody?,
        @Part multimedia: MultipartBody.Part?
    ): Call<JsonObject>

    @GET("modalidades")
    fun obtenerModalidades(): Call<JsonElement>

    @DELETE("vacantes/{id}")
    fun eliminarVacante(
        @Header("Authorization") token: String,
        @Path("id") idVacante: Int
    ): Call<JsonObject>

    @Multipart
    @POST("vacantes/{id}")
    fun editarVacante(
        @Header("Authorization") token: String,
        @Path("id") idVacante: Int,
        @Part("_method") method: RequestBody,
        @Part("puesto") puesto: RequestBody,
        @Part("contenido") contenido: RequestBody,
        @Part("idModalidad") idModalidad: RequestBody,
        @Part("sueldo_min") sueldoMin: RequestBody?,
        @Part("sueldo_max") sueldoMax: RequestBody?,
        @Part multimedia: MultipartBody.Part?
    ): Call<JsonObject>

    @POST("alumnos/{id}/interes")
    fun mostrarInteres(
        @Header("Authorization") token: String,
        @Path("id") idAlumno: Int
    ): Call<JsonObject>

    @GET("notificaciones")
    fun obtenerNotificaciones(
        @Header("Authorization") token: String
    ): Call<JsonElement>

    @GET("alumnos")
    fun buscarAlumnos(
        @Header("Authorization") token: String,
        @Query("q") query: String?,
        @Query("idCarrera") idCarrera: Int?,
        @Query("semestre") semestre: Int?,
        @Query("tiene_curriculum") tieneCurriculum: Int?,
        @Query("habilidades") habilidades: String? = null
    ): Call<JsonObject>

    @GET("vacantes")
    fun buscarVacantes(
        @Header("Authorization") token: String,
        @Query("q") query: String?,
        @Query("idModalidad") idModalidad: Int?,
        @Query("sueldo_min") sueldoMin: Double?,
        @Query("sueldo_max") sueldoMax: Double?,
        @Query("page") page: Int? = 1
    ): Call<JsonObject>

    @FormUrlEncoded
    @POST("postulaciones")
    fun postularseAVacante(
        @Header("Authorization") token: String,
        @Field("idVacante") idVacante: Int,
        @Field("mensaje") mensaje: String
    ): Call<JsonObject>

    @GET("postulaciones/alumno")
    fun obtenerPostulacionesAlumno(
        @Header("Authorization") token: String
    ): Call<JsonElement>

    @GET("vacantes/{idVacante}/postulaciones")
    fun obtenerPostulacionesVacante(
        @Header("Authorization") token: String,
        @Path("idVacante") idVacante: Int,
        @Query("page") page: Int? = 1
    ): Call<JsonObject>

    @GET("estados-postulaciones")
    fun obtenerEstadosPostulacion(): Call<JsonElement>

    @Headers("Accept: application/json")
    @PATCH("postulaciones/{idPostulacion}/estado")
    fun actualizarEstadoPostulacion(
        @Header("Authorization") token: String,
        @Path("idPostulacion") idPostulacion: Int,
        @Body body: JsonObject
    ): Call<JsonObject>

    @Multipart
    @POST("perfil")
    fun updatePerfilAdmin(
        @Header("Authorization") token: String,
        @Part("_method") method: RequestBody,
        @Part("username") username: RequestBody?,
        @Part("numeroEmpleado") numeroEmpleado: RequestBody?,
        @Part("telefono") telefono: RequestBody?,
        @Part("sobreMi") sobreMi: RequestBody?,
        @Part("password") password: RequestBody?,
        @Part avatar: MultipartBody.Part?
    ): Call<JsonObject>
}