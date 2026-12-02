package com.example.rinconsur.service;

import com.example.rinconsur.model.Usuario;
import com.example.rinconsur.repository.UsuarioRepository;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;

    @PostConstruct
    @Transactional
    public void inicializarUsuariosPorDefecto() {
        if (usuarioRepository.count() == 0) {
            usuarioRepository.save(new Usuario(null, "Administrador", "admin@rinconsur.cl", "1234", "ADMIN"));
            usuarioRepository.save(new Usuario(null, "Personal Tienda", "personal@rinconsur.cl", "1234", "PERSONAL"));
        }
    }

    public Optional<Usuario> login(String correo, String password) {
        return usuarioRepository.findByCorreo(correo)
                .filter(usuario -> usuario.getPassword().equals(password));
    }

    @Transactional
    public Usuario registrar(Usuario usuario) {
        if (usuarioRepository.existsByCorreo(usuario.getCorreo())) {
            throw new IllegalArgumentException("El correo ya está registrado");
        }
        return usuarioRepository.save(usuario);
    }

    public List<Usuario> obtenerTodos() {
        return usuarioRepository.findAll();
    }

    // Actualizar usuario
@Transactional
public Usuario actualizar(Integer id, Usuario datos) {

    Usuario usuario = usuarioRepository.findById(id)
            .orElseThrow(() ->
                    new IllegalArgumentException("Usuario no encontrado"));

    if (!usuario.getCorreo().equals(datos.getCorreo())
            && usuarioRepository.existsByCorreo(datos.getCorreo())) {
        throw new IllegalArgumentException("El correo ya está registrado");
    }

    usuario.setNombre(datos.getNombre());
    usuario.setCorreo(datos.getCorreo());
    usuario.setRol(datos.getRol());

    if (datos.getPassword() != null
            && !datos.getPassword().isBlank()) {
        usuario.setPassword(datos.getPassword());
    }

    return usuarioRepository.save(usuario);
}

// Eliminar usuario
@Transactional
public void eliminar(Integer id) {

    if (!usuarioRepository.existsById(id)) {
        throw new IllegalArgumentException("Usuario no encontrado");
    }

    usuarioRepository.deleteById(id);
}
}