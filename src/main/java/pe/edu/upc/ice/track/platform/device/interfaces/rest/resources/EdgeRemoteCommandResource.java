package pe.edu.upc.ice.track.platform.device.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.UUID;

/** Resource of a command the edge gateway must apply. */
@Schema(
    name = "EdgeRemoteCommand",
    description = "A command the gateway must apply once, by command_uid, and then answer",
    example = "{\"command_uid\": \"6f1c2d3e-4b5a-4c6d-8e7f-90a1b2c3d4e5\", \"type\": \"BUZZER_MUTE\", "
        + "\"active\": true, \"issuer\": \"OWNER\", \"requested_at\": \"2026-12-04T16:30:00Z\", "
        + "\"expires_at\": \"2026-12-04T16:32:00Z\"}")
public record EdgeRemoteCommandResource(
    @Schema(description = "Identifier to apply the command once by and to answer it with")
    UUID commandUid,

    @Schema(description = "What the board must do", allowableValues = {"MAINTENANCE", "BUZZER_MUTE", "SIGNAL_TEST"})
    String type,

    @Schema(description = "On or off; null for SIGNAL_TEST", example = "true", nullable = true)
    Boolean active,

    @Schema(description = "Who gave the command", allowableValues = {"TECHNICIAN", "OWNER"})
    String issuer,

    @Schema(description = "When it was given", example = "2026-12-04T16:30:00Z")
    Instant requestedAt,

    @Schema(description = "After this instant the answer is refused; the gateway should not apply it",
        example = "2026-12-04T16:32:00Z")
    Instant expiresAt) {
}
