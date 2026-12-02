
package com.reinodeloscielos.backend.controller;

import com.reinodeloscielos.backend.entity.Institucion;
import com.reinodeloscielos.backend.repository.InstitucionRepository;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/super-admin/instituciones")
@PreAuthorize("hasRole('SUPER_ADMIN')")
public class InstitucionController {

    private final InstitucionRepository institucionRepository;

    public InstitucionController(
            InstitucionRepository institucionRepository) {
        this.institucionRepository = institucionRepository;
    }

    // Listar todas las instituciones
    @GetMapping
    public ResponseEntity<List<Institucion>> listar() {
        return ResponseEntity.ok(
                institucionRepository.findAll()
        );
    }

    // Consultar una institución por ID
    @GetMapping("/{id}")
    public ResponseEntity<?> buscar(@PathVariable Long id) {
        return institucionRepository.findById(id)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    // Registrar una institución
    @PostMapping
    public ResponseEntity<?> registrar(
            @RequestBody Institucion institucion) {

        if (institucion.getNombre() == null ||
                institucion.getNombre().isBlank()) {
            return ResponseEntity.badRequest().body(
                    Map.of("mensaje", "El nombre es obligatorio")
            );
        }

        String ruc = institucion.getRuc();

        if (ruc != null && !ruc.isBlank()) {
            ruc = ruc.trim();

            if (institucionRepository.existsByRuc(ruc)) {
                return ResponseEntity.badRequest().body(
                        Map.of("mensaje", "El RUC ya está registrado")
                );
            }
        }

        institucion.setId(null);
        institucion.setNombre(institucion.getNombre().trim());
        institucion.setRuc(ruc);
        institucion.setActiva(true);

        Institucion guardada =
                institucionRepository.save(institucion);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(guardada);
    }

    // Actualizar datos de una institución
    @PutMapping("/{id}")
    public ResponseEntity<?> actualizar(
            @PathVariable Long id,
            @RequestBody Institucion datos) {

        return institucionRepository.findById(id)
                .<ResponseEntity<?>>map(institucion -> {

                    if (datos.getNombre() == null ||
                            datos.getNombre().isBlank()) {
                        return ResponseEntity.badRequest().body(
                                Map.of("mensaje",
                                        "El nombre es obligatorio")
                        );
                    }

                    String ruc = datos.getRuc();

                    if (ruc != null && !ruc.isBlank()) {
                        ruc = ruc.trim();

                        boolean duplicado =
                                institucionRepository.findByRuc(ruc)
                                        .filter(otra ->
                                                !otra.getId().equals(id))
                                        .isPresent();

                        if (duplicado) {
                            return ResponseEntity.badRequest().body(
                                    Map.of("mensaje",
                                            "El RUC ya está registrado")
                            );
                        }
                    }

                    institucion.setNombre(datos.getNombre().trim());
                    institucion.setRuc(ruc);
                    institucion.setDireccion(datos.getDireccion());
                    institucion.setCorreo(datos.getCorreo());
                    institucion.setTelefono(datos.getTelefono());

                    return ResponseEntity.ok(
                            institucionRepository.save(institucion)
                    );
                })
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    // Activar o desactivar una institución
    @PatchMapping("/{id}/estado")
    public ResponseEntity<?> cambiarEstado(
            @PathVariable Long id,
            @RequestBody Map<String, Boolean> datos) {

        Boolean activa = datos.get("activa");

        if (activa == null) {
            return ResponseEntity.badRequest().body(
                    Map.of("mensaje",
                            "Debes indicar el nuevo estado")
            );
        }

        return institucionRepository.findById(id)
                .<ResponseEntity<?>>map(institucion -> {

                    institucion.setActiva(activa);

                    return ResponseEntity.ok(
                            institucionRepository.save(institucion)
                    );
                })
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
