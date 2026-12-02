package com.example.rinconsur.controller;

import com.example.rinconsur.dto.LoginRequest;
import com.example.rinconsur.model.Usuario;
import com.example.rinconsur.service.UsuarioService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "*")
@RequiredArgsConstructor
public class AuthController {

    private final UsuarioService usuarioService;

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest request) {
        return usuarioService.login(request.getCorreo(), request.getPassword())
                .<ResponseEntity<?>>map(usuario -> {
                    usuario.setPassword(null); // No devolver la contraseña al cliente
                    return ResponseEntity.ok(usuario);
                })
                .orElseGet(() -> ResponseEntity
                        .status(HttpStatus.UNAUTHORIZED)
                        .body(Map.of("error", "Credenciales incorrectas")));
    }

    @PostMapping("/registro")
    public ResponseEntity<?> registrar(@RequestBody Usuario usuario) {
        try {
            Usuario creado = usuarioService.registrar(usuario);
            creado.setPassword(null);
            return ResponseEntity.status(HttpStatus.CREATED).body(creado);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/usuarios")
    public ResponseEntity<List<Usuario>> listarUsuarios() {
        List<Usuario> usuarios = usuarioService.obtenerTodos();
        usuarios.forEach(u -> u.setPassword(null));
        return ResponseEntity.ok(usuarios);
    }

    // PUT - Actualizar usuario
@PutMapping("/usuarios/{id}")
public ResponseEntity<?> actualizarUsuario(
        @PathVariable Integer id,
        @RequestBody Usuario datos) {

    try {
        Usuario actualizado = usuarioService.actualizar(id, datos);

        return ResponseEntity.ok(Map.of(
                "id", actualizado.getId(),
                "nombre", actualizado.getNombre(),
                "correo", actualizado.getCorreo(),
                "rol", actualizado.getRol()
        ));

    } catch (IllegalArgumentException e) {
        return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
    }
}

// DELETE - Eliminar usuario
@DeleteMapping("/usuarios/{id}")
public ResponseEntity<?> eliminarUsuario(
        @PathVariable Integer id) {

    try {
        usuarioService.eliminar(id);
        return ResponseEntity.noContent().build();

    } catch (IllegalArgumentException e) {
        return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
    }
 }

}

