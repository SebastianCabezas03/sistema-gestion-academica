package com.reinodeloscielos.backend.repository;

import com.reinodeloscielos.backend.entity.Docente;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DocenteRepository extends JpaRepository<Docente, Long> {

    // Validaciones de correo
    boolean existsByCorreoIgnoreCase(String correo);

    boolean existsByCorreoIgnoreCaseAndIdNot(String correo, Long id);

    // ==========================================
    // CONSULTAS POR INSTITUCIÓN
    // ==========================================

    // Buscar docente por ID e institución
    Optional<Docente> findByIdAndInstitucion_Id(
            Long id,
            Long institucionId
    );

    // Listar docentes de una institución
    List<Docente> findAllByInstitucion_IdOrderByApellidosAsc(
            Long institucionId
    );

    // Buscar docentes por nombres
    List<Docente> findByInstitucion_IdAndNombresContainingIgnoreCase(
            Long institucionId,
            String nombres
    );

    // Buscar docentes por apellidos
    List<Docente> findByInstitucion_IdAndApellidosContainingIgnoreCase(
            Long institucionId,
            String apellidos
    );
}