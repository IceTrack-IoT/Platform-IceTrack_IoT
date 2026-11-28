package pe.edu.upc.ice.track.platform.monitoring.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * Resource for creating or updating an alert policy.
 */
@Schema(
    name = "UpdateAlertPolicyRequest",
    description = "Request payload to create or update the alert policy of one of the caller's units",
    example = "{\"equipment_id\": 1, \"sustained_excursion_minutes\": 2, "
        + "\"hysteresis_margin_celsius\": 1.0, \"missed_sync_windows_for_offline\": 3}"
)
public record UpdateAlertPolicyResource(
    @NotNull(message = "{validation.not-null}")
    @Schema(description = "Identifier of one of the caller's units this policy applies to. "
        + "The platform-wide default policy is managed by configuration and cannot be changed here.",
        example = "1")
    Long equipmentId,

    @NotNull(message = "{validation.not-null}")
    @Positive(message = "{validation.positive}")
    @Schema(description = "Minutes an out-of-range reading must persist before an alert opens", example = "2")
    Integer sustainedExcursionMinutes,

    @NotNull(message = "{validation.not-null}")
    @DecimalMin(value = "1.0", message = "{validation.alert-policy.hysteresis-margin}")
    @DecimalMax(value = "5.0", message = "{validation.alert-policy.hysteresis-margin}")
    @Schema(description = "Margin, in Celsius, a reading must re-enter range by before the alert closes; "
        + "at least 1.0, the resolution of the DHT11 sensor", example = "1.0")
    Double hysteresisMarginCelsius,

    @NotNull(message = "{validation.not-null}")
    @Positive(message = "{validation.positive}")
    @Schema(description = "Number of missed synchronization windows before a device is considered offline",
        example = "3")
    Integer missedSyncWindowsForOffline,
    @Min(value = 1, message = "{validation.alert-policy.door-light-threshold}")
    @Max(value = 100, message = "{validation.alert-policy.door-light-threshold}")
    @Schema(description = "Light level, 1 to 100 %, above which the door counts as open; omitted keeps the "
        + "current value (default 30)", example = "30", nullable = true)
    Integer doorOpenLightThresholdPercent,
    @Min(value = 1, message = "{validation.alert-policy.door-alert-minutes}")
    @Max(value = 60, message = "{validation.alert-policy.door-alert-minutes}")
    @Schema(description = "Minutes, 1 to 60, a door may stay open before a DOOR_OPEN alert; omitted keeps "
        + "the current value (default 3)", example = "3", nullable = true)
    Integer doorOpenAlertMinutes,
    @Min(value = 1, message = "{validation.alert-policy.light-debounce}")
    @Max(value = 60, message = "{validation.alert-policy.light-debounce}")
    @Schema(description = "Seconds, 1 to 60, the light must stay above the threshold before an opening is "
        + "recorded; omitted keeps the current value (default 5)", example = "5", nullable = true)
    Integer lightDebounceSeconds
) {
}
