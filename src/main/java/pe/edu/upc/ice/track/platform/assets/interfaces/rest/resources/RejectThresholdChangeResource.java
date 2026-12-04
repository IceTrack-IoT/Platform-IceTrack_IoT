package pe.edu.upc.ice.track.platform.assets.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Resource received to reject a threshold change request.
 */
@Schema(
    name = "RejectThresholdChangeRequest",
    description = "Threshold change request rejection",
    example = "{\"reason\": \"The stock needs the current range\"}")
public record RejectThresholdChangeResource(
    @NotBlank(message = "{validation.not-blank}")
    @Size(max = 500, message = "{validation.size.max}")
    @Schema(description = "Why the owner rejects the proposal", example = "The stock needs the current range",
        maxLength = 500)
    String reason
) {
}
