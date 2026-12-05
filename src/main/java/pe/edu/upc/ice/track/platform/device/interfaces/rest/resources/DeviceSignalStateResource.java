package pe.edu.upc.ice.track.platform.device.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

/**
 * Resource of what the board shows after a remote command was applied.
 *
 * @param alarmActive          an excursion is open on the gateway
 * @param buzzerMuted          the excursion buzzer is silenced
 * @param maintenanceActive    a maintenance window is open
 * @param maintenanceExpiresAt when the open window closes by itself
 */
@Schema(
    name = "DeviceSignalState",
    description = "Indication the board shows from its next reading on",
    example = "{\"alarm_active\": true, \"buzzer_muted\": true, \"maintenance_active\": false, "
        + "\"maintenance_expires_at\": null}")
public record DeviceSignalStateResource(
    @Schema(description = "An excursion is open on the gateway", example = "true")
    boolean alarmActive,

    @Schema(description = "The excursion buzzer is silenced", example = "true")
    boolean buzzerMuted,

    @Schema(description = "A maintenance window is open", example = "false")
    boolean maintenanceActive,

    @Schema(description = "When the open window closes by itself; null without a window",
        example = "2026-12-04T18:30:00Z", nullable = true)
    Instant maintenanceExpiresAt) {
}
