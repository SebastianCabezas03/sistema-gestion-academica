
package com.reinodeloscielos.backend.service;

import com.reinodeloscielos.backend.entity.Usuario;
import com.reinodeloscielos.backend.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.security.crypto.password.PasswordEncoder;

@Component
public class SuperAdminInitializer implements CommandLineRunner {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.superadmin.username:superadmin}")
    private String username;

    @Value("${SUPERADMIN_PASSWORD:}")
    private String password;

    public SuperAdminInitializer(
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {

        if (usuarioRepository.existsByRol("SUPER_ADMIN")) {
            System.out.println("El Super Admin ya existe. No se modificó.");
            return;
        }

        if (password == null || password.isBlank()) {
            System.out.println(
                "No se creó el Super Admin: configura SUPERADMIN_PASSWORD."
            );
            return;
        }

        if (password.length() < 12 || password.length() > 72) {
            throw new IllegalStateException(
                "La contraseña debe tener entre 12 y 72 caracteres."
            );
        }

        if (usuarioRepository.existsByUsername(username)) {
            throw new IllegalStateException(
                "El nombre de usuario ya está registrado."
            );
        }

        Usuario superAdmin = new Usuario();
        superAdmin.setUsername(username);
        superAdmin.setPassword(passwordEncoder.encode(password));
        superAdmin.setRol("SUPER_ADMIN");
        superAdmin.setInstitucion(null);

        usuarioRepository.save(superAdmin);

        System.out.println("Super Admin creado correctamente.");
    }
}
