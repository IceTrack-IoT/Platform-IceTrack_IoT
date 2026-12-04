package pe.edu.upc.ice.track.platform.assets.application.commandservices;

import pe.edu.upc.ice.track.platform.assets.domain.model.aggregates.ThresholdChangeRequest;
import pe.edu.upc.ice.track.platform.assets.domain.model.commands.ApproveThresholdChangeCommand;
import pe.edu.upc.ice.track.platform.assets.domain.model.commands.CancelThresholdChangeCommand;
import pe.edu.upc.ice.track.platform.assets.domain.model.commands.ProposeThresholdChangeCommand;
import pe.edu.upc.ice.track.platform.assets.domain.model.commands.RejectThresholdChangeCommand;
import pe.edu.upc.ice.track.platform.shared.application.result.ApplicationError;
import pe.edu.upc.ice.track.platform.shared.application.result.Result;

/**
 * Application service handling the threshold change request commands.
 */
public interface ThresholdChangeRequestCommandService {

  /**
   * Proposes a new threshold for a unit. The threshold in force does not change.
   *
   * @param command the proposal
   * @return the pending request; a 404 failure when the caller has no accepted or in-progress service
   *         request on the unit; a 400 failure for an invalid proposal; or a 409 failure when the unit
   *         already has a pending request
   */
  Result<ThresholdChangeRequest, ApplicationError> handle(ProposeThresholdChangeCommand command);

  /**
   * Approves a pending request and applies its threshold to the unit, as one change.
   *
   * @param command the approval
   * @return the approved request; a 404 failure when the caller cannot reach it; or a 409 failure when
   *         it was already resolved
   */
  Result<ThresholdChangeRequest, ApplicationError> handle(ApproveThresholdChangeCommand command);

  /**
   * Rejects a pending request. The threshold in force does not change.
   *
   * @param command the rejection
   * @return the rejected request; a 404 failure when the caller cannot reach it; a 400 failure when the
   *         reason is invalid; or a 409 failure when it was already resolved
   */
  Result<ThresholdChangeRequest, ApplicationError> handle(RejectThresholdChangeCommand command);

  /**
   * Withdraws a pending request. The threshold in force does not change.
   *
   * @param command the cancellation
   * @return the canceled request; a 404 failure when the caller did not make it; or a 409 failure when
   *         it was already resolved
   */
  Result<ThresholdChangeRequest, ApplicationError> handle(CancelThresholdChangeCommand command);
}
