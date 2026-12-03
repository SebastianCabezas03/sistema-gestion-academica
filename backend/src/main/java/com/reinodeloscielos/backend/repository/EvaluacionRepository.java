
package com.reinodeloscielos.backend.repository;

import com.reinodeloscielos.backend.entity.Evaluacion;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EvaluacionRepository extends JpaRepository<Evaluacion, Long> {

    @EntityGraph(attributePaths = {"curso", "curso.docente"})
    List<Evaluacion> findByCursoIdOrderByFechaDesc(Long cursoId);

    @EntityGraph(attributePaths = {"curso", "curso.docente"})
    List<Evaluacion> findByCursoIdAndCurso_Institucion_IdOrderByFechaDesc(
            Long cursoId,
            Long institucionId
    );

    @EntityGraph(attributePaths = {"curso", "curso.docente"})
    Optional<Evaluacion> findByIdAndCursoId(Long id, Long cursoId);

    @EntityGraph(attributePaths = {"curso", "curso.docente"})
    Optional<Evaluacion> findByIdAndCurso_Institucion_Id(
            Long id,
            Long institucionId
    );

    boolean existsByCursoIdAndNombreIgnoreCase(
            Long cursoId,
            String nombre
    );

    boolean existsByCursoIdAndNombreIgnoreCaseAndIdNot(
            Long cursoId,
            String nombre,
            Long id
    );

    boolean existsByCursoIdAndCurso_Institucion_IdAndNombreIgnoreCase(
            Long cursoId,
            Long institucionId,
            String nombre
    );

    boolean existsByCursoIdAndCurso_Institucion_IdAndNombreIgnoreCaseAndIdNot(
            Long cursoId,
            Long institucionId,
            String nombre,
            Long id
    );
}
