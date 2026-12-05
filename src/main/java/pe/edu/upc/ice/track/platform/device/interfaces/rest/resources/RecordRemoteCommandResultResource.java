package pe.edu.upc.ice.track.platform.device.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Resource of the gateway's answer to a remote command.
 *
 * @param applied        {@code true} when the gateway applied it
 * @param detail         why it was refused, or a note
 * @param resultingState what the board shows from its next reading on
 */
@Schema(
    name = "RecordRemoteCommandResultRequest",
    description = "The gateway's answer to a remote command it collected",
    example = "{\"applied\": true, \"detail\": null, \"resulting_state\": {\"alarm_active\": false, "
        + "\"buzzer_muted\": false, \"maintenance_active\": true, \"maintenance_expires_at\": \"2026-12-04T18:30:04Z\"}}")
public record RecordRemoteCommandResultResource(
    @NotNull(message = "{validation.not-null}")
    @Schema(description = "Whether the gateway applied the command", example = "true")
    Boolean applied,

    @Size(max = 160, message = "{validation.size.max}")
    @Schema(description = "Why the gateway refused it, or a note; up to 160 characters", nullable = true)
    String detail,

    @Schema(description = "What the board shows from its next reading on", nullable = true)
    DeviceSignalStateResource resultingState) {
}
