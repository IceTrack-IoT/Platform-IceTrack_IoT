package pe.edu.upc.ice.track.platform.assets.domain.model.commands;

/**
 * Command replacing the calibration offset applied to the temperature probe of a unit.
 *
 * @param equipmentId              the unit
 * @param username                 the authenticated owner
 * @param calibrationOffsetCelsius offset added to the raw probe temperature, -5 to +5 °C
 * @param expectedVersion          the concurrency version the caller read, or {@code null}
 */
public record ChangeCalibrationOffsetCommand(
    Long equipmentId,
    String username,
    Double calibrationOffsetCelsius,
    Long expectedVersion) {
}
