package pe.edu.upc.ice.track.platform.iam.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

/**
 * Resource returned once an account accepted the legal documents in force.
 *
 * @param documentsVersion the version accepted
 * @param acceptedAt       when it was first accepted
 */
@Schema(
    name = "LegalConsentResponse",
    description = "The account's consent to the legal documents in force",
    example = "{\"documents_version\": \"2026-12-04\", \"accepted_at\": \"2026-12-04T15:00:00Z\"}"
)
public record LegalConsentResource(
    @Schema(description = "Version of the legal documents accepted", example = "2026-12-04")
    String documentsVersion,

    @Schema(description = "When that version was first accepted", example = "2026-12-04T15:00:00Z")
    Instant acceptedAt
) {
}
