
package com.reinodeloscielos.backend.repository;

import com.reinodeloscielos.backend.entity.Curso;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;

import java.util.List;
import java.util.Optional;

public interface CursoRepository extends JpaRepository<Curso, Long> {

    // Consultar cursos de un docente.
    @EntityGraph(attributePaths = {"docente"})
    List<Curso> findByDocenteIdOrderByNombreCursoAsc(Long docenteId);

    // ==========================================
    // CONSULTAS SEGURAS POR INSTITUCIÓN
    // ==========================================

    // Buscar un curso por ID e institución.
    Optional<Curso> findByIdAndInstitucion_Id(
            Long id,
            Long institucionId
    );

    // Listar cursos de una institución.
    @EntityGraph(attributePaths = {"docente"})
    List<Curso> findAllByInstitucion_IdOrderByNombreCursoAsc(
            Long institucionId
    );

    // Consultar cursos de un docente dentro de una institución.
    @EntityGraph(attributePaths = {"docente"})
    List<Curso> findByDocenteIdAndInstitucion_IdOrderByNombreCursoAsc(
            Long docenteId,
            Long institucionId
    );
}
