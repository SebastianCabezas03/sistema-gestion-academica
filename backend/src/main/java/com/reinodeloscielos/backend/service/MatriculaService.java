
package com.reinodeloscielos.backend.service;

import com.reinodeloscielos.backend.dto.MatriculaRequestDto;
import com.reinodeloscielos.backend.dto.MatriculaResponseDto;
import com.reinodeloscielos.backend.dto.MatriculaUpdateDto;

import com.reinodeloscielos.backend.entity.Alumno;
import com.reinodeloscielos.backend.entity.Curso;
import com.reinodeloscielos.backend.entity.Matricula;

import com.reinodeloscielos.backend.repository.AlumnoRepository;
import com.reinodeloscielos.backend.repository.CursoRepository;
import com.reinodeloscielos.backend.repository.MatriculaRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
@Transactional
public class MatriculaService {

    private final MatriculaRepository matriculas;
    private final AlumnoRepository alumnos;
    private final CursoRepository cursos;
    private final AuthenticatedUserService authenticatedUserService;

    public MatriculaService(
            MatriculaRepository matriculas,
            AlumnoRepository alumnos,
            CursoRepository cursos,
            AuthenticatedUserService authenticatedUserService) {

        this.matriculas = matriculas;
        this.alumnos = alumnos;
        this.cursos = cursos;
        this.authenticatedUserService = authenticatedUserService;
    }

    // Obtener la institución del usuario autenticado.
    private Long institucionActual() {
        try {
            return authenticatedUserService.obtenerInstitucionId();
        } catch (IllegalStateException e) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    e.getMessage()
            );
        }
    }

    // Listar únicamente matrículas de la institución actual.
    @Transactional(readOnly = true)
    public List<MatriculaResponseDto> listar() {

        Long institucionId = institucionActual();

        return matriculas
                .findAllByCurso_Institucion_IdOrderByIdDesc(institucionId)
                .stream()
                .map(this::toDto)
                .toList();
    }

    // Registrar uno o varios cursos para un alumno.
    public List<MatriculaResponseDto> registrar(MatriculaRequestDto dto) {

        if (dto == null
                || dto.alumnoId() == null
                || dto.alumnoId() <= 0
                || dto.cursosIds() == null
                || dto.cursosIds().isEmpty()
                || dto.fecha() == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Los datos de matrícula son obligatorios"
            );
        }

        Long institucionId = institucionActual();

        Alumno alumno = alumno(dto.alumnoId(), institucionId);

        // Evitar cursos repetidos en la solicitud.
        Set<Long> ids = new LinkedHashSet<>(dto.cursosIds());

        if (ids.contains(null) || ids.stream().anyMatch(id -> id <= 0)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Los IDs de los cursos deben ser válidos"
            );
        }

        if (ids.size() != dto.cursosIds().size()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La lista contiene cursos repetidos"
            );
        }

        // Buscar cursos únicamente dentro de la institución.
        List<Curso> seleccionados = ids.stream()
                .map(id -> curso(id, institucionId))
                .toList();

        // Verificar que alumno y cursos pertenezcan a la misma institución.
        seleccionados.forEach(curso ->
                validarMismaInstitucion(alumno, curso)
        );

        // Preparar las matrículas.
        List<Matricula> nuevas = seleccionados.stream()
                .map(curso -> {

                    Matricula existente = matriculas
                            .findByAlumnoIdAndCursoId(
                                    alumno.getId(),
                                    curso.getId()
                            )
                            .orElse(null);

                    if (existente != null) {

                        // Comprobar también la institución del alumno
                        // en una matrícula que ya existía.
                        validarMismaInstitucion(
                                existente.getAlumno(),
                                existente.getCurso()
                        );

                        if (existente.getEstado() == Matricula.Estado.ACTIVA) {
                            throw duplicada();
                        }

                        // Reactivar matrícula cancelada.
                        existente.setEstado(Matricula.Estado.ACTIVA);
                        existente.setFecha(dto.fecha());

                        return existente;
                    }

                    Matricula matricula = new Matricula();
                    matricula.setAlumno(alumno);
                    matricula.setCurso(curso);
                    matricula.setFecha(dto.fecha());
                    matricula.setEstado(Matricula.Estado.ACTIVA);

                    return matricula;
                })
                .toList();

        return matriculas.saveAllAndFlush(nuevas)
                .stream()
                .map(this::toDto)
                .toList();
    }

    // Actualizar una matrícula existente.
    public MatriculaResponseDto actualizar(
            Long id,
            MatriculaUpdateDto dto) {

        if (id == null || id <= 0 || dto == null
                || dto.alumnoId() == null
                || dto.alumnoId() <= 0
                || dto.cursoId() == null
                || dto.cursoId() <= 0
                || dto.fecha() == null
                || dto.estado() == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Los datos de actualización no son válidos"
            );
        }

        Long institucionId = institucionActual();

        Matricula matricula = buscar(id, institucionId);

        Alumno alumno = alumno(dto.alumnoId(), institucionId);
        Curso curso = curso(dto.cursoId(), institucionId);

        validarMismaInstitucion(alumno, curso);

        // Evitar duplicados excluyendo la matrícula actual.
        if (matriculas.existsByAlumnoIdAndCursoIdAndIdNot(
                alumno.getId(),
                curso.getId(),
                id)) {

            throw duplicada();
        }

        matricula.setAlumno(alumno);
        matricula.setCurso(curso);
        matricula.setFecha(dto.fecha());
        matricula.setEstado(dto.estado());

        return toDto(matriculas.saveAndFlush(matricula));
    }

    // Cancelar una matrícula de la institución actual.
    public MatriculaResponseDto cancelar(Long id) {

        Long institucionId = institucionActual();

        Matricula matricula = buscar(id, institucionId);

        matricula.setEstado(Matricula.Estado.CANCELADA);

        return toDto(matriculas.saveAndFlush(matricula));
    }

    // Buscar una matrícula por ID e institución.
    private Matricula buscar(Long id, Long institucionId) {

        if (id == null || id <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El ID de matrícula no es válido"
            );
        }

        Matricula matricula = matriculas
                .findByIdAndCurso_Institucion_Id(id, institucionId)
                .orElseThrow(() -> noEncontrado("Matrícula"));

        validarMismaInstitucion(
                matricula.getAlumno(),
                matricula.getCurso()
        );

        return matricula;
    }

    // Buscar un alumno dentro de la institución actual.
    private Alumno alumno(Long id, Long institucionId) {

        return alumnos.findByIdAndInstitucion_Id(id, institucionId)
                .orElseThrow(() -> noEncontrado("Alumno"));
    }

    // Buscar un curso dentro de la institución actual.
    private Curso curso(Long id, Long institucionId) {

        return cursos.findByIdAndInstitucion_Id(id, institucionId)
                .orElseThrow(() -> noEncontrado("Curso"));
    }

    // Comprobar que alumno y curso pertenezcan a la misma institución.
    private void validarMismaInstitucion(Alumno alumno, Curso curso) {

        if (alumno == null
                || curso == null
                || alumno.getInstitucion() == null
                || curso.getInstitucion() == null
                || !alumno.getInstitucion().getId()
                        .equals(curso.getInstitucion().getId())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El alumno y el curso deben pertenecer a la misma institución"
            );
        }
    }

    // Excepción cuando un recurso no existe.
    private ResponseStatusException noEncontrado(String recurso) {

        return new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                recurso + " no encontrado/a"
        );
    }

    // Excepción cuando existe una matrícula duplicada.
    private ResponseStatusException duplicada() {

        return new ResponseStatusException(
                HttpStatus.CONFLICT,
                "El alumno ya tiene una matrícula activa en este curso."
        );
    }

    // Convertir una entidad Matricula en su DTO de respuesta.
    private MatriculaResponseDto toDto(Matricula matricula) {

        return new MatriculaResponseDto(
                matricula.getId(),
                matricula.getAlumno().getId(),
                matricula.getAlumno().getNombres() + " "
                        + matricula.getAlumno().getApellidos(),
                matricula.getCurso().getId(),
                matricula.getCurso().getNombreCurso(),
                matricula.getFecha(),
                matricula.getEstado()
        );
    }
}
