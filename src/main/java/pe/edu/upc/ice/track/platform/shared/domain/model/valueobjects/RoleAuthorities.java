package pe.edu.upc.ice.track.platform.shared.domain.model.valueobjects;

/**
 * The authority names the platform attaches to an authenticated account.
 *
 * <p>Keeping the literals in one place stops a controller annotation and the token-issuing code
 * from drifting apart: a typo in either would silently turn an owner-only endpoint into one that
 * denies everybody, or one that accepts a caller it should not. Security expressions reference
 * these constants directly because they are compile-time constants, so an annotation such as
 * {@code @PreAuthorize("hasAuthority('" + RoleAuthorities.ROLE_OWNER + "')")} still works.</p>
 */
public final class RoleAuthorities {

  private RoleAuthorities() {
  }

  /** Authority granted to an account that owns sites and equipment. */
  public static final String ROLE_OWNER = "OWNER_ROLE";

  /** Authority granted to an account that services equipment in the field. */
  public static final String ROLE_TECHNICIAN = "TECHNICIAN_ROLE";

  /**
   * Authority granted to the platform operator's account, which supervises every owner, technician,
   * unit and request and may suspend accounts. It is created from configuration, never registered.
   */
  public static final String ROLE_ADMIN = "ADMIN_ROLE";

  /**
   * Authority granted to a paired IoT board authenticated by its API key on the edge routes. No
   * user account ever holds it, and the user (JWT) filter chain never grants it.
   */
  public static final String ROLE_DEVICE = "DEVICE_ROLE";
}
