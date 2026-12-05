package pe.edu.upc.ice.track.platform.device.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.UUID;

/** Resource of a command given to the board of a unit, as the apps follow it. */
@Schema(
    name = "RemoteCommandResponse",
    description = "A command given to a board and where it stands. PENDING until the site's edge gateway "
        + "collects it, DELIVERED until the gateway answers, then APPLIED or REJECTED; EXPIRED when the gateway "
        + "did not answer within two minutes. The board receives an applied command with the response to its "
        + "next reading, within about ten seconds.",
    example = "{\"id\": 42, \"command_uid\": \"6f1c2d3e-4b5a-4c6d-8e7f-90a1b2c3d4e5\", \"equipment_id\": 21, "
        + "\"device_id\": 7, \"type\": \"MAINTENANCE\", \"active\": true, \"issuer\": \"TECHNICIAN\", "
        + "\"status\": \"APPLIED\", \"requested_at\": \"2026-12-04T16:30:00Z\", "
        + "\"expires_at\": \"2026-12-04T16:32:00Z\", \"delivered_at\": \"2026-12-04T16:30:04Z\", "
        + "\"completed_at\": \"2026-12-04T16:30:04Z\", \"detail\": null, \"resulting_state\": "
        + "{\"alarm_active\": false, \"buzzer_muted\": false, \"maintenance_active\": true, "
        + "\"maintenance_expires_at\": \"2026-12-04T18:30:04Z\"}}")
public record RemoteCommandResource(
    @Schema(description = "Command identifier", example = "42")
    Long id,

    @Schema(description = "Identifier the edge gateway applies the command once by")
    UUID commandUid,

    @Schema(description = "Unit whose board receives the command", example = "21")
    Long equipmentId,

    @Schema(description = "Board that receives the command", example = "7")
    Long deviceId,

    @Schema(description = "What the board must do", allowableValues = {"MAINTENANCE", "BUZZER_MUTE", "SIGNAL_TEST"})
    String type,

    @Schema(description = "On or off; null for SIGNAL_TEST", example = "true", nullable = true)
    Boolean active,

    @Schema(description = "Who gave the command", allowableValues = {"TECHNICIAN", "OWNER"})
    String issuer,

    @Schema(description = "Where the command stands",
        allowableValues = {"PENDING", "DELIVERED", "APPLIED", "REJECTED", "EXPIRED"})
    String status,

    @Schema(description = "When it was given", example = "2026-12-04T16:30:00Z")
    Instant requestedAt,

    @Schema(description = "When it expires unless the gateway answers first", example = "2026-12-04T16:32:00Z")
    Instant expiresAt,

    @Schema(description = "When the gateway collected it", nullable = true)
    Instant deliveredAt,

    @Schema(description = "When it was answered or expired", nullable = true)
    Instant completedAt,

    @Schema(description = "Why the gateway refused it, or a note", nullable = true,
        example = "No excursion is open, so there is no buzzer to silence")
    String detail,

    @Schema(description = "What the board shows after the command was applied; null until answered",
        nullable = true)
    DeviceSignalStateResource resultingState) {
}
