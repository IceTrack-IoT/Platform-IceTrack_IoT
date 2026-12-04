package pe.edu.upc.ice.track.platform.assets.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/**
 * Resource received to reject a threshold change request.
 *
 * <p>The length of the reason (at most 500 characters once trimmed) is enforced by the domain.</p>
 */
@Schema(
    name = "RejectThresholdChangeRequest",
    description = "Threshold change request rejection",
    example = "{\"reason\": \"The stock needs the current range\"}")
public record RejectThresholdChangeResource(
    @NotBlank(message = "{validation.not-blank}")
    @Schema(description = "Why the owner rejects the proposal; at most 500 characters once trimmed", example = "The stock needs the current range",
        maxLength = 500)
    String reason
) {
}
