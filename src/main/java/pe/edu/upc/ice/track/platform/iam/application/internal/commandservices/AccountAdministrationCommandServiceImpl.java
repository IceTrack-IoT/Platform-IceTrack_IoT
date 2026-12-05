package pe.edu.upc.ice.track.platform.iam.application.internal.commandservices;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.upc.ice.track.platform.iam.application.commandservices.AccountAdministrationCommandService;
import pe.edu.upc.ice.track.platform.iam.application.internal.outboundservices.hashing.HashingService;
import pe.edu.upc.ice.track.platform.iam.domain.model.aggregates.User;
import pe.edu.upc.ice.track.platform.iam.domain.model.commands.ChangeAccountStatusCommand;
import pe.edu.upc.ice.track.platform.iam.domain.model.commands.ProvisionAdministratorCommand;
import pe.edu.upc.ice.track.platform.iam.domain.model.valueobjects.Roles;
import pe.edu.upc.ice.track.platform.iam.domain.repositories.RefreshTokenRepository;
import pe.edu.upc.ice.track.platform.iam.domain.repositories.RoleRepository;
import pe.edu.upc.ice.track.platform.iam.domain.repositories.UserRepository;
import pe.edu.upc.ice.track.platform.shared.application.result.ApplicationError;
import pe.edu.upc.ice.track.platform.shared.application.result.Result;

import java.util.Optional;

/**
 * Default implementation of {@link AccountAdministrationCommandService}.
 *
 * <p>The administrator's account is never registered through the API: it comes from configuration
 * at startup, has no profile, and its password is reset to the configured one on every start, so
 * rotating the secret is enough to change it. A suspended account keeps its data; its refresh tokens
 * are revoked at once and its access tokens stop being accepted on the next request.</p>
 */
@Service
@Slf4j
public class AccountAdministrationCommandServiceImpl implements AccountAdministrationCommandService {

  /** Shortest administrator password accepted from configuration. */
  static final int MIN_ADMIN_PASSWORD_LENGTH = 12;
  private static final String ACCOUNT_RESOURCE = "User";

  private final UserRepository userRepository;
  private final RoleRepository roleRepository;
  private final RefreshTokenRepository refreshTokenRepository;
  private final HashingService hashingService;

  public AccountAdministrationCommandServiceImpl(
      UserRepository userRepository,
      RoleRepository roleRepository,
      RefreshTokenRepository refreshTokenRepository,
      HashingService hashingService) {
    this.userRepository = userRepository;
    this.roleRepository = roleRepository;
    this.refreshTokenRepository = refreshTokenRepository;
    this.hashingService = hashingService;
  }

  // inherited javadoc
  @Override
  @Transactional
  public Optional<User> handle(ProvisionAdministratorCommand command) {
    var username = command.username() == null ? "" : command.username().strip();
    if (username.isEmpty()) {
      log.info("No administrator account is configured");
      return Optional.empty();
    }
    var password = command.password() == null ? "" : command.password();
    if (password.length() < MIN_ADMIN_PASSWORD_LENGTH) {
      log.warn("Administrator account not provisioned: its password must hold at least {} characters",
          MIN_ADMIN_PASSWORD_LENGTH);
      return Optional.empty();
    }
    var existing = userRepository.findByUsername(username);
    if (existing.isPresent()) {
      var account = existing.get();
      if (!account.hasRole(Roles.ADMIN_ROLE)) {
        log.warn("Administrator account not provisioned: its username belongs to another account");
        return Optional.empty();
      }
      if (!hashingService.matches(password, account.getPassword())) {
        account.changePassword(hashingService.encode(password));
        account = userRepository.save(account);
        log.info("Administrator password updated from configuration");
      }
      return Optional.of(account);
    }
    var role = roleRepository.findByName(Roles.ADMIN_ROLE)
        .orElseThrow(() -> new IllegalStateException("Role ADMIN_ROLE is not seeded"));
    var created = userRepository.save(User.registeredLocally(username, hashingService.encode(password), role));
    log.info("Administrator account {} created from configuration", created.getId());
    return Optional.of(created);
  }

  // inherited javadoc
  @Override
  @Transactional
  public Result<User, ApplicationError> handle(ChangeAccountStatusCommand command) {
    var account = userRepository.findById(command.userId());
    if (account.isEmpty()) {
      return Result.failure(ApplicationError.notFound(ACCOUNT_RESOURCE, String.valueOf(command.userId())));
    }
    var user = account.get();
    try {
      if (command.disabled()) {
        user.disable();
      } else {
        user.enable();
      }
    } catch (IllegalStateException e) {
      return Result.failure(ApplicationError.conflict("Account", e.getMessage()));
    }
    var saved = userRepository.save(user);
    if (command.disabled()) {
      refreshTokenRepository.revokeAllByUserId(saved.getId());
    }
    log.info("Account {} {} by the administrator", saved.getId(), command.disabled() ? "suspended" : "reactivated");
    return Result.success(saved);
  }
}
