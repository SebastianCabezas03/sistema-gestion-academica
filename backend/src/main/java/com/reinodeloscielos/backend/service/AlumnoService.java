
package com.reinodeloscielos.backend.service;

import com.reinodeloscielos.backend.entity.Alumno;
import com.reinodeloscielos.backend.entity.Institucion;
import com.reinodeloscielos.backend.repository.AlumnoRepository;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class AlumnoService {

    private final AlumnoRepository alumnoRepository;
    private final AuthenticatedUserService authenticatedUserService;

    public AlumnoService(
            AlumnoRepository alumnoRepository,
            AuthenticatedUserService authenticatedUserService) {

        this.alumnoRepository = alumnoRepository;
        this.authenticatedUserService = authenticatedUserService;
    }

    // Obtener institución del usuario autenticado
    private Long obtenerInstitucionId() {
        return authenticatedUserService.obtenerInstitucionId();
    }

    // Listar alumnos de la institución actual
    public List<Alumno> listar() {

        Long institucionId = obtenerInstitucionId();

        return alumnoRepository
                .findAllByInstitucion_IdOrderByApellidosAsc(institucionId);
    }

    // Buscar alumno por ID dentro de la institución actual
    public Alumno buscarPorId(Long id) {

        Long institucionId = obtenerInstitucionId();

        return alumnoRepository
                .findByIdAndInstitucion_Id(id, institucionId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Alumno no encontrado"
                ));
    }

    // Buscar alumnos dentro de la institución actual
    public List<Alumno> buscar(String texto) {

        Long institucionId = obtenerInstitucionId();

        if (texto == null || texto.isBlank()) {
            return alumnoRepository
                    .findAllByInstitucion_IdOrderByApellidosAsc(institucionId);
        }

        String busqueda = texto.trim();

        List<Alumno> porNombres =
                alumnoRepository
                        .findByInstitucion_IdAndNombresContainingIgnoreCase(
                                institucionId,
                                busqueda
                        );

        List<Alumno> porApellidos =
                alumnoRepository
                        .findByInstitucion_IdAndApellidosContainingIgnoreCase(
                                institucionId,
                                busqueda
                        );

        java.util.Map<Long, Alumno> resultados = new java.util.LinkedHashMap<>();

        porNombres.forEach(a -> resultados.put(a.getId(), a));
        porApellidos.forEach(a -> resultados.put(a.getId(), a));

        return List.copyOf(resultados.values());
    }

    // Registrar alumno y asignar institución automáticamente
    @Transactional
    public Alumno crear(Alumno alumno) {

        Long institucionId = obtenerInstitucionId();

        alumno.setId(null);

        normalizarDatos(alumno);
        validarDatosObligatorios(alumno);

        validarCorreoDuplicado(alumno.getCorreo(), null);
        validarTelefonoDuplicado(alumno.getTelefono(), null);

        Institucion institucion = new Institucion();
        institucion.setId(institucionId);

        alumno.setInstitucion(institucion);

        return alumnoRepository.save(alumno);
    }

    // Actualizar alumno dentro de la institución actual
    @Transactional
    public Alumno actualizar(Long id, Alumno datos) {

        Alumno alumno = buscarPorId(id);

        normalizarDatos(datos);
        validarDatosObligatorios(datos);

        validarCorreoDuplicado(datos.getCorreo(), id);
        validarTelefonoDuplicado(datos.getTelefono(), id);

        alumno.setNombres(datos.getNombres());
        alumno.setApellidos(datos.getApellidos());
        alumno.setCorreo(datos.getCorreo());
        alumno.setTelefono(datos.getTelefono());

        return alumnoRepository.save(alumno);
    }

    // Eliminar alumno dentro de la institución actual
    @Transactional
    public void eliminar(Long id) {

        Alumno alumno = buscarPorId(id);

        try {

            alumnoRepository.delete(alumno);
            alumnoRepository.flush();

        } catch (DataIntegrityViolationException e) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No se puede eliminar el alumno porque tiene matrículas, asistencias o calificaciones relacionadas"
            );
        }
    }

    // Normalizar información antes de guardarla
    private void normalizarDatos(Alumno alumno) {

        if (alumno.getNombres() != null) {
            alumno.setNombres(alumno.getNombres().trim());
        }

        if (alumno.getApellidos() != null) {
            alumno.setApellidos(alumno.getApellidos().trim());
        }

        if (alumno.getCorreo() != null) {

            String correo = alumno.getCorreo().trim().toLowerCase();

            alumno.setCorreo(correo.isEmpty() ? null : correo);
        }

        if (alumno.getTelefono() != null) {

            String telefono = alumno.getTelefono().trim();

            alumno.setTelefono(
                    telefono.isEmpty() ? null : telefono
            );
        }
    }

    // Validar información obligatoria
    private void validarDatosObligatorios(Alumno alumno) {

        if (alumno.getNombres() == null ||
                alumno.getNombres().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Los nombres son obligatorios"
            );
        }

        if (alumno.getApellidos() == null ||
                alumno.getApellidos().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Los apellidos son obligatorios"
            );
        }

        if (alumno.getCorreo() == null ||
                alumno.getCorreo().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El correo electrónico es obligatorio"
            );
        }
    }

    // Validar correo duplicado
    private void validarCorreoDuplicado(String correo, Long idActual) {

        boolean duplicado = idActual == null
                ? alumnoRepository.existsByCorreoIgnoreCase(correo)
                : alumnoRepository.existsByCorreoIgnoreCaseAndIdNot(
                        correo,
                        idActual
                );

        if (duplicado) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ya existe un alumno con ese correo electrónico"
            );
        }
    }

    // Validar teléfono duplicado
    private void validarTelefonoDuplicado(
            String telefono,
            Long idActual) {

        if (telefono == null || telefono.isBlank()) {
            return;
        }

        boolean duplicado = idActual == null
                ? alumnoRepository.existsByTelefono(telefono)
                : alumnoRepository.existsByTelefonoAndIdNot(
                        telefono,
                        idActual
                );

        if (duplicado) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ya existe un alumno con ese teléfono"
            );
        }
    }
}
