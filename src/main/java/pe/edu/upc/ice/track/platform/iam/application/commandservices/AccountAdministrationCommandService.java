package pe.edu.upc.ice.track.platform.iam.application.commandservices;

import pe.edu.upc.ice.track.platform.iam.domain.model.aggregates.User;
import pe.edu.upc.ice.track.platform.iam.domain.model.commands.ChangeAccountStatusCommand;
import pe.edu.upc.ice.track.platform.iam.domain.model.commands.ProvisionAdministratorCommand;
import pe.edu.upc.ice.track.platform.shared.application.result.ApplicationError;
import pe.edu.upc.ice.track.platform.shared.application.result.Result;

import java.util.Optional;

/** Application contract for the platform operator's account and the accounts it supervises. */
public interface AccountAdministrationCommandService {

  /**
   * Creates the administrator's account when it does not exist yet, and sets its password to the
   * configured one otherwise.
   *
   * @param command the configured username and password
   * @return the administrator's account; empty when none is configured, the password is too short, or
   *         the username belongs to another role
   */
  Optional<User> handle(ProvisionAdministratorCommand command);

  /**
   * Suspends an account, closing its sessions, or lifts its suspension.
   *
   * @param command the account and its new status
   * @return the account; 404 when it does not exist, 409 for the administrator's own account
   */
  Result<User, ApplicationError> handle(ChangeAccountStatusCommand command);
}
