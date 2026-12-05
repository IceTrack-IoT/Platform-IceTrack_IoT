package pe.edu.upc.ice.track.platform.device.domain.model.commands;

import pe.edu.upc.ice.track.platform.device.domain.model.valueobjects.RemoteCommandType;

/**
 * Command to give a remote command to the board of a unit, on behalf of the caller username.
 *
 * @param username    the authenticated technician or owner
 * @param equipmentId the unit whose board receives it
 * @param type        what the board must do
 * @param active      on or off for a switched command; {@code null} otherwise
 */
public record IssueRemoteCommandCommand(String username, Long equipmentId, RemoteCommandType type, Boolean active) {
}
