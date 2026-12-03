
package com.reinodeloscielos.backend.service;

import com.reinodeloscielos.backend.dto.ReporteCursoAsistenciaResponse;
import com.reinodeloscielos.backend.dto.ReporteCursoPeriodoResponse;
import com.reinodeloscielos.backend.dto.ResumenAsistenciaResponse;

import com.reinodeloscielos.backend.entity.Asistencia;
import com.reinodeloscielos.backend.entity.Curso;
import com.reinodeloscielos.backend.entity.Matricula;
import com.reinodeloscielos.backend.entity.Usuario;

import com.reinodeloscielos.backend.repository.AsistenciaRepository;
import com.reinodeloscielos.backend.repository.CursoRepository;
import com.reinodeloscielos.backend.repository.MatriculaRepository;
import com.reinodeloscielos.backend.repository.UsuarioRepository;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class ReporteCursoAsistenciaService {

private final AsistenciaRepository asistenciaRepository;
private final CursoRepository cursoRepository;
private final MatriculaRepository matriculaRepository;
private final UsuarioRepository usuarioRepository;
private final AuthenticatedUserService authenticatedUserService;

public ReporteCursoAsistenciaService(
        AsistenciaRepository asistenciaRepository,
        CursoRepository cursoRepository,
        MatriculaRepository matriculaRepository,
        UsuarioRepository usuarioRepository,
        AuthenticatedUserService authenticatedUserService) {

        this.asistenciaRepository = asistenciaRepository;
        this.cursoRepository = cursoRepository;
        this.matriculaRepository = matriculaRepository;
        this.usuarioRepository = usuarioRepository;
        this.authenticatedUserService = authenticatedUserService;
}

@Transactional(readOnly = true)
public ReporteCursoAsistenciaResponse obtenerReporte(
        Long cursoId,
        Authentication authentication) {

        Usuario usuario = validarUsuario(authentication);
        Long institucionId = obtenerInstitucionId();

        Curso curso = obtenerCursoAutorizado(
                cursoId,
                usuario,
                institucionId
        );

        List<Matricula> matriculas =
                matriculaRepository
                        .findByCursoIdAndCurso_Institucion_IdAndEstadoOrderByAlumnoApellidosAsc(
                                cursoId,
                                institucionId,
                                Matricula.Estado.ACTIVA
                        );

        List<Asistencia> registrosCurso =
                asistenciaRepository
                        .findByCursoIdAndCurso_Institucion_IdOrderByFechaDesc(
                                cursoId,
                                institucionId
                        );

        Map<Long, List<Asistencia>> asistenciasPorAlumno =
                registrosCurso.stream()
                        .collect(Collectors.groupingBy(
                                asistencia -> asistencia.getAlumno().getId()
                        ));

        List<ResumenAsistenciaResponse> reportes = matriculas.stream()
                .map(matricula -> generarResumen(
                        matricula,
                        curso,
                        asistenciasPorAlumno.getOrDefault(
                                matricula.getAlumno().getId(),
                                List.of()
                        )
                ))
                .toList();

        return new ReporteCursoAsistenciaResponse(
                curso.getId(),
                curso.getNombreCurso(),
                reportes.size(),
                reportes
        );
}
@Transactional(readOnly = true)
public ReporteCursoPeriodoResponse obtenerReportePorPeriodo(
        Long cursoId,
        LocalDate fechaInicio,
        LocalDate fechaFin,
        Authentication authentication) {

        Usuario usuario = validarUsuario(authentication);
        validarPeriodo(cursoId, fechaInicio, fechaFin);

        Long institucionId = obtenerInstitucionId();

        Curso curso = obtenerCursoAutorizado(
                cursoId,
                usuario,
                institucionId
        );

        List<Matricula> matriculas =
                matriculaRepository
                        .findByCursoIdAndCurso_Institucion_IdAndEstadoOrderByAlumnoApellidosAsc(
                                cursoId,
                                institucionId,
                                Matricula.Estado.ACTIVA
                        );

        List<Asistencia> registrosPeriodo =
                asistenciaRepository
                        .findByCursoIdAndCurso_Institucion_IdAndFechaBetweenOrderByFechaDesc(
                                cursoId,
                                institucionId,
                                fechaInicio,
                                fechaFin
                        );

        Map<Long, List<Asistencia>> asistenciasPorAlumno =
                registrosPeriodo.stream()
                        .collect(Collectors.groupingBy(
                                asistencia -> asistencia.getAlumno().getId()
                        ));

        List<ResumenAsistenciaResponse> reportes = matriculas.stream()
                .map(matricula -> generarResumen(
                        matricula,
                        curso,
                        asistenciasPorAlumno.getOrDefault(
                                matricula.getAlumno().getId(),
                                List.of()
                        )
                ))
                .toList();

        return new ReporteCursoPeriodoResponse(
                curso.getId(),
                curso.getNombreCurso(),
                fechaInicio,
                fechaFin,
                reportes.size(),
                reportes
        );
}

private Usuario validarUsuario(Authentication authentication) {

        if (authentication == null || !authentication.isAuthenticated()) {
        throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Debes iniciar sesión"
        );
        }

        Usuario usuario = usuarioRepository
                .findByUsername(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Usuario no encontrado"
                ));

        String rol = usuario.getRol() == null
                ? ""
                : usuario.getRol().trim().toUpperCase(Locale.ROOT);

        if (!"ADMIN".equals(rol) && !"DOCENTE".equals(rol)) {
        throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "No tienes permisos para consultar este reporte"
        );
        }

        return usuario;
}

private Long obtenerInstitucionId() {

        try {
        return authenticatedUserService.obtenerInstitucionId();
        } catch (IllegalStateException e) {
        throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                e.getMessage()
        );
        }
}

private void validarPeriodo(
        Long cursoId,
        LocalDate fechaInicio,
        LocalDate fechaFin) {

        if (cursoId == null || cursoId <= 0) {
        throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "El ID del curso no es válido"
        );
        }

        if (fechaInicio == null || fechaFin == null) {
        throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Debes indicar ambas fechas"
        );
        }

        if (fechaInicio.isAfter(fechaFin)) {
        throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "La fecha de inicio no puede ser posterior a la fecha final"
        );
        }
}

private Curso obtenerCursoAutorizado(
        Long cursoId,
        Usuario usuario,
        Long institucionId) {

        if (cursoId == null || cursoId <= 0) {
        throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "El ID del curso no es válido"
        );
        }

        Curso curso = cursoRepository
                .findByIdAndInstitucion_Id(cursoId, institucionId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Curso no encontrado"
                ));

        String rol = usuario.getRol() == null
                ? ""
                : usuario.getRol().trim().toUpperCase(Locale.ROOT);

        if ("DOCENTE".equals(rol)) {

        if (usuario.getDocente() == null
                || curso.getDocente() == null
                || !Objects.equals(
                        curso.getDocente().getId(),
                        usuario.getDocente().getId()
                )) {

                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "No tienes asignado este curso"
                );
        }
        }

        return curso;
}

private ResumenAsistenciaResponse generarResumen(
        Matricula matricula,
        Curso curso,
        List<Asistencia> registros) {

        var alumno = matricula.getAlumno();

        long total = registros.size();

        long asistencias = registros.stream()
                .filter(a -> a.getEstado() == Asistencia.Estado.ASISTIO)
                .count();

        long faltas = registros.stream()
                .filter(a -> a.getEstado() == Asistencia.Estado.FALTA)
                .count();

        long tardanzas = registros.stream()
                .filter(a -> a.getEstado() == Asistencia.Estado.TARDANZA)
                .count();

        double porcentaje = total == 0
                ? 0.0
                : Math.round(
                        ((asistencias + tardanzas) * 100.0 / total) * 100.0
                ) / 100.0;

        return new ResumenAsistenciaResponse(
                alumno.getId(),
                alumno.getNombres() + " " + alumno.getApellidos(),
                curso.getId(),
                curso.getNombreCurso(),
                total,
                asistencias,
                faltas,
                tardanzas,
                porcentaje
        );
}
}
