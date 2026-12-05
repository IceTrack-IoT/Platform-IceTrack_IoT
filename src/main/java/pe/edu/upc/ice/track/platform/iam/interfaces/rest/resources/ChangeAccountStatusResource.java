package pe.edu.upc.ice.track.platform.iam.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/**
 * Resource of the administrator's decision on an account.
 *
 * @param disabled {@code true} to suspend the account, {@code false} to lift its suspension
 */
@Schema(
    name = "ChangeAccountStatusRequest",
    description = "Suspends an account or lifts its suspension",
    example = "{\"disabled\": true}")
public record ChangeAccountStatusResource(
    @NotNull(message = "{validation.not-null}")
    @Schema(description = "True to suspend the account, false to lift its suspension", example = "true")
    Boolean disabled) {
}
