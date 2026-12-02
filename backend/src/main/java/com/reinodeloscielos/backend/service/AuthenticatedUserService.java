
package com.reinodeloscielos.backend.service;

import com.reinodeloscielos.backend.entity.Usuario;
import com.reinodeloscielos.backend.repository.UsuarioRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
public class AuthenticatedUserService {

    private final UsuarioRepository usuarioRepository;

    public AuthenticatedUserService(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    public Usuario obtenerUsuarioActual() {
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null ||
                !authentication.isAuthenticated() ||
                authentication.getPrincipal().equals("anonymousUser")) {
            throw new IllegalStateException("Usuario no autenticado");
        }

        return usuarioRepository.findByUsername(authentication.getName())
                .orElseThrow(() ->
                        new IllegalStateException("Usuario no encontrado"));
    }

    public Long obtenerInstitucionId() {
        Usuario usuario = obtenerUsuarioActual();

        if ("SUPER_ADMIN".equals(usuario.getRol())) {
            throw new IllegalStateException(
                    "El Super Admin no pertenece a una institución específica"
            );
        }

        if (usuario.getInstitucion() == null) {
            throw new IllegalStateException(
                    "El usuario no tiene una institución asignada"
            );
        }

        return usuario.getInstitucion().getId();
    }

    public boolean esSuperAdmin() {
        return "SUPER_ADMIN".equals(obtenerUsuarioActual().getRol());
    }
}
