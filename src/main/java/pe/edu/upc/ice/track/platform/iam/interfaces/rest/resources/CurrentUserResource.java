package pe.edu.upc.ice.track.platform.iam.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * Resource describing the account of the authenticated principal.
 */
@Schema(
    name = "CurrentUserResponse",
    description = "Identity of the authenticated user",
    example = "{\"id\": 1, \"username\": \"john.doe\", \"email\": \"john.doe@example.com\", \"role\": \"OWNER_ROLE\", \"provider\": \"LOCAL\", \"legal_consent_required\": false, \"current_legal_version\": \"2026-12-04\"}"
)
public record CurrentUserResource(
    @Schema(description = "User unique identifier", example = "1")
    Long id,

    @Schema(description = "User username", example = "john.doe")
    String username,

    @Schema(description = "User email address", example = "john.doe@example.com")
    String email,

    @Schema(description = "User role", example = "OWNER_ROLE", allowableValues = {"OWNER_ROLE", "TECHNICIAN_ROLE"})
    String role,

    @Schema(description = "User identity provider", example = "LOCAL", allowableValues = {"LOCAL", "GOOGLE"})
    String provider,

    @Schema(description = "Whether the account still has to accept the legal documents in force; when true, "
        + "the client asks for it and sends POST /api/v1/authentication/legal-consent", example = "false")
    Boolean legalConsentRequired,

    @Schema(description = "Version of the legal documents in force", example = "2026-12-04")
    String currentLegalVersion
) {
}
