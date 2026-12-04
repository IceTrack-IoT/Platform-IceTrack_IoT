package pe.edu.upc.ice.track.platform.assets.domain.model.commands;

/**
 * Command to propose a new temperature band for a unit, as the technician working on it.
 *
 * @param equipmentId identifier of the unit; required
 * @param username    username of the authenticated caller, resolved by the command service to the
 *                    technician proposing; required
 * @param minCelsius  the proposed lowest acceptable temperature in Celsius; required
 * @param maxCelsius  the proposed highest acceptable temperature in Celsius; required
 * @param reason      why the technician proposes it; required
 */
public record ProposeThresholdChangeCommand(
    Long equipmentId,
    String username,
    Double minCelsius,
    Double maxCelsius,
    String reason) {
}
