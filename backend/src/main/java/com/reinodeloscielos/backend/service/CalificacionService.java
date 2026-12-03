
package com.reinodeloscielos.backend.service;

import com.reinodeloscielos.backend.dto.CalificacionNotaRequest;
import com.reinodeloscielos.backend.dto.CalificacionRequest;
import com.reinodeloscielos.backend.dto.CalificacionResponse;

import com.reinodeloscielos.backend.entity.Alumno;
import com.reinodeloscielos.backend.entity.Calificacion;
import com.reinodeloscielos.backend.entity.Curso;
import com.reinodeloscielos.backend.entity.Evaluacion;
import com.reinodeloscielos.backend.entity.Matricula;
import com.reinodeloscielos.backend.entity.Usuario;

import com.reinodeloscielos.backend.repository.AlumnoRepository;
import com.reinodeloscielos.backend.repository.CalificacionRepository;
import com.reinodeloscielos.backend.repository.EvaluacionRepository;
import com.reinodeloscielos.backend.repository.MatriculaRepository;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class CalificacionService {

    private final CalificacionRepository calificacionRepository;
    private final EvaluacionRepository evaluacionRepository;
    private final AlumnoRepository alumnoRepository;
    private final MatriculaRepository matriculaRepository;
    private final AuthenticatedUserService authenticatedUserService;

    public CalificacionService(
            CalificacionRepository calificacionRepository,
            EvaluacionRepository evaluacionRepository,
            AlumnoRepository alumnoRepository,
            MatriculaRepository matriculaRepository,
            AuthenticatedUserService authenticatedUserService) {

        this.calificacionRepository = calificacionRepository;
        this.evaluacionRepository = evaluacionRepository;
        this.alumnoRepository = alumnoRepository;
        this.matriculaRepository = matriculaRepository;
        this.authenticatedUserService = authenticatedUserService;
    }

    // Registrar una calificación
    @Transactional
    public CalificacionResponse registrar(
            CalificacionRequest request,
            Authentication authentication) {

        Usuario usuario = obtenerUsuario(authentication);
        Long institucionId = obtenerInstitucionId(usuario);

        Evaluacion evaluacion = obtenerEvaluacion(
                request.evaluacionId(),
                institucionId
        );

        Curso curso = evaluacion.getCurso();

        validarAccesoCurso(curso, usuario);

        Alumno alumno = alumnoRepository
                .findByIdAndInstitucion_Id(
                        request.alumnoId(),
                        institucionId
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Alumno no encontrado"
                ));

        // Verificar que el alumno tenga matrícula activa
        boolean matriculaActiva =
                matriculaRepository.existsByAlumnoIdAndCursoIdAndEstado(
                        alumno.getId(),
                        curso.getId(),
                        Matricula.Estado.ACTIVA
                );

        if (!matriculaActiva) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El alumno no tiene una matrícula activa en este curso"
            );
        }

        // Evitar calificaciones duplicadas dentro de la institución
        if (calificacionRepository
                .existsByAlumnoIdAndEvaluacionIdAndAlumno_Institucion_IdAndEvaluacion_Curso_Institucion_Id(
                        alumno.getId(),
                        evaluacion.getId(),
                        institucionId,
                        institucionId
                )) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El alumno ya tiene una calificación en esta evaluación"
            );
        }

        Calificacion calificacion = new Calificacion();
        calificacion.setAlumno(alumno);
        calificacion.setEvaluacion(evaluacion);
        calificacion.setNota(request.nota());

        return convertirAResponse(calificacionRepository.save(calificacion));
    }

    // Listar las calificaciones de una evaluación
    @Transactional(readOnly = true)
    public List<CalificacionResponse> listarPorEvaluacion(
            Long evaluacionId,
            Authentication authentication) {

        Usuario usuario = obtenerUsuario(authentication);
        Long institucionId = obtenerInstitucionId(usuario);

        Evaluacion evaluacion = obtenerEvaluacion(
                evaluacionId,
                institucionId
        );

        validarAccesoCurso(evaluacion.getCurso(), usuario);

        return calificacionRepository
                .findByEvaluacionIdAndEvaluacion_Curso_Institucion_IdOrderByAlumnoApellidosAsc(
                        evaluacionId,
                        institucionId
                )
                .stream()
                .map(this::convertirAResponse)
                .toList();
    }

    // Actualizar una calificación
    @Transactional
    public CalificacionResponse actualizar(
            Long calificacionId,
            CalificacionNotaRequest request,
            Authentication authentication) {

        Usuario usuario = obtenerUsuario(authentication);
        Long institucionId = obtenerInstitucionId(usuario);

        Calificacion calificacion = calificacionRepository
                .findByIdAndEvaluacion_Curso_Institucion_Id(
                        calificacionId,
                        institucionId
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Calificación no encontrada"
                ));

        validarAccesoCurso(
                calificacion.getEvaluacion().getCurso(),
                usuario
        );

        if (calificacion.getAlumno().getInstitucion() == null
                || !institucionId.equals(
                        calificacion.getAlumno().getInstitucion().getId())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "El alumno no pertenece a tu institución"
            );
        }

        calificacion.setNota(request.nota());

        return convertirAResponse(calificacionRepository.save(calificacion));
    }

    // Eliminar una calificación
    @Transactional
    public void eliminar(
            Long calificacionId,
            Authentication authentication) {

        Usuario usuario = obtenerUsuario(authentication);
        Long institucionId = obtenerInstitucionId(usuario);

        Calificacion calificacion = calificacionRepository
                .findByIdAndEvaluacion_Curso_Institucion_Id(
                        calificacionId,
                        institucionId
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Calificación no encontrada"
                ));

        validarAccesoCurso(
                calificacion.getEvaluacion().getCurso(),
                usuario
        );

        if (calificacion.getAlumno().getInstitucion() == null
                || !institucionId.equals(
                        calificacion.getAlumno().getInstitucion().getId())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "El alumno no pertenece a tu institución"
            );
        }

        calificacionRepository.delete(calificacion);
    }

    // Consultar las calificaciones del alumno autenticado
    @Transactional(readOnly = true)
    public List<CalificacionResponse> listarMisCalificaciones(
            Authentication authentication) {

        Usuario usuario = obtenerUsuario(authentication);

        if (!"ALUMNO".equals(usuario.getRol())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Esta consulta está disponible únicamente para alumnos"
            );
        }

        if (usuario.getAlumno() == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "El usuario no tiene un alumno asociado"
            );
        }

        Long institucionId = obtenerInstitucionId(usuario);

        if (usuario.getAlumno().getInstitucion() == null
                || !institucionId.equals(
                        usuario.getAlumno().getInstitucion().getId())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "El alumno no pertenece a tu institución"
            );
        }

        return calificacionRepository
                .findByAlumnoIdAndAlumno_Institucion_IdOrderByEvaluacionFechaDesc(
                        usuario.getAlumno().getId(),
                        institucionId
                )
                .stream()
                // Comprobar también la institución del curso
                .filter(calificacion ->
                        calificacion.getEvaluacion().getCurso()
                                .getInstitucion() != null
                        && institucionId.equals(
                                calificacion.getEvaluacion().getCurso()
                                        .getInstitucion().getId()
                        )
                )
                .map(this::convertirAResponse)
                .toList();
    }

    // Obtener una evaluación dentro de la institución
    private Evaluacion obtenerEvaluacion(
            Long evaluacionId,
            Long institucionId) {

        return evaluacionRepository
                .findByIdAndCurso_Institucion_Id(
                        evaluacionId,
                        institucionId
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Evaluación no encontrada"
                ));
    }

    // Obtener usuario autenticado
    private Usuario obtenerUsuario(Authentication authentication) {

        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Debes iniciar sesión"
            );
        }

        try {
            return authenticatedUserService.obtenerUsuarioActual();
        } catch (IllegalStateException e) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    e.getMessage()
            );
        }
    }

    // Obtener institución del usuario
    private Long obtenerInstitucionId(Usuario usuario) {

        if (usuario.getInstitucion() == null) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "El usuario no tiene una institución asignada"
            );
        }

        return usuario.getInstitucion().getId();
    }

    // Validar permisos sobre el curso
    private void validarAccesoCurso(Curso curso, Usuario usuario) {

        String rol = usuario.getRol();

        if (!"ADMIN".equals(rol) && !"DOCENTE".equals(rol)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "No tienes permisos para gestionar calificaciones"
            );
        }

        if (curso.getInstitucion() == null
                || !curso.getInstitucion().getId()
                        .equals(usuario.getInstitucion().getId())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "El curso no pertenece a tu institución"
            );
        }

        if ("DOCENTE".equals(rol)) {

            if (usuario.getDocente() == null
                    || curso.getDocente() == null
                    || !usuario.getDocente().getId()
                            .equals(curso.getDocente().getId())) {

                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "No tienes permiso para gestionar este curso"
                );
            }
        }
    }

    // Convertir entidad a DTO
    private CalificacionResponse convertirAResponse(
            Calificacion calificacion) {

        return new CalificacionResponse(
                calificacion.getId(),
                calificacion.getAlumno().getId(),
                calificacion.getAlumno().getNombres() + " "
                        + calificacion.getAlumno().getApellidos(),
                calificacion.getEvaluacion().getId(),
                calificacion.getEvaluacion().getNombre(),
                calificacion.getEvaluacion().getCurso().getNombreCurso(),
                calificacion.getEvaluacion().getFecha(),
                calificacion.getNota()
        );
    }
}
