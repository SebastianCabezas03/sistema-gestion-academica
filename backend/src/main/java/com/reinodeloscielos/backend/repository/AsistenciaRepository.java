
package com.reinodeloscielos.backend.repository;

import com.reinodeloscielos.backend.entity.Asistencia;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AsistenciaRepository
        extends JpaRepository<Asistencia, Long> {

    // ==========================================
    // CONSULTAS EXISTENTES
    // ==========================================

    long countByEstado(Asistencia.Estado estado);

    @EntityGraph(attributePaths = {"alumno", "curso"})
    List<Asistencia> findByAlumnoIdOrderByFechaDesc(Long alumnoId);

    @EntityGraph(attributePaths = {"alumno", "curso"})
    List<Asistencia> findByCursoIdAndFechaOrderByAlumnoApellidosAsc(
            Long cursoId,
            LocalDate fecha
    );

    boolean existsByAlumnoIdAndCursoIdAndFecha(
            Long alumnoId,
            Long cursoId,
            LocalDate fecha
    );

    @EntityGraph(attributePaths = {"alumno", "curso"})
    List<Asistencia> findByAlumnoIdAndCursoIdOrderByFechaDesc(
            Long alumnoId,
            Long cursoId
    );

    @EntityGraph(attributePaths = {"alumno", "curso"})
    List<Asistencia> findAllByOrderByFechaDesc();

    @EntityGraph(attributePaths = {"alumno", "curso"})
    List<Asistencia> findByCursoIdAndFechaBetweenOrderByFechaDesc(
            Long cursoId,
            LocalDate fechaInicio,
            LocalDate fechaFin
    );

    @EntityGraph(attributePaths = {"alumno", "curso"})
    List<Asistencia> findByCursoIdOrderByFechaDesc(Long cursoId);


    // ==========================================
    // CONSULTAS SEGURAS POR INSTITUCIÓN
    // ==========================================

    // Buscar una asistencia por ID e institución del curso.
    @EntityGraph(attributePaths = {"alumno", "curso"})
    Optional<Asistencia> findByIdAndCurso_Institucion_Id(
            Long id,
            Long institucionId
    );

    // Listar asistencias de una institución.
    @EntityGraph(attributePaths = {"alumno", "curso"})
    List<Asistencia> findAllByCurso_Institucion_IdOrderByFechaDesc(
            Long institucionId
    );

    // Consultar asistencias de un alumno de una institución.
    @EntityGraph(attributePaths = {"alumno", "curso"})
    List<Asistencia> findByAlumnoIdAndAlumno_Institucion_IdOrderByFechaDesc(
            Long alumnoId,
            Long institucionId
    );

    // Consultar asistencias de un curso en una fecha e institución.
    @EntityGraph(attributePaths = {"alumno", "curso"})
    List<Asistencia> findByCursoIdAndCurso_Institucion_IdAndFechaOrderByAlumnoApellidosAsc(
            Long cursoId,
            Long institucionId,
            LocalDate fecha
    );

    // Consultar todas las asistencias de un curso de una institución.
    @EntityGraph(attributePaths = {"alumno", "curso"})
    List<Asistencia> findByCursoIdAndCurso_Institucion_IdOrderByFechaDesc(
            Long cursoId,
            Long institucionId
    );

    // Consultar asistencias de un curso por rango de fechas e institución.
    @EntityGraph(attributePaths = {"alumno", "curso"})
    List<Asistencia> findByCursoIdAndCurso_Institucion_IdAndFechaBetweenOrderByFechaDesc(
            Long cursoId,
            Long institucionId,
            LocalDate fechaInicio,
            LocalDate fechaFin
    );
}
