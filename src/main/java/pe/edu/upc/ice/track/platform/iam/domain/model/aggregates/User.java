package pe.edu.upc.ice.track.platform.iam.domain.model.aggregates;

import lombok.Getter;
import pe.edu.upc.ice.track.platform.iam.domain.model.entities.Role;
import pe.edu.upc.ice.track.platform.iam.domain.model.valueobjects.AuthProvider;
import pe.edu.upc.ice.track.platform.iam.domain.model.valueobjects.Roles;
import pe.edu.upc.ice.track.platform.shared.domain.model.aggregates.AbstractDomainAggregateRoot;

/**
 * User aggregate root of the IAM bounded context.
 *
 * <p>Holds the credentials and the identity provider an account authenticates with. Accounts
 * federated through an external provider (currently {@link AuthProvider#GOOGLE}) carry no
 * password and are keyed by the provider's stable subject identifier, exposed here as
 * {@code externalId}.</p>
 *
 * <p><strong>Role invariant.</strong> An account holds exactly one role - {@link Roles#OWNER_ROLE}
 * or {@link Roles#TECHNICIAN_ROLE} - assigned when the aggregate is created and never changed
 * afterward: the field is {@code final}, there is no setter and no method that re-assigns it, and
 * {@link Role} itself is immutable. Switching roles would orphan the aggregates that depend on
 * the role in other bounded contexts, so it is impossible by construction rather than merely
 * forbidden.</p>
 */
@Getter
public class User extends AbstractDomainAggregateRoot<User> {

  /**
   * Placeholder stored in the password column for accounts federated through an external
   * identity provider, which never authenticate with a local password.
   */
  private static final String NO_LOCAL_PASSWORD = "";

  private final Long id;
  private final String username;
  private String password;
  private final Role role;
  private AuthProvider provider;
  private String externalId;
  private boolean disabled;

  /**
   * Reconstitutes a user aggregate, typically from persistence.
   *
   * <p>New accounts must be created through {@link #registeredLocally} or
   * {@link #registeredWithGoogle}.</p>
   *
   * @param id         the persistence identity, or {@code null} for an account not yet persisted
   * @param username   the unique username; required
   * @param password   the encoded password; {@code null} is stored as the federated placeholder
   * @param role       the definitive role; required
   * @param provider   the identity provider; {@code null} defaults to {@link AuthProvider#LOCAL}
   * @param externalId the identifier at the external provider, {@code null} for local accounts
   * @throws IllegalArgumentException when a required value is missing
   */
  public User(Long id, String username, String password, Role role, AuthProvider provider, String externalId) {
    this(id, username, password, role, provider, externalId, false);
  }

  /**
   * Reconstitutes a user aggregate together with whether the administrator suspended it.
   *
   * @param id         the persistence identity, or {@code null} for an account not yet persisted
   * @param username   the unique username; required
   * @param password   the encoded password; {@code null} is stored as the federated placeholder
   * @param role       the definitive role; required
   * @param provider   the identity provider; {@code null} defaults to {@link AuthProvider#LOCAL}
   * @param externalId the identifier at the external provider, {@code null} for local accounts
   * @param disabled   {@code true} when the account is suspended
   * @throws IllegalArgumentException when a required value is missing
   */
  public User(Long id, String username, String password, Role role, AuthProvider provider, String externalId,
              boolean disabled) {
    this.id = id;
    this.username = requireText(username, "username");
    this.password = password == null ? NO_LOCAL_PASSWORD : password;
    this.role = requireDefinitiveRole(role);
    this.provider = provider == null ? AuthProvider.LOCAL : provider;
    this.externalId = externalId;
    this.disabled = disabled;
  }

  /**
   * Registers a user that authenticates with a local username and password.
   *
   * @param username        the unique username; required
   * @param encodedPassword the already hashed password; required
   * @param role            the definitive role; required
   * @return the newly built user aggregate, not yet persisted
   * @throws IllegalArgumentException when a required value is missing
   */
  public static User registeredLocally(String username, String encodedPassword, Role role) {
    requireText(encodedPassword, "password");
    return new User(null, username, encodedPassword, role, AuthProvider.LOCAL, null);
  }

  /**
   * Registers a user federated through Google.
   *
   * <p>The Google {@code sub} claim is stable for the lifetime of the account and is therefore
   * used as the external identifier; the username comes from the onboarding form and must
   * never be defaulted to the Google email. The email is owned by the profiles context and
   * is stored on the profile.</p>
   *
   * @param username  the desired username, unique on the platform; required
   * @param googleSub the Google {@code sub} claim identifying the account; required
   * @param role      the definitive role chosen during onboarding; required
   * @return the newly built user aggregate, not yet persisted
   * @throws IllegalArgumentException when a required value is missing
   */
  public static User registeredWithGoogle(String username, String googleSub, Role role) {
    return new User(null, username, NO_LOCAL_PASSWORD, role, AuthProvider.GOOGLE, requireText(googleSub, "googleSub"));
  }

  /**
   * Suspends the account: it can no longer sign in, refresh a session or use an access token it
   * already holds. Its data is kept.
   *
   * @throws IllegalStateException for the administrator's own account, which keeps the platform
   *                               manageable
   */
  public void disable() {
    if (hasRole(Roles.ADMIN_ROLE)) {
      throw new IllegalStateException("The administrator account cannot be suspended");
    }
    this.disabled = true;
  }

  /** Lifts a suspension: the account may sign in again. */
  public void enable() {
    this.disabled = false;
  }

  /**
   * @return {@code true} while the administrator keeps the account suspended
   */
  public boolean isDisabled() {
    return disabled;
  }

  public void changePassword(String newPassword) {
    this.password = requireText(newPassword, "password");
  }

  /**
   * Links an already existing local account to a Google identity.
   *
   * <p>Used once the holder of an account registered locally has authorized the link by
   * confirming its password: the account keeps its identifier, credentials and role, and simply
   * starts accepting the federated provider as well.</p>
   *
   * @param googleSub the Google {@code sub} claim identifying the account; required
   */
  public void linkGoogleAccount(String googleSub) {
    this.externalId = requireText(googleSub, "googleSub");
    this.provider = AuthProvider.GOOGLE;
  }

  /**
   * Indicates whether this account authenticates through an external identity provider.
   *
   * @return {@code true} when the account is federated
   */
  public boolean isFederated() {
    return provider != null && provider != AuthProvider.LOCAL;
  }

  /**
   * Indicates whether this account can authenticate with a local password.
   *
   * <p>Accounts registered through Google carry no password; an account registered locally keeps
   * its password after it is linked to Google.</p>
   *
   * @return {@code true} when the account has an encoded password
   */
  public boolean hasLocalPassword() {
    return password != null && !password.isBlank();
  }

  /**
   * Returns the name of the definitive role of this account, as used in the IAM published
   * language and in the issued bearer token.
   *
   * @return the role name, never {@code null}
   */
  public String getRoleName() {
    return role.getStringName();
  }

  /**
   * Returns the name of the identity provider this account authenticates with, as used in the
   * IAM published language and in the issued bearer token.
   *
   * @return the provider name, never {@code null}
   */
  public String getProviderName() { return provider.toString(); }

  /**
   * Indicates whether this account holds the given role.
   *
   * @param roleName the role to check
   * @return {@code true} when the account's definitive role is {@code roleName}
   */
  public boolean hasRole(Roles roleName) {
    return role.getName() == roleName;
  }

  private static Role requireDefinitiveRole(Role role) {
    if (role == null || role.getName() == null) {
      throw new IllegalArgumentException(
          "A user must be created with exactly one role: OWNER_ROLE, TECHNICIAN_ROLE or ADMIN_ROLE");
    }
    return role;
  }

  private static String requireText(String value, String field) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException("%s must not be null or blank".formatted(field));
    }
    return value;
  }
}
