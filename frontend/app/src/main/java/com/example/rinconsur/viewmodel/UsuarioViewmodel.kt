
package com.example.rinconsur.viewmodel

import androidx.compose.runtime.mutableStateListOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.rinconsur.database.UsuarioDao
import com.example.rinconsur.model.Usuario
import com.example.rinconsur.api.RetrofitClient
import com.example.rinconsur.api.LoginRequest
import com.example.rinconsur.api.UsuarioResponse
import com.example.rinconsur.api.RegistroRequest
import android.util.Log
import kotlinx.coroutines.launch

class UsuarioViewModel(
    private val usuarioDao: UsuarioDao
) : ViewModel() {

    val usuarios = mutableStateListOf<Usuario>()


    private fun convertirUsuario(datos: UsuarioResponse): Usuario {
        return Usuario(
            id = datos.id,
            nombre = datos.nombre,
            correo = datos.correo,
            contrasena = "",
            rol = when (datos.rol) {
                "ADMIN" -> "Administrador"
                "PERSONAL" -> "Personal"
                else -> datos.rol
            }
        )
    }

    // GET - Obtener usuarios desde MariaDB
    fun cargarUsuarios() {
        viewModelScope.launch {
            try {
                val lista = RetrofitClient.api.obtenerUsuarios()

                usuarios.clear()
                usuarios.addAll(lista.map { convertirUsuario(it) })

                Log.d("RETROFIT", "Usuarios recibidos: ${usuarios.size}")

            } catch (e: Exception) {
                Log.e("RETROFIT", "Error al cargar usuarios", e)
            }
        }
    }

    // POST - Agregar usuario desde administración
    fun agregarUsuario(usuario: Usuario) {
        viewModelScope.launch {
            try {
                val respuesta = RetrofitClient.api.registrarUsuario(
                    RegistroRequest(
                        nombre = usuario.nombre.trim(),
                        correo = usuario.correo.trim().lowercase(),
                        password = usuario.contrasena,
                        rol = if (usuario.rol == "Administrador") {
                            "ADMIN"
                        } else {
                            "PERSONAL"
                        }
                    )
                )

                if (respuesta.isSuccessful) {
                    cargarUsuarios()
                    Log.d("RETROFIT", "Usuario agregado correctamente")
                } else {
                    Log.e("RETROFIT", "Error HTTP: ${respuesta.code()}")
                }

            } catch (e: Exception) {
                Log.e("RETROFIT", "Error al agregar usuario", e)
            }
        }
    }

    // PUT - Actualizar usuario en MariaDB
    fun actualizarUsuario(usuario: Usuario) {
        viewModelScope.launch {
            try {
                val respuesta = RetrofitClient.api.actualizarUsuario(
                    usuario.id,
                    RegistroRequest(
                        nombre = usuario.nombre.trim(),
                        correo = usuario.correo.trim().lowercase(),
                        password = usuario.contrasena,
                        rol = if (usuario.rol == "Administrador") {
                            "ADMIN"
                        } else {
                            "PERSONAL"
                        }
                    )
                )

                if (respuesta.isSuccessful) {
                    cargarUsuarios()
                    Log.d("RETROFIT", "Usuario actualizado correctamente")
                } else {
                    Log.e("RETROFIT", "Error HTTP: ${respuesta.code()}")
                }

            } catch (e: Exception) {
                Log.e("RETROFIT", "Error al actualizar usuario", e)
            }
        }
    }
    // DELETE - Eliminar usuario de MariaDB
    fun eliminarUsuario(id: Int) {
        viewModelScope.launch {
            try {
                val respuesta = RetrofitClient.api.eliminarUsuario(id)

                if (respuesta.isSuccessful) {
                    usuarios.removeAll { it.id == id }

                    Log.d("RETROFIT", "Usuario eliminado: $id")
                } else {
                    Log.e("RETROFIT", "Error HTTP: ${respuesta.code()}")
                }

            } catch (e: Exception) {
                Log.e("RETROFIT", "Error al eliminar usuario", e)
            }
        }
    }

    // POST - Iniciar sesión mediante el Backend
    fun iniciarSesion(
        correo: String,
        contrasena: String,
        onResultado: (Usuario?) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val respuesta = RetrofitClient.api.login(
                    LoginRequest(
                        correo.trim().lowercase(),
                        contrasena
                    )
                )

                val datos = respuesta.body()

                if (respuesta.isSuccessful && datos != null) {
                    val usuario = convertirUsuario(datos)

                    Log.d("RETROFIT", "Login exitoso: ${usuario.rol}")

                    cargarUsuarios()
                    onResultado(usuario)
                } else {
                    onResultado(null)
                }

            } catch (e: Exception) {
                Log.e("RETROFIT", "Error al iniciar sesión", e)
                onResultado(null)
            }
        }
    }

    // POST - Registrar usuario en MariaDB
    fun registrarUsuario(
        nombre: String,
        correo: String,
        contrasena: String,
        onResultado: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val respuesta = RetrofitClient.api.registrarUsuario(
                    RegistroRequest(
                        nombre = nombre.trim(),
                        correo = correo.trim().lowercase(),
                        password = contrasena,
                        rol = "PERSONAL"
                    )
                )

                if (respuesta.isSuccessful) {
                    cargarUsuarios()
                    Log.d("RETROFIT", "Usuario registrado correctamente")
                    onResultado(true)
                } else {
                    onResultado(false)
                }

            } catch (e: Exception) {
                Log.e("RETROFIT", "Error al registrar usuario", e)
                onResultado(false)
            }
        }
    }
}