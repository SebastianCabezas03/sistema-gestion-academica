
package com.reinodeloscielos.backend.repository;

import com.reinodeloscielos.backend.entity.Institucion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface InstitucionRepository extends JpaRepository<Institucion, Long> {

    Optional<Institucion> findByRuc(String ruc);

    List<Institucion> findByActiva(Boolean activa);

    boolean existsByRuc(String ruc);
}
