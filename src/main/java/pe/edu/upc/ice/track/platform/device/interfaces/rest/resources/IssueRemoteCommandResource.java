package pe.edu.upc.ice.track.platform.device.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * Resource of a command given to the board of a unit.
 *
 * @param equipmentId the unit whose board receives it
 * @param type        what the board must do
 * @param active      on or off; required by MAINTENANCE and BUZZER_MUTE, refused for SIGNAL_TEST
 */
@Schema(
    name = "IssueRemoteCommandRequest",
    description = "Command given to the board of a unit through the platform",
    example = "{\"equipment_id\": 21, \"type\": \"MAINTENANCE\", \"active\": true}")
public record IssueRemoteCommandResource(
    @NotNull(message = "{validation.not-null}")
    @Positive(message = "{validation.positive}")
    @Schema(description = "Unit whose board receives the command", example = "21")
    Long equipmentId,

    @NotNull(message = "{validation.not-null}")
    @Schema(description = "What the board must do")
    RemoteCommandTypeResource type,

    @Schema(description = "On or off; required by MAINTENANCE and BUZZER_MUTE, refused for SIGNAL_TEST",
        example = "true", nullable = true)
    Boolean active) {
}
