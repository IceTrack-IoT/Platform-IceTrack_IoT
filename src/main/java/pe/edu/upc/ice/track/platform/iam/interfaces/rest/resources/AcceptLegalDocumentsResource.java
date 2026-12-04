package pe.edu.upc.ice.track.platform.iam.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/**
 * Resource received when an account accepts the legal documents in force.
 */
@Schema(
    name = "AcceptLegalDocumentsRequest",
    description = "Acceptance of the legal documents in force by the authenticated account",
    example = "{\"accepted_legal_version\": \"2026-12-04\"}"
)
public record AcceptLegalDocumentsResource(
    @NotBlank(message = "{validation.not-blank}")
    @Schema(description = "Version of the legal documents (privacy policy, terms of service, data processing "
        + "agreement and compliance center) the user accepted; must be the one in force", example = "2026-12-04")
    String acceptedLegalVersion
) {
}
