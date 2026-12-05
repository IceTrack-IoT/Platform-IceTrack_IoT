package pe.edu.upc.ice.track.platform.device.domain.model.commands;

/**
 * Command through which the edge gateway of a board collects the remote commands still waiting for it.
 *
 * @param deviceId the board authenticated by its API key
 */
public record CollectRemoteCommandsCommand(Long deviceId) {
}
