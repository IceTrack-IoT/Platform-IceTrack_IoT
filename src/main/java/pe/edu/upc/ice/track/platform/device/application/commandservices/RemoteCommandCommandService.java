package pe.edu.upc.ice.track.platform.device.application.commandservices;

import pe.edu.upc.ice.track.platform.device.domain.model.aggregates.RemoteCommand;
import pe.edu.upc.ice.track.platform.device.domain.model.commands.CollectRemoteCommandsCommand;
import pe.edu.upc.ice.track.platform.device.domain.model.commands.IssueRemoteCommandCommand;
import pe.edu.upc.ice.track.platform.device.domain.model.commands.RecordRemoteCommandResultCommand;
import pe.edu.upc.ice.track.platform.shared.application.result.ApplicationError;
import pe.edu.upc.ice.track.platform.shared.application.result.Result;

import java.util.List;

/** Application contract for the commands the apps give to a board through the platform. */
public interface RemoteCommandCommandService {

  /**
   * Gives a command to the board of a unit.
   *
   * @param command the caller, the unit and what to do
   * @return the pending command; 403 when the caller may not give it, 404 when the owner does not own
   *         the unit, 409 when the unit has no paired board, 400 when {@code active} is missing or
   *         does not apply
   */
  Result<RemoteCommand, ApplicationError> handle(IssueRemoteCommandCommand command);

  /**
   * Hands the edge gateway of a board the commands it has not answered yet, oldest first, and marks
   * them delivered.
   *
   * @param command the board
   * @return the open commands
   */
  List<RemoteCommand> handle(CollectRemoteCommandsCommand command);

  /**
   * Records the gateway's answer to a command.
   *
   * @param command the board, the command and the answer
   * @return the answered command; 404 when the board holds no such command, 409 when it expired or was
   *         already answered otherwise
   */
  Result<RemoteCommand, ApplicationError> handle(RecordRemoteCommandResultCommand command);
}
