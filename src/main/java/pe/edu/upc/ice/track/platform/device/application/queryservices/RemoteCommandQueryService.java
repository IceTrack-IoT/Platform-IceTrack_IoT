package pe.edu.upc.ice.track.platform.device.application.queryservices;

import pe.edu.upc.ice.track.platform.device.domain.model.aggregates.RemoteCommand;
import pe.edu.upc.ice.track.platform.device.domain.model.queries.GetRemoteCommandByIdQuery;

import java.util.Optional;

/** Application contract for reading the commands given to a board. */
public interface RemoteCommandQueryService {

  /**
   * @param query the command and the caller
   * @return the command, when the caller gave it or owns its unit
   */
  Optional<RemoteCommand> handle(GetRemoteCommandByIdQuery query);
}
