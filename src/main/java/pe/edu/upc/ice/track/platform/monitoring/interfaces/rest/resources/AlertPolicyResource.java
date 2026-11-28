package pe.edu.upc.ice.track.platform.monitoring.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Resource for an alert policy.
 */
@Schema(
    name = "AlertPolicyResponse",
    description = "The alert policy applicable to an equipment",
    example = "{\"id\": 11, \"equipment_id\": 1, \"sustained_excursion_minutes\": 2, "
        + "\"hysteresis_margin_celsius\": 1.0, \"missed_sync_windows_for_offline\": 3, \"active\": true}"
)
public record AlertPolicyResource(
    @Schema(description = "Policy unique identifier", example = "11")
    Long id,

    @Schema(description = "Identifier of the equipment this policy applies to; "
        + "null for the platform-wide default policy", example = "1")
    Long equipmentId,

    @Schema(description = "Minutes an out-of-range reading must persist before an alert opens", example = "2")
    Integer sustainedExcursionMinutes,

    @Schema(description = "Margin, in Celsius, a reading must re-enter range by before the alert closes",
        example = "1.0")
    Double hysteresisMarginCelsius,

    @Schema(description = "Number of missed synchronization windows before a device is considered offline",
        example = "3")
    Integer missedSyncWindowsForOffline,

    @Schema(description = "Whether this policy is currently active", example = "true")
    boolean active,
    @Schema(description = "Light level, in percent, above which the door counts as open", example = "30")
    Integer doorOpenLightThresholdPercent,
    @Schema(description = "Minutes a door may stay open before a DOOR_OPEN alert", example = "3")
    Integer doorOpenAlertMinutes,
    @Schema(description = "Seconds the light must stay above the threshold before an opening is recorded",
        example = "5")
    Integer lightDebounceSeconds
) {
}
