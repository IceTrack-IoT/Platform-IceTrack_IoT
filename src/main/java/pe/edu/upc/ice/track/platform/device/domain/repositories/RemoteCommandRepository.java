package pe.edu.upc.ice.track.platform.device.domain.repositories;

import pe.edu.upc.ice.track.platform.device.domain.model.aggregates.RemoteCommand;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Persistence port for remote commands. */
public interface RemoteCommandRepository {

  RemoteCommand save(RemoteCommand command);

  Optional<RemoteCommand> findById(Long commandId);

  Optional<RemoteCommand> findByCommandUid(UUID commandUid);

  /**
   * Finds the commands of a board the gateway has not answered yet and whose deadline has not passed,
   * oldest first, so the gateway applies them in the order they were given.
   *
   * @param deviceId the board
   * @param now      the instant the deadline is judged at
   * @return the open commands
   */
  List<RemoteCommand> findOpenByDeviceId(Long deviceId, Instant now);
}
