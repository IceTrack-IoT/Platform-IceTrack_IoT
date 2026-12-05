package pe.edu.upc.ice.track.platform.device.domain.model.queries;

/**
 * Query for one remote command, visible to the technician or owner that gave it and to the owner of the
 * unit.
 *
 * @param commandId the command
 * @param username  the authenticated caller
 */
public record GetRemoteCommandByIdQuery(Long commandId, String username) {
}
