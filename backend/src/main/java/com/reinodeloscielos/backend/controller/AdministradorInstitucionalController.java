
package com.reinodeloscielos.backend.controller;

import com.reinodeloscielos.backend.dto.CrearAdministradorInstitucionalRequest;
import com.reinodeloscielos.backend.entity.Usuario;
import com.reinodeloscielos.backend.service.AdministradorInstitucionalService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/super-admin/administradores")
@PreAuthorize("hasRole('SUPER_ADMIN')")
public class AdministradorInstitucionalController {

    private final AdministradorInstitucionalService administradorService;

    public AdministradorInstitucionalController(
            AdministradorInstitucionalService administradorService) {
        this.administradorService = administradorService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> crear(
            @Valid @RequestBody CrearAdministradorInstitucionalRequest request) {

        Usuario usuario = administradorService.crear(request);

        return Map.of(
                "mensaje", "Administrador institucional creado correctamente",
                "id", usuario.getId(),
                "username", usuario.getUsername(),
                "rol", usuario.getRol(),
                "institucion", usuario.getInstitucion().getNombre(),
                "institucionId", usuario.getInstitucion().getId()
        );
    }
}
