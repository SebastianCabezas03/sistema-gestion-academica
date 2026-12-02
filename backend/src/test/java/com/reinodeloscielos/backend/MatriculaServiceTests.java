
package com.reinodeloscielos.backend;

import com.reinodeloscielos.backend.dto.*;
import com.reinodeloscielos.backend.entity.*;
import com.reinodeloscielos.backend.repository.*;
import com.reinodeloscielos.backend.service.AuthenticatedUserService;
import com.reinodeloscielos.backend.service.MatriculaService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class MatriculaServiceTests {

    private final MatriculaRepository matriculas =
            mock(MatriculaRepository.class);

    private final AlumnoRepository alumnos =
            mock(AlumnoRepository.class);

    private final CursoRepository cursos =
            mock(CursoRepository.class);

    private final AuthenticatedUserService authenticatedUserService =
            mock(AuthenticatedUserService.class);

    private final MatriculaService service =
            new MatriculaService(
                    matriculas,
                    alumnos,
                    cursos,
                    authenticatedUserService
            );

    private Alumno alumno;
    private Curso curso;
    private Institucion institucion;

    @BeforeEach
    void preparar() {

        institucion = new Institucion();
        institucion.setId(1L);
        institucion.setNombre("San Vicente de Paul");

        alumno = new Alumno();
        alumno.setId(1L);
        alumno.setNombres("Ana");
        alumno.setApellidos("Pérez");
        alumno.setInstitucion(institucion);

        curso = new Curso();
        curso.setId(2L);
        curso.setNombreCurso("Matemática");
        curso.setInstitucion(institucion);

        when(authenticatedUserService.obtenerInstitucionId())
                .thenReturn(1L);

        when(alumnos.findByIdAndInstitucion_Id(1L, 1L))
                .thenReturn(Optional.of(alumno));

        when(cursos.findByIdAndInstitucion_Id(2L, 1L))
                .thenReturn(Optional.of(curso));

        when(matriculas.findByIdAndCurso_Institucion_Id(4L, 1L))
                .thenAnswer(invocation -> Optional.ofNullable(
                        matriculaExistente
                ));
    }

    private Matricula matriculaExistente;

    @Test
    void registraVariosCursos() {

        Curso otro = new Curso();
        otro.setId(3L);
        otro.setNombreCurso("Historia");
        otro.setInstitucion(institucion);

        when(cursos.findByIdAndInstitucion_Id(3L, 1L))
                .thenReturn(Optional.of(otro));

        when(matriculas.saveAllAndFlush(anyList()))
                .thenAnswer(i -> i.getArgument(0));

        var resultado = service.registrar(
                new MatriculaRequestDto(
                        1L,
                        List.of(2L, 3L),
                        LocalDate.now()
                )
        );

        assertEquals(2, resultado.size());
        assertEquals("Ana Pérez", resultado.get(0).nombreAlumno());

        assertTrue(resultado.stream().allMatch(
                m -> m.estado() == Matricula.Estado.ACTIVA
        ));
    }

    @Test
    void cursoInexistenteNoGuardaParteDelLote() {

        when(cursos.findByIdAndInstitucion_Id(3L, 1L))
                .thenReturn(Optional.empty());

        var ex = assertThrows(
                ResponseStatusException.class,
                () -> service.registrar(
                        new MatriculaRequestDto(
                                1L,
                                List.of(2L, 3L),
                                LocalDate.now()
                        )
                )
        );

        assertEquals(404, ex.getStatusCode().value());

        verify(matriculas, never()).saveAllAndFlush(anyList());
    }

    @Test
    void duplicadoActivoSeRechaza() {

        Matricula activa = existente();

        when(matriculas.findByAlumnoIdAndCursoId(1L, 2L))
                .thenReturn(Optional.of(activa));

        var ex = assertThrows(
                ResponseStatusException.class,
                () -> service.registrar(
                        new MatriculaRequestDto(
                                1L,
                                List.of(2L),
                                LocalDate.now()
                        )
                )
        );

        assertEquals(409, ex.getStatusCode().value());

        verify(matriculas, never()).saveAllAndFlush(anyList());
    }

    @Test
    void listaConCursosRepetidosSeRechaza() {

        var ex = assertThrows(
                ResponseStatusException.class,
                () -> service.registrar(
                        new MatriculaRequestDto(
                                1L,
                                List.of(2L, 2L),
                                LocalDate.now()
                        )
                )
        );

        assertEquals(400, ex.getStatusCode().value());

        verify(matriculas, never()).saveAllAndFlush(anyList());
    }

    @Test
    void cancelarConservaRelacionYEsIdempotente() {

        Matricula m = existente();

        assertEquals(
                Matricula.Estado.CANCELADA,
                service.cancelar(4L).estado()
        );

        assertEquals(
                Matricula.Estado.CANCELADA,
                service.cancelar(4L).estado()
        );

        assertSame(alumno, m.getAlumno());
        assertSame(curso, m.getCurso());

        verify(matriculas, never()).delete(any());
    }

    @Test
    void permiteReactivarLaMismaMatricula() {

        Matricula m = existente();
        m.setEstado(Matricula.Estado.CANCELADA);

        var dto = new MatriculaUpdateDto(
                1L,
                2L,
                LocalDate.now(),
                Matricula.Estado.ACTIVA
        );

        assertEquals(
                Matricula.Estado.ACTIVA,
                service.actualizar(4L, dto).estado()
        );
    }

    @Test
    void editarNoPuedeDuplicarOtraMatricula() {

        existente();

        when(matriculas.existsByAlumnoIdAndCursoIdAndIdNot(
                1L, 2L, 4L
        )).thenReturn(true);

        var ex = assertThrows(
                ResponseStatusException.class,
                () -> service.actualizar(
                        4L,
                        new MatriculaUpdateDto(
                                1L,
                                2L,
                                LocalDate.now(),
                                Matricula.Estado.ACTIVA
                        )
                )
        );

        assertEquals(409, ex.getStatusCode().value());

        verify(matriculas, never()).saveAndFlush(any());
    }

    @Test
    void registrarReactivaLaCanceladaSinDuplicarla() {

        Matricula anterior = existente();
        anterior.setEstado(Matricula.Estado.CANCELADA);

        when(matriculas.findByAlumnoIdAndCursoId(1L, 2L))
                .thenReturn(Optional.of(anterior));

        when(matriculas.saveAllAndFlush(List.of(anterior)))
                .thenReturn(List.of(anterior));

        var resultado = service.registrar(
                new MatriculaRequestDto(
                        1L,
                        List.of(2L),
                        LocalDate.now()
                )
        );

        assertEquals(
                Matricula.Estado.ACTIVA,
                resultado.get(0).estado()
        );

        verify(matriculas).saveAllAndFlush(List.of(anterior));
    }

    private Matricula existente() {

        Matricula m = new Matricula();

        m.setId(4L);
        m.setAlumno(alumno);
        m.setCurso(curso);
        m.setFecha(LocalDate.now());

        matriculaExistente = m;

        when(matriculas.saveAndFlush(any()))
                .thenAnswer(i -> i.getArgument(0));

        return m;
    }
}
