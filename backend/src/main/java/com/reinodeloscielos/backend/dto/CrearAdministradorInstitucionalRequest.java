
package com.reinodeloscielos.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Pattern;

public record CrearAdministradorInstitucionalRequest(

        @NotBlank(message = "El nombre de usuario es obligatorio")
        @Size(min = 4, max = 100,
                message = "El usuario debe tener entre 4 y 100 caracteres")
        @Pattern(regexp = "^[a-zA-Z0-9._-]+$",
                message = "El usuario contiene caracteres no permitidos")
        String username,

        @NotBlank(message = "La contraseña temporal es obligatoria")
        @Size(min = 12, max = 72,
                message = "La contraseña debe tener entre 12 y 72 caracteres")
        String password,

        @Positive(message = "El ID de la institución debe ser positivo")
        Long institucionId

) {
}
