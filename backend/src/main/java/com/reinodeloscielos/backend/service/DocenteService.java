
package com.reinodeloscielos.backend.service;

import com.reinodeloscielos.backend.entity.Docente;
import com.reinodeloscielos.backend.entity.Institucion;
import com.reinodeloscielos.backend.repository.DocenteRepository;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class DocenteService {

    private final DocenteRepository docenteRepository;
    private final AuthenticatedUserService authenticatedUserService;

    public DocenteService(
            DocenteRepository docenteRepository,
            AuthenticatedUserService authenticatedUserService) {

        this.docenteRepository = docenteRepository;
        this.authenticatedUserService = authenticatedUserService;
    }

    // Obtener institución del usuario autenticado
    private Long obtenerInstitucionId() {
        return authenticatedUserService.obtenerInstitucionId();
    }

    // Listar docentes de la institución actual
    public List<Docente> listarTodos() {

        Long institucionId = obtenerInstitucionId();

        return docenteRepository
                .findAllByInstitucion_IdOrderByApellidosAsc(institucionId);
    }

    // Buscar docente por ID dentro de la institución actual
    public java.util.Optional<Docente> buscarPorId(Long id) {

        Long institucionId = obtenerInstitucionId();

        return docenteRepository.findByIdAndInstitucion_Id(
                id,
                institucionId
        );
    }

    // Obtener docente o devolver error 404
    private Docente obtenerDocente(Long id) {

        return buscarPorId(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Docente no encontrado"
                ));
    }

    // Buscar docentes por nombres o apellidos
    public List<Docente> buscar(String texto) {

        Long institucionId = obtenerInstitucionId();

        if (texto == null || texto.isBlank()) {
            return docenteRepository
                    .findAllByInstitucion_IdOrderByApellidosAsc(institucionId);
        }

        String busqueda = texto.trim();

        List<Docente> porNombres =
                docenteRepository
                        .findByInstitucion_IdAndNombresContainingIgnoreCase(
                                institucionId,
                                busqueda
                        );

        List<Docente> porApellidos =
                docenteRepository
                        .findByInstitucion_IdAndApellidosContainingIgnoreCase(
                                institucionId,
                                busqueda
                        );

        Map<Long, Docente> resultados = new LinkedHashMap<>();

        porNombres.forEach(d -> resultados.put(d.getId(), d));
        porApellidos.forEach(d -> resultados.put(d.getId(), d));

        return List.copyOf(resultados.values());
    }

    // Registrar docente y asignar institución automáticamente
    @Transactional
    public Docente guardar(Docente docente) {

        Long institucionId = obtenerInstitucionId();

        docente.setId(null);

        normalizarDatos(docente);
        validarDatosObligatorios(docente);
        validarCorreo(docente.getCorreo(), null);

        Institucion institucion = new Institucion();
        institucion.setId(institucionId);

        docente.setInstitucion(institucion);

        return docenteRepository.save(docente);
    }

    // Actualizar docente dentro de la institución actual
    @Transactional
    public Docente actualizar(Long id, Docente datosDocente) {

        Docente existente = obtenerDocente(id);

        normalizarDatos(datosDocente);
        validarDatosObligatorios(datosDocente);
        validarCorreo(datosDocente.getCorreo(), id);

        existente.setNombres(datosDocente.getNombres());
        existente.setApellidos(datosDocente.getApellidos());
        existente.setCorreo(datosDocente.getCorreo());
        existente.setTelefono(datosDocente.getTelefono());
        existente.setEspecialidad(datosDocente.getEspecialidad());

        return docenteRepository.save(existente);
    }

    // Eliminar docente dentro de la institución actual
    @Transactional
    public void eliminar(Long id) {

        Docente docente = obtenerDocente(id);

        try {

            docenteRepository.delete(docente);
            docenteRepository.flush();

        } catch (DataIntegrityViolationException e) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No se puede eliminar el docente porque tiene cursos o cuentas de usuario relacionadas"
            );
        }
    }

    // Normalizar los datos antes de guardarlos
    private void normalizarDatos(Docente docente) {

        if (docente.getNombres() != null) {
            docente.setNombres(docente.getNombres().trim());
        }

        if (docente.getApellidos() != null) {
            docente.setApellidos(docente.getApellidos().trim());
        }

        if (docente.getCorreo() != null) {

            String correo = docente.getCorreo().trim().toLowerCase();

            docente.setCorreo(
                    correo.isEmpty() ? null : correo
            );
        }

        if (docente.getTelefono() != null) {

            String telefono = docente.getTelefono().trim();

            docente.setTelefono(
                    telefono.isEmpty() ? null : telefono
            );
        }

        if (docente.getEspecialidad() != null) {
            docente.setEspecialidad(
                    docente.getEspecialidad().trim()
            );
        }
    }

    // Validar campos obligatorios
    private void validarDatosObligatorios(Docente docente) {

        if (docente.getNombres() == null ||
                docente.getNombres().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Los nombres son obligatorios"
            );
        }

        if (docente.getApellidos() == null ||
                docente.getApellidos().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Los apellidos son obligatorios"
            );
        }

        if (docente.getCorreo() == null ||
                docente.getCorreo().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El correo electrónico es obligatorio"
            );
        }

        if (docente.getEspecialidad() == null ||
                docente.getEspecialidad().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La especialidad es obligatoria"
            );
        }
    }

    // Validar que el correo no esté registrado en otro docente
    private void validarCorreo(String correo, Long idActual) {

        boolean duplicado = idActual == null
                ? docenteRepository.existsByCorreoIgnoreCase(correo)
                : docenteRepository.existsByCorreoIgnoreCaseAndIdNot(
                        correo,
                        idActual
                );

        if (duplicado) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ya existe un docente registrado con ese correo"
            );
        }
    }
}
