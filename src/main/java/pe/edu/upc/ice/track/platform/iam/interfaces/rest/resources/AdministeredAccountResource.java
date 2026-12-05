package pe.edu.upc.ice.track.platform.iam.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Resource of an account as the administrator sees it.
 *
 * @param id       the account
 * @param username its username
 * @param role     its role
 * @param provider how it signs in
 * @param fullName the name on its profile; null for the administrator, who has none
 * @param email    the email address on its profile; null without a profile
 * @param disabled whether the administrator suspended it
 */
@Schema(
    name = "AdministeredAccountResponse",
    description = "An account of the platform as the administrator sees it",
    example = "{\"id\": 12, \"username\": \"rosa.pena\", \"role\": \"OWNER_ROLE\", \"provider\": \"LOCAL\", "
        + "\"full_name\": \"Rosa Peña\", \"email\": \"rosa@example.com\", \"disabled\": false}")
public record AdministeredAccountResource(
    @Schema(description = "Account identifier", example = "12")
    Long id,

    @Schema(description = "Username", example = "rosa.pena")
    String username,

    @Schema(description = "Role", allowableValues = {"OWNER_ROLE", "TECHNICIAN_ROLE", "ADMIN_ROLE"})
    String role,

    @Schema(description = "How the account signs in", allowableValues = {"LOCAL", "GOOGLE"})
    String provider,

    @Schema(description = "Name on the profile; null without a profile", nullable = true, example = "Rosa Peña")
    String fullName,

    @Schema(description = "Email address on the profile; null without a profile", nullable = true,
        example = "rosa@example.com")
    String email,

    @Schema(description = "Whether the administrator suspended the account", example = "false")
    boolean disabled) {
}
