
package com.reinodeloscielos.backend.service.impl;

import com.reinodeloscielos.backend.dto.CursoRequestDto;
import com.reinodeloscielos.backend.dto.CursoResponseDto;
import com.reinodeloscielos.backend.entity.Curso;
import com.reinodeloscielos.backend.entity.Docente;
import com.reinodeloscielos.backend.entity.Institucion;
import com.reinodeloscielos.backend.repository.CursoRepository;
import com.reinodeloscielos.backend.repository.DocenteRepository;
import com.reinodeloscielos.backend.service.AuthenticatedUserService;
import com.reinodeloscielos.backend.service.CursoService;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class CursoServiceImpl implements CursoService {

    private final CursoRepository cursoRepository;
    private final DocenteRepository docenteRepository;
    private final AuthenticatedUserService authenticatedUserService;

    public CursoServiceImpl(
            CursoRepository cursoRepository,
            DocenteRepository docenteRepository,
            AuthenticatedUserService authenticatedUserService) {

        this.cursoRepository = cursoRepository;
        this.docenteRepository = docenteRepository;
        this.authenticatedUserService = authenticatedUserService;
    }

    private Long obtenerInstitucionId() {
        return authenticatedUserService.obtenerInstitucionId();
    }

    @Override
    @Transactional
    public CursoResponseDto guardarCurso(CursoRequestDto curso) {

        Long institucionId = obtenerInstitucionId();

        validarNombre(curso.getNombre());

        Docente docente = buscarDocente(
                curso.getIdDocente(),
                institucionId
        );

        Curso nuevoCurso = new Curso();

        nuevoCurso.setNombreCurso(curso.getNombre().trim());
        nuevoCurso.setDocente(docente);

        Institucion institucion = new Institucion();
        institucion.setId(institucionId);
        nuevoCurso.setInstitucion(institucion);

        Curso cursoGuardado = cursoRepository.save(nuevoCurso);

        return toDto(cursoGuardado);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CursoResponseDto> listarCursos() {

        Long institucionId = obtenerInstitucionId();

        return cursoRepository
                .findAllByInstitucion_IdOrderByNombreCursoAsc(institucionId)
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Override
    @Transactional
    public void eliminarCurso(Long id) {

        Long institucionId = obtenerInstitucionId();

        Curso curso = buscarCurso(id, institucionId);

        try {

            cursoRepository.delete(curso);
            cursoRepository.flush();

        } catch (DataIntegrityViolationException e) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No se puede eliminar el curso porque tiene matrículas, evaluaciones o asistencias relacionadas"
            );
        }
    }

    @Override
    @Transactional
    public CursoResponseDto actualizarCurso(
            Long id,
            CursoRequestDto curso) {

        Long institucionId = obtenerInstitucionId();

        Curso cursoActualizado = buscarCurso(id, institucionId);

        validarNombre(curso.getNombre());

        Docente docente = buscarDocente(
                curso.getIdDocente(),
                institucionId
        );

        cursoActualizado.setNombreCurso(curso.getNombre().trim());
        cursoActualizado.setDocente(docente);

        Curso actualizado = cursoRepository.save(cursoActualizado);

        return toDto(actualizado);
    }

    private Curso buscarCurso(Long id, Long institucionId) {

        return cursoRepository.findByIdAndInstitucion_Id(
                id,
                institucionId
        ).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Curso no encontrado"
        ));
    }

    private Docente buscarDocente(Long idDocente, Long institucionId) {

        if (idDocente == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Debe asignarse un docente al curso"
            );
        }

        return docenteRepository.findByIdAndInstitucion_Id(
                idDocente,
                institucionId
        ).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Docente no encontrado en su institución"
        ));
    }

    private void validarNombre(String nombre) {

        if (nombre == null || nombre.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El nombre del curso es obligatorio"
            );
        }

        if (nombre.trim().length() > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El nombre del curso no puede superar los 100 caracteres"
            );
        }
    }

    private CursoResponseDto toDto(Curso curso) {

        CursoResponseDto dto = new CursoResponseDto();

        dto.setId(curso.getId());
        dto.setNombre(curso.getNombreCurso());

        if (curso.getDocente() != null) {
            dto.setIdDocente(curso.getDocente().getId());
        } else {
            dto.setIdDocente(null);
        }

        return dto;
    }
}
