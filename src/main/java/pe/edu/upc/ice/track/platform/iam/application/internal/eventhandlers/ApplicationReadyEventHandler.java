package pe.edu.upc.ice.track.platform.iam.application.internal.eventhandlers;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import pe.edu.upc.ice.track.platform.iam.application.commandservices.AccountAdministrationCommandService;
import pe.edu.upc.ice.track.platform.iam.application.commandservices.RoleCommandService;
import pe.edu.upc.ice.track.platform.iam.domain.model.commands.ProvisionAdministratorCommand;
import pe.edu.upc.ice.track.platform.iam.domain.model.commands.SeedRolesCommand;

import java.sql.Timestamp;

/**
 * Application lifecycle handler that ensures IAM roles are seeded when the application is ready, and
 * then the platform administrator's account configured by {@code iam.administrator.username} and
 * {@code iam.administrator.password}.
 */
@Service
@Slf4j
public class ApplicationReadyEventHandler {
  private final RoleCommandService roleCommandService;
  private final AccountAdministrationCommandService accountAdministrationCommandService;
  private final String administratorUsername;
  private final String administratorPassword;

  public ApplicationReadyEventHandler(
      RoleCommandService roleCommandService,
      AccountAdministrationCommandService accountAdministrationCommandService,
      @Value("${iam.administrator.username:}") String administratorUsername,
      @Value("${iam.administrator.password:}") String administratorPassword) {
    this.roleCommandService = roleCommandService;
    this.accountAdministrationCommandService = accountAdministrationCommandService;
    this.administratorUsername = administratorUsername;
    this.administratorPassword = administratorPassword;
  }

  /**
   * Handles the Spring application-ready event and triggers role seeding verification.
   *
   * @param event Spring Boot readiness event
   */
  @EventListener
  public void on(ApplicationReadyEvent event) {
    var applicationName = event.getApplicationContext().getId();
    log.info("Starting to verify if roles seeding is needed for {} at {}", applicationName, currentTimestamp());
    var seedRolesCommand = new SeedRolesCommand();
    roleCommandService.handle(seedRolesCommand);
    log.info("Roles seeding verification finished for {} at {}", applicationName, currentTimestamp());
    accountAdministrationCommandService.handle(
        new ProvisionAdministratorCommand(administratorUsername, administratorPassword));
  }

  private Timestamp currentTimestamp() {
    return new Timestamp(System.currentTimeMillis());
  }
}
