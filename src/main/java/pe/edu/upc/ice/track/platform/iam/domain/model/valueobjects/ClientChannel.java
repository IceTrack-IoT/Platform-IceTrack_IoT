package pe.edu.upc.ice.track.platform.iam.domain.model.valueobjects;

import pe.edu.upc.ice.track.platform.iam.domain.model.aggregates.User;

import java.util.Set;

/**
 * The client application a session is opened from.
 *
 * <p>Owners use the web application and technicians use the mobile application; the
 * administrator may use both. Every sign-in states its channel, and a session is only opened when
 * the channel admits the account's role. The channel a session was opened from is stored with its
 * refresh token, so a refresh can never move a session to another application.</p>
 */
public enum ClientChannel {

  /** The web application, for {@link Roles#OWNER_ROLE} and {@link Roles#ADMIN_ROLE}. */
  WEB(Roles.OWNER_ROLE, Roles.ADMIN_ROLE),

  /** The mobile application, for {@link Roles#TECHNICIAN_ROLE} and {@link Roles#ADMIN_ROLE}. */
  MOBILE(Roles.TECHNICIAN_ROLE, Roles.ADMIN_ROLE);

  private final Set<Roles> admittedRoles;

  ClientChannel(Roles... admittedRoles) {
    this.admittedRoles = Set.of(admittedRoles);
  }

  /**
   * Returns the roles allowed to open a session through this channel.
   *
   * @return the admitted roles, never empty
   */
  public Set<Roles> getAdmittedRoles() {
    return admittedRoles;
  }

  /**
   * Tells whether an account may open a session through this channel.
   *
   * @param user the authenticated account
   * @return {@code true} when the account holds the role this channel admits
   */
  public boolean admits(User user) {
    return user != null && admittedRoles.stream().anyMatch(user::hasRole);
  }

  /**
   * Returns the channel a role is sent to: the first that admits it, so the web application for the
   * administrator.
   *
   * @param role the role of an account; required
   * @return the channel admitting {@code role}
   * @throws IllegalArgumentException when no channel admits the role
   */
  public static ClientChannel forRole(Roles role) {
    for (var channel : values()) {
      if (role != null && channel.admittedRoles.contains(role)) {
        return channel;
      }
    }
    throw new IllegalArgumentException("No client channel admits role " + role);
  }

  /**
   * Returns the channel an account must use.
   *
   * @param user the account; required
   * @return the channel admitting the account's role
   * @throws IllegalArgumentException when no channel admits the account's role
   */
  public static ClientChannel requiredFor(User user) {
    for (var channel : values()) {
      if (channel.admits(user)) {
        return channel;
      }
    }
    throw new IllegalArgumentException("No client channel admits role " + user.getRoleName());
  }
}
