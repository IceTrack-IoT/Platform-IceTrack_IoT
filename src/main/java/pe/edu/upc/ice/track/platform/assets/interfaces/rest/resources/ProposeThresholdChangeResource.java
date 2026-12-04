package pe.edu.upc.ice.track.platform.assets.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Resource received to propose a new temperature band for a unit.
 *
 * <p>The {@code min < max} rule, the rule that the band must differ from the one in force, and the
 * length of the reason (10 to 500 characters once trimmed) are enforced by the domain, so the reason is
 * counted the same way whether or not the client trims it.</p>
 */
@Schema(
    name = "ProposeThresholdChangeRequest",
    description = "Threshold change proposal; both bounds within 0 to 30 °C, min strictly below max",
    example = "{\"min_celsius\": 2.0, \"max_celsius\": 6.0, "
        + "\"reason\": \"The manufacturer recommends a maximum of 6 °C\"}")
public record ProposeThresholdChangeResource(
    @NotNull(message = "{validation.not-null}")
    @DecimalMin(value = "0.0", message = "{validation.threshold.range}")
    @DecimalMax(value = "30.0", message = "{validation.threshold.range}")
    @Schema(description = "Proposed lowest acceptable temperature in Celsius, strictly below max_celsius",
        example = "2.0", minimum = "0", maximum = "30")
    Double minCelsius,

    @NotNull(message = "{validation.not-null}")
    @DecimalMin(value = "0.0", message = "{validation.threshold.range}")
    @DecimalMax(value = "30.0", message = "{validation.threshold.range}")
    @Schema(description = "Proposed highest acceptable temperature in Celsius, strictly above min_celsius",
        example = "6.0", minimum = "0", maximum = "30")
    Double maxCelsius,

    @NotBlank(message = "{validation.not-blank}")
    @Schema(description = "Why the technician proposes the change; 10 to 500 characters once trimmed",
        example = "The manufacturer recommends a maximum of 6 °C", minLength = 10, maxLength = 500)
    String reason
) {
}
