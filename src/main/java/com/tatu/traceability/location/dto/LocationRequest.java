package com.tatu.traceability.location.dto;

import com.tatu.traceability.location.LocationType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LocationRequest(
        @NotBlank @Size(max = 100) String name,
        @Schema(description = """
                Condición de almacenamiento: AMBIENT (temperatura ambiente) o REFRIGERATED (refrigerado).
                Si se omite, se usa AMBIENT al crear o se conserva el tipo al editar.
                """)
        LocationType type
) {
}
