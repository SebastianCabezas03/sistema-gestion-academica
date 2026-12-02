
package com.reinodeloscielos.backend.service;

import com.reinodeloscielos.backend.dto.CrearAdministradorInstitucionalRequest;
import com.reinodeloscielos.backend.entity.Institucion;
import com.reinodeloscielos.backend.entity.Usuario;
import com.reinodeloscielos.backend.repository.InstitucionRepository;
import com.reinodeloscielos.backend.repository.UsuarioRepository;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.regex.Pattern;

@Service
public class AdministradorInstitucionalService {

    private static final Pattern USERNAME_PATTERN =
            Pattern.compile("^[a-zA-Z0-9._-]{4,100}$");

    private final UsuarioRepository usuarioRepository;
    private final InstitucionRepository institucionRepository;
    private final PasswordEncoder passwordEncoder;

    public AdministradorInstitucionalService(
            UsuarioRepository usuarioRepository,
            InstitucionRepository institucionRepository,
            PasswordEncoder passwordEncoder) {

        this.usuarioRepository = usuarioRepository;
        this.institucionRepository = institucionRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public Usuario crear(CrearAdministradorInstitucionalRequest request) {

        if (request == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Los datos del administrador son obligatorios"
            );
        }

        if (request.username() == null || request.username().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El nombre de usuario es obligatorio"
            );
        }

        String username = request.username()
                .trim()
                .toLowerCase(Locale.ROOT);

        if (!USERNAME_PATTERN.matcher(username).matches()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El nombre de usuario contiene caracteres no permitidos"
            );
        }

        if (usuarioRepository.existsByUsername(username)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El nombre de usuario ya está registrado"
            );
        }

        if (request.password() == null || request.password().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La contraseña es obligatoria"
            );
        }

        String password = request.password();

        int passwordBytes = password.getBytes(
                StandardCharsets.UTF_8
        ).length;

        if (password.length() < 12 || passwordBytes > 72) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La contraseña debe tener al menos 12 caracteres y no superar los 72 bytes"
            );
        }

        if (request.institucionId() == null ||
                request.institucionId() <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Debes seleccionar una institución válida"
            );
        }

        Institucion institucion = institucionRepository
                .findById(request.institucionId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "La institución seleccionada no existe"
                ));

        if (!Boolean.TRUE.equals(institucion.getActiva())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "No se pueden crear administradores en una institución inactiva"
            );
        }

        Usuario usuario = new Usuario();

        usuario.setUsername(username);
        usuario.setPassword(passwordEncoder.encode(password));
        usuario.setRol("ADMIN");
        usuario.setInstitucion(institucion);

        return usuarioRepository.save(usuario);
    }
}
