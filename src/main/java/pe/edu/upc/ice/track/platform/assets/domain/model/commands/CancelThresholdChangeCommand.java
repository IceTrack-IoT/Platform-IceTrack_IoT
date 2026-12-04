package pe.edu.upc.ice.track.platform.assets.domain.model.commands;

/**
 * Command to withdraw a pending threshold change request, as the technician who made it.
 *
 * @param thresholdChangeRequestId identifier of the request; required
 * @param username                 username of the authenticated caller, resolved by the command service
 *                                 to the technician acting; required
 */
public record CancelThresholdChangeCommand(Long thresholdChangeRequestId, String username) {
}
