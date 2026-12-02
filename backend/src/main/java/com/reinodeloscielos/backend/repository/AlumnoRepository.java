
package com.reinodeloscielos.backend.repository;

import com.reinodeloscielos.backend.entity.Alumno;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AlumnoRepository extends JpaRepository<Alumno, Long> {

    // Validaciones globales de correo y teléfono.
    boolean existsByCorreoIgnoreCase(String correo);

    boolean existsByCorreoIgnoreCaseAndIdNot(String correo, Long id);

    boolean existsByTelefono(String telefono);

    boolean existsByTelefonoAndIdNot(String telefono, Long id);

    // Búsquedas globales existentes.
    List<Alumno> findByNombresContainingIgnoreCase(String nombres);

    List<Alumno> findByApellidosContainingIgnoreCase(String apellidos);

    List<Alumno> findByNombresContainingIgnoreCaseOrApellidosContainingIgnoreCase(
            String nombres,
            String apellidos
    );

    // ==========================================
    // CONSULTAS SEGURAS POR INSTITUCIÓN
    // ==========================================

    // Buscar un alumno por ID e institución.
    Optional<Alumno> findByIdAndInstitucion_Id(
            Long id,
            Long institucionId
    );

    // Listar únicamente alumnos de una institución.
    List<Alumno> findAllByInstitucion_IdOrderByApellidosAsc(
            Long institucionId
    );

    // Buscar alumnos por nombre dentro de una institución.
    List<Alumno> findByInstitucion_IdAndNombresContainingIgnoreCase(
            Long institucionId,
            String nombres
    );

    // Buscar alumnos por apellido dentro de una institución.
    List<Alumno> findByInstitucion_IdAndApellidosContainingIgnoreCase(
            Long institucionId,
            String apellidos
    );
}
