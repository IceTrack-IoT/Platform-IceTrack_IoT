package pe.edu.upc.ice.track.platform.assets.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

/**
 * Inbound REST resource replacing the calibration offset of a unit's temperature probe.
 *
 * @param calibrationOffsetCelsius offset added to the raw probe temperature, -5 to +5 °C
 */
@Schema(
    name = "ChangeCalibrationOffsetRequest",
    description = "Calibration offset of the unit's temperature probe, from -5 to +5 °C",
    example = "{\"calibration_offset_celsius\": -1.5}")
public record ChangeCalibrationOffsetResource(
    @NotNull(message = "{validation.not-null}")
    @DecimalMin(value = "-5.0", message = "{validation.calibration-offset.range}")
    @DecimalMax(value = "5.0", message = "{validation.calibration-offset.range}")
    @Schema(description = "Offset added to the raw probe temperature, in Celsius, from -5 to +5",
        example = "-1.5", minimum = "-5", maximum = "5")
    Double calibrationOffsetCelsius
) {
}
