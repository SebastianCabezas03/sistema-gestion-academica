
package com.reinodeloscielos.backend.service;

import com.reinodeloscielos.backend.dto.EvaluacionRequest;
import com.reinodeloscielos.backend.dto.EvaluacionResponse;
import com.reinodeloscielos.backend.entity.Curso;
import com.reinodeloscielos.backend.entity.Evaluacion;
import com.reinodeloscielos.backend.entity.Usuario;
import com.reinodeloscielos.backend.repository.CalificacionRepository;
import com.reinodeloscielos.backend.repository.CursoRepository;
import com.reinodeloscielos.backend.repository.EvaluacionRepository;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class EvaluacionService {

    private final EvaluacionRepository evaluacionRepository;
    private final CalificacionRepository calificacionRepository;
    private final CursoRepository cursoRepository;
    private final AuthenticatedUserService authenticatedUserService;

    public EvaluacionService(
            EvaluacionRepository evaluacionRepository,
            CalificacionRepository calificacionRepository,
            CursoRepository cursoRepository,
            AuthenticatedUserService authenticatedUserService) {

        this.evaluacionRepository = evaluacionRepository;
        this.calificacionRepository = calificacionRepository;
        this.cursoRepository = cursoRepository;
        this.authenticatedUserService = authenticatedUserService;
    }

    // Registrar una evaluación
    @Transactional
    public EvaluacionResponse crear(
            EvaluacionRequest request,
            Authentication authentication) {

        Usuario usuario = obtenerUsuario(authentication);
        Long institucionId = obtenerInstitucionId(usuario);

        Curso curso = obtenerCurso(request.cursoId(), institucionId);

        validarAccesoCurso(curso, usuario);

        if (evaluacionRepository
                .existsByCursoIdAndCurso_Institucion_IdAndNombreIgnoreCase(
                        curso.getId(),
                        institucionId,
                        request.nombre())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ya existe una evaluación con ese nombre en el curso"
            );
        }

        Evaluacion evaluacion = new Evaluacion();
        evaluacion.setNombre(request.nombre());
        evaluacion.setDescripcion(request.descripcion());
        evaluacion.setFecha(request.fecha());
        evaluacion.setCurso(curso);

        return convertirAResponse(evaluacionRepository.save(evaluacion));
    }

    // Listar evaluaciones de un curso
    @Transactional(readOnly = true)
    public List<EvaluacionResponse> listarPorCurso(
            Long cursoId,
            Authentication authentication) {

        Usuario usuario = obtenerUsuario(authentication);
        Long institucionId = obtenerInstitucionId(usuario);

        Curso curso = obtenerCurso(cursoId, institucionId);

        validarAccesoCurso(curso, usuario);

        return evaluacionRepository
                .findByCursoIdAndCurso_Institucion_IdOrderByFechaDesc(
                        cursoId,
                        institucionId
                )
                .stream()
                .map(this::convertirAResponse)
                .toList();
    }

    // Actualizar una evaluación
    @Transactional
    public EvaluacionResponse actualizar(
            Long evaluacionId,
            EvaluacionRequest request,
            Authentication authentication) {

        Usuario usuario = obtenerUsuario(authentication);
        Long institucionId = obtenerInstitucionId(usuario);

        Evaluacion evaluacion = evaluacionRepository
                .findByIdAndCurso_Institucion_Id(
                        evaluacionId,
                        institucionId
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Evaluación no encontrada"
                ));

        validarAccesoCurso(evaluacion.getCurso(), usuario);

        Curso curso = obtenerCurso(request.cursoId(), institucionId);

        validarAccesoCurso(curso, usuario);

        if (evaluacionRepository
                .existsByCursoIdAndCurso_Institucion_IdAndNombreIgnoreCaseAndIdNot(
                        curso.getId(),
                        institucionId,
                        request.nombre(),
                        evaluacionId)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ya existe otra evaluación con ese nombre en el curso"
            );
        }

        evaluacion.setNombre(request.nombre());
        evaluacion.setDescripcion(request.descripcion());
        evaluacion.setFecha(request.fecha());
        evaluacion.setCurso(curso);

        return convertirAResponse(evaluacionRepository.save(evaluacion));
    }

    // Eliminar una evaluación
    @Transactional
    public void eliminar(
            Long evaluacionId,
            Authentication authentication) {

        Usuario usuario = obtenerUsuario(authentication);
        Long institucionId = obtenerInstitucionId(usuario);

        Evaluacion evaluacion = evaluacionRepository
                .findByIdAndCurso_Institucion_Id(
                        evaluacionId,
                        institucionId
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Evaluación no encontrada"
                ));

        validarAccesoCurso(evaluacion.getCurso(), usuario);

        if (calificacionRepository.existsByEvaluacionId(evaluacionId)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No se puede eliminar una evaluación que ya tiene calificaciones"
            );
        }

        evaluacionRepository.delete(evaluacion);
    }

    // Buscar un curso dentro de la institución
    private Curso obtenerCurso(Long cursoId, Long institucionId) {

        return cursoRepository.findByIdAndInstitucion_Id(
                cursoId,
                institucionId
        ).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Curso no encontrado"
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
                    "No tienes permisos para gestionar evaluaciones"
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
    private EvaluacionResponse convertirAResponse(Evaluacion evaluacion) {

        return new EvaluacionResponse(
                evaluacion.getId(),
                evaluacion.getNombre(),
                evaluacion.getDescripcion(),
                evaluacion.getFecha(),
                evaluacion.getCurso().getId(),
                evaluacion.getCurso().getNombreCurso()
        );
    }
}
