
package de.campusshop.dispatch.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.time.LocalDate;
import java.util.List;

/**
 * Inbound body of POST /dispatch/manifests.
 * Unknown fields are preserved in the archived raw manifest.
 */
public record DispatchManifest(

        @NotBlank
        @Pattern(
                regexp = "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}",
                message = "must be a valid UUID"
        )
        String manifestNo,

        @NotNull @Valid CarrierDto carrier,

        @NotNull LocalDate dispatchDate,

        String originWarehouse,

        @NotEmpty List<@NotNull @Valid ParcelDto> parcels
) {
}

