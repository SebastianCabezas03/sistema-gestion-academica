
package com.reinodeloscielos.backend.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record CalificacionRequest(

        @NotNull(message = "El alumno es obligatorio")
        Long alumnoId,

        @NotNull(message = "La evaluación es obligatoria")
        Long evaluacionId,

        @NotNull(message = "La nota es obligatoria")
        @DecimalMin(value = "0.00", message = "La nota mínima es 0")
        @DecimalMax(value = "20.00", message = "La nota máxima es 20")
        @jakarta.validation.constraints.Digits(integer = 2, fraction = 2)
        BigDecimal nota

) {
}
