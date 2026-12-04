package pe.edu.upc.ice.track.platform.assets.domain.model.commands;

/**
 * Command to reject a pending threshold change request, as the owner of its unit.
 *
 * @param thresholdChangeRequestId identifier of the request; required
 * @param username                 username of the authenticated caller, resolved by the command service
 *                                 to the owner acting; required
 * @param reason                   why the owner rejects it; required
 */
public record RejectThresholdChangeCommand(Long thresholdChangeRequestId, String username, String reason) {
}
