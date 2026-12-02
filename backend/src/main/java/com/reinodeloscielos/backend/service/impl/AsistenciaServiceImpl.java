
package com.reinodeloscielos.backend.service.impl;

import com.reinodeloscielos.backend.dto.AsistenciaLoteRequest;
import com.reinodeloscielos.backend.dto.AsistenciaResponse;
import com.reinodeloscielos.backend.entity.*;
import com.reinodeloscielos.backend.repository.*;
import com.reinodeloscielos.backend.service.AsistenciaService;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@Transactional
public class AsistenciaServiceImpl implements AsistenciaService {

    private final AsistenciaRepository asistenciaRepository;
    private final UsuarioRepository usuarioRepository;
    private final AlumnoRepository alumnoRepository;
    private final CursoRepository cursoRepository;
    private final MatriculaRepository matriculaRepository;

    public AsistenciaServiceImpl(
            AsistenciaRepository asistenciaRepository,
            UsuarioRepository usuarioRepository,
            AlumnoRepository alumnoRepository,
            CursoRepository cursoRepository,
            MatriculaRepository matriculaRepository) {

        this.asistenciaRepository = asistenciaRepository;
        this.usuarioRepository = usuarioRepository;
        this.alumnoRepository = alumnoRepository;
        this.cursoRepository = cursoRepository;
        this.matriculaRepository = matriculaRepository;
    }

    // ==========================================
    // AUTENTICACIÓN Y VALIDACIONES GENERALES
    // ==========================================

    private Usuario obtenerUsuario(Authentication authentication) {

        if (authentication == null
                || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Debes iniciar sesión"
            );
        }

        return usuarioRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Usuario no encontrado"
                ));
    }

    private void validarRol(Usuario usuario, String rol) {

        if (!rol.equals(usuario.getRol())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "No tienes permisos para realizar esta operación"
            );
        }
    }

    // Obtener institución del usuario autenticado.
    private Long obtenerInstitucionId(Usuario usuario) {

        if (usuario.getInstitucion() == null) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "El usuario no tiene una institución asignada"
            );
        }

        if ("SUPER_ADMIN".equals(usuario.getRol())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "SUPER_ADMIN no puede utilizar este servicio académico"
            );
        }

        return usuario.getInstitucion().getId();
    }

    // Verificar que un alumno y un curso pertenezcan
    // a la misma institución.
    private void validarMismaInstitucion(
            Alumno alumno,
            Curso curso,
            Long institucionId) {

        if (alumno == null
                || curso == null
                || alumno.getInstitucion() == null
                || curso.getInstitucion() == null
                || !institucionId.equals(alumno.getInstitucion().getId())
                || !institucionId.equals(curso.getInstitucion().getId())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "El alumno y el curso deben pertenecer a tu institución"
            );
        }
    }

    // ==========================================
    // CONVERSIÓN A DTO
    // ==========================================

    private AsistenciaResponse convertir(Asistencia asistencia) {

        Alumno alumno = asistencia.getAlumno();
        Curso curso = asistencia.getCurso();

        return new AsistenciaResponse(
                asistencia.getId(),
                alumno.getId(),
                alumno.getNombres() + " " + alumno.getApellidos(),
                curso.getId(),
                curso.getNombreCurso(),
                asistencia.getFecha(),
                asistencia.getEstado().name()
        );
    }

    // ==========================================
    // ASISTENCIAS DEL ALUMNO AUTENTICADO
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public List<AsistenciaResponse> miAsistencia(
            Authentication authentication) {

        Usuario usuario = obtenerUsuario(authentication);
        validarRol(usuario, "ALUMNO");

        Long institucionId = obtenerInstitucionId(usuario);

        if (usuario.getAlumno() == null) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "El usuario no tiene un alumno asociado"
            );
        }

        Alumno alumno = usuario.getAlumno();

        if (alumno.getInstitucion() == null
                || !institucionId.equals(alumno.getInstitucion().getId())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "El alumno no pertenece a la institución del usuario"
            );
        }

        return asistenciaRepository
                .findByAlumnoIdAndAlumno_Institucion_IdOrderByFechaDesc(
                        alumno.getId(),
                        institucionId
                )
                .stream()
                .filter(asistencia ->
                        asistencia.getCurso().getInstitucion() != null
                        && institucionId.equals(
                                asistencia.getCurso()
                                        .getInstitucion().getId()
                        )
                )
                .map(this::convertir)
                .toList();
    }

    // ==========================================
    // ASISTENCIAS DE UN ALUMNO (ADMIN)
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public List<AsistenciaResponse> asistenciaAlumno(
            Long alumnoId,
            Authentication authentication) {

        Usuario usuario = obtenerUsuario(authentication);
        validarRol(usuario, "ADMIN");

        Long institucionId = obtenerInstitucionId(usuario);

        if (alumnoId == null || alumnoId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El ID del alumno no es válido"
            );
        }

        alumnoRepository.findByIdAndInstitucion_Id(
                alumnoId,
                institucionId
        ).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Alumno no encontrado"
        ));

        return asistenciaRepository
                .findByAlumnoIdAndAlumno_Institucion_IdOrderByFechaDesc(
                        alumnoId,
                        institucionId
                )
                .stream()
                .filter(asistencia ->
                        asistencia.getCurso().getInstitucion() != null
                        && institucionId.equals(
                                asistencia.getCurso()
                                        .getInstitucion().getId()
                        )
                )
                .map(this::convertir)
                .toList();
    }

    // ==========================================
    // TODAS LAS ASISTENCIAS DE LA INSTITUCIÓN
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public List<AsistenciaResponse> todasLasAsistencias(
            Authentication authentication) {

        Usuario usuario = obtenerUsuario(authentication);
        validarRol(usuario, "ADMIN");

        Long institucionId = obtenerInstitucionId(usuario);

        return asistenciaRepository
                .findAllByCurso_Institucion_IdOrderByFechaDesc(institucionId)
                .stream()
                .filter(asistencia ->
                        asistencia.getAlumno().getInstitucion() != null
                        && institucionId.equals(
                                asistencia.getAlumno()
                                        .getInstitucion().getId()
                        )
                )
                .map(this::convertir)
                .toList();
    }

    // ==========================================
    // ASISTENCIAS DE UN CURSO
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public List<AsistenciaResponse> asistenciaCurso(
            Long cursoId,
            LocalDate fecha,
            Authentication authentication) {

        Usuario usuario = obtenerUsuario(authentication);

        if (!"ADMIN".equals(usuario.getRol())
                && !"DOCENTE".equals(usuario.getRol())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "No tienes permisos para consultar estas asistencias"
            );
        }

        Long institucionId = obtenerInstitucionId(usuario);

        if (cursoId == null || cursoId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El ID del curso no es válido"
            );
        }

        validarFechaAsistencia(fecha);

        Curso curso = cursoRepository
                .findByIdAndInstitucion_Id(cursoId, institucionId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Curso no encontrado"
                ));

        if ("DOCENTE".equals(usuario.getRol())) {
            validarCursoDocente(curso, usuario, institucionId);
        }

        return asistenciaRepository
                .findByCursoIdAndCurso_Institucion_IdAndFechaOrderByAlumnoApellidosAsc(
                        cursoId,
                        institucionId,
                        fecha
                )
                .stream()
                .filter(asistencia ->
                        asistencia.getAlumno().getInstitucion() != null
                        && institucionId.equals(
                                asistencia.getAlumno()
                                        .getInstitucion().getId()
                        )
                )
                .map(this::convertir)
                .toList();
    }

    // ==========================================
    // REGISTRO INDIVIDUAL
    // ==========================================

    @Override
    @Transactional
    public AsistenciaResponse registrar(
            Long alumnoId,
            Long cursoId,
            LocalDate fecha,
            Asistencia.Estado estado,
            Authentication authentication) {

        Usuario usuario = obtenerUsuario(authentication);
        validarRol(usuario, "DOCENTE");

        Long institucionId = obtenerInstitucionId(usuario);

        if (usuario.getDocente() == null) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "El usuario no tiene un docente asociado"
            );
        }

        if (alumnoId == null || alumnoId <= 0
                || cursoId == null || cursoId <= 0
                || estado == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Los datos de asistencia son obligatorios y deben ser válidos"
            );
        }

        validarFechaAsistencia(fecha);

        Curso curso = cursoRepository
                .findByIdAndInstitucion_Id(cursoId, institucionId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Curso no encontrado"
                ));

        validarCursoDocente(curso, usuario, institucionId);

        Alumno alumno = alumnoRepository
                .findByIdAndInstitucion_Id(alumnoId, institucionId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Alumno no encontrado"
                ));

        validarMismaInstitucion(alumno, curso, institucionId);

        validarMatriculaActiva(alumnoId, cursoId);

        if (asistenciaRepository.existsByAlumnoIdAndCursoIdAndFecha(
                alumnoId, cursoId, fecha)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ya existe una asistencia para este alumno, curso y fecha"
            );
        }

        Asistencia asistencia = new Asistencia();
        asistencia.setAlumno(alumno);
        asistencia.setCurso(curso);
        asistencia.setFecha(fecha);
        asistencia.setEstado(estado);

        return convertir(asistenciaRepository.save(asistencia));
    }

    // ==========================================
    // REGISTRO MASIVO
    // ==========================================

    @Override
    @Transactional
    public List<AsistenciaResponse> registrarLote(
            AsistenciaLoteRequest request,
            Authentication authentication) {

        Usuario usuario = obtenerUsuario(authentication);
        validarRol(usuario, "DOCENTE");

        Long institucionId = obtenerInstitucionId(usuario);

        if (usuario.getDocente() == null) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "El usuario no tiene un docente asociado"
            );
        }

        if (request == null
                || request.cursoId() == null
                || request.cursoId() <= 0
                || request.asistencias() == null
                || request.asistencias().isEmpty()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Debes indicar un curso y al menos un alumno"
            );
        }

        validarFechaAsistencia(request.fecha());

        Curso curso = cursoRepository
                .findByIdAndInstitucion_Id(
                        request.cursoId(),
                        institucionId
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Curso no encontrado"
                ));

        validarCursoDocente(curso, usuario, institucionId);

        Set<Long> alumnosProcesados = new HashSet<>();
        List<Asistencia> nuevasAsistencias = new ArrayList<>();

        for (AsistenciaLoteRequest.Detalle detalle : request.asistencias()) {

            if (detalle == null
                    || detalle.alumnoId() == null
                    || detalle.alumnoId() <= 0
                    || detalle.estado() == null) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Cada alumno debe tener un ID válido y un estado de asistencia"
                );
            }

            Long alumnoId = detalle.alumnoId();

            if (!alumnosProcesados.add(alumnoId)) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "La lista contiene alumnos duplicados"
                );
            }

            Alumno alumno = alumnoRepository
                    .findByIdAndInstitucion_Id(alumnoId, institucionId)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "No se encontró el alumno con ID " + alumnoId
                    ));

            validarMismaInstitucion(alumno, curso, institucionId);

            validarMatriculaActiva(alumnoId, request.cursoId());

            if (asistenciaRepository.existsByAlumnoIdAndCursoIdAndFecha(
                    alumnoId,
                    request.cursoId(),
                    request.fecha())) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Ya existe una asistencia para el alumno con ID "
                                + alumnoId + " en esa fecha"
                );
            }

            Asistencia asistencia = new Asistencia();
            asistencia.setAlumno(alumno);
            asistencia.setCurso(curso);
            asistencia.setFecha(request.fecha());
            asistencia.setEstado(detalle.estado());

            nuevasAsistencias.add(asistencia);
        }

        return asistenciaRepository.saveAll(nuevasAsistencias)
                .stream()
                .map(this::convertir)
                .toList();
    }

    // ==========================================
    // VALIDACIONES DE DOCENTE Y MATRÍCULA
    // ==========================================

    private void validarCursoDocente(
            Curso curso,
            Usuario usuario,
            Long institucionId) {

        if (usuario.getDocente() == null
                || usuario.getDocente().getInstitucion() == null
                || !institucionId.equals(
                        usuario.getDocente().getInstitucion().getId())
                || curso.getInstitucion() == null
                || !institucionId.equals(
                        curso.getInstitucion().getId())
                || curso.getDocente() == null
                || !curso.getDocente().getId()
                        .equals(usuario.getDocente().getId())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "No tienes asignado este curso o no pertenece a tu institución"
            );
        }
    }

    private void validarMatriculaActiva(
            Long alumnoId,
            Long cursoId) {

        boolean matriculaActiva =
                matriculaRepository.existsByAlumnoIdAndCursoIdAndEstado(
                        alumnoId,
                        cursoId,
                        Matricula.Estado.ACTIVA
                );

        if (!matriculaActiva) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El alumno no tiene una matrícula activa en este curso"
            );
        }
    }

    // ==========================================
    // VALIDACIÓN DE FECHAS
    // ==========================================

    private void validarFechaAsistencia(LocalDate fecha) {

        if (fecha == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La fecha de asistencia es obligatoria"
            );
        }

        if (fecha.isAfter(LocalDate.now())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "No se pueden registrar asistencias con fechas futuras"
            );
        }
    }
}
