
package com.reinodeloscielos.backend.service;

import com.reinodeloscielos.backend.dto.ResumenAsistenciaResponse;
import com.reinodeloscielos.backend.entity.Asistencia;
import com.reinodeloscielos.backend.entity.Alumno;
import com.reinodeloscielos.backend.entity.Curso;
import com.reinodeloscielos.backend.entity.Usuario;
import com.reinodeloscielos.backend.repository.AsistenciaRepository;
import com.reinodeloscielos.backend.repository.AlumnoRepository;
import com.reinodeloscielos.backend.repository.CursoRepository;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

@Service
public class ReporteAsistenciaService {

private final AsistenciaRepository asistenciaRepository;
private final AlumnoRepository alumnoRepository;
private final CursoRepository cursoRepository;
private final AuthenticatedUserService authenticatedUserService;

public ReporteAsistenciaService(
        AsistenciaRepository asistenciaRepository,
        AlumnoRepository alumnoRepository,
        CursoRepository cursoRepository,
        AuthenticatedUserService authenticatedUserService) {

        this.asistenciaRepository = asistenciaRepository;
        this.alumnoRepository = alumnoRepository;
        this.cursoRepository = cursoRepository;
        this.authenticatedUserService = authenticatedUserService;
}

@Transactional(readOnly = true)
public ResumenAsistenciaResponse obtenerResumen(
        Long alumnoId,
        Long cursoId,
        Authentication authentication) {

        if (authentication == null || !authentication.isAuthenticated()) {
        throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Debes iniciar sesión"
        );
        }

        if (alumnoId == null || alumnoId <= 0
                || cursoId == null || cursoId <= 0) {

        throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Los identificadores del alumno y del curso deben ser válidos"
        );
        }

        Usuario usuario = authenticatedUserService.obtenerUsuarioActual();

        String rol = usuario.getRol() == null
                ? ""
                : usuario.getRol().trim().toUpperCase(Locale.ROOT);

        if (!"ADMIN".equals(rol) && !"DOCENTE".equals(rol)) {
        throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "No tienes permisos para consultar este reporte"
        );
        }

        Long institucionId;

        try {
        institucionId = authenticatedUserService.obtenerInstitucionId();
        } catch (IllegalStateException e) {
        throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                e.getMessage()
        );
        }

        // Buscar al alumno dentro de la institución autenticada.
        Alumno alumno = alumnoRepository
                .findByIdAndInstitucion_Id(alumnoId, institucionId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Alumno no encontrado"
                ));

        // Buscar el curso dentro de la institución autenticada.
        Curso curso = cursoRepository
                .findByIdAndInstitucion_Id(cursoId, institucionId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Curso no encontrado"
                ));

        // Comprobar que alumno y curso pertenezcan a la misma institución.
        if (alumno.getInstitucion() == null
                || curso.getInstitucion() == null
                || !Objects.equals(
                        alumno.getInstitucion().getId(),
                        curso.getInstitucion().getId()
                )) {

        throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "El alumno y el curso no pertenecen a la misma institución"
        );
        }

        // Comprobar que el docente tenga asignado el curso.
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

        // Obtener las asistencias del alumno en el curso validado.
        List<Asistencia> registros = asistenciaRepository
                .findByAlumnoIdAndCursoIdOrderByFechaDesc(
                        alumnoId,
                        cursoId
                );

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

        // Las tardanzas también cuentan como asistencia.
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
