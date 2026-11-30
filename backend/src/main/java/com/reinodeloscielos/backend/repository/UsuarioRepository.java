package com.reinodeloscielos.backend.repository;

import com.reinodeloscielos.backend.entity.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;

import java.util.Optional;


public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    @EntityGraph(attributePaths = {"institucion"})
    Optional<Usuario> findByUsername(String username);

    boolean existsByUsername(String username);
    boolean existsByRol(String rol);
}
