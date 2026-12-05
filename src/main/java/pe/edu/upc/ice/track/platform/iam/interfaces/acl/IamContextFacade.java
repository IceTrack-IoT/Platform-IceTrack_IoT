package pe.edu.upc.ice.track.platform.iam.interfaces.acl;

import org.apache.logging.log4j.util.Strings;
import org.springframework.stereotype.Service;
import pe.edu.upc.ice.track.platform.iam.application.queryservices.UserQueryService;
import pe.edu.upc.ice.track.platform.iam.domain.model.aggregates.User;
import pe.edu.upc.ice.track.platform.iam.domain.model.queries.GetAllUsersQuery;
import pe.edu.upc.ice.track.platform.iam.domain.model.queries.GetUserByIdQuery;
import pe.edu.upc.ice.track.platform.iam.domain.model.queries.GetUserByUsernameQuery;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * ACL facade that exposes IAM bounded context capabilities to other contexts.
 *
 * <p>Provides a simplified integration surface for querying identity data without leaking IAM
 * internal model details.</p>
 *
 * <p>Account creation is deliberately absent from this facade: an account can only be registered
 * through the authentication endpoints, together with its role and the onboarding form
 * its profile requires. Federated authentication is absent too: a Google id_token can only be
 * verified through the authentication endpoints, never from another bounded context.</p>
 */
@Service
public class IamContextFacade {
  private final UserQueryService userQueryService;

  public IamContextFacade(UserQueryService userQueryService) {
    this.userQueryService = userQueryService;
  }

  /** Key of {@link #countAccounts()} under which the suspended accounts are counted. */
  public static final String SUSPENDED_ACCOUNTS = "SUSPENDED";

  /**
   * Counts the platform's accounts, for the administrator.
   *
   * @return the number of accounts of each role name, and of suspended accounts under
   *         {@link #SUSPENDED_ACCOUNTS}
   */
  public Map<String, Long> countAccounts() {
    var users = userQueryService.handle(new GetAllUsersQuery());
    var counts = new HashMap<String, Long>();
    users.forEach(user -> counts.merge(user.getRoleName(), 1L, Long::sum));
    counts.put(SUSPENDED_ACCOUNTS, users.stream().filter(User::isDisabled).count());
    return Map.copyOf(counts);
  }

  /**
   * Fetches the identifier for a username.
   *
   * @param username username to search
   * @return user identifier, or {@code 0L} when user is not found
   */
  public Long fetchUserIdByUsername(String username) {
    var getUserByUsernameQuery = new GetUserByUsernameQuery(username);
    var result = userQueryService.handle(getUserByUsernameQuery);
    if (result.isEmpty()) return 0L;
    return result.get().getId();
  }

  /**
   * Fetches the username for a user identifier.
   *
   * @param userId user identifier
   * @return username, or an empty string when user is not found
   */
  public String fetchUsernameByUserId(Long userId) {
    var getUserByIdQuery = new GetUserByIdQuery(userId);
    var result = userQueryService.handle(getUserByIdQuery);
    if (result.isEmpty()) return Strings.EMPTY;
    return result.get().getUsername();
  }

  /**
   * Checks whether an account exists for a user identifier.
   *
   * @param userId user identifier
   * @return {@code true} when an account holds the identifier, {@code false} otherwise
   */
  public boolean existsUserById(Long userId) {
    if (userId == null) return false;
    var getUserByIdQuery = new GetUserByIdQuery(userId);
    return userQueryService.handle(getUserByIdQuery).isPresent();
  }

  /**
   * Fetches the account holding a username: its identifier, role and identity provider.
   *
   * <p>Profiles calls this to describe the signed-in account in the session bootstrap. No credential,
   * token or password digest leaves this context.</p>
   *
   * @param username username to search
   * @return the account, or empty when no account holds the username
   */
  public Optional<AccountSummary> fetchAccountByUsername(String username) {
    if (username == null || username.isBlank()) return Optional.empty();
    return userQueryService.handle(new GetUserByUsernameQuery(username))
        .map(user -> new AccountSummary(user.getId(), user.getUsername(), user.getRoleName(), user.getProviderName()));
  }

}
