
package com.reinodeloscielos.backend.repository;

import com.reinodeloscielos.backend.entity.Calificacion;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CalificacionRepository
        extends JpaRepository<Calificacion, Long> {

@EntityGraph(attributePaths = {
        "alumno",
        "evaluacion",
        "evaluacion.curso"
})
List<Calificacion> findByEvaluacionIdOrderByAlumnoApellidosAsc(
        Long evaluacionId
);

@EntityGraph(attributePaths = {
        "alumno",
        "evaluacion",
        "evaluacion.curso"
})
List<Calificacion> findByEvaluacionIdAndEvaluacion_Curso_Institucion_IdOrderByAlumnoApellidosAsc(
        Long evaluacionId,
        Long institucionId
);

@EntityGraph(attributePaths = {
        "alumno",
        "evaluacion",
        "evaluacion.curso"
})
List<Calificacion> findByAlumnoIdOrderByEvaluacionFechaDesc(
        Long alumnoId
);

@EntityGraph(attributePaths = {
        "alumno",
        "evaluacion",
        "evaluacion.curso"
})
List<Calificacion> findByAlumnoIdAndAlumno_Institucion_IdOrderByEvaluacionFechaDesc(
        Long alumnoId,
        Long institucionId
);

@EntityGraph(attributePaths = {
        "alumno",
        "evaluacion",
        "evaluacion.curso"
})
Optional<Calificacion> findByIdAndEvaluacion_Curso_Id(
        Long id,
        Long cursoId
);

@EntityGraph(attributePaths = {
        "alumno",
        "evaluacion",
        "evaluacion.curso"
})
Optional<Calificacion> findByIdAndEvaluacion_Curso_Institucion_Id(
        Long id,
        Long institucionId
);

boolean existsByAlumnoIdAndEvaluacionId(
        Long alumnoId,
        Long evaluacionId
);

boolean existsByAlumnoIdAndEvaluacionIdAndAlumno_Institucion_IdAndEvaluacion_Curso_Institucion_Id(
        Long alumnoId,
        Long evaluacionId,
        Long alumnoInstitucionId,
        Long cursoInstitucionId
);

@EntityGraph(attributePaths = {
        "alumno",
        "evaluacion",
        "evaluacion.curso"
})
List<Calificacion> findByAlumnoIdAndEvaluacion_Curso_IdOrderByEvaluacionFechaDesc(
        Long alumnoId,
        Long cursoId
);

boolean existsByEvaluacionId(Long evaluacionId);

    // Obtener todas las calificaciones con sus relaciones
@Override
@EntityGraph(attributePaths = {
        "alumno",
        "evaluacion",
        "evaluacion.curso"
})
List<Calificacion> findAll();


}
