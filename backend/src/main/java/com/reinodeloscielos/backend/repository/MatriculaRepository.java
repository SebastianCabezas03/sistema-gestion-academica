
package com.reinodeloscielos.backend.repository;

import com.reinodeloscielos.backend.entity.Matricula;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MatriculaRepository extends JpaRepository<Matricula, Long> {

    // ==========================================
    // CONSULTAS EXISTENTES
    // ==========================================

    long countByEstado(Matricula.Estado estado);

    boolean existsByAlumnoIdAndCursoId(
            Long alumnoId,
            Long cursoId
    );

    boolean existsByAlumnoIdAndCursoIdAndIdNot(
            Long alumnoId,
            Long cursoId,
            Long id
    );

    boolean existsByAlumnoIdAndCursoIdAndEstado(
            Long alumnoId,
            Long cursoId,
            Matricula.Estado estado
    );

    Optional<Matricula> findByAlumnoIdAndCursoId(
            Long alumnoId,
            Long cursoId
    );

    @EntityGraph(attributePaths = {"alumno", "curso"})
    List<Matricula> findAllByOrderByIdDesc();

    @EntityGraph(attributePaths = {"curso", "curso.docente"})
    List<Matricula> findByAlumnoIdAndEstadoOrderByIdDesc(
            Long alumnoId,
            Matricula.Estado estado
    );

    @EntityGraph(attributePaths = {"alumno", "curso"})
    List<Matricula> findByCursoIdAndEstadoOrderByAlumnoApellidosAsc(
            Long cursoId,
            Matricula.Estado estado
    );

    @EntityGraph(attributePaths = {"alumno", "curso"})
    List<Matricula> findByCursoIdOrderByIdDesc(Long cursoId);

    @EntityGraph(attributePaths = {"alumno", "curso"})
    List<Matricula> findByAlumnoIdOrderByIdDesc(Long alumnoId);


    // ==========================================
    // CONSULTAS SEGURAS POR INSTITUCIÓN
    // ==========================================

    // Buscar una matrícula por ID e institución del curso.
    @EntityGraph(attributePaths = {"alumno", "curso"})
    Optional<Matricula> findByIdAndCurso_Institucion_Id(
            Long id,
            Long institucionId
    );

    // Listar matrículas de una institución.
    @EntityGraph(attributePaths = {"alumno", "curso"})
    List<Matricula> findAllByCurso_Institucion_IdOrderByIdDesc(
            Long institucionId
    );

    // Consultar matrículas de un alumno dentro de una institución.
    @EntityGraph(attributePaths = {"alumno", "curso"})
    List<Matricula> findByAlumnoIdAndCurso_Institucion_IdOrderByIdDesc(
            Long alumnoId,
            Long institucionId
    );

    // Consultar matrículas de un curso dentro de una institución.
    @EntityGraph(attributePaths = {"alumno", "curso"})
    List<Matricula> findByCursoIdAndCurso_Institucion_IdOrderByIdDesc(
            Long cursoId,
            Long institucionId
    );

    @EntityGraph(attributePaths = {"alumno", "curso"})
List<Matricula> findByCursoIdAndCurso_Institucion_IdAndEstadoOrderByAlumnoApellidosAsc(
        Long cursoId,
        Long institucionId,
        Matricula.Estado estado
);
}
