package pe.edu.upc.ice.track.platform.device.domain.model.commands;

import pe.edu.upc.ice.track.platform.device.domain.model.valueobjects.DeviceSignalState;

import java.util.UUID;

/**
 * Command through which the edge gateway of a board answers a remote command it collected.
 *
 * @param deviceId       the board authenticated by its API key
 * @param commandUid     the command answered
 * @param applied        {@code true} when the gateway applied it
 * @param detail         why it was refused, or a note; may be {@code null}
 * @param resultingState what the board shows from its next reading on; may be {@code null}
 */
public record RecordRemoteCommandResultCommand(
    Long deviceId, UUID commandUid, boolean applied, String detail, DeviceSignalState resultingState) {
}
